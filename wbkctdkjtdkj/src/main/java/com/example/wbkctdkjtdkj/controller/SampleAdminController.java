package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.entity.TreeSample;
import com.example.wbkctdkjtdkj.service.TreeSampleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * 后台缺肥样本管理（仅最高管理员）
 * 统一查看小程序农户采集的缺肥照片，也可在后台补充上传或删除样本
 */
@Controller
@RequestMapping("/samples")
public class SampleAdminController {

    private final TreeSampleService treeSampleService;

    public SampleAdminController(TreeSampleService treeSampleService) {
        this.treeSampleService = treeSampleService;
    }

    @GetMapping
    public String index(Model model) {
        List<TreeSample> samples = treeSampleService.findAll();
        model.addAttribute("samples", samples);
        model.addAttribute("total", samples.size());
        return "samples";
    }

    /** 后台补充上传一张缺肥样本 */
    @PostMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file,
                         @RequestParam(defaultValue = "待标注") String label,
                         @RequestParam(required = false) String note,
                         RedirectAttributes redirectAttributes) {
        try {
            treeSampleService.save(file, label, note, null);
            redirectAttributes.addFlashAttribute("success", "样本已上传");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/samples";
    }

    /** 删除样本，同时清理图片文件 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        treeSampleService.delete(id);
        redirectAttributes.addFlashAttribute("success", "样本已删除");
        return "redirect:/samples";
    }
}
