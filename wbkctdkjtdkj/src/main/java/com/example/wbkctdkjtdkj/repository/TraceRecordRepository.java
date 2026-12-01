package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.AuditStatus;
import com.example.wbkctdkjtdkj.entity.TraceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TraceRecordRepository extends JpaRepository<TraceRecord, Long> {

    Optional<TraceRecord> findByTraceKey(String traceKey);

    Optional<TraceRecord> findByCode(String code);

    boolean existsByTraceKey(String traceKey);

    boolean existsByCode(String code);

    List<TraceRecord> findAllByOrderByCreatedAtDesc();

    List<TraceRecord> findTop5ByOrderByCreatedAtDesc();

    long countByAuditStatus(AuditStatus auditStatus);
}
