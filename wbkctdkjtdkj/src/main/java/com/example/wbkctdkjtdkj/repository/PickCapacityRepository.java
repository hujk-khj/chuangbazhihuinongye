package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.PickCapacity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PickCapacityRepository extends JpaRepository<PickCapacity, Long> {

    Optional<PickCapacity> findByVisitDate(LocalDate visitDate);

    List<PickCapacity> findByVisitDateBetweenOrderByVisitDateAsc(LocalDate start, LocalDate end);
}
