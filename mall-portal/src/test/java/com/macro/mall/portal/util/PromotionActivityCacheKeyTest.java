package com.macro.mall.portal.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PromotionActivityCacheKeyTest {

    @Test
    void shouldBuildCacheKeys() {
        assertEquals("commerce:promotion:stock:10", PromotionActivityCacheKey.stockKey(10L));
        assertEquals("commerce:promotion:user:3:10", PromotionActivityCacheKey.userKey(3L, 10L));
        assertEquals("commerce:promotion:result:3:10", PromotionActivityCacheKey.resultKey(3L, 10L));
    }

    @Test
    void shouldParseRelationIdFromOrderMark() {
        assertEquals(99L, PromotionActivityCacheKey.parseRelationId(PromotionActivityCacheKey.orderMark(99L)));
        assertNull(PromotionActivityCacheKey.parseRelationId("NORMAL_ORDER"));
    }
}
