package com.example.wbkctdkjtdkj.config;

import com.example.wbkctdkjtdkj.entity.AuditStatus;
import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.entity.TraceRecord;
import com.example.wbkctdkjtdkj.entity.User;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import com.example.wbkctdkjtdkj.repository.TraceRecordRepository;
import com.example.wbkctdkjtdkj.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 启动初始化
 * 1. 内置管理员账号 admin / 123456
 * 2. 首次启动时写入一条示例溯源记录与若干示例商品，方便小程序商城直接展示
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    /** 示例溯源码：固定值，方便演示扫码与商品关联 */
    private static final String DEMO_TRACE_KEY = "WBKC-2026KIWI00000001";

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final TraceRecordRepository traceRecordRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           ProductRepository productRepository,
                           TraceRecordRepository traceRecordRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.traceRecordRepository = traceRecordRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        migrateRoles();
        initAdmin();
        initDemoAccounts();
        initDemoTrace();
        initDemoProducts();
    }

    /** 兼容旧版角色数据：旧管理员升级为最高管理员，旧普通用户迁移为农户 */
    private void migrateRoles() {
        userRepository.widenRoleColumn();
        int upgraded = userRepository.upgradeDefaultAdmin();
        int migrated = userRepository.migrateLegacyUsers();
        int merged = userRepository.migrateOldRoles();
        if (upgraded > 0 || migrated > 0 || merged > 0) {
            log.info("角色数据迁移完成：升级管理员 {} 个，迁移普通用户 {} 个，合并为经营商 {} 个",
                    upgraded, migrated, merged);
        }
    }

    /** 默认最高管理员账号 */
    private void initAdmin() {
        if (userRepository.existsByUsername("admin")) {
            return;
        }
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("123456"));
        admin.setRole(Role.SUPER_ADMIN);
        admin.setCreatedAt(LocalDateTime.now());
        userRepository.save(admin);
        log.info("已初始化默认最高管理员账号：admin / 123456");
    }

    /** 各分工角色的演示账号，便于直接体验权限差异 */
    private void initDemoAccounts() {
        // 清理上一版多角色演示账号，统一为农户与经营商
        for (String legacy : new String[]{"auditor", "sales", "qc"}) {
            if (userRepository.existsByUsername(legacy)) {
                userRepository.deleteByUsername(legacy);
                log.info("已清理旧演示账号：{}", legacy);
            }
        }
        createAccountIfAbsent("farmer", Role.FARMER);
        createAccountIfAbsent("operator", Role.OPERATOR);
    }

    private void createAccountIfAbsent(String username, Role role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRole(role);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);
        log.info("已初始化{}账号：{} / 123456", role.getDisplayName(), username);
    }

    /** 示例溯源记录：覆盖种植到销售各环节，供商品详情页展示全流程溯源 */
    private void initDemoTrace() {
        TraceRecord existing = traceRecordRepository.findByTraceKey(DEMO_TRACE_KEY).orElse(null);
        if (existing != null) {
            completeDemoTrace(existing);
            return;
        }
        if (traceRecordRepository.count() > 0) {
            return;
        }
        TraceRecord record = new TraceRecord();
        record.setTraceKey(DEMO_TRACE_KEY);
        record.setProductName("翠香猕猴桃");
        record.setPlanting("果园位于秦岭北麓海拔 900 米向阳坡地，年均日照 1900 小时，引用山泉水灌溉，"
                + "全程人工疏花疏果，保证每颗果实充分吸收养分。");
        record.setFertilizing("坚持使用腐熟有机肥与沼液，配合物理防虫灯和黄板，"
                + "不使用高毒农药，定期检测土壤与果实农残指标。");
        record.setHarvesting("10 月上旬糖度达到 15° 以上开始采摘，清晨人工分批采摘，"
                + "当天完成分级筛选，剔除碰伤果与畸形果。");
        record.setPackaging("无损分拣线逐颗称重装托，采用食品级珍珠棉缓冲，"
                + "单果独立保护，装箱后张贴唯一溯源码封签。");
        record.setQualityReport("经第三方检测机构抽检，农残 32 项全部合格，可溶性固形物 16.2%，"
                + "单果均重 96g，符合绿色食品标准，报告编号 QI-2026-1028。");
        record.setSales("田仓统一分拣发货，全程冷链运输直达社区门店与线上订单，"
                + "扫描箱体溯源码即可查看本批次从田间到餐桌的完整记录。");
        record.setCreatedBy("admin");
        record.setAuditStatus(AuditStatus.APPROVED);
        record.setAuditedBy("admin");
        record.setAuditedAt(LocalDateTime.now());
        record.setCreatedAt(LocalDateTime.now());
        traceRecordRepository.save(record);
        log.info("已初始化示例溯源记录：{}", DEMO_TRACE_KEY);
    }

    /** 为已有示例记录补充质检报告与审核信息 */
    private void completeDemoTrace(TraceRecord record) {
        boolean changed = false;
        if (!StringUtils.hasText(record.getQualityReport())) {
            record.setQualityReport("经第三方检测机构抽检，农残 32 项全部合格，可溶性固形物 16.2%，"
                    + "单果均重 96g，符合绿色食品标准，报告编号 QI-2026-1028。");
            changed = true;
        }
        if (record.getAuditedAt() == null) {
            record.setAuditStatus(AuditStatus.APPROVED);
            record.setAuditedBy("admin");
            record.setAuditedAt(LocalDateTime.now());
            changed = true;
        }
        if (changed) {
            traceRecordRepository.save(record);
            log.info("已补充示例溯源记录的质检与审核信息：{}", DEMO_TRACE_KEY);
        }
    }

    /**
     * 示例商品：商品较少时补充几条，让小程序商城开箱即有内容
     * 已存在的同名商品不会重复写入
     */
    private void initDemoProducts() {
        List<Product> existing = productRepository.findAll();
        if (existing.size() >= 3) {
            return;
        }
        Set<String> names = existing.stream()
                .map(Product::getName)
                .collect(Collectors.toSet());

        // 优先关联示例溯源码；若库中已有其它溯源记录，则关联现有第一条，避免出现无效链接
        String traceKey = traceRecordRepository.findByTraceKey(DEMO_TRACE_KEY)
                .map(TraceRecord::getTraceKey)
                .orElseGet(() -> traceRecordRepository.findAll().stream()
                        .findFirst()
                        .map(TraceRecord::getTraceKey)
                        .orElse(null));

        saveProductIfAbsent(names, "徐香猕猴桃 · 5斤装", new BigDecimal("59.00"), "箱",
                "果肉翠绿细腻，酸甜比恰到好处，产地直发，坏果包赔。", traceKey);
        saveProductIfAbsent(names, "翠香猕猴桃 · 精品果", new BigDecimal("79.00"), "箱",
                "秦岭北麓坡地果园，糖度 15° 以上，单果 90-110g 精选。", traceKey);
        saveProductIfAbsent(names, "红心猕猴桃 · 3斤尝鲜", new BigDecimal("49.00"), "盒",
                "红心软糯香甜，入口即化，适合老人小孩日常食用。", traceKey);
        saveProductIfAbsent(names, "猕猴桃鲜果礼盒", new BigDecimal("138.00"), "盒",
                "双层珍珠棉礼盒，附赠溯源卡与食用指南，送礼体面。", null);
        saveProductIfAbsent(names, "猕猴桃果干 · 独立装", new BigDecimal("29.90"), "袋",
                "低温烘焙锁住果香，0 添加蔗糖，办公室休闲零食。", null);
        saveProductIfAbsent(names, "猕猴桃原浆果汁", new BigDecimal("39.90"), "瓶",
                "鲜果压榨，不加水不添糖，冷藏后风味更佳。", null);

        log.info("已补充示例商品，当前共 {} 条", productRepository.count());
    }

    /** 同名商品已存在时跳过，避免重复写入 */
    private void saveProductIfAbsent(Set<String> names, String name, BigDecimal price,
                                     String unit, String summary, String traceKey) {
        if (names.contains(name)) {
            return;
        }
        saveProduct(name, price, unit, summary, traceKey);
    }

    /** 保存一条示例商品 */
    private void saveProduct(String name, BigDecimal price, String unit,
                             String summary, String traceKey) {
        Product product = new Product();
        product.setName(name);
        product.setPrice(price);
        product.setUnit(unit);
        product.setSummary(summary);
        product.setTraceKey(traceKey);
        product.setCreatedBy("admin");
        product.setCreatedAt(LocalDateTime.now());
        productRepository.save(product);
    }
}
