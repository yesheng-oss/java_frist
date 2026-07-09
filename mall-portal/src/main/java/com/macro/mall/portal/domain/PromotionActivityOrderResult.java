package com.macro.mall.portal.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Promotion activity order result.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PromotionActivityOrderResult {
    @Schema(title = "status")
    private Integer status;

    @Schema(title = "message")
    private String message;

    @Schema(title = "orderId")
    private Long orderId;
}
