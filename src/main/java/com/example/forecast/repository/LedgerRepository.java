package com.example.forecast.repository;

import com.example.forecast.entity.Ledger;
import com.example.forecast.enums.LedgerType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerRepository extends JpaRepository<Ledger, Long> {

    List<Ledger> findByUserId(Long userId);

    List<Ledger> findByUserIdAndType(Long userId, LedgerType type);

    List<Ledger> findByReferenceId(Long referenceId);
}

