package com.tms.settlement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementResponse {
    private Long settlementId;
    private String tradeId;
    private String externalTradeId;
    private Long accountId;
    private String accountCode;
    private Long instrumentId;
    private String symbol;
    private Long counterpartyId;
    private String counterpartyCode;
    private String side;
    private BigDecimal quantity;
    private BigDecimal price;
    private BigDecimal grossAmount;
    private BigDecimal fees;
    private BigDecimal netAmount;
    private String currency;
    private LocalDate tradeDate;
    private LocalDate settlementDate;
    private String status;
    private String custodianReference;
    private String failureReason;
    private LocalDateTime settledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
