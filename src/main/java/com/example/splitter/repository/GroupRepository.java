package com.example.splitter.repository;

import com.example.splitter.entity.ExpenseGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupRepository extends JpaRepository<ExpenseGroup, Long> {

    List<ExpenseGroup> findByMembers_Id(Long userId);
}