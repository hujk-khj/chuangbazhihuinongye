package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.TraceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TraceRecordRepository extends JpaRepository<TraceRecord, Long> {

    Optional<TraceRecord> findByTraceKey(String traceKey);

    boolean existsByTraceKey(String traceKey);

    List<TraceRecord> findAllByOrderByCreatedAtDesc();

    List<TraceRecord> findTop5ByOrderByCreatedAtDesc();
}
