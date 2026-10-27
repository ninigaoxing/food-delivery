package com.campus.eats.api;

import com.campus.eats.common.Result;
import com.campus.eats.domain.FlashSale;
import com.campus.eats.domain.Promotion;
import com.campus.eats.service.PromotionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 首页活动接口（契约 §2.3）。 */
@RestController
@RequestMapping("/api/promotions")
public class PromotionController {

    private final PromotionService promotionService;

    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    @GetMapping("/banners")
    public Result<List<Promotion>> banners() {
        return Result.ok(promotionService.banners());
    }

    @GetMapping("/flash-sales")
    public Result<List<FlashSale>> flashSales() {
        return Result.ok(promotionService.flashSales());
    }

    @PostMapping("/{promotionId}/claim")
    public Result<Map<String, Boolean>> claim(@PathVariable long promotionId) {
        return Result.ok(promotionService.claim(promotionId));
    }
}
