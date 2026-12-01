package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.BrowseRecord;
import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.repository.BrowseRecordRepository;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序用户浏览记录业务
 */
@Service
public class HistoryService {

    private final BrowseRecordRepository browseRecordRepository;
    private final ProductRepository productRepository;

    public HistoryService(BrowseRecordRepository browseRecordRepository,
                          ProductRepository productRepository) {
        this.browseRecordRepository = browseRecordRepository;
        this.productRepository = productRepository;
    }

    /**
     * 记录一次商品浏览：每次进入商品详情都新增一条记录，浏览量按点击次数累计
     * 同时保存商品信息快照，避免商品改价或下架后历史记录失真
     */
    @Transactional
    public void recordBrowse(Long userId, Long productId) {
        if (userId == null || productId == null) {
            throw new IllegalArgumentException("缺少用户或商品标识");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("商品不存在或已下架"));

        BrowseRecord record = new BrowseRecord();
        record.setUserId(userId);
        record.setProductId(productId);
        record.setProductName(product.getName());
        record.setCoverImage(product.getCoverImage());
        record.setPriceText(product.getPriceText());
        record.setUnit(product.getUnit());
        record.setViewedAt(LocalDateTime.now());
        browseRecordRepository.save(record);
    }

    /**
     * 我的浏览足迹：按商品去重，只展示每个商品最近一次浏览，最多 50 条
     * 数据库中的全部点击记录仍保留，用于统计浏览量
     */
    public List<BrowseRecord> browseOf(Long userId) {
        Map<Long, BrowseRecord> latest = new LinkedHashMap<>();
        for (BrowseRecord record : browseRecordRepository.findByUserIdOrderByViewedAtDesc(userId)) {
            latest.putIfAbsent(record.getProductId(), record);
            if (latest.size() >= 50) {
                break;
            }
        }
        return new ArrayList<>(latest.values());
    }
}
