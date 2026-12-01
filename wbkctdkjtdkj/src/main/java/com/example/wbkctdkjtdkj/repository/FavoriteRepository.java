package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 收藏数据访问
 */
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    Optional<Favorite> findByUserIdAndProductId(Long userId, Long productId);

    /** 最近收藏的 50 条，按时间倒序 */
    List<Favorite> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);
}
