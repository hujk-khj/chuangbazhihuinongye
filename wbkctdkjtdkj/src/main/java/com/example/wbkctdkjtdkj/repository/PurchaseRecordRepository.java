package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.PurchaseRecord;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 购买记录数据访问
 */
public interface PurchaseRecordRepository extends JpaRepository<PurchaseRecord, Long> {
}
