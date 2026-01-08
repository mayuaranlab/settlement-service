package com.tms.settlement.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "settlement")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "settlement_id")
    private Long settlementId;

    @Column(name = "trade_id", nullable = false, length = 50)
    private String tradeId;

    @Column(name = "external_trade_id", length = 100)
    private String externalTradeId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "account_code", nullable = false, length = 50)
    private String accountCode;

    @Column(name = "instrument_id", nullable = false)
    private Long instrumentId;

    @Column(name = "symbol", nullable = false, length = 20)
    private String symbol;

    @Column(name = "counterparty_id", nullable = false)
    private Long counterpartyId;

    @Column(name = "counterparty_code", nullable = false, length = 50)
    private String counterpartyCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "side", nullable = false, length = 10)
    private TradeSide side;

    @Column(name = "quantity", precision = 18, scale = 8, nullable = false)
    private BigDecimal quantity;

    @Column(name = "price", precision = 18, scale = 8, nullable = false)
    private BigDecimal price;

    @Column(name = "gross_amount", precision = 18, scale = 4, nullable = false)
    private BigDecimal grossAmount;

    @Column(name = "fees", precision = 18, scale = 4)
    private BigDecimal fees;

    @Column(name = "net_amount", precision = 18, scale = 4, nullable = false)
    private BigDecimal netAmount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;

    @Column(name = "settlement_date", nullable = false)
    private LocalDate settlementDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private SettlementStatus status = SettlementStatus.PENDING;

    @Column(name = "settlement_instruction_id", length = 100)
    private String settlementInstructionId;

    @Column(name = "custodian_reference", length = 100)
    private String custodianReference;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "settled_at")
    private LocalDateTime settledAt;

    @Version
    @Column(name = "version")
    private Long version;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum TradeSide {
        BUY, SELL
    }

    public enum SettlementStatus {
        PENDING,           // Awaiting settlement date
        INSTRUCTED,        // Instructions sent to custodian
        MATCHED,           // Both parties matched
        SETTLING,          // Settlement in progress
        SETTLED,           // Successfully settled
        FAILED,            // Settlement failed
        CANCELLED,         // Trade cancelled
        PARTIAL            // Partially settled
    }
}
