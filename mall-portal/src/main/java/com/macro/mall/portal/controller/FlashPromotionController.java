package com.macro.mall.portal.controller;

import com.macro.mall.common.api.CommonResult;
import com.macro.mall.portal.domain.FlashPromotionOrderParam;
import com.macro.mall.portal.domain.FlashPromotionOrderResult;
import com.macro.mall.portal.domain.HomeFlashPromotion;
import com.macro.mall.portal.service.FlashPromotionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

/**
 * 秒杀管理Controller
 */
@Controller
@Tag(name = "FlashPromotionController", description = "秒杀管理")
@RequestMapping("/flashPromotion")
public class FlashPromotionController {
    @Autowired
    private FlashPromotionService flashPromotionService;

    @Operation(summary = "获取当前秒杀场次")
    @RequestMapping(value = "/current", method = RequestMethod.GET)
    @ResponseBody
    public CommonResult<HomeFlashPromotion> current() {
        return CommonResult.success(flashPromotionService.getCurrentFlashPromotion());
    }

    @Operation(summary = "提交秒杀请求")
    @RequestMapping(value = "/generateOrder", method = RequestMethod.POST)
    @ResponseBody
    public CommonResult<FlashPromotionOrderResult> generateOrder(@RequestBody FlashPromotionOrderParam orderParam) {
        FlashPromotionOrderResult result = flashPromotionService.generateFlashPromotionOrder(orderParam);
        if (result.getStatus() != null && result.getStatus() < 0) {
            return CommonResult.failed(result.getMessage());
        }
        return CommonResult.success(result, result.getMessage());
    }

    @Operation(summary = "查询秒杀结果")
    @RequestMapping(value = "/result/{relationId}", method = RequestMethod.GET)
    @ResponseBody
    public CommonResult<FlashPromotionOrderResult> result(@PathVariable Long relationId) {
        return CommonResult.success(flashPromotionService.getFlashPromotionOrderResult(relationId));
    }
}
