package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.AdoptedTree;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 领养果树数据访问
 */
public interface AdoptedTreeRepository extends JpaRepository<AdoptedTree, Long> {

    List<AdoptedTree> findByUserIdOrderByAdoptDateDesc(Long userId);

    Optional<AdoptedTree> findByTreeKey(String treeKey);

    Optional<AdoptedTree> findByTreeKeyAndUserId(String treeKey, Long userId);

    boolean existsByTreeKey(String treeKey);

    long countByUserId(Long userId);
}
