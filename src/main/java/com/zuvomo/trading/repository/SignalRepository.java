package com.zuvomo.trading.repository;

import com.zuvomo.trading.entity.Signal;
import com.zuvomo.trading.enums.SignalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SignalRepository extends JpaRepository<Signal, Long> {

    // Get all signals ordered by newest first
    List<Signal> findAllByOrderByCreatedAtDesc();

    // Used by the scheduler to batch-evaluate OPEN signals
    List<Signal> findByStatus(SignalStatus status);
}
