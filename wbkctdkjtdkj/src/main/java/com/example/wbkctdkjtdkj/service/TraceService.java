package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.dto.TraceForm;
import com.example.wbkctdkjtdkj.entity.AuditStatus;
import com.example.wbkctdkjtdkj.entity.Role;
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

    /** 七个环节标识，田间四环节 + 经营三环节 */
    public static final List<String> STAGES =
            List.of("planting", "fertilizing", "care", "harvesting", "packaging", "quality", "sales");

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
        record.setTraceKey(generateDraftKey());
        record.setProductName(trim(form.getProductName()));
        record.setPlanting(trim(form.getPlanting()));
        record.setFertilizing(trim(form.getFertilizing()));
        record.setCare(trim(form.getCare()));
        record.setHarvesting(trim(form.getHarvesting()));
        record.setPackaging(trim(form.getPackaging()));
        record.setQualityReport(trim(form.getQualityReport()));
        record.setSales(trim(form.getSales()));
        record.setCreatedBy(createdBy);
        record.setAuditStatus(AuditStatus.PENDING);
        record.setCreatedAt(LocalDateTime.now());
        traceRecordRepository.save(record);

        // 图片逐张写入 trace_image 表，数量不限
        attachImages(record.getTraceKey(), images);
        return record;
    }

    /** 把各环节图片写入 trace_image 表 */
    private void attachImages(String traceKey, Map<String, List<String>> images) {
        images.forEach((stage, fileNames) -> {
            if (fileNames == null) {
                return;
            }
            for (String fileName : fileNames) {
                if (!StringUtils.hasText(fileName)) {
                    continue;
                }
                TraceImage image = new TraceImage();
                image.setTraceKey(traceKey);
                image.setStage(stage);
                image.setFileName(fileName);
                traceImageRepository.save(image);
            }
        });
    }

    /** 农户端整体保存：覆盖全部环节文字，并追加新上传的环节图片 */
    @Transactional
    public TraceRecord updateAll(String traceKey, TraceForm form, Map<String, List<String>> images) {
        TraceRecord record = require(traceKey);
        record.setProductName(trim(form.getProductName()));
        record.setPlanting(trim(form.getPlanting()));
        record.setFertilizing(trim(form.getFertilizing()));
        record.setCare(trim(form.getCare()));
        record.setHarvesting(trim(form.getHarvesting()));
        record.setPackaging(trim(form.getPackaging()));
        record.setQualityReport(trim(form.getQualityReport()));
        record.setSales(trim(form.getSales()));
        markPending(record);
        traceRecordRepository.save(record);
        attachImages(traceKey, images);
        return record;
    }

    /** 农户补录田间环节：种植、施肥、管护、采摘 */
    @Transactional
    public TraceRecord updateFieldSection(String traceKey, String planting, String fertilizing,
                                          String care, String harvesting,
                                          Map<String, List<String>> images) {
        TraceRecord record = require(traceKey);
        record.setPlanting(trim(planting));
        record.setFertilizing(trim(fertilizing));
        record.setCare(trim(care));
        record.setHarvesting(trim(harvesting));
        markPending(record);
        traceRecordRepository.save(record);
        attachImages(traceKey, images);
        return record;
    }

    /** 经营商补录经营环节：包装、质检报告、田仓发货 */
    @Transactional
    public TraceRecord updateOperationsSection(String traceKey, String packaging, String qualityReport,
                                               String sales, Map<String, List<String>> images) {
        TraceRecord record = require(traceKey);
        record.setPackaging(trim(packaging));
        record.setQualityReport(trim(qualityReport));
        record.setSales(trim(sales));
        markPending(record);
        traceRecordRepository.save(record);
        attachImages(traceKey, images);
        return record;
    }

    /** 审核：通过或驳回，并记录审核人、时间与意见 */
    @Transactional
    public TraceRecord audit(String traceKey, boolean approved, String remark, String auditor) {
        TraceRecord record = require(traceKey);
        record.setAuditStatus(approved ? AuditStatus.APPROVED : AuditStatus.REJECTED);
        record.setAuditRemark(trim(remark));
        record.setAuditedBy(auditor);
        record.setAuditedAt(LocalDateTime.now());
        return traceRecordRepository.save(record);
    }

    /** 环节提交后重新进入待审核，并清空上一次审核结论 */
    private void markPending(TraceRecord record) {
        record.setAuditStatus(AuditStatus.PENDING);
        record.setAuditRemark("");
        record.setAuditedBy(null);
        record.setAuditedAt(null);
    }

    private TraceRecord require(String traceKey) {
        return traceRecordRepository.findByTraceKey(traceKey)
                .orElseThrow(() -> new IllegalArgumentException("溯源码不存在：" + traceKey));
    }

    /** 待审核数量，供首页与列表展示 */
    public long countPending() {
        return traceRecordRepository.countByAuditStatus(AuditStatus.PENDING);
    }

    /** 已生成对外溯源码的记录数 */
    public long countCodeGenerated() {
        return findAll().stream().filter(TraceRecord::isCodeGenerated).count();
    }

    /** 尚未生成对外溯源码的记录数 */
    public long countCodePending() {
        return findAll().stream().filter(record -> !record.isCodeGenerated()).count();
    }

    /** 首页展示的待审核记录 */
    public List<TraceRecord> findPending(int limit) {
        return traceRecordRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(record -> record.getAuditStatus() == AuditStatus.PENDING)
                .limit(limit)
                .toList();
    }

    /** 当前登录角色待补录的记录，最多返回 limit 条 */
    public List<TraceRecord> findTodo(Role role, int limit) {
        return findAll().stream()
                .filter(record -> needsWork(record, role))
                .limit(limit)
                .toList();
    }

    /** 当前登录角色需要补录的记录数量 */
    public long countTodo(Role role) {
        return findAll().stream().filter(record -> needsWork(record, role)).count();
    }

    /** 判断某条记录是否还需要该角色处理 */
    private boolean needsWork(TraceRecord record, Role role) {
        if (role == null) {
            return false;
        }
        return switch (role) {
            case FARMER -> !StringUtils.hasText(record.getPlanting())
                    || !StringUtils.hasText(record.getFertilizing())
                    || !StringUtils.hasText(record.getCare())
                    || !StringUtils.hasText(record.getHarvesting());
            case OPERATOR -> !StringUtils.hasText(record.getPackaging())
                    || !StringUtils.hasText(record.getQualityReport())
                    || !StringUtils.hasText(record.getSales());
            case SUPER_ADMIN -> record.getAuditStatus() == AuditStatus.PENDING;
        };
    }

    /**
     * 销售端生成对外溯源码
     * 需农户先填写种植、施肥、采摘信息，生成后用于贴标销售
     */
    @Transactional
    public TraceRecord generateCode(String traceKey, String operator) {
        TraceRecord record = require(traceKey);
        if (record.isCodeGenerated()) {
            return record;
        }
        if (!record.isFieldComplete()) {
            throw new IllegalArgumentException("种植、施肥、采摘信息尚未填写完整，暂不能生成溯源码");
        }
        record.setCode(generateUniqueKey());
        record.setCodeGeneratedAt(LocalDateTime.now());
        record.setCodeGeneratedBy(operator);
        return traceRecordRepository.save(record);
    }

    /** 按对外溯源码查询，兼容历史数据中以 traceKey 作为溯源码的记录 */
    public Optional<TraceRecord> findByCode(String code) {
        return traceRecordRepository.findByCode(code)
                .or(() -> traceRecordRepository.findByTraceKey(code)
                        .filter(TraceRecord::isCodeGenerated));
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
     * 生成内部记录标识：REC- + 12 位大写十六进制
     * 该标识仅用于后台管理，不作为贴标溯源码
     */
    private String generateDraftKey() {
        String key;
        do {
            key = "REC-" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 12)
                    .toUpperCase();
        } while (traceRecordRepository.existsByTraceKey(key));
        return key;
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
        } while (traceRecordRepository.existsByTraceKey(key)
                || traceRecordRepository.existsByCode(key));
        return key;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
