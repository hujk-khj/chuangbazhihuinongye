package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.dto.ProductForm;
import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 商品业务：录入、列表、查询、删除
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product create(ProductForm form, String coverImage, String createdBy) {
        Product product = new Product();
        product.setName(form.getName().trim());
        product.setPrice(form.getPrice());
        product.setUnit(trim(form.getUnit()));
        product.setSummary(trim(form.getSummary()));
        product.setTraceKey(trim(form.getTraceKey()));
        product.setCoverImage(coverImage);
        product.setCreatedBy(createdBy);
        product.setCreatedAt(LocalDateTime.now());
        return productRepository.save(product);
    }

    public List<Product> findAll() {
        return productRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<Product> findById(Long id) {
        return productRepository.findById(id);
    }

    public long count() {
        return productRepository.count();
    }

    /** 删除商品，返回被删除的商品（供调用方清理封面文件）；不存在时返回空 */
    @Transactional
    public Optional<Product> deleteById(Long id) {
        Optional<Product> found = productRepository.findById(id);
        found.ifPresent(productRepository::delete);
        return found;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
