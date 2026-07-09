package com.macro.mall.portal.service.impl;

import com.macro.mall.common.exception.ApiException;
import com.macro.mall.common.service.RedisService;
import com.macro.mall.mapper.*;
import com.macro.mall.model.*;
import com.macro.mall.portal.component.CancelOrderSender;
import com.macro.mall.portal.component.FlashPromotionOrderSender;
import com.macro.mall.portal.dao.HomeDao;
import com.macro.mall.portal.domain.*;
import com.macro.mall.portal.service.FlashPromotionService;
import com.macro.mall.portal.service.UmsMemberService;
import com.macro.mall.portal.util.DateUtil;
import com.macro.mall.portal.util.FlashPromotionCacheKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Flash promotion service implementation.
 */
@Service
public class FlashPromotionServiceImpl implements FlashPromotionService {
    private static final Integer RESULT_WAITING = 0;
    private static final Integer RESULT_SUCCESS = 1;
    private static final Integer RESULT_FAILED = -1;
    private static final Integer RESULT_NOT_FOUND = -2;
    private static final String RESULT_PREFIX_SUCCESS = "SUCCESS:";
    private static final String RESULT_PREFIX_FAILED = "FAILED:";
    private static final String RESULT_WAITING_VALUE = "WAITING";
    private static final long USER_LOCK_EXPIRE_SECONDS = 3600L;

    @Autowired
    private HomeDao homeDao;
    @Autowired
    private SmsFlashPromotionMapper flashPromotionMapper;
    @Autowired
    private SmsFlashPromotionSessionMapper promotionSessionMapper;
    @Autowired
    private SmsFlashPromotionProductRelationMapper relationMapper;
    @Autowired
    private PmsProductMapper productMapper;
    @Autowired
    private PmsSkuStockMapper skuStockMapper;
    @Autowired
    private UmsMemberReceiveAddressMapper memberReceiveAddressMapper;
    @Autowired
    private OmsOrderMapper orderMapper;
    @Autowired
    private OmsOrderItemMapper orderItemMapper;
    @Autowired
    private OmsOrderSettingMapper orderSettingMapper;
    @Autowired
    private RedisService redisService;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private UmsMemberService memberService;
    @Autowired
    private FlashPromotionOrderSender flashPromotionOrderSender;
    @Autowired
    private CancelOrderSender cancelOrderSender;
    @Value("${redis.key.orderId}")
    private String redisOrderIdKey;
    @Value("${redis.database}")
    private String redisDatabase;

    @Override
    public HomeFlashPromotion getCurrentFlashPromotion() {
        HomeFlashPromotion homeFlashPromotion = new HomeFlashPromotion();
        Date now = new Date();
        SmsFlashPromotion flashPromotion = getFlashPromotion(now);
        if (flashPromotion == null) {
            return homeFlashPromotion;
        }
        SmsFlashPromotionSession session = getFlashPromotionSession(now);
        if (session == null) {
            return homeFlashPromotion;
        }
        homeFlashPromotion.setFlashPromotionId(flashPromotion.getId());
        homeFlashPromotion.setFlashPromotionSessionId(session.getId());
        homeFlashPromotion.setStartTime(session.getStartTime());
        homeFlashPromotion.setEndTime(session.getEndTime());
        SmsFlashPromotionSession nextSession = getNextFlashPromotionSession(homeFlashPromotion.getStartTime());
        if (nextSession != null) {
            homeFlashPromotion.setNextStartTime(nextSession.getStartTime());
            homeFlashPromotion.setNextEndTime(nextSession.getEndTime());
        }
        List<FlashPromotionProduct> productList = homeDao.getFlashProductList(flashPromotion.getId(), session.getId());
        for (FlashPromotionProduct product : productList) {
            product.setCurrentStock(getOrLoadFlashStock(product.getRelationId(), product.getFlashPromotionCount()));
        }
        homeFlashPromotion.setProductList(productList);
        return homeFlashPromotion;
    }

    @Override
    public FlashPromotionOrderResult generateFlashPromotionOrder(FlashPromotionOrderParam orderParam) {
        UmsMember member = memberService.getCurrentMember();
        int quantity = orderParam.getQuantity() == null ? 1 : orderParam.getQuantity();
        if (quantity <= 0) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "invalid purchase quantity", null);
        }
        SmsFlashPromotionProductRelation relation = validateRelation(orderParam.getRelationId(), new Date());
        if (relation == null) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "flash promotion is not active", null);
        }
        if (relation.getFlashPromotionLimit() != null && quantity > relation.getFlashPromotionLimit()) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "flash promotion limit exceeded", null);
        }
        PmsSkuStock skuStock = skuStockMapper.selectByPrimaryKey(orderParam.getProductSkuId());
        if (skuStock == null || !relation.getProductId().equals(skuStock.getProductId())) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "flash promotion sku not found", null);
        }
        UmsMemberReceiveAddress address = memberReceiveAddressMapper.selectByPrimaryKey(orderParam.getMemberReceiveAddressId());
        if (address == null || !member.getId().equals(address.getMemberId())) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "shipping address not found", null);
        }
        getOrLoadFlashStock(relation.getId(), relation.getFlashPromotionCount());
        Long luaResult = executeSeckillLua(member.getId(), relation.getId(), quantity);
        if (luaResult == null) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "flash promotion request failed", null);
        }
        if (luaResult == -1L) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "flash promotion stock not enough", null);
        }
        if (luaResult == -2L) {
            return new FlashPromotionOrderResult(RESULT_FAILED, "duplicate flash promotion request", null);
        }
        redisService.set(FlashPromotionCacheKey.resultKey(member.getId(), relation.getId()), RESULT_WAITING_VALUE, USER_LOCK_EXPIRE_SECONDS);
        FlashPromotionOrderMessage message = new FlashPromotionOrderMessage();
        message.setMemberId(member.getId());
        message.setMemberUsername(member.getUsername());
        message.setRelationId(relation.getId());
        message.setProductSkuId(orderParam.getProductSkuId());
        message.setMemberReceiveAddressId(orderParam.getMemberReceiveAddressId());
        message.setPayType(orderParam.getPayType() == null ? 1 : orderParam.getPayType());
        message.setQuantity(quantity);
        try {
            flashPromotionOrderSender.sendMessage(message);
            return new FlashPromotionOrderResult(RESULT_WAITING, "flash promotion request queued", null);
        } catch (Exception ex) {
            compensateFlashStock(member.getId(), relation.getId(), quantity, "flash promotion order submit failed");
            return new FlashPromotionOrderResult(RESULT_FAILED, "flash promotion order submit failed", null);
        }
    }

    @Override
    public FlashPromotionOrderResult getFlashPromotionOrderResult(Long relationId) {
        UmsMember member = memberService.getCurrentMember();
        Object cacheObject = redisService.get(FlashPromotionCacheKey.resultKey(member.getId(), relationId));
        if (cacheObject == null) {
            OmsOrder order = getFlashPromotionOrder(member.getId(), relationId);
            if (order == null) {
                return new FlashPromotionOrderResult(RESULT_NOT_FOUND, "no flash promotion record", null);
            }
            return new FlashPromotionOrderResult(RESULT_SUCCESS, "flash promotion order created", order.getId());
        }
        String cacheValue = cacheObject.toString();
        if (RESULT_WAITING_VALUE.equals(cacheValue)) {
            return new FlashPromotionOrderResult(RESULT_WAITING, "flash promotion request queued", null);
        }
        if (cacheValue.startsWith(RESULT_PREFIX_SUCCESS)) {
            return new FlashPromotionOrderResult(RESULT_SUCCESS, "flash promotion order created", Long.valueOf(cacheValue.substring(RESULT_PREFIX_SUCCESS.length())));
        }
        if (cacheValue.startsWith(RESULT_PREFIX_FAILED)) {
            return new FlashPromotionOrderResult(RESULT_FAILED, cacheValue.substring(RESULT_PREFIX_FAILED.length()), null);
        }
        return new FlashPromotionOrderResult(RESULT_NOT_FOUND, "no flash promotion record", null);
    }

    @Override
    @Transactional
    public Long createFlashPromotionOrder(FlashPromotionOrderMessage message) {
        OmsOrder existedOrder = getFlashPromotionOrder(message.getMemberId(), message.getRelationId());
        if (existedOrder != null) {
            cacheSuccessResult(message.getMemberId(), message.getRelationId(), existedOrder.getId());
            return existedOrder.getId();
        }
        SmsFlashPromotionProductRelation relation = relationMapper.selectByPrimaryKey(message.getRelationId());
        PmsProduct product = relation == null ? null : productMapper.selectByPrimaryKey(relation.getProductId());
        PmsSkuStock skuStock = skuStockMapper.selectByPrimaryKey(message.getProductSkuId());
        UmsMemberReceiveAddress address = memberReceiveAddressMapper.selectByPrimaryKey(message.getMemberReceiveAddressId());
        if (relation == null || product == null || skuStock == null || address == null) {
            compensateFlashStock(message.getMemberId(), message.getRelationId(), message.getQuantity(), "flash promotion order payload is incomplete");
            throw new ApiException("flash promotion order payload is incomplete");
        }
        if (!product.getId().equals(skuStock.getProductId())) {
            compensateFlashStock(message.getMemberId(), message.getRelationId(), message.getQuantity(), "flash promotion sku does not match product");
            throw new ApiException("flash promotion sku does not match product");
        }
        int availableStock = (skuStock.getStock() == null ? 0 : skuStock.getStock()) - (skuStock.getLockStock() == null ? 0 : skuStock.getLockStock());
        if (availableStock < message.getQuantity()) {
            compensateFlashStock(message.getMemberId(), message.getRelationId(), message.getQuantity(), "database stock not enough");
            throw new ApiException("database stock not enough");
        }
        skuStock.setLockStock((skuStock.getLockStock() == null ? 0 : skuStock.getLockStock()) + message.getQuantity());
        skuStockMapper.updateByPrimaryKeySelective(skuStock);

        BigDecimal flashPrice = relation.getFlashPromotionPrice();
        BigDecimal totalAmount = flashPrice.multiply(BigDecimal.valueOf(message.getQuantity())).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal originPrice = skuStock.getPrice() == null ? flashPrice : skuStock.getPrice();
        BigDecimal promotionAmount = originPrice.subtract(flashPrice).max(BigDecimal.ZERO)
                .multiply(BigDecimal.valueOf(message.getQuantity())).setScale(2, RoundingMode.HALF_EVEN);

        OmsOrder order = new OmsOrder();
        order.setMemberId(message.getMemberId());
        order.setMemberUsername(message.getMemberUsername());
        order.setCreateTime(new Date());
        order.setPayType(message.getPayType());
        order.setSourceType(1);
        order.setStatus(0);
        order.setOrderType(1);
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setFreightAmount(BigDecimal.ZERO);
        order.setPromotionAmount(promotionAmount);
        order.setIntegrationAmount(BigDecimal.ZERO);
        order.setCouponAmount(BigDecimal.ZERO);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setPromotionInfo(FlashPromotionCacheKey.orderMark(message.getRelationId()));
        order.setReceiverName(address.getName());
        order.setReceiverPhone(address.getPhoneNumber());
        order.setReceiverPostCode(address.getPostCode());
        order.setReceiverProvince(address.getProvince());
        order.setReceiverCity(address.getCity());
        order.setReceiverRegion(address.getRegion());
        order.setReceiverDetailAddress(address.getDetailAddress());
        order.setConfirmStatus(0);
        order.setDeleteStatus(0);
        order.setIntegration(0);
        order.setGrowth(0);
        order.setOrderSn(generateOrderSn(order));
        order.setNote("flash promotion order");
        List<OmsOrderSetting> orderSettings = orderSettingMapper.selectByExample(new OmsOrderSettingExample());
        if (!CollectionUtils.isEmpty(orderSettings)) {
            order.setAutoConfirmDay(orderSettings.get(0).getConfirmOvertime());
        }
        orderMapper.insert(order);

        OmsOrderItem orderItem = new OmsOrderItem();
        orderItem.setOrderId(order.getId());
        orderItem.setOrderSn(order.getOrderSn());
        orderItem.setProductId(product.getId());
        orderItem.setProductPic(product.getPic());
        orderItem.setProductName(product.getName());
        orderItem.setProductBrand(product.getBrandName());
        orderItem.setProductSn(product.getProductSn());
        orderItem.setProductPrice(flashPrice);
        orderItem.setProductQuantity(message.getQuantity());
        orderItem.setProductSkuId(skuStock.getId());
        orderItem.setProductSkuCode(skuStock.getSkuCode());
        orderItem.setProductCategoryId(product.getProductCategoryId());
        orderItem.setPromotionName("flashPromotion:" + message.getRelationId());
        orderItem.setPromotionAmount(originPrice.subtract(flashPrice).max(BigDecimal.ZERO));
        orderItem.setCouponAmount(BigDecimal.ZERO);
        orderItem.setIntegrationAmount(BigDecimal.ZERO);
        orderItem.setRealAmount(flashPrice);
        orderItem.setGiftIntegration(0);
        orderItem.setGiftGrowth(0);
        orderItem.setProductAttr(skuStock.getSpData());
        orderItemMapper.insert(orderItem);

        sendDelayMessageCancelOrder(order.getId());
        cacheSuccessResult(message.getMemberId(), message.getRelationId(), order.getId());
        return order.getId();
    }

    @Override
    public void cancelFlashPromotionOrder(OmsOrder order) {
        if (order == null || order.getOrderType() == null || order.getOrderType() != 1) {
            return;
        }
        Long relationId = FlashPromotionCacheKey.parseRelationId(order.getPromotionInfo());
        if (relationId == null) {
            return;
        }
        OmsOrderItemExample example = new OmsOrderItemExample();
        example.createCriteria().andOrderIdEqualTo(order.getId());
        List<OmsOrderItem> orderItems = orderItemMapper.selectByExample(example);
        int quantity = 0;
        for (OmsOrderItem orderItem : orderItems) {
            quantity += orderItem.getProductQuantity();
        }
        compensateFlashStock(order.getMemberId(), relationId, quantity, "flash promotion order closed");
    }

    private void sendDelayMessageCancelOrder(Long orderId) {
        OmsOrderSetting orderSetting = orderSettingMapper.selectByPrimaryKey(1L);
        long delayTimes = orderSetting.getNormalOrderOvertime() * 60 * 1000L;
        cancelOrderSender.sendMessage(orderId, delayTimes);
    }

    private String generateOrderSn(OmsOrder order) {
        StringBuilder sb = new StringBuilder();
        String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String key = redisDatabase + ":" + redisOrderIdKey + date;
        Long increment = redisService.incr(key, 1);
        sb.append(date);
        sb.append(String.format("%02d", order.getSourceType()));
        sb.append(String.format("%02d", order.getPayType()));
        if (increment.toString().length() <= 6) {
            sb.append(String.format("%06d", increment));
        } else {
            sb.append(increment);
        }
        return sb.toString();
    }

    private OmsOrder getFlashPromotionOrder(Long memberId, Long relationId) {
        OmsOrderExample example = new OmsOrderExample();
        example.createCriteria()
                .andMemberIdEqualTo(memberId)
                .andOrderTypeEqualTo(1)
                .andPromotionInfoEqualTo(FlashPromotionCacheKey.orderMark(relationId))
                .andDeleteStatusEqualTo(0);
        List<OmsOrder> orderList = orderMapper.selectByExample(example);
        if (CollectionUtils.isEmpty(orderList)) {
            return null;
        }
        return orderList.get(0);
    }

    private SmsFlashPromotionProductRelation validateRelation(Long relationId, Date now) {
        SmsFlashPromotionProductRelation relation = relationMapper.selectByPrimaryKey(relationId);
        if (relation == null) {
            return null;
        }
        SmsFlashPromotion flashPromotion = flashPromotionMapper.selectByPrimaryKey(relation.getFlashPromotionId());
        SmsFlashPromotionSession session = promotionSessionMapper.selectByPrimaryKey(relation.getFlashPromotionSessionId());
        if (flashPromotion == null || session == null || !Integer.valueOf(1).equals(flashPromotion.getStatus())) {
            return null;
        }
        Date currDate = DateUtil.getDate(now);
        Date currTime = DateUtil.getTime(now);
        boolean activeDate = !flashPromotion.getStartDate().after(currDate) && !flashPromotion.getEndDate().before(currDate);
        boolean activeTime = !session.getStartTime().after(currTime) && !session.getEndTime().before(currTime);
        return activeDate && activeTime ? relation : null;
    }

    private Integer getOrLoadFlashStock(Long relationId, Integer relationStock) {
        Integer safeStock = relationStock == null ? 0 : relationStock;
        Object cacheValue = redisService.get(FlashPromotionCacheKey.stockKey(relationId));
        if (cacheValue == null) {
            redisService.set(FlashPromotionCacheKey.stockKey(relationId), safeStock);
            return safeStock;
        }
        return Integer.parseInt(cacheValue.toString());
    }

    private Long executeSeckillLua(Long memberId, Long relationId, Integer quantity) {
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setResultType(Long.class);
        redisScript.setScriptText("""
                local stock = tonumber(redis.call('get', KEYS[1]) or '-1')
                if stock < tonumber(ARGV[1]) then
                    return -1
                end
                if redis.call('exists', KEYS[2]) == 1 then
                    return -2
                end
                redis.call('decrby', KEYS[1], ARGV[1])
                redis.call('set', KEYS[2], ARGV[2])
                redis.call('expire', KEYS[2], ARGV[3])
                return 1
                """);
        return redisTemplate.execute(
                redisScript,
                List.of(FlashPromotionCacheKey.stockKey(relationId), FlashPromotionCacheKey.userKey(memberId, relationId)),
                quantity,
                "LOCKED",
                USER_LOCK_EXPIRE_SECONDS
        );
    }

    private void cacheSuccessResult(Long memberId, Long relationId, Long orderId) {
        redisService.set(FlashPromotionCacheKey.resultKey(memberId, relationId), RESULT_PREFIX_SUCCESS + orderId, USER_LOCK_EXPIRE_SECONDS);
    }

    private void compensateFlashStock(Long memberId, Long relationId, Integer quantity, String reason) {
        if (quantity != null && quantity > 0) {
            redisService.incr(FlashPromotionCacheKey.stockKey(relationId), quantity);
        }
        redisService.del(FlashPromotionCacheKey.userKey(memberId, relationId));
        redisService.set(FlashPromotionCacheKey.resultKey(memberId, relationId), RESULT_PREFIX_FAILED + reason, USER_LOCK_EXPIRE_SECONDS);
    }

    private SmsFlashPromotionSession getNextFlashPromotionSession(Date date) {
        SmsFlashPromotionSessionExample sessionExample = new SmsFlashPromotionSessionExample();
        sessionExample.createCriteria().andStartTimeGreaterThan(date);
        sessionExample.setOrderByClause("start_time asc");
        List<SmsFlashPromotionSession> promotionSessionList = promotionSessionMapper.selectByExample(sessionExample);
        if (!CollectionUtils.isEmpty(promotionSessionList)) {
            return promotionSessionList.get(0);
        }
        return null;
    }

    private SmsFlashPromotion getFlashPromotion(Date date) {
        Date currDate = DateUtil.getDate(date);
        SmsFlashPromotionExample example = new SmsFlashPromotionExample();
        example.createCriteria()
                .andStatusEqualTo(1)
                .andStartDateLessThanOrEqualTo(currDate)
                .andEndDateGreaterThanOrEqualTo(currDate);
        List<SmsFlashPromotion> flashPromotionList = flashPromotionMapper.selectByExample(example);
        if (!CollectionUtils.isEmpty(flashPromotionList)) {
            return flashPromotionList.get(0);
        }
        return null;
    }

    private SmsFlashPromotionSession getFlashPromotionSession(Date date) {
        Date currTime = DateUtil.getTime(date);
        SmsFlashPromotionSessionExample sessionExample = new SmsFlashPromotionSessionExample();
        sessionExample.createCriteria()
                .andStartTimeLessThanOrEqualTo(currTime)
                .andEndTimeGreaterThanOrEqualTo(currTime);
        List<SmsFlashPromotionSession> promotionSessionList = promotionSessionMapper.selectByExample(sessionExample);
        if (!CollectionUtils.isEmpty(promotionSessionList)) {
            return promotionSessionList.get(0);
        }
        return null;
    }
}
