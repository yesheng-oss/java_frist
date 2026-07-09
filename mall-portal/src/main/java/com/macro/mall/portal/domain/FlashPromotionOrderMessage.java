package com.macro.mall.portal.domain;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 秒杀异步下单消息
 */
@Getter
@Setter
public class FlashPromotionOrderMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long memberId;
    private String memberUsername;
    private Long relationId;
    private Long productSkuId;
    private Long memberReceiveAddressId;
    private Integer payType;
    private Integer quantity;
}
