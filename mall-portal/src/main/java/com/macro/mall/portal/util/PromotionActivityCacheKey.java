package com.macro.mall.portal.util;

/**
 * Promotion activity cache key utilities.
 */
public final class PromotionActivityCacheKey {
    private static final String PREFIX = "commerce:promotion";
    private static final String ORDER_MARK = "PROMOTION_ACTIVITY:";

    private PromotionActivityCacheKey() {
    }

    public static String stockKey(Long relationId) {
        return PREFIX + ":stock:" + relationId;
    }

    public static String userKey(Long memberId, Long relationId) {
        return PREFIX + ":user:" + memberId + ":" + relationId;
    }

    public static String resultKey(Long memberId, Long relationId) {
        return PREFIX + ":result:" + memberId + ":" + relationId;
    }

    public static String orderMark(Long relationId) {
        return ORDER_MARK + relationId;
    }

    public static Long parseRelationId(String promotionInfo) {
        if (promotionInfo == null || !promotionInfo.startsWith(ORDER_MARK)) {
            return null;
        }
        return Long.valueOf(promotionInfo.substring(ORDER_MARK.length()));
    }
}
