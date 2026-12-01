package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.entity.BrowseRecord;
import com.example.wbkctdkjtdkj.entity.Favorite;
import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.entity.PurchaseRecord;
import com.example.wbkctdkjtdkj.repository.AppUserRepository;
import com.example.wbkctdkjtdkj.repository.BrowseRecordRepository;
import com.example.wbkctdkjtdkj.repository.FavoriteRepository;
import com.example.wbkctdkjtdkj.repository.ProductRepository;
import com.example.wbkctdkjtdkj.repository.PurchaseRecordRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 用户行为分析业务
 * 汇总小程序的浏览、收藏与购买记录，输出商品表现表、品类偏好、近 7 天趋势与活跃用户
 */
@Service
public class AnalyticsService {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

    /** 品类名称与配色，顺序决定环形图分段顺序 */
    private static final Map<String, String> CATEGORY_COLORS = new LinkedHashMap<>();

    static {
        CATEGORY_COLORS.put("鲜果", "#2F6B44");
        CATEGORY_COLORS.put("礼盒", "#C9A45B");
        CATEGORY_COLORS.put("果干零食", "#7EA483");
        CATEGORY_COLORS.put("果汁饮品", "#B98B5E");
    }

    private final BrowseRecordRepository browseRecordRepository;
    private final FavoriteRepository favoriteRepository;
    private final PurchaseRecordRepository purchaseRecordRepository;
    private final ProductRepository productRepository;
    private final AppUserRepository appUserRepository;

    public AnalyticsService(BrowseRecordRepository browseRecordRepository,
                            FavoriteRepository favoriteRepository,
                            PurchaseRecordRepository purchaseRecordRepository,
                            ProductRepository productRepository,
                            AppUserRepository appUserRepository) {
        this.browseRecordRepository = browseRecordRepository;
        this.favoriteRepository = favoriteRepository;
        this.purchaseRecordRepository = purchaseRecordRepository;
        this.productRepository = productRepository;
        this.appUserRepository = appUserRepository;
    }

    /** 组装分析页所需的全部数据，Thymeleaf 模板直接按 key 取用 */
    public Map<String, Object> build() {
        List<BrowseRecord> browses = browseRecordRepository.findAll();
        List<Favorite> favorites = favoriteRepository.findAll();
        List<PurchaseRecord> purchases = purchaseRecordRepository.findAll();

        // 先放入全部商品，保证没有产生行为的商品也能在表格中显示为 0
        Map<Long, ProductAgg> aggMap = new LinkedHashMap<>();
        for (Product product : productRepository.findAll()) {
            aggMap.put(product.getId(), new ProductAgg(product.getName()));
        }
        for (BrowseRecord browse : browses) {
            aggMap.computeIfAbsent(browse.getProductId(),
                    id -> new ProductAgg(browse.getProductName())).views++;
        }
        for (Favorite favorite : favorites) {
            aggMap.computeIfAbsent(favorite.getProductId(),
                    id -> new ProductAgg(favorite.getProductName())).favorites++;
        }
        for (PurchaseRecord purchase : purchases) {
            ProductAgg agg = aggMap.computeIfAbsent(purchase.getProductId(),
                    id -> new ProductAgg(purchase.getProductName()));
            agg.purchases += purchase.getQuantity() == null ? 1 : purchase.getQuantity();
        }
        List<ProductAgg> aggs = new ArrayList<>(aggMap.values());

        Set<Long> activeUsers = new HashSet<>();
        browses.forEach(b -> activeUsers.add(b.getUserId()));
        favorites.forEach(f -> activeUsers.add(f.getUserId()));
        purchases.forEach(p -> activeUsers.add(p.getUserId()));

        long totalBrowse = browses.size();
        long totalFavorite = favorites.size();
        long totalPurchase = purchases.stream()
                .mapToLong(p -> p.getQuantity() == null ? 1 : p.getQuantity())
                .sum();
        double purchaseRate = totalBrowse == 0
                ? 0
                : Math.min(100, totalPurchase * 100.0 / totalBrowse);

        CategoryResult category = buildCategoryStats(aggs);

        Map<String, Object> model = new LinkedHashMap<>();
        model.put("summary", buildSummary(totalBrowse, totalFavorite, totalPurchase,
                purchaseRate, activeUsers.size()));
        model.put("productStats", buildProductStats(aggs));
        model.put("categoryStats", category.items);
        model.put("donutGradient", category.gradient);
        model.put("days", buildDays(browses, favorites, purchases));
        model.put("userStats", buildUserStats(browses, favorites, purchases));
        model.put("insights", buildInsights(browses, favorites, purchases,
                totalBrowse, totalFavorite, totalPurchase, purchaseRate, activeUsers.size(), aggs));
        return model;
    }

    /** 顶部核心指标 */
    private Map<String, Object> buildSummary(long totalBrowse, long totalFavorite,
                                             long totalPurchase, double purchaseRate,
                                             int activeUsers) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalBrowse", totalBrowse);
        summary.put("totalFavorite", totalFavorite);
        summary.put("totalPurchase", totalPurchase);
        summary.put("purchaseRate", round1(purchaseRate));
        summary.put("activeUsers", activeUsers);
        summary.put("productCount", productRepository.count());
        summary.put("avgBrowse", activeUsers == 0 ? "0" : round1(totalBrowse * 1.0 / activeUsers));
        return summary;
    }

    /**
     * 商品表现表：按下单量 → 收藏量 → 浏览量排序
     * 同时标记「最好卖」「浏览最多」「收藏最多」以及有浏览但未购买的商品
     */
    private List<Map<String, Object>> buildProductStats(List<ProductAgg> aggs) {
        long maxViews = aggs.stream().mapToLong(a -> a.views).max().orElse(0);
        long maxFavorites = aggs.stream().mapToLong(a -> a.favorites).max().orElse(0);
        long maxPurchases = aggs.stream().mapToLong(a -> a.purchases).max().orElse(0);

        List<ProductAgg> sorted = new ArrayList<>(aggs);
        sorted.sort(Comparator
                .comparingLong((ProductAgg a) -> a.purchases).reversed()
                .thenComparing(Comparator.comparingLong((ProductAgg a) -> a.favorites).reversed())
                .thenComparing(Comparator.comparingLong((ProductAgg a) -> a.views).reversed()));

        List<Map<String, Object>> list = new ArrayList<>();
        int rank = 1;
        for (ProductAgg agg : sorted) {
            List<String> tags = new ArrayList<>();
            List<String> styles = new ArrayList<>();
            if (agg.purchases > 0 && agg.purchases == maxPurchases) {
                tags.add("最好卖");
                styles.add("hot");
            }
            if (agg.views > 0 && agg.views == maxViews) {
                tags.add("浏览最多");
                styles.add("view");
            }
            if (agg.favorites > 0 && agg.favorites == maxFavorites) {
                tags.add("收藏最多");
                styles.add("fav");
            }
            if (agg.views > 0 && agg.purchases == 0) {
                // 有收藏但没下单，说明用户有购买意向但没成交，单独标记
                tags.add(agg.favorites > 0 ? "收藏未购买" : "仅浏览未购买");
                styles.add("none");
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("rank", rank++);
            item.put("name", displayName(agg.name));
            item.put("category", categoryOf(agg.name));
            item.put("views", agg.views);
            item.put("favorites", agg.favorites);
            item.put("purchases", agg.purchases);
            item.put("favoriteRate", rateText(agg.favorites, agg.views));
            item.put("purchaseRate", rateText(agg.purchases, agg.views));
            item.put("tags", tags);
            item.put("tagStyles", styles);
            list.add(item);
        }
        return list;
    }

    /** 品类偏好：浏览计 1 分、收藏计 2 分、购买计 4 分，按占比生成环形图分段 */
    private CategoryResult buildCategoryStats(List<ProductAgg> aggs) {
        Map<String, Long> values = new LinkedHashMap<>();
        CATEGORY_COLORS.keySet().forEach(name -> values.put(name, 0L));
        for (ProductAgg agg : aggs) {
            values.merge(categoryOf(agg.name), agg.views + agg.favorites * 2L + agg.purchases * 4L, Long::sum);
        }
        long total = values.values().stream().mapToLong(Long::longValue).sum();

        List<Map<String, Object>> list = new ArrayList<>();
        double cursor = 0;
        StringBuilder gradient = new StringBuilder("conic-gradient(");
        for (Map.Entry<String, Long> entry : values.entrySet()) {
            if (entry.getValue() <= 0) {
                continue;
            }
            double percent = total == 0 ? 0 : entry.getValue() * 100.0 / total;
            String color = CATEGORY_COLORS.get(entry.getKey());
            gradient.append(String.format(Locale.US, "%s %.2f%% %.2f%%, ",
                    color, cursor, cursor + percent));
            cursor += percent;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", entry.getKey());
            item.put("value", entry.getValue());
            item.put("percent", Math.round(percent));
            item.put("color", color);
            list.add(item);
        }
        if (list.isEmpty()) {
            gradient.append("#E8E2D2 0% 100%, ");
        }
        gradient.setLength(gradient.length() - 2);
        gradient.append(")");

        list.sort(Comparator.comparingLong(
                (Map<String, Object> item) -> (Long) item.get("value")).reversed());
        return new CategoryResult(list, gradient.toString());
    }

    /** 近 7 天浏览 / 收藏 / 购买趋势，柱高按当周最大值换算 */
    private List<Map<String, Object>> buildDays(List<BrowseRecord> browses,
                                                List<Favorite> favorites,
                                                List<PurchaseRecord> purchases) {
        LocalDate today = LocalDate.now();
        List<LocalDate> dates = new ArrayList<>();
        List<Long> viewCounts = new ArrayList<>();
        List<Long> favoriteCounts = new ArrayList<>();
        List<Long> purchaseCounts = new ArrayList<>();
        long max = 1;

        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            long views = browses.stream()
                    .filter(b -> b.getViewedAt() != null && b.getViewedAt().toLocalDate().equals(date))
                    .count();
            long favoriteCount = favorites.stream()
                    .filter(f -> f.getCreatedAt() != null && f.getCreatedAt().toLocalDate().equals(date))
                    .count();
            long purchaseCount = purchases.stream()
                    .filter(p -> p.getPurchasedAt() != null && p.getPurchasedAt().toLocalDate().equals(date))
                    .mapToLong(p -> p.getQuantity() == null ? 1 : p.getQuantity())
                    .sum();
            dates.add(date);
            viewCounts.add(views);
            favoriteCounts.add(favoriteCount);
            purchaseCounts.add(purchaseCount);
            max = Math.max(max, Math.max(views, Math.max(favoriteCount, purchaseCount)));
        }

        List<Map<String, Object>> days = new ArrayList<>();
        for (int i = 0; i < dates.size(); i++) {
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("label", dates.get(i).format(DAY_FORMAT));
            day.put("views", viewCounts.get(i));
            day.put("favorites", favoriteCounts.get(i));
            day.put("purchases", purchaseCounts.get(i));
            day.put("viewHeight", heightOf(viewCounts.get(i), max));
            day.put("favoriteHeight", heightOf(favoriteCounts.get(i), max));
            day.put("purchaseHeight", heightOf(purchaseCounts.get(i), max));
            days.add(day);
        }
        return days;
    }

    /** 活跃用户排行：浏览 + 收藏 + 购买总量最高的前 8 位 */
    private List<Map<String, Object>> buildUserStats(List<BrowseRecord> browses,
                                                     List<Favorite> favorites,
                                                     List<PurchaseRecord> purchases) {
        Map<Long, long[]> counter = new HashMap<>();
        browses.forEach(b -> counter.computeIfAbsent(b.getUserId(), id -> new long[3])[0]++);
        favorites.forEach(f -> counter.computeIfAbsent(f.getUserId(), id -> new long[3])[1]++);
        purchases.forEach(p -> counter.computeIfAbsent(p.getUserId(), id -> new long[3])[2]
                += p.getQuantity() == null ? 1 : p.getQuantity());

        Map<Long, String> usernames = new HashMap<>();
        for (AppUser user : appUserRepository.findAll()) {
            usernames.put(user.getId(), user.getUsername());
        }

        List<Map.Entry<Long, long[]>> entries = new ArrayList<>(counter.entrySet());
        entries.sort((a, b) -> Long.compare(
                b.getValue()[0] + b.getValue()[1] + b.getValue()[2],
                a.getValue()[0] + a.getValue()[1] + a.getValue()[2]));

        List<Map<String, Object>> list = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<Long, long[]> entry : entries) {
            if (rank > 8) {
                break;
            }
            long[] values = entry.getValue();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("rank", rank++);
            item.put("username", usernames.getOrDefault(entry.getKey(), "用户 #" + entry.getKey()));
            item.put("browseCount", values[0]);
            item.put("favoriteCount", values[1]);
            item.put("purchaseCount", values[2]);
            item.put("total", values[0] + values[1] + values[2]);
            list.add(item);
        }
        return list;
    }

    /** 根据统计结果生成可直接展示的洞察文案 */
    private List<String> buildInsights(List<BrowseRecord> browses, List<Favorite> favorites,
                                       List<PurchaseRecord> purchases, long totalBrowse,
                                       long totalFavorite, long totalPurchase, double purchaseRate,
                                       int activeUsers, List<ProductAgg> aggs) {
        List<String> insights = new ArrayList<>();
        if (totalBrowse == 0 && totalFavorite == 0 && totalPurchase == 0) {
            insights.add("暂时还没有用户行为数据，小程序用户浏览、收藏或下单后这里会自动生成分析。");
            return insights;
        }

        ProductAgg bestSeller = aggs.stream()
                .max(Comparator.comparingLong((ProductAgg a) -> a.purchases))
                .orElse(null);
        if (bestSeller != null && bestSeller.purchases > 0) {
            insights.add("「" + displayName(bestSeller.name) + "」最好卖，已售出 "
                    + bestSeller.purchases + " 件，是当前最受欢迎的商品。");
        } else {
            insights.add("目前还没有购买记录，有浏览和收藏的商品都还没有成交。");
        }

        aggs.stream().max(Comparator.comparingLong((ProductAgg a) -> a.views))
                .filter(a -> a.views > 0)
                .ifPresent(a -> insights.add("「" + displayName(a.name) + "」浏览量最高，共被点击 "
                        + a.views + " 次。"));

        aggs.stream().max(Comparator.comparingLong((ProductAgg a) -> a.favorites))
                .filter(a -> a.favorites > 0)
                .ifPresent(a -> insights.add("「" + displayName(a.name) + "」收藏量最高，共 "
                        + a.favorites + " 次收藏。"));

        long onlyViewed = aggs.stream()
                .filter(a -> a.views > 0 && a.purchases == 0)
                .count();
        if (onlyViewed > 0) {
            insights.add("有 " + onlyViewed + " 款商品有浏览但还没有购买记录，可作为重点转化对象。");
        }

        insights.add("整体购买转化率为 " + round1(purchaseRate) + "%，累计浏览 " + totalBrowse
                + " 次、收藏 " + totalFavorite + " 次、购买 " + totalPurchase
                + " 件，共有 " + activeUsers + " 位活跃用户。");
        return insights;
    }

    /** 商品名缺失时给出占位文案 */
    private String displayName(String name) {
        return name == null || name.isBlank() ? "未命名商品" : name;
    }

    /** 按商品名关键词归类：礼盒 / 果干 / 果汁 / 其余归为鲜果 */
    private String categoryOf(String name) {
        String text = name == null ? "" : name;
        if (text.contains("礼盒")) {
            return "礼盒";
        }
        if (text.contains("果干")) {
            return "果干零食";
        }
        if (text.contains("果汁") || text.contains("原浆") || text.contains("饮")) {
            return "果汁饮品";
        }
        return "鲜果";
    }

    /** 转化率文本：浏览量缺失时按 0 处理，并限制在 100% 以内 */
    private String rateText(long part, long total) {
        if (total == 0) {
            return part == 0 ? "0%" : "100%";
        }
        return round1(Math.min(100, part * 100.0 / total)) + "%";
    }

    /** 柱状图高度百分比，非零值至少 6% 以保证可见 */
    private long heightOf(long value, long max) {
        return value == 0 ? 0 : Math.max(6, Math.round(value * 100.0 / max));
    }

    /** 保留一位小数并去掉多余的 .0 */
    private String round1(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.rint(rounded)
                ? String.valueOf((long) rounded)
                : String.format(Locale.US, "%.1f", rounded);
    }

    /** 品类统计结果：明细列表 + 环形图渐变值 */
    private static class CategoryResult {
        private final List<Map<String, Object>> items;
        private final String gradient;

        private CategoryResult(List<Map<String, Object>> items, String gradient) {
            this.items = items;
            this.gradient = gradient;
        }
    }

    /** 单个商品的聚合结果 */
    private static class ProductAgg {
        private final String name;
        private long views;
        private long favorites;
        private long purchases;

        private ProductAgg(String name) {
            this.name = name;
        }
    }
}
