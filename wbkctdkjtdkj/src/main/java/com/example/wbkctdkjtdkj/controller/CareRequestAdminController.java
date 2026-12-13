package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.service.FileStorageService;
import com.example.wbkctdkjtdkj.service.TreeCareRequestService;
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
import java.util.Map;

/**
 * 后台照料委托管理（仅最高管理员）
 * 查看用户发起的浇水 / 施肥 / 采摘委托，管理员可代农户上传现场视频并完成委托
 */
@Controller
@RequestMapping("/care-requests")
public class CareRequestAdminController {

    private final TreeCareRequestService treeCareRequestService;
    private final FileStorageService fileStorageService;

    public CareRequestAdminController(TreeCareRequestService treeCareRequestService,
                                      FileStorageService fileStorageService) {
        this.treeCareRequestService = treeCareRequestService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public String index(Model model) {
        List<Map<String, Object>> requests = treeCareRequestService.allList();
        long pending = requests.stream()
                .filter(item -> Boolean.FALSE.equals(item.get("done")))
                .count();
        long done = requests.size() - pending;

        model.addAttribute("requests", requests);
        model.addAttribute("total", requests.size());
        model.addAttribute("pendingCount", pending);
        model.addAttribute("doneCount", done);
        return "care-requests";
    }

    /** 管理员上传现场视频，完成一条待处理委托 */
    @PostMapping("/{id}/video")
    public String complete(@PathVariable Long id,
                           @RequestParam("file") MultipartFile file,
                           @RequestParam(required = false) String note,
                           RedirectAttributes redirectAttributes) {
        try {
            String fileName = fileStorageService.storeVideo(file);
            treeCareRequestService.complete(id, fileName, note);
            redirectAttributes.addFlashAttribute("success", "委托已完成，视频已同步到用户端");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/care-requests";
    }
}
