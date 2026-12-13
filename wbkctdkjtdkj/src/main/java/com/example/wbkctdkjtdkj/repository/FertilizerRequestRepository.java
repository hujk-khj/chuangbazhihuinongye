package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.FertilizerRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 果树缺肥求助数据访问
 */
public interface FertilizerRequestRepository extends JpaRepository<FertilizerRequest, Long> {

    /** 某棵树的缺肥求助，按上报时间倒序 */
    List<FertilizerRequest> findByTreeKeyOrderByCreatedAtDesc(String treeKey);

    /** 农户端：全部求助按上报时间倒序 */
    List<FertilizerRequest> findAllByOrderByCreatedAtDesc();

    /** 同一棵树同一缺肥类型只允许存在一条待购买求助，避免重复打扰用户 */
    boolean existsByTreeKeyAndDeficitTypeAndStatus(String treeKey, String deficitType, String status);

    /** 农户工作台统计待用户购买的求助数量 */
    long countByStatus(String status);
}
