package com.macro.mall.portal.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 秒杀下单参数
 */
@Getter
@Setter
public class FlashPromotionOrderParam {
    @Schema(title = "秒杀商品关系ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long relationId;

    @Schema(title = "购买的SKU ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long productSkuId;

    @Schema(title = "收货地址ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long memberReceiveAddressId;

    @Schema(title = "支付方式：1->支付宝；2->微信", defaultValue = "1")
    private Integer payType;

    @Schema(title = "购买数量", defaultValue = "1")
    private Integer quantity;
}
