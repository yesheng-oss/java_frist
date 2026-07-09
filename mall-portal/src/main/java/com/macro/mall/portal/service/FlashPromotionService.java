package com.macro.mall.portal.service;

import com.macro.mall.model.OmsOrder;
import com.macro.mall.portal.domain.FlashPromotionOrderMessage;
import com.macro.mall.portal.domain.FlashPromotionOrderParam;
import com.macro.mall.portal.domain.FlashPromotionOrderResult;
import com.macro.mall.portal.domain.HomeFlashPromotion;
import org.springframework.transaction.annotation.Transactional;

/**
 * 秒杀服务
 */
public interface FlashPromotionService {
    HomeFlashPromotion getCurrentFlashPromotion();

    FlashPromotionOrderResult generateFlashPromotionOrder(FlashPromotionOrderParam orderParam);

    FlashPromotionOrderResult getFlashPromotionOrderResult(Long relationId);

    @Transactional
    Long createFlashPromotionOrder(FlashPromotionOrderMessage message);

    void cancelFlashPromotionOrder(OmsOrder order);
}
