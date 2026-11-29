package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.TraceForm;
import com.example.wbkctdkjtdkj.entity.TraceRecord;
import com.example.wbkctdkjtdkj.entity.User;
import com.example.wbkctdkjtdkj.service.FileStorageService;
import com.example.wbkctdkjtdkj.service.TraceService;
import com.example.wbkctdkjtdkj.util.QrCodeUtil;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 溯源信息管理：列表、录入、详情、二维码
 */
@Controller
@RequestMapping("/traces")
public class TraceController {

    private final TraceService traceService;
    private final FileStorageService fileStorageService;

    public TraceController(TraceService traceService, FileStorageService fileStorageService) {
        this.traceService = traceService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("records", traceService.findAll());
        return "traces";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("traceForm", new TraceForm());
        return "trace-form";
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String create(@Valid @ModelAttribute("traceForm") TraceForm form,
                         BindingResult bindingResult,
                         HttpSession session,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "trace-form";
        }

        // 逐个保存各环节图片到 image 目录，每个环节可上传多张
        Map<String, List<String>> images = new LinkedHashMap<>();
        try {
            images.put("planting", storeAll(form.getPlantingImages()));
            images.put("fertilizing", storeAll(form.getFertilizingImages()));
            images.put("harvesting", storeAll(form.getHarvestingImages()));
            images.put("packaging", storeAll(form.getPackagingImages()));
            images.put("sales", storeAll(form.getSalesImages()));
        } catch (IllegalArgumentException e) {
            // 图片格式或类型不合法，回到表单展示提示
            model.addAttribute("uploadError", e.getMessage());
            return "trace-form";
        }

        User loginUser = (User) session.getAttribute("loginUser");
        TraceRecord record = traceService.create(form, loginUser.getUsername(), images);
        redirectAttributes.addFlashAttribute("success",
                "溯源信息创建成功，已生成唯一溯源码：" + record.getTraceKey());
        return "redirect:/traces/" + record.getTraceKey();
    }

    @GetMapping("/{key}")
    public String detail(@PathVariable String key, Model model) {
        TraceRecord record = traceService.findByKey(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "溯源码不存在"));
        model.addAttribute("record", record);
        model.addAttribute("images", traceService.imagesOf(record));
        return "trace-detail";
    }

    /** 删除溯源记录，同时清理 image 目录下该记录的图片 */
    @PostMapping("/{key}/delete")
    public String delete(@PathVariable String key, RedirectAttributes redirectAttributes) {
        traceService.findByKey(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "溯源码不存在"));
        List<String> fileNames = traceService.deleteByKey(key);
        fileNames.forEach(fileStorageService::delete);
        redirectAttributes.addFlashAttribute("success", "已删除溯源记录：" + key);
        return "redirect:/traces";
    }

    /** 保存一个环节的全部图片，返回文件名列表 */
    private List<String> storeAll(MultipartFile[] files) {
        List<String> names = new ArrayList<>();
        if (files == null) {
            return names;
        }
        for (MultipartFile file : files) {
            String fileName = fileStorageService.store(file);
            if (fileName != null) {
                names.add(fileName);
            }
        }
        return names;
    }

    /**
     * 生成溯源码二维码图片
     * 访问 /traces/{key}/qrcode 直接返回 PNG，?download=true 时作为附件下载
     */
    @GetMapping(value = "/{key}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qrcode(@PathVariable String key,
                                         @RequestParam(defaultValue = "false") boolean download) {
        traceService.findByKey(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "溯源码不存在"));

        byte[] png;
        try {
            png = QrCodeUtil.generatePng(key, 360);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "二维码生成失败");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        if (download) {
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename(key + ".png")
                    .build());
        }
        return new ResponseEntity<>(png, headers, HttpStatus.OK);
    }
}
