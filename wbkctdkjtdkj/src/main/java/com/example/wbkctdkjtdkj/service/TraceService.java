package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.dto.TraceForm;
import com.example.wbkctdkjtdkj.entity.TraceImage;
import com.example.wbkctdkjtdkj.entity.TraceRecord;
import com.example.wbkctdkjtdkj.repository.TraceImageRepository;
import com.example.wbkctdkjtdkj.repository.TraceRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 溯源业务：生成唯一 key、保存溯源信息、查询与删除记录
 */
@Service
public class TraceService {

    /** 五个环节标识，顺序与页面一致 */
    public static final List<String> STAGES =
            List.of("planting", "fertilizing", "harvesting", "packaging", "sales");

    private final TraceRecordRepository traceRecordRepository;
    private final TraceImageRepository traceImageRepository;

    public TraceService(TraceRecordRepository traceRecordRepository,
                        TraceImageRepository traceImageRepository) {
        this.traceRecordRepository = traceRecordRepository;
        this.traceImageRepository = traceImageRepository;
    }

    /**
     * 新增溯源记录，自动生成唯一溯源码
     * @param images 各环节图片文件名，一个环节可包含任意多张
     */
    @Transactional
    public TraceRecord create(TraceForm form, String createdBy, Map<String, List<String>> images) {
        TraceRecord record = new TraceRecord();
        record.setTraceKey(generateUniqueKey());
        record.setProductName(trim(form.getProductName()));
        record.setPlanting(trim(form.getPlanting()));
        record.setFertilizing(trim(form.getFertilizing()));
        record.setHarvesting(trim(form.getHarvesting()));
        record.setPackaging(trim(form.getPackaging()));
        record.setSales(trim(form.getSales()));
        record.setCreatedBy(createdBy);
        record.setCreatedAt(LocalDateTime.now());
        traceRecordRepository.save(record);

        // 图片逐张写入 trace_image 表，数量不限
        images.forEach((stage, fileNames) -> {
            if (fileNames == null) {
                return;
            }
            for (String fileName : fileNames) {
                if (!StringUtils.hasText(fileName)) {
                    continue;
                }
                TraceImage image = new TraceImage();
                image.setTraceKey(record.getTraceKey());
                image.setStage(stage);
                image.setFileName(fileName);
                traceImageRepository.save(image);
            }
        });
        return record;
    }

    public List<TraceRecord> findAll() {
        return traceRecordRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<TraceRecord> findRecent() {
        return traceRecordRepository.findTop5ByOrderByCreatedAtDesc();
    }

    public Optional<TraceRecord> findByKey(String traceKey) {
        return traceRecordRepository.findByTraceKey(traceKey);
    }

    public long count() {
        return traceRecordRepository.count();
    }

    /**
     * 查询某条记录各环节的图片文件名
     * 新数据来自 trace_image 表；早期单图数据回退读取旧字段
     */
    public Map<String, List<String>> imagesOf(TraceRecord record) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (String stage : STAGES) {
            List<String> names = traceImageRepository
                    .findByTraceKeyAndStageOrderByIdAsc(record.getTraceKey(), stage)
                    .stream()
                    .map(TraceImage::getFileName)
                    .toList();
            if (names.isEmpty()) {
                String legacy = legacyImage(record, stage);
                if (StringUtils.hasText(legacy)) {
                    names = List.of(legacy);
                }
            }
            result.put(stage, names);
        }
        return result;
    }

    /**
     * 删除一条溯源记录及其图片关联
     * @return 该记录用到的图片文件名，供调用方清理 image 目录
     */
    @Transactional
    public List<String> deleteByKey(String traceKey) {
        Optional<TraceRecord> found = traceRecordRepository.findByTraceKey(traceKey);
        if (found.isEmpty()) {
            return List.of();
        }
        TraceRecord record = found.get();
        List<String> fileNames = new ArrayList<>();
        imagesOf(record).values().forEach(fileNames::addAll);

        traceImageRepository.deleteByTraceKey(traceKey);
        traceRecordRepository.delete(record);
        return fileNames;
    }

    /** 早期版本每个环节只存了一个文件名 */
    private String legacyImage(TraceRecord record, String stage) {
        switch (stage) {
            case "planting":
                return record.getPlantingImage();
            case "fertilizing":
                return record.getFertilizingImage();
            case "harvesting":
                return record.getHarvestingImage();
            case "packaging":
                return record.getPackagingImage();
            case "sales":
                return record.getSalesImage();
            default:
                return null;
        }
    }

    /**
     * 生成唯一溯源码：WBKC- + 16 位大写十六进制
     * 数据库唯一约束 + 循环校验，保证不重复
     */
    private String generateUniqueKey() {
        String key;
        do {
            key = "WBKC-" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 16)
                    .toUpperCase();
        } while (traceRecordRepository.existsByTraceKey(key));
        return key;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
