package com.example.forecast.repository;

import com.example.forecast.entity.Bet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BetRepository extends JpaRepository<Bet, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bet b where b.id = :id")
    Optional<Bet> findByIdForUpdate(@Param("id") Long id);

    List<Bet> findByUserId(Long userId);
}

