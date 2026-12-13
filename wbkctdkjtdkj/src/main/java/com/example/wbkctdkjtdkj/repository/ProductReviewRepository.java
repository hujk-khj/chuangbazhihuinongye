package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 商品评价数据访问
 */
public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    Optional<ProductReview> findByUserIdAndProductId(Long userId, Long productId);

    List<ProductReview> findByProductIdOrderByUpdatedAtDesc(Long productId);

    /** 后台评价管理：全部评价按最近修改时间倒序 */
    List<ProductReview> findAllByOrderByUpdatedAtDesc();

    long countByProductId(Long productId);

    @Query("select avg(r.rating) from ProductReview r where r.productId = :productId")
    Double averageRatingOf(@Param("productId") Long productId);
}
