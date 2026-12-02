package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.TreeSample;
import com.example.wbkctdkjtdkj.repository.TreeSampleRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 树苗缺肥训练样本服务
 * 当前只负责保存照片与标签，不做识别；
 * 后续训练好模型后，在这里读取样本并接入识别逻辑即可
 */
@Service
public class TreeSampleService {

    /** 允许的缺肥标签，和后台下拉框保持一致 */
    private static final Set<String> LABELS = Set.of("待标注", "缺氮", "缺磷", "缺钾", "缺铁", "缺钙");

    private final TreeSampleRepository repository;
    private final FileStorageService fileStorageService;

    public TreeSampleService(TreeSampleRepository repository,
                             FileStorageService fileStorageService) {
        this.repository = repository;
        this.fileStorageService = fileStorageService;
    }

    /** 保存一张树苗照片作为训练样本 */
    public TreeSample save(MultipartFile file, String label, String note) {
        return save(file, label, note, null);
    }

    /** 保存一张树苗照片作为训练样本，并记录上传者（小程序农户账号） */
    public TreeSample save(MultipartFile file, String label, String note, String uploader) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请先拍照或选择一张树苗照片");
        }

        String fileName = fileStorageService.store(file);
        if (fileName == null) {
            throw new IllegalArgumentException("请先拍照或选择一张树苗照片");
        }

        String safeLabel = LABELS.contains(label) ? label : "待标注";
        TreeSample sample = new TreeSample();
        sample.setFileName(fileName);
        sample.setLabel(safeLabel);
        sample.setNote(note == null ? "" : note.trim());
        sample.setUploader(uploader);
        sample.setCreatedAt(LocalDateTime.now());
        return repository.save(sample);
    }

    /** 全部样本，最新的在前 */
    public List<TreeSample> findAll() {
        return repository.findAllByOrderByIdDesc();
    }

    /** 指定农户上传的样本，最新的在前 */
    public List<TreeSample> findByUploader(String uploader) {
        return repository.findByUploaderOrderByIdDesc(uploader);
    }

    /** 删除样本，同时删除磁盘上的图片 */
    public void delete(Long id) {
        repository.findById(id).ifPresent((sample) -> {
            fileStorageService.delete(sample.getFileName());
            repository.delete(sample);
        });
    }
}
