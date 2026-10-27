package com.campus.eats.service;

import com.campus.eats.common.PageResult;
import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.Category;
import com.campus.eats.domain.Dish;
import com.campus.eats.domain.Shop;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.CategoryRepository;
import com.campus.eats.repository.DishRepository;
import com.campus.eats.repository.ShopRepository;
import com.campus.eats.support.Texts;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 分类、商家与菜品查询（契约 §2.1 / §2.2）。 */
@Service
public class CatalogService {

    /** 热门搜索词：与 Mock 同源，后续可迁到运营配置表。 */
    private static final List<String> HOT_KEYWORDS = List.of("奶茶", "炸鸡", "盖饭", "面食", "水果");

    /** 首页「全部」分类，不做过滤。 */
    private static final long ALL_CATEGORY_ID = 10L;

    private final CategoryRepository categoryRepository;
    private final ShopRepository shopRepository;
    private final DishRepository dishRepository;

    public CatalogService(CategoryRepository categoryRepository, ShopRepository shopRepository,
                          DishRepository dishRepository) {
        this.categoryRepository = categoryRepository;
        this.shopRepository = shopRepository;
        this.dishRepository = dishRepository;
    }

    public List<Category> categories() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    public List<String> hotKeywords() {
        return HOT_KEYWORDS;
    }

    /**
     * 商家列表 / 搜索。
     *
     * <p>先按条件过滤、再按 {@code sort} 排序，最后分页，保证 {@code total} 为过滤后的总条数。</p>
     */
    public PageResult<Shop> shops(String keyword, Long categoryId, String sort, Double minRating,
                                  Long maxDeliveryFeeFen, Boolean hasPromotion, int pageNum, int pageSize) {
        List<Shop> shops = shopRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
        String trimmed = keyword == null ? "" : keyword.trim();
        List<Shop> filtered = shops.stream()
                .filter(shop -> trimmed.isEmpty() || matchesKeyword(shop, trimmed))
                .filter(shop -> categoryId == null || categoryId == ALL_CATEGORY_ID
                        || categoryId.equals(shop.getCategoryId()))
                .filter(shop -> minRating == null || shop.getRating() >= minRating)
                .filter(shop -> maxDeliveryFeeFen == null || shop.getDeliveryFeeFen() <= maxDeliveryFeeFen)
                .filter(shop -> !Boolean.TRUE.equals(hasPromotion) || !Texts.split(shop.getPromotionsText()).isEmpty())
                .collect(Collectors.toList());

        Comparator<Shop> comparator = switch (sort == null ? "recommend" : sort) {
            case "sales" -> Comparator.comparing(Shop::getMonthlySales).reversed();
            case "rating" -> Comparator.comparing(Shop::getRating).reversed();
            case "distance" -> Comparator.comparing(Shop::getDistanceMeter);
            default -> Comparator.comparing(Shop::getId);
        };
        filtered.sort(comparator);

        Map<Long, String> categoryNames = categoryNames();
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = pageSize <= 0 ? 10 : pageSize;
        int from = Math.min((safePageNum - 1) * safePageSize, filtered.size());
        int to = Math.min(from + safePageSize, filtered.size());
        List<Shop> page = filtered.subList(from, to).stream().map(shop -> decorate(shop, categoryNames)).toList();
        return new PageResult<>(page, filtered.size(), safePageNum, safePageSize);
    }

    public Shop shop(long shopId) {
        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> BizException.of(ErrorCode.SYSTEM_ERROR, "商家不存在"));
        return decorate(shop, categoryNames());
    }

    public List<Dish> dishes(long shopId) {
        return dishRepository.findByShopIdOrderByIdAsc(shopId);
    }

    private boolean matchesKeyword(Shop shop, String keyword) {
        if (shop.getName().contains(keyword)) {
            return true;
        }
        return dishRepository.findByShopIdOrderByIdAsc(shop.getId()).stream()
                .anyMatch(dish -> dish.getName().contains(keyword));
    }

    private Map<Long, String> categoryNames() {
        return categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (left, right) -> left));
    }

    private Shop decorate(Shop shop, Map<Long, String> categoryNames) {
        shop.setCategoryName(categoryNames.getOrDefault(shop.getCategoryId(), ""));
        shop.setTags(Texts.split(shop.getTagsText()));
        shop.setServices(Texts.split(shop.getServicesText()));
        shop.setPromotions(Texts.split(shop.getPromotionsText()));
        return shop;
    }
}
