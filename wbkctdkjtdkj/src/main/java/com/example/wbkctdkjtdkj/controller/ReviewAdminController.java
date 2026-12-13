package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.entity.ProductReview;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import com.example.wbkctdkjtdkj.repository.ProductReviewRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台商品评价管理（仅最高管理员）
 * 汇总小程序用户的全部商品评价，支持查看商品归属与删除违规评价
 */
@Controller
@RequestMapping("/reviews")
public class ReviewAdminController {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;

    public ReviewAdminController(ProductReviewRepository reviewRepository,
                                 ProductRepository productRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
    }

    @GetMapping
    public String index(Model model) {
        List<ProductReview> reviews = reviewRepository.findAllByOrderByUpdatedAtDesc();

        // 评价里只存了商品 id，这里补一份 id -> 商品名 的映射供页面展示
        Map<Long, String> productNames = productRepository.findAll().stream()
                .collect(Collectors.toMap(Product::getId, Product::getName));

        double average = reviews.stream()
                .mapToInt(review -> review.getRating() == null ? 0 : review.getRating())
                .average()
                .orElse(0.0);
        long goodCount = reviews.stream()
                .filter(review -> review.getRating() != null && review.getRating() >= 4)
                .count();
        long lowCount = reviews.stream()
                .filter(review -> review.getRating() != null && review.getRating() <= 2)
                .count();

        model.addAttribute("reviews", reviews);
        model.addAttribute("productNames", productNames);
        model.addAttribute("total", reviews.size());
        model.addAttribute("average", Math.round(average * 10.0) / 10.0);
        model.addAttribute("goodCount", goodCount);
        model.addAttribute("lowCount", lowCount);
        return "reviews";
    }

    /** 删除一条评价 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        reviewRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("success", "评价已删除");
        return "redirect:/reviews";
    }
}
