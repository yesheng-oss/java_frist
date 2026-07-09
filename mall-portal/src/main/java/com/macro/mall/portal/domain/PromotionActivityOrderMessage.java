package com.macro.mall.portal.domain;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * Promotion activity asynchronous order message.
 */
@Getter
@Setter
public class PromotionActivityOrderMessage implements Serializable {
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
