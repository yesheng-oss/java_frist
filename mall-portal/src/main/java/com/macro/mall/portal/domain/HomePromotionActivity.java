package com.macro.mall.portal.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * Home page promotion activity summary.
 */
@Getter
@Setter
public class HomePromotionActivity {
    @Schema(title = "activityId")
    private Long activityId;

    @Schema(title = "sessionId")
    private Long sessionId;

    @Schema(title = "startTime")
    private Date startTime;

    @Schema(title = "endTime")
    private Date endTime;

    @Schema(title = "nextStartTime")
    private Date nextStartTime;

    @Schema(title = "nextEndTime")
    private Date nextEndTime;

    @Schema(title = "productList")
    private List<PromotionActivityProduct> productList;
}
