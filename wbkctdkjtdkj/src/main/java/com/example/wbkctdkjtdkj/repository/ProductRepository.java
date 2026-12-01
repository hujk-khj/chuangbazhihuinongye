package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** 按录入时间倒序，最新商品在前 */
    List<Product> findAllByOrderByCreatedAtDesc();
}
