package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.entity.ProductReview;
import com.example.wbkctdkjtdkj.repository.AppUserRepository;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import com.example.wbkctdkjtdkj.repository.ProductReviewRepository;
import com.example.wbkctdkjtdkj.repository.PurchaseRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 商品评价业务
 * 只有购买过商品的用户可以评价；每个用户对同一商品保留一条评价，可修改
 */
@Service
public class ReviewService {

    private static final int MAX_CONTENT_LENGTH = 200;
    private static final int MAX_DISPLAY_COUNT = 100;

    private final ProductReviewRepository reviewRepository;
    private final PurchaseRecordRepository purchaseRecordRepository;
    private final ProductRepository productRepository;
    private final AppUserRepository appUserRepository;

    public ReviewService(ProductReviewRepository reviewRepository,
                         PurchaseRecordRepository purchaseRecordRepository,
                         ProductRepository productRepository,
                         AppUserRepository appUserRepository) {
        this.reviewRepository = reviewRepository;
        this.purchaseRecordRepository = purchaseRecordRepository;
        this.productRepository = productRepository;
        this.appUserRepository = appUserRepository;
    }

    /**
     * 提交或修改评价
     * 未购买过该商品时拒绝，确保星级评价来自真实购买
     */
    @Transactional
    public Map<String, Object> save(Long userId, Long productId, Integer rating, String content) {
        if (userId == null || productId == null) {
            throw new IllegalArgumentException("缺少用户或商品标识");
        }
        if (rating == null || rating < 1 || rating > 5) {
            throw new IllegalArgumentException("请选择 1-5 星评价");
        }

        productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("商品不存在或已下架"));
        if (!purchaseRecordRepository.existsByUserIdAndProductId(userId, productId)) {
            throw new IllegalArgumentException("购买过该商品后才能评价");
        }

        String text = content == null ? "" : content.trim();
        if (text.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("评价内容最多 " + MAX_CONTENT_LENGTH + " 字");
        }

        LocalDateTime now = LocalDateTime.now();
        Optional<ProductReview> existing = reviewRepository.findByUserIdAndProductId(userId, productId);
        ProductReview review;
        if (existing.isPresent()) {
            review = existing.get();
            review.setRating(rating);
            review.setContent(text);
            review.setUpdatedAt(now);
        } else {
            review = new ProductReview();
            review.setUserId(userId);
            review.setProductId(productId);
            review.setUserName(appUserRepository.findById(userId)
                    .map(AppUser::getUsername)
                    .orElse("已注销用户"));
            review.setRating(rating);
            review.setContent(text);
            review.setCreatedAt(now);
            review.setUpdatedAt(now);
        }
        reviewRepository.save(review);
        return summary(productId, userId);
    }

    /**
     * 商品评分摘要，供商城列表与详情快速展示
     */
    public Map<String, Object> stats(Long productId) {
        long count = reviewRepository.countByProductId(productId);
        double average = count == 0 ? 0.0 : reviewRepository.averageRatingOf(productId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reviewCount", count);
        data.put("reviewAverage", Math.round(average * 10.0) / 10.0);
        data.put("reviewAverageText", String.format(Locale.ROOT, "%.1f", average));
        return data;
    }

    /**
     * 商品评价汇总：平均分、评价数、当前用户能否评价、我的评价及评价列表
     */
    public Map<String, Object> summary(Long productId, Long userId) {
        if (productId == null) {
            throw new IllegalArgumentException("缺少商品标识");
        }
        productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("商品不存在或已下架"));

        List<ProductReview> all = reviewRepository.findByProductIdOrderByUpdatedAtDesc(productId);
        double average = all.stream()
                .mapToInt(ProductReview::getRating)
                .average()
                .orElse(0.0);

        ProductReview mine = userId == null ? null : all.stream()
                .filter(item -> userId.equals(item.getUserId()))
                .findFirst()
                .orElse(null);

        int[] buckets = new int[6];
        all.forEach(item -> {
            int rating = item.getRating() == null ? 0 : item.getRating();
            if (rating >= 1 && rating <= 5) {
                buckets[rating]++;
            }
        });
        List<Map<String, Object>> distribution = new ArrayList<>();
        for (int star = 5; star >= 1; star--) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("star", star);
            row.put("count", buckets[star]);
            row.put("percent", all.isEmpty() ? 0 : Math.round(buckets[star] * 100.0 / all.size()));
            distribution.add(row);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productId", productId);
        data.put("average", Math.round(average * 10.0) / 10.0);
        data.put("averageText", String.format(Locale.ROOT, "%.1f", average));
        data.put("count", all.size());
        data.put("canReview", userId != null
                && purchaseRecordRepository.existsByUserIdAndProductId(userId, productId));
        data.put("reviewed", mine != null);
        data.put("myRating", mine == null ? null : mine.getRating());
        data.put("myContent", mine == null ? null : mine.getContent());
        data.put("distribution", distribution);
        data.put("reviews", all.stream()
                .limit(MAX_DISPLAY_COUNT)
                .map(item -> view(item, userId))
                .toList());
        return data;
    }

    private Map<String, Object> view(ProductReview review, Long userId) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", review.getId());
        view.put("userName", review.getUserName());
        view.put("rating", review.getRating());
        view.put("content", review.getContent());
        view.put("createdAt", review.getCreatedAtText());
        view.put("mine", userId != null && userId.equals(review.getUserId()));
        return view;
    }
}
