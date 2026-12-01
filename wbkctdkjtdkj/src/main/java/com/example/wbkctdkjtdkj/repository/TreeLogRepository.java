package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.TreeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 果树成长记录数据访问
 */
public interface TreeLogRepository extends JpaRepository<TreeLog, Long> {

    List<TreeLog> findByTreeKeyOrderByCreatedAtDesc(String treeKey);

    long countByTreeKey(String treeKey);

    Optional<TreeLog> findFirstByTreeKeyOrderByCreatedAtDesc(String treeKey);

    boolean existsByTreeKeyAndAction(String treeKey, String action);
}
