package com.example.wbkctdkjtdkj.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 图片存储服务
 * 上传的图片统一保存到项目根目录下的 image 目录，返回随机文件名，
 * 通过 /image/{文件名} 对外访问。
 *
 * 注意：手机原图常见 4000 像素以上、单张 5MB 以上，微信 image 组件解码会失败
 * 显示空白，因此这里对超过 1600 像素的长边做等比压缩，并输出 JPEG。
 */
@Service
public class FileStorageService {

    /** 允许的图片后缀 */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    /** 允许的视频后缀 */
    private static final Set<String> ALLOWED_VIDEO_EXTENSIONS = Set.of("mp4", "mov", "m4v");

    /** 视频大小上限（字节），微信选择的小视频一般不超过 30MB */
    private static final long MAX_VIDEO_SIZE = 100 * 1024 * 1024L;

    /** 压缩后长边最大像素，兼顾清晰度与小程序解码能力 */
    private static final int MAX_EDGE = 1600;

    /** JPEG 压缩质量 */
    private static final float JPEG_QUALITY = 0.85f;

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

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("图片读取失败：" + originalName, e);
        }

        // 超大图片先压缩，避免小程序端无法解码
        byte[] output = data;
        String outputExtension = extension;
        byte[] compressed = compressIfTooLarge(data);
        if (compressed != null) {
            output = compressed;
            outputExtension = "jpg";
        }

        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + outputExtension;
        try {
            Files.write(rootDir.resolve(fileName), output);
        } catch (IOException e) {
            throw new IllegalStateException("图片保存失败：" + originalName, e);
        }
        return fileName;
    }

    /**
     * 保存一段视频（照料委托现场视频等），返回随机文件名
     * 视频不做压缩，通过 /video/{文件名} 对外访问
     */
    public String storeVideo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的视频");
        }

        String originalName = StringUtils.cleanPath(
                StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "");
        String extension = StringUtils.getFilenameExtension(originalName);
        extension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);

        if (!ALLOWED_VIDEO_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("仅支持 mp4 / mov 格式视频");
        }

        String contentType = file.getContentType();
        if (contentType != null && contentType.startsWith("image/")) {
            throw new IllegalArgumentException("请上传视频文件而不是图片");
        }

        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw new IllegalArgumentException("视频过大，请拍摄 1 分钟以内的短视频");
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("视频读取失败：" + originalName, e);
        }

        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Files.write(rootDir.resolve(fileName), data);
        } catch (IOException e) {
            throw new IllegalStateException("视频保存失败：" + originalName, e);
        }
        return fileName;
    }

    /**
     * 长边超过 MAX_EDGE 时等比缩小并输出 JPEG。
     * 无法解码（如 webp）或尺寸正常时返回 null，由调用方按原图保存。
     */
    private byte[] compressIfTooLarge(byte[] data) {
        try (ByteArrayInputStream in = new ByteArrayInputStream(data)) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                return null;
            }
            int width = image.getWidth();
            int height = image.getHeight();
            if (Math.max(width, height) <= MAX_EDGE) {
                return null;
            }

            double scale = MAX_EDGE / (double) Math.max(width, height);
            int targetWidth = Math.max(1, (int) Math.round(width * scale));
            int targetHeight = Math.max(1, (int) Math.round(height * scale));

            BufferedImage scaled = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = scaled.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            // 用白色填充背景，避免透明 PNG 转 JPEG 后变黑
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, targetWidth, targetHeight);
            graphics.drawImage(image, 0, 0, targetWidth, targetHeight, null);
            graphics.dispose();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
            if (!writers.hasNext()) {
                return null;
            }
            ImageWriter writer = writers.next();
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
                writer.setOutput(ios);
                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(JPEG_QUALITY);
                writer.write(null, new IIOImage(scaled, null, null), param);
            } finally {
                writer.dispose();
            }
            return out.toByteArray();
        } catch (IOException | RuntimeException e) {
            return null;
        }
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
