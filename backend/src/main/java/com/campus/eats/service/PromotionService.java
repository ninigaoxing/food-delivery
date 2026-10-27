package com.campus.eats.service;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.FlashSale;
import com.campus.eats.domain.Promotion;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.FlashSaleRepository;
import com.campus.eats.repository.PromotionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** 首页活动与限时优惠（契约 §2.3）。 */
@Service
public class PromotionService {

    private final PromotionRepository promotionRepository;
    private final FlashSaleRepository flashSaleRepository;

    public PromotionService(PromotionRepository promotionRepository, FlashSaleRepository flashSaleRepository) {
        this.promotionRepository = promotionRepository;
        this.flashSaleRepository = flashSaleRepository;
    }

    public List<Promotion> banners() {
        return promotionRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    public List<FlashSale> flashSales() {
        return flashSaleRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    /** 领取活动：重复领取按参数错误返回，与 Mock 行为一致。 */
    @Transactional
    public Map<String, Boolean> claim(long promotionId) {
        Promotion promotion = promotionRepository.findById(promotionId)
                .orElseThrow(() -> BizException.of(ErrorCode.PARAM_INVALID, "活动不存在"));
        if (Boolean.TRUE.equals(promotion.getClaimed())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "该活动已领取");
        }
        promotion.setClaimed(true);
        promotionRepository.save(promotion);
        return Map.of("claimed", true);
    }
}
