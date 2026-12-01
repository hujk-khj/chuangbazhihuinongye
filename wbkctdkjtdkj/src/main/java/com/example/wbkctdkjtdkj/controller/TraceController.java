package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.TraceForm;
import com.example.wbkctdkjtdkj.dto.TraceSectionForm;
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
            images.put("care", storeAll(form.getCareImages()));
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
                "溯源信息创建成功，待销售端填完经营环节后生成溯源码");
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

    /** 田间环节（农户）：种植、施肥、管护、采摘补录页 */
    @GetMapping("/{key}/field")
    public String fieldForm(@PathVariable String key, Model model) {
        TraceRecord record = requireRecord(key);
        TraceSectionForm form = new TraceSectionForm();
        form.setPlanting(record.getPlanting());
        form.setFertilizing(record.getFertilizing());
        form.setCare(record.getCare());
        form.setHarvesting(record.getHarvesting());
        return renderSection("field", record, form, model);
    }

    /** 保存田间四环节记录 */
    @PostMapping("/{key}/field")
    public String saveField(@PathVariable String key,
                            @Valid @ModelAttribute("sectionForm") TraceSectionForm form,
                            BindingResult bindingResult,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        TraceRecord record = requireRecord(key);
        if (bindingResult.hasErrors()) {
            return renderSection("field", record, form, model);
        }
        Map<String, List<String>> images = new LinkedHashMap<>();
        try {
            images.put("planting", storeAll(form.getPlantingImages()));
            images.put("fertilizing", storeAll(form.getFertilizingImages()));
            images.put("care", storeAll(form.getCareImages()));
            images.put("harvesting", storeAll(form.getHarvestingImages()));
        } catch (IllegalArgumentException e) {
            model.addAttribute("uploadError", e.getMessage());
            return renderSection("field", record, form, model);
        }
        traceService.updateFieldSection(key, form.getPlanting(), form.getFertilizing(),
                form.getCare(), form.getHarvesting(), images);
        redirectAttributes.addFlashAttribute("success", "田间管护记录已提交，等待审核");
        return "redirect:/traces/" + key;
    }

    /** 经营环节（经营商）：包装、质检报告、田仓发货 */
    @GetMapping("/{key}/operations")
    public String operationsForm(@PathVariable String key, Model model) {
        TraceRecord record = requireRecord(key);
        TraceSectionForm form = new TraceSectionForm();
        form.setPackaging(record.getPackaging());
        form.setQualityReport(record.getQualityReport());
        form.setSales(record.getSales());
        return renderSection("operations", record, form, model);
    }

    /** 保存包装、质检报告与田仓发货信息 */
    @PostMapping("/{key}/operations")
    public String saveOperations(@PathVariable String key,
                                 @Valid @ModelAttribute("sectionForm") TraceSectionForm form,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        TraceRecord record = requireRecord(key);
        if (bindingResult.hasErrors()) {
            return renderSection("operations", record, form, model);
        }
        Map<String, List<String>> images = new LinkedHashMap<>();
        try {
            images.put("packaging", storeAll(form.getPackagingImages()));
            images.put("quality", storeAll(form.getQualityImages()));
            images.put("sales", storeAll(form.getSalesImages()));
        } catch (IllegalArgumentException e) {
            model.addAttribute("uploadError", e.getMessage());
            return renderSection("operations", record, form, model);
        }
        traceService.updateOperationsSection(key, form.getPackaging(),
                form.getQualityReport(), form.getSales(), images);
        redirectAttributes.addFlashAttribute("success", "经营环节信息已提交，等待审核");
        return "redirect:/traces/" + key;
    }

    /** 销售端生成对外溯源码，用于贴标销售 */
    @PostMapping("/{key}/generate-code")
    public String generateCode(@PathVariable String key,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        User loginUser = (User) session.getAttribute("loginUser");
        try {
            TraceRecord record = traceService.generateCode(key,
                    loginUser == null ? "unknown" : loginUser.getUsername());
            redirectAttributes.addFlashAttribute("success",
                    "溯源码已生成：" + record.getCodeValue());
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/traces/" + key;
    }

    /** 审核溯源档案：通过或驳回 */
    @PostMapping("/{key}/audit")
    public String audit(@PathVariable String key,
                        @RequestParam String decision,
                        @RequestParam(required = false) String remark,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
        User loginUser = (User) session.getAttribute("loginUser");
        boolean approved = "approve".equals(decision);
        traceService.audit(key, approved, remark, loginUser == null ? "unknown" : loginUser.getUsername());
        redirectAttributes.addFlashAttribute("success", approved ? "审核已通过" : "已驳回该溯源记录");
        return "redirect:/traces/" + key;
    }

    /** 渲染环节补录页，统一注入当前记录与已有图片 */
    private String renderSection(String section, TraceRecord record, TraceSectionForm form, Model model) {
        model.addAttribute("section", section);
        model.addAttribute("record", record);
        model.addAttribute("sectionForm", form);
        model.addAttribute("images", traceService.imagesOf(record));
        return "trace-section";
    }

    private TraceRecord requireRecord(String key) {
        return traceService.findByKey(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "溯源码不存在"));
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
        TraceRecord record = traceService.findByKey(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "溯源记录不存在"));
        String code = record.getCodeValue();
        if (code == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "尚未生成溯源码");
        }

        byte[] png;
        try {
            png = QrCodeUtil.generatePng(code, 360);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "二维码生成失败");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        if (download) {
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename(code + ".png")
                    .build());
        }
        return new ResponseEntity<>(png, headers, HttpStatus.OK);
    }
}
