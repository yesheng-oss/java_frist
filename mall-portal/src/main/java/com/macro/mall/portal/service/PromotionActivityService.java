package com.macro.mall.portal.service;

import com.macro.mall.model.OmsOrder;
import com.macro.mall.portal.domain.HomePromotionActivity;
import com.macro.mall.portal.domain.PromotionActivityOrderMessage;
import com.macro.mall.portal.domain.PromotionActivityOrderParam;
import com.macro.mall.portal.domain.PromotionActivityOrderResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Promotion activity service.
 */
public interface PromotionActivityService {
    HomePromotionActivity getCurrentPromotionActivity();

    PromotionActivityOrderResult generatePromotionActivityOrder(PromotionActivityOrderParam orderParam);

    PromotionActivityOrderResult getPromotionActivityOrderResult(Long relationId);

    @Transactional
    Long createPromotionActivityOrder(PromotionActivityOrderMessage message);

    void cancelPromotionActivityOrder(OmsOrder order);
}
