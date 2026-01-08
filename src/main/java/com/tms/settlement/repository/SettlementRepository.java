package com.tms.settlement.repository;

import com.tms.settlement.entity.Settlement;
import com.tms.settlement.entity.Settlement.SettlementStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    Optional<Settlement> findByTradeId(String tradeId);

    List<Settlement> findByAccountCode(String accountCode);

    List<Settlement> findByStatus(SettlementStatus status);

    List<Settlement> findBySettlementDateAndStatus(LocalDate settlementDate, SettlementStatus status);

    @Query("SELECT s FROM Settlement s WHERE s.settlementDate = :date " +
           "AND s.status IN ('PENDING', 'INSTRUCTED', 'MATCHED')")
    List<Settlement> findSettlementsForProcessing(@Param("date") LocalDate date);

    @Query("SELECT s FROM Settlement s WHERE s.accountCode = :accountCode " +
           "AND s.settlementDate BETWEEN :startDate AND :endDate")
    List<Settlement> findByAccountAndDateRange(@Param("accountCode") String accountCode,
                                                @Param("startDate") LocalDate startDate,
                                                @Param("endDate") LocalDate endDate);

    Page<Settlement> findByStatusIn(List<SettlementStatus> statuses, Pageable pageable);

    @Query("SELECT s FROM Settlement s WHERE s.status = 'PENDING' " +
           "AND s.settlementDate < :date")
    List<Settlement> findOverdueSettlements(@Param("date") LocalDate date);

    @Query("SELECT COUNT(s) FROM Settlement s WHERE s.status = :status " +
           "AND s.settlementDate = :date")
    long countByStatusAndSettlementDate(@Param("status") SettlementStatus status,
                                         @Param("date") LocalDate date);
}
