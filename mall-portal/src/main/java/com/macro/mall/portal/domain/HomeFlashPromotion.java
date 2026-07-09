package com.macro.mall.portal.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * Flash promotion session model for home page.
 */
@Getter
@Setter
public class HomeFlashPromotion {
    @Schema(title = "flashPromotionId")
    private Long flashPromotionId;

    @Schema(title = "flashPromotionSessionId")
    private Long flashPromotionSessionId;

    @Schema(title = "startTime")
    private Date startTime;

    @Schema(title = "endTime")
    private Date endTime;

    @Schema(title = "nextStartTime")
    private Date nextStartTime;

    @Schema(title = "nextEndTime")
    private Date nextEndTime;

    @Schema(title = "productList")
    private List<FlashPromotionProduct> productList;
}
