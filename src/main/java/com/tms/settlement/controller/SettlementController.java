package com.tms.settlement.controller;

import com.tms.settlement.dto.SettlementConfirmRequest;
import com.tms.settlement.dto.SettlementFailRequest;
import com.tms.settlement.dto.SettlementResponse;
import com.tms.settlement.entity.Settlement;
import com.tms.settlement.service.SettlementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/settlements")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Settlement", description = "Settlement management APIs")
public class SettlementController {

    private final SettlementService settlementService;

    @GetMapping("/{settlementId}")
    @Operation(summary = "Get settlement by ID")
    public ResponseEntity<SettlementResponse> getSettlement(@PathVariable Long settlementId) {
        return settlementService.getSettlement(settlementId)
            .map(this::toResponse)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/trade/{tradeId}")
    @Operation(summary = "Get settlement by trade ID")
    public ResponseEntity<SettlementResponse> getSettlementByTradeId(@PathVariable String tradeId) {
        return settlementService.getSettlementByTradeId(tradeId)
            .map(this::toResponse)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/pending")
    @Operation(summary = "Get pending settlements for a date")
    public ResponseEntity<List<SettlementResponse>> getPendingSettlements(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        List<Settlement> settlements = settlementService.getPendingSettlements(effectiveDate);

        return ResponseEntity.ok(settlements.stream()
            .map(this::toResponse)
            .collect(Collectors.toList()));
    }

    @GetMapping("/overdue")
    @Operation(summary = "Get overdue settlements")
    public ResponseEntity<List<SettlementResponse>> getOverdueSettlements() {
        List<Settlement> settlements = settlementService.getOverdueSettlements();

        return ResponseEntity.ok(settlements.stream()
            .map(this::toResponse)
            .collect(Collectors.toList()));
    }

    @PostMapping("/{settlementId}/process")
    @Operation(summary = "Manually process a settlement")
    public ResponseEntity<SettlementResponse> processSettlement(@PathVariable Long settlementId) {
        return settlementService.getSettlement(settlementId)
            .map(settlement -> {
                Settlement processed = settlementService.processSettlement(settlement);
                return ResponseEntity.ok(toResponse(processed));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{settlementId}/confirm")
    @Operation(summary = "Confirm a settlement")
    public ResponseEntity<SettlementResponse> confirmSettlement(
            @PathVariable Long settlementId,
            @Valid @RequestBody SettlementConfirmRequest request) {

        log.info("Confirming settlement: settlementId={}", settlementId);
        Settlement settlement = settlementService.confirmSettlement(settlementId, request.getCustodianReference());
        return ResponseEntity.ok(toResponse(settlement));
    }

    @PostMapping("/{settlementId}/fail")
    @Operation(summary = "Mark a settlement as failed")
    public ResponseEntity<SettlementResponse> failSettlement(
            @PathVariable Long settlementId,
            @Valid @RequestBody SettlementFailRequest request) {

        log.info("Failing settlement: settlementId={}", settlementId);
        Settlement settlement = settlementService.failSettlement(settlementId, request.getReason());
        return ResponseEntity.ok(toResponse(settlement));
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Settlement Service is running");
    }

    private SettlementResponse toResponse(Settlement settlement) {
        return SettlementResponse.builder()
            .settlementId(settlement.getSettlementId())
            .tradeId(settlement.getTradeId())
            .externalTradeId(settlement.getExternalTradeId())
            .accountId(settlement.getAccountId())
            .accountCode(settlement.getAccountCode())
            .instrumentId(settlement.getInstrumentId())
            .symbol(settlement.getSymbol())
            .counterpartyId(settlement.getCounterpartyId())
            .counterpartyCode(settlement.getCounterpartyCode())
            .side(settlement.getSide().name())
            .quantity(settlement.getQuantity())
            .price(settlement.getPrice())
            .grossAmount(settlement.getGrossAmount())
            .fees(settlement.getFees())
            .netAmount(settlement.getNetAmount())
            .currency(settlement.getCurrency())
            .tradeDate(settlement.getTradeDate())
            .settlementDate(settlement.getSettlementDate())
            .status(settlement.getStatus().name())
            .custodianReference(settlement.getCustodianReference())
            .failureReason(settlement.getFailureReason())
            .settledAt(settlement.getSettledAt())
            .createdAt(settlement.getCreatedAt())
            .updatedAt(settlement.getUpdatedAt())
            .build();
    }
}
