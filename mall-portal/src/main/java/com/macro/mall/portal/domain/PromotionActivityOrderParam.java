package com.macro.mall.portal.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Promotion activity order parameters.
 */
@Getter
@Setter
public class PromotionActivityOrderParam {
    @Schema(title = "promotion relation id", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long relationId;

    @Schema(title = "sku id", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long productSkuId;

    @Schema(title = "address id", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long memberReceiveAddressId;

    @Schema(title = "pay type", defaultValue = "1")
    private Integer payType;

    @Schema(title = "quantity", defaultValue = "1")
    private Integer quantity;
}
