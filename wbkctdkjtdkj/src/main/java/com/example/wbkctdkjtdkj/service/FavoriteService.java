package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.Favorite;
import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.repository.FavoriteRepository;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 商品收藏业务
 */
@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final ProductRepository productRepository;

    public FavoriteService(FavoriteRepository favoriteRepository, ProductRepository productRepository) {
        this.favoriteRepository = favoriteRepository;
        this.productRepository = productRepository;
    }

    /**
     * 切换收藏状态：已收藏则取消，未收藏则收藏
     * 返回切换后的状态（true 表示已收藏）
     */
    @Transactional
    public boolean toggle(Long userId, Long productId) {
        if (userId == null || productId == null) {
            throw new IllegalArgumentException("缺少用户或商品标识");
        }

        Optional<Favorite> existing = favoriteRepository.findByUserIdAndProductId(userId, productId);
        if (existing.isPresent()) {
            favoriteRepository.delete(existing.get());
            return false;
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("商品不存在或已下架"));

        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setProductId(productId);
        favorite.setProductName(product.getName());
        favorite.setCoverImage(product.getCoverImage());
        favorite.setPriceText(product.getPriceText());
        favorite.setUnit(product.getUnit());
        favorite.setCreatedAt(LocalDateTime.now());
        favoriteRepository.save(favorite);
        return true;
    }

    public boolean isFavorite(Long userId, Long productId) {
        return favoriteRepository.findByUserIdAndProductId(userId, productId).isPresent();
    }

    public List<Favorite> listOf(Long userId) {
        return favoriteRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId);
    }
}
