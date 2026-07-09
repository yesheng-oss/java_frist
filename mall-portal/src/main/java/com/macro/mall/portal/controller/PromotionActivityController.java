package com.macro.mall.portal.controller;

import com.macro.mall.common.api.CommonResult;
import com.macro.mall.portal.domain.HomePromotionActivity;
import com.macro.mall.portal.domain.PromotionActivityOrderParam;
import com.macro.mall.portal.domain.PromotionActivityOrderResult;
import com.macro.mall.portal.service.PromotionActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Promotion activity controller.
 */
@Controller
@Tag(name = "PromotionActivityController", description = "促销活动")
@RequestMapping("/promotionActivity")
public class PromotionActivityController {
    @Autowired
    private PromotionActivityService promotionActivityService;

    @Operation(summary = "获取当前活动")
    @RequestMapping(value = "/current", method = RequestMethod.GET)
    @ResponseBody
    public CommonResult<HomePromotionActivity> current() {
        return CommonResult.success(promotionActivityService.getCurrentPromotionActivity());
    }

    @Operation(summary = "提交活动订单请求")
    @RequestMapping(value = "/generateOrder", method = RequestMethod.POST)
    @ResponseBody
    public CommonResult<PromotionActivityOrderResult> generateOrder(@RequestBody PromotionActivityOrderParam orderParam) {
        PromotionActivityOrderResult result = promotionActivityService.generatePromotionActivityOrder(orderParam);
        if (result.getStatus() != null && result.getStatus() < 0) {
            return CommonResult.failed(result.getMessage());
        }
        return CommonResult.success(result, result.getMessage());
    }

    @Operation(summary = "查询活动订单结果")
    @RequestMapping(value = "/result/{relationId}", method = RequestMethod.GET)
    @ResponseBody
    public CommonResult<PromotionActivityOrderResult> result(@PathVariable Long relationId) {
        return CommonResult.success(promotionActivityService.getPromotionActivityOrderResult(relationId));
    }
}
