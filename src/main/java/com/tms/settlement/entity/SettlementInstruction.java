package com.tms.settlement.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "settlement_instruction")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementInstruction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "instruction_id")
    private Long instructionId;

    @Column(name = "account_code", nullable = false, length = 50)
    private String accountCode;

    @Column(name = "counterparty_code", nullable = false, length = 50)
    private String counterpartyCode;

    @Column(name = "custody_account", nullable = false, length = 100)
    private String custodyAccount;

    @Column(name = "depository_code", length = 50)
    private String depositoryCode;

    @Column(name = "agent_bank_bic", length = 11)
    private String agentBankBic;

    @Column(name = "beneficiary_bic", length = 11)
    private String beneficiaryBic;

    @Column(name = "cash_account", length = 50)
    private String cashAccount;

    @Enumerated(EnumType.STRING)
    @Column(name = "instruction_type", nullable = false, length = 20)
    private InstructionType instructionType;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum InstructionType {
        DVP,    // Delivery vs Payment
        RVP,    // Receipt vs Payment
        FOP,    // Free of Payment
        DFP     // Delivery Free of Payment
    }
}
