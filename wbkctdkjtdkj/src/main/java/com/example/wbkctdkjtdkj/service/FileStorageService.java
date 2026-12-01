package com.example.wbkctdkjtdkj.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 图片存储服务
 * 上传的图片统一保存到项目根目录下的 image 目录，返回随机文件名，
 * 通过 /image/{文件名} 对外访问。
 */
@Service
public class FileStorageService {

    /** 允许的图片后缀 */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    /** 图片存储根目录（绝对路径） */
    private final Path rootDir;

    public FileStorageService(@Value("${app.upload-dir:image}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootDir);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建图片目录：" + rootDir, e);
        }
    }

    /**
     * 保存一张图片，返回随机生成的文件名（不含路径）
     * 未选择文件时返回 null
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        String originalName = StringUtils.cleanPath(
                StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "");
        String extension = StringUtils.getFilenameExtension(originalName);
        extension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("仅支持 jpg / png / gif / webp 格式图片");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("上传的文件不是有效图片");
        }

        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, rootDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("图片保存失败：" + originalName, e);
        }
        return fileName;
    }

    /** 删除 image 目录下的图片；在线 URL 与空值直接忽略，删除失败不影响业务流程 */
    public void delete(String fileName) {
        if (!StringUtils.hasText(fileName)
                || fileName.startsWith("http://")
                || fileName.startsWith("https://")) {
            return;
        }
        try {
            Files.deleteIfExists(rootDir.resolve(fileName).normalize());
        } catch (IOException ignored) {
            // 文件可能已被手动删除，忽略即可
        }
    }
}
