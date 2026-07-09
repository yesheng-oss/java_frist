package com.macro.mall.portal.domain;

import com.macro.mall.model.PmsProduct;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Promotion activity product view model.
 */
@Getter
@Setter
public class PromotionActivityProduct extends PmsProduct {
    @Schema(title = "relationId")
    private Long relationId;

    @Schema(title = "activityId")
    private Long activityId;

    @Schema(title = "sessionId")
    private Long sessionId;

    @Schema(title = "activityPrice")
    private BigDecimal activityPrice;

    @Schema(title = "activityStock")
    private Integer activityStock;

    @Schema(title = "purchaseLimit")
    private Integer purchaseLimit;

    @Schema(title = "currentStock")
    private Integer currentStock;
}
