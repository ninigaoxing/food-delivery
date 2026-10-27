package com.campus.eats.api;

import com.campus.eats.common.PageResult;
import com.campus.eats.common.Result;
import com.campus.eats.domain.Category;
import com.campus.eats.domain.Dish;
import com.campus.eats.domain.Shop;
import com.campus.eats.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 分类、商家与菜品接口（契约 §2.1 / §2.2）。 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    public Result<List<Category>> categories() {
        return Result.ok(catalogService.categories());
    }

    @GetMapping("/search/hot")
    public Result<List<String>> hotKeywords() {
        return Result.ok(catalogService.hotKeywords());
    }

    @GetMapping("/shops")
    public Result<PageResult<Shop>> shops(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, defaultValue = "recommend") String sort,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Long maxDeliveryFeeFen,
            @RequestParam(required = false) Boolean hasPromotion,
            @RequestParam(required = false, defaultValue = "1") int pageNum,
            @RequestParam(required = false, defaultValue = "10") int pageSize) {
        return Result.page(catalogService.shops(keyword, categoryId, sort, minRating, maxDeliveryFeeFen,
                hasPromotion, pageNum, pageSize));
    }

    @GetMapping("/shops/{shopId}")
    public Result<Shop> shop(@PathVariable long shopId) {
        return Result.ok(catalogService.shop(shopId));
    }

    @GetMapping("/shops/{shopId}/dishes")
    public Result<List<Dish>> dishes(@PathVariable long shopId) {
        return Result.ok(catalogService.dishes(shopId));
    }
}
