package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.entity.PurchaseRecord;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import com.example.wbkctdkjtdkj.repository.PurchaseRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 商品购买业务
 */
@Service
public class PurchaseService {

    private final PurchaseRecordRepository purchaseRecordRepository;
    private final ProductRepository productRepository;

    public PurchaseService(PurchaseRecordRepository purchaseRecordRepository,
                           ProductRepository productRepository) {
        this.purchaseRecordRepository = purchaseRecordRepository;
        this.productRepository = productRepository;
    }

    /**
     * 记录一次购买下单
     * 购买数量缺省为 1，商品不存在时拒绝写入
     */
    @Transactional
    public PurchaseRecord record(Long userId, Long productId, Integer quantity) {
        if (userId == null || productId == null) {
            throw new IllegalArgumentException("缺少用户或商品标识");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("商品不存在或已下架"));

        PurchaseRecord record = new PurchaseRecord();
        record.setUserId(userId);
        record.setProductId(productId);
        record.setProductName(product.getName());
        record.setQuantity(quantity == null || quantity < 1 ? 1 : quantity);
        record.setPurchasedAt(LocalDateTime.now());
        return purchaseRecordRepository.save(record);
    }
}
