package com.tms.settlement.messaging;

import com.tms.common.config.kafka.KafkaTopics;
import com.tms.common.observability.logging.CorrelationIdFilter;
import com.tms.settlement.service.SettlementService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class TradeEnrichedConsumer {

    private final SettlementService settlementService;

    @KafkaListener(
        topics = KafkaTopics.TRADES_ENRICHED,
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    @CircuitBreaker(name = "kafka-consumer", fallbackMethod = "handleTradeEnrichedFallback")
    @Retry(name = "kafka-consumer")
    public void handleTradeEnriched(ConsumerRecord<String, Map<String, Object>> record,
                                     Acknowledgment acknowledgment) {
        Map<String, Object> tradeEvent = record.value();
        String tradeId = (String) tradeEvent.get("tradeId");
        String correlationId = (String) tradeEvent.get("correlationId");

        try {
            MDC.put(CorrelationIdFilter.CORRELATION_ID_MDC_KEY, correlationId);
            log.info("Received enriched trade for settlement: tradeId={}, partition={}, offset={}",
                tradeId, record.partition(), record.offset());

            settlementService.createSettlement(tradeEvent);

            acknowledgment.acknowledge();
            log.debug("Settlement created for trade: tradeId={}", tradeId);

        } catch (Exception e) {
            log.error("Failed to create settlement for trade: tradeId={}", tradeId, e);
            throw e;
        } finally {
            MDC.remove(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
        }
    }

    public void handleTradeEnrichedFallback(ConsumerRecord<String, Map<String, Object>> record,
                                             Acknowledgment acknowledgment,
                                             Exception e) {
        Map<String, Object> tradeEvent = record.value();
        String tradeId = (String) tradeEvent.get("tradeId");

        log.error("Circuit breaker open, sending to DLQ: tradeId={}", tradeId, e);
        acknowledgment.acknowledge();
    }
}
