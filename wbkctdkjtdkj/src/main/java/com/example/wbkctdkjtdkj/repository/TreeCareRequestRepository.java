package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.TreeCareRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 照料委托数据访问
 */
public interface TreeCareRequestRepository extends JpaRepository<TreeCareRequest, Long> {

    List<TreeCareRequest> findByTreeKeyOrderByCreatedAtDesc(String treeKey);

    /** 后台照料委托管理：全部委托按提交时间倒序 */
    List<TreeCareRequest> findAllByOrderByCreatedAtDesc();

    List<TreeCareRequest> findByStatusOrderByCreatedAtDesc(String status);

    List<TreeCareRequest> findTop50ByStatusOrderByDoneAtDesc(String status);

    boolean existsByTreeKeyAndActionAndStatus(String treeKey, String action, String status);

    long countByStatus(String status);
}
