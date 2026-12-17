package com.example.splitter.repository;

import com.example.splitter.entity.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    List<Settlement> findByGroup_IdOrderByCreatedAtDesc(Long groupId);
}