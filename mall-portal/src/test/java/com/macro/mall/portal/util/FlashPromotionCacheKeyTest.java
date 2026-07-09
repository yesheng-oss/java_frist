package com.macro.mall.portal.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FlashPromotionCacheKeyTest {

    @Test
    void shouldBuildCacheKeys() {
        assertEquals("mall:flash:stock:10", FlashPromotionCacheKey.stockKey(10L));
        assertEquals("mall:flash:user:3:10", FlashPromotionCacheKey.userKey(3L, 10L));
        assertEquals("mall:flash:result:3:10", FlashPromotionCacheKey.resultKey(3L, 10L));
    }

    @Test
    void shouldParseRelationIdFromOrderMark() {
        assertEquals(99L, FlashPromotionCacheKey.parseRelationId(FlashPromotionCacheKey.orderMark(99L)));
        assertNull(FlashPromotionCacheKey.parseRelationId("NORMAL_ORDER"));
    }
}
