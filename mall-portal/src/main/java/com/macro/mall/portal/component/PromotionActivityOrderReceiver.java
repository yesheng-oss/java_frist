package com.macro.mall.portal.component;

import com.macro.mall.portal.domain.PromotionActivityOrderMessage;
import com.macro.mall.portal.service.PromotionActivityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Promotion activity order message consumer.
 */
@Component
@RabbitListener(queues = "#{T(com.macro.mall.portal.domain.QueueEnum).QUEUE_PROMOTION_ACTIVITY_ORDER.getName()}")
public class PromotionActivityOrderReceiver {
    private static final Logger LOGGER = LoggerFactory.getLogger(PromotionActivityOrderReceiver.class);

    private final PromotionActivityService promotionActivityService;

    public PromotionActivityOrderReceiver(PromotionActivityService promotionActivityService) {
        this.promotionActivityService = promotionActivityService;
    }

    @RabbitHandler
    public void handle(PromotionActivityOrderMessage message) {
        promotionActivityService.createPromotionActivityOrder(message);
        LOGGER.info("process promotion activity order message, relationId:{}, memberId:{}", message.getRelationId(), message.getMemberId());
    }
}
