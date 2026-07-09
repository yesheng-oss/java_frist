package com.macro.mall.portal.dao;

import com.macro.mall.model.CmsSubject;
import com.macro.mall.model.PmsBrand;
import com.macro.mall.model.PmsProduct;
import com.macro.mall.portal.domain.PromotionActivityProduct;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Home content custom dao.
 */
public interface HomeDao {

    List<PmsBrand> getRecommendBrandList(@Param("offset") Integer offset, @Param("limit") Integer limit);

    List<PromotionActivityProduct> getPromotionProductList(@Param("activityId") Long activityId, @Param("sessionId") Long sessionId);

    List<PmsProduct> getNewProductList(@Param("offset") Integer offset, @Param("limit") Integer limit);

    List<PmsProduct> getHotProductList(@Param("offset") Integer offset, @Param("limit") Integer limit);

    List<CmsSubject> getRecommendSubjectList(@Param("offset") Integer offset, @Param("limit") Integer limit);
}
