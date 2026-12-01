package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ProductForm;
import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.entity.User;
import com.example.wbkctdkjtdkj.service.FileStorageService;
import com.example.wbkctdkjtdkj.service.ProductService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 商品管理：列表、上架表单、删除
 * 管理员与普通用户（商户）均可使用
 */
@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final FileStorageService fileStorageService;

    public ProductController(ProductService productService, FileStorageService fileStorageService) {
        this.productService = productService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("products", productService.findAll());
        return "products";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("productForm", new ProductForm());
        return "product-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("productForm") ProductForm form,
                         BindingResult bindingResult,
                         HttpSession session,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "product-form";
        }

        // 优先使用在线封面链接；未填写时再保存上传文件
        String coverImage;
        try {
            coverImage = StringUtils.hasText(form.getCoverUrl())
                    ? form.getCoverUrl().trim()
                    : fileStorageService.store(form.getCover());
        } catch (IllegalArgumentException e) {
            model.addAttribute("uploadError", e.getMessage());
            return "product-form";
        }

        User user = (User) session.getAttribute("loginUser");
        productService.create(form, coverImage, user == null ? "unknown" : user.getUsername());
        redirectAttributes.addFlashAttribute("success", "商品已上架：" + form.getName());
        return "redirect:/products";
    }

    /** 删除商品，同时清理封面图 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Product product = productService.deleteById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在"));
        fileStorageService.delete(product.getCoverImage());
        redirectAttributes.addFlashAttribute("success", "商品已删除");
        return "redirect:/products";
    }
}
