package com.macro.mall.portal.component;

import com.macro.mall.portal.domain.FlashPromotionOrderMessage;
import com.macro.mall.portal.domain.QueueEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.stereotype.Component;

/**
 * 秒杀下单消息发送者
 */
@Component
public class FlashPromotionOrderSender {
    private static final Logger LOGGER = LoggerFactory.getLogger(FlashPromotionOrderSender.class);

    private final AmqpTemplate amqpTemplate;

    public FlashPromotionOrderSender(AmqpTemplate amqpTemplate) {
        this.amqpTemplate = amqpTemplate;
    }

    public void sendMessage(FlashPromotionOrderMessage message) {
        amqpTemplate.convertAndSend(
                QueueEnum.QUEUE_FLASH_PROMOTION_ORDER.getExchange(),
                QueueEnum.QUEUE_FLASH_PROMOTION_ORDER.getRouteKey(),
                message
        );
        LOGGER.info("send flash promotion order message, relationId:{}, memberId:{}", message.getRelationId(), message.getMemberId());
    }
}
