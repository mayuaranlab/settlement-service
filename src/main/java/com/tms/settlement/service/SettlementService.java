package com.tms.settlement.service;

import com.tms.common.config.kafka.KafkaTopics;
import com.tms.common.observability.logging.CorrelationIdFilter;
import com.tms.common.observability.metrics.TradeMetrics;
import com.tms.settlement.entity.Settlement;
import com.tms.settlement.entity.Settlement.SettlementStatus;
import com.tms.settlement.entity.SettlementInstruction;
import com.tms.settlement.repository.SettlementInstructionRepository;
import com.tms.settlement.repository.SettlementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final SettlementInstructionRepository instructionRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TradeMetrics tradeMetrics;

    @Transactional
    public Settlement createSettlement(Map<String, Object> tradeEvent) {
        String correlationId = (String) tradeEvent.getOrDefault("correlationId",
            CorrelationIdFilter.getCurrentCorrelationId());
        String tradeId = (String) tradeEvent.get("tradeId");

        log.info("Creating settlement for trade: tradeId={}", tradeId);

        // Check if settlement already exists
        Optional<Settlement> existing = settlementRepository.findByTradeId(tradeId);
        if (existing.isPresent()) {
            log.warn("Settlement already exists for trade: tradeId={}", tradeId);
            return existing.get();
        }

        // Extract trade details
        Map<String, Object> account = (Map<String, Object>) tradeEvent.get("account");
        Map<String, Object> instrument = (Map<String, Object>) tradeEvent.get("instrument");
        Map<String, Object> counterparty = (Map<String, Object>) tradeEvent.get("counterparty");

        Long accountId = Long.valueOf(account.get("accountId").toString());
        String accountCode = (String) account.get("accountCode");
        Long instrumentId = Long.valueOf(instrument.get("instrumentId").toString());
        String symbol = (String) instrument.get("symbol");
        Long counterpartyId = Long.valueOf(counterparty.get("counterpartyId").toString());
        String counterpartyCode = (String) counterparty.get("counterpartyCode");

        String side = (String) tradeEvent.get("side");
        BigDecimal quantity = new BigDecimal((String) tradeEvent.get("quantity"));
        BigDecimal price = new BigDecimal((String) tradeEvent.get("price"));
        BigDecimal grossAmount = new BigDecimal((String) tradeEvent.get("grossAmount"));
        BigDecimal fees = new BigDecimal((String) tradeEvent.getOrDefault("totalFees", "0"));
        BigDecimal netAmount = new BigDecimal((String) tradeEvent.get("netAmount"));
        String currency = (String) tradeEvent.get("currency");
        LocalDate tradeDate = LocalDate.parse((String) tradeEvent.get("tradeDate"));
        LocalDate settlementDate = LocalDate.parse((String) tradeEvent.get("settlementDate"));

        // Look up settlement instructions
        Optional<SettlementInstruction> instruction = instructionRepository
            .findByAccountCodeAndCounterpartyCodeAndIsActiveTrue(accountCode, counterpartyCode);

        Settlement settlement = Settlement.builder()
            .tradeId(tradeId)
            .externalTradeId((String) tradeEvent.get("externalTradeId"))
            .accountId(accountId)
            .accountCode(accountCode)
            .instrumentId(instrumentId)
            .symbol(symbol)
            .counterpartyId(counterpartyId)
            .counterpartyCode(counterpartyCode)
            .side(Settlement.TradeSide.valueOf(side))
            .quantity(quantity)
            .price(price)
            .grossAmount(grossAmount)
            .fees(fees)
            .netAmount(netAmount)
            .currency(currency)
            .tradeDate(tradeDate)
            .settlementDate(settlementDate)
            .status(SettlementStatus.PENDING)
            .settlementInstructionId(instruction.map(i -> i.getInstructionId().toString()).orElse(null))
            .build();

        settlement = settlementRepository.save(settlement);
        log.info("Settlement created: settlementId={}, settlementDate={}",
            settlement.getSettlementId(), settlementDate);

        // Publish settlement created event
        publishSettlementEvent(settlement, "SettlementCreated", correlationId);
        tradeMetrics.incrementSettlementsCreated();

        return settlement;
    }

    @Scheduled(cron = "${settlement.processing.cron:0 0 6 * * MON-FRI}")
    @Transactional
    public void processSettlements() {
        LocalDate today = LocalDate.now();
        log.info("Processing settlements for date: {}", today);

        List<Settlement> settlements = settlementRepository.findSettlementsForProcessing(today);
        log.info("Found {} settlements to process", settlements.size());

        for (Settlement settlement : settlements) {
            try {
                processSettlement(settlement);
            } catch (Exception e) {
                log.error("Failed to process settlement: settlementId={}",
                    settlement.getSettlementId(), e);
                settlement.setStatus(SettlementStatus.FAILED);
                settlement.setFailureReason(e.getMessage());
                settlementRepository.save(settlement);
            }
        }
    }

    @Transactional
    public Settlement processSettlement(Settlement settlement) {
        log.info("Processing settlement: settlementId={}", settlement.getSettlementId());

        // Simulate settlement instruction to custodian
        settlement.setStatus(SettlementStatus.INSTRUCTED);
        settlement.setCustodianReference(generateCustodianReference());
        settlement = settlementRepository.save(settlement);

        publishSettlementEvent(settlement, "SettlementInstructed",
            CorrelationIdFilter.getCurrentCorrelationId());

        return settlement;
    }

    @Transactional
    public Settlement confirmSettlement(Long settlementId, String custodianReference) {
        Settlement settlement = settlementRepository.findById(settlementId)
            .orElseThrow(() -> new IllegalArgumentException("Settlement not found: " + settlementId));

        log.info("Confirming settlement: settlementId={}", settlementId);

        settlement.setStatus(SettlementStatus.SETTLED);
        settlement.setCustodianReference(custodianReference);
        settlement.setSettledAt(LocalDateTime.now());
        settlement = settlementRepository.save(settlement);

        publishSettlementEvent(settlement, "SettlementConfirmed",
            CorrelationIdFilter.getCurrentCorrelationId());
        tradeMetrics.incrementSettlementsCompleted();

        return settlement;
    }

    @Transactional
    public Settlement failSettlement(Long settlementId, String reason) {
        Settlement settlement = settlementRepository.findById(settlementId)
            .orElseThrow(() -> new IllegalArgumentException("Settlement not found: " + settlementId));

        log.warn("Failing settlement: settlementId={}, reason={}", settlementId, reason);

        settlement.setStatus(SettlementStatus.FAILED);
        settlement.setFailureReason(reason);
        settlement = settlementRepository.save(settlement);

        publishSettlementEvent(settlement, "SettlementFailed",
            CorrelationIdFilter.getCurrentCorrelationId());
        tradeMetrics.incrementSettlementsFailed();

        return settlement;
    }

    public List<Settlement> getOverdueSettlements() {
        return settlementRepository.findOverdueSettlements(LocalDate.now());
    }

    public List<Settlement> getPendingSettlements(LocalDate date) {
        return settlementRepository.findBySettlementDateAndStatus(date, SettlementStatus.PENDING);
    }

    public Optional<Settlement> getSettlement(Long settlementId) {
        return settlementRepository.findById(settlementId);
    }

    public Optional<Settlement> getSettlementByTradeId(String tradeId) {
        return settlementRepository.findByTradeId(tradeId);
    }

    private void publishSettlementEvent(Settlement settlement, String eventType, String correlationId) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventId", UUID.randomUUID().toString());
        event.put("eventType", eventType);
        event.put("eventTime", Instant.now().toEpochMilli());
        event.put("correlationId", correlationId);
        event.put("source", "settlement-service");

        event.put("settlementId", settlement.getSettlementId().toString());
        event.put("tradeId", settlement.getTradeId());
        event.put("accountCode", settlement.getAccountCode());
        event.put("symbol", settlement.getSymbol());
        event.put("counterpartyCode", settlement.getCounterpartyCode());
        event.put("side", settlement.getSide().name());
        event.put("quantity", settlement.getQuantity().toString());
        event.put("netAmount", settlement.getNetAmount().toString());
        event.put("currency", settlement.getCurrency());
        event.put("settlementDate", settlement.getSettlementDate().toString());
        event.put("status", settlement.getStatus().name());

        if (settlement.getCustodianReference() != null) {
            event.put("custodianReference", settlement.getCustodianReference());
        }
        if (settlement.getFailureReason() != null) {
            event.put("failureReason", settlement.getFailureReason());
        }

        String key = settlement.getAccountCode() + ":" + settlement.getTradeId();
        kafkaTemplate.send(KafkaTopics.SETTLEMENTS, key, event)
            .whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish {} event: settlementId={}",
                        eventType, settlement.getSettlementId(), ex);
                } else {
                    log.debug("{} event published: settlementId={}",
                        eventType, settlement.getSettlementId());
                }
            });
    }

    private String generateCustodianReference() {
        return "CUST-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
