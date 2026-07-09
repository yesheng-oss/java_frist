package com.macro.mall.portal.component;

import com.macro.mall.portal.domain.PromotionActivityOrderMessage;
import com.macro.mall.portal.domain.QueueEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.stereotype.Component;

/**
 * Promotion activity order message sender.
 */
@Component
public class PromotionActivityOrderSender {
    private static final Logger LOGGER = LoggerFactory.getLogger(PromotionActivityOrderSender.class);

    private final AmqpTemplate amqpTemplate;

    public PromotionActivityOrderSender(AmqpTemplate amqpTemplate) {
        this.amqpTemplate = amqpTemplate;
    }

    public void sendMessage(PromotionActivityOrderMessage message) {
        amqpTemplate.convertAndSend(
                QueueEnum.QUEUE_PROMOTION_ACTIVITY_ORDER.getExchange(),
                QueueEnum.QUEUE_PROMOTION_ACTIVITY_ORDER.getRouteKey(),
                message
        );
        LOGGER.info("send promotion activity order message, relationId:{}, memberId:{}", message.getRelationId(), message.getMemberId());
    }
}
