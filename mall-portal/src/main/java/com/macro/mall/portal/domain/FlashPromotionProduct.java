package com.macro.mall.portal.domain;

import com.macro.mall.model.PmsProduct;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Flash promotion product view model.
 */
@Getter
@Setter
public class FlashPromotionProduct extends PmsProduct {
    @Schema(title = "relationId")
    private Long relationId;

    @Schema(title = "flashPromotionId")
    private Long flashPromotionId;

    @Schema(title = "flashPromotionSessionId")
    private Long flashPromotionSessionId;

    @Schema(title = "flashPromotionPrice")
    private BigDecimal flashPromotionPrice;

    @Schema(title = "flashPromotionCount")
    private Integer flashPromotionCount;

    @Schema(title = "flashPromotionLimit")
    private Integer flashPromotionLimit;

    @Schema(title = "currentStock")
    private Integer currentStock;
}
