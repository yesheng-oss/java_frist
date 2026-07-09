package com.macro.mall.portal.domain;

import lombok.Getter;

/**
 * Queue definitions.
 */
@Getter
public enum QueueEnum {
    /**
     * Order cancel queue.
     */
    QUEUE_ORDER_CANCEL("mall.order.direct", "mall.order.cancel", "mall.order.cancel"),
    /**
     * Order cancel ttl queue.
     */
    QUEUE_TTL_ORDER_CANCEL("mall.order.direct.ttl", "mall.order.cancel.ttl", "mall.order.cancel.ttl"),
    /**
     * Promotion activity order queue.
     */
    QUEUE_PROMOTION_ACTIVITY_ORDER("commerce.promotion.direct", "commerce.promotion.order", "commerce.promotion.order");

    private final String exchange;
    private final String name;
    private final String routeKey;

    QueueEnum(String exchange, String name, String routeKey) {
        this.exchange = exchange;
        this.name = name;
        this.routeKey = routeKey;
    }
}
