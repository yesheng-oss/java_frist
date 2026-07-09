package com.macro.mall.portal.component;

import com.macro.mall.portal.domain.FlashPromotionOrderMessage;
import com.macro.mall.portal.service.FlashPromotionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 秒杀下单消息消费者
 */
@Component
@RabbitListener(queues = "mall.flash.order")
public class FlashPromotionOrderReceiver {
    private static final Logger LOGGER = LoggerFactory.getLogger(FlashPromotionOrderReceiver.class);

    private final FlashPromotionService flashPromotionService;

    public FlashPromotionOrderReceiver(FlashPromotionService flashPromotionService) {
        this.flashPromotionService = flashPromotionService;
    }

    @RabbitHandler
    public void handle(FlashPromotionOrderMessage message) {
        flashPromotionService.createFlashPromotionOrder(message);
        LOGGER.info("process flash promotion order message, relationId:{}, memberId:{}", message.getRelationId(), message.getMemberId());
    }
}
