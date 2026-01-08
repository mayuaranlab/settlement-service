package com.tms.settlement.repository;

import com.tms.settlement.entity.SettlementInstruction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SettlementInstructionRepository extends JpaRepository<SettlementInstruction, Long> {

    Optional<SettlementInstruction> findByAccountCodeAndCounterpartyCodeAndIsActiveTrue(
        String accountCode, String counterpartyCode);

    List<SettlementInstruction> findByAccountCodeAndIsActiveTrue(String accountCode);

    List<SettlementInstruction> findByIsActiveTrue();
}
