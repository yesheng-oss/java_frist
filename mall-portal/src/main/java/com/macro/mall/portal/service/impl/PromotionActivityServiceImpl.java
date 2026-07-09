package com.macro.mall.portal.service.impl;

import com.macro.mall.common.exception.ApiException;
import com.macro.mall.common.service.RedisService;
import com.macro.mall.mapper.OmsOrderItemMapper;
import com.macro.mall.mapper.OmsOrderMapper;
import com.macro.mall.mapper.OmsOrderSettingMapper;
import com.macro.mall.mapper.PmsProductMapper;
import com.macro.mall.mapper.PmsSkuStockMapper;
import com.macro.mall.mapper.SmsFlashPromotionMapper;
import com.macro.mall.mapper.SmsFlashPromotionProductRelationMapper;
import com.macro.mall.mapper.SmsFlashPromotionSessionMapper;
import com.macro.mall.mapper.UmsMemberReceiveAddressMapper;
import com.macro.mall.model.OmsOrder;
import com.macro.mall.model.OmsOrderExample;
import com.macro.mall.model.OmsOrderItem;
import com.macro.mall.model.OmsOrderItemExample;
import com.macro.mall.model.OmsOrderSetting;
import com.macro.mall.model.OmsOrderSettingExample;
import com.macro.mall.model.PmsProduct;
import com.macro.mall.model.PmsSkuStock;
import com.macro.mall.model.SmsFlashPromotion;
import com.macro.mall.model.SmsFlashPromotionExample;
import com.macro.mall.model.SmsFlashPromotionProductRelation;
import com.macro.mall.model.SmsFlashPromotionSession;
import com.macro.mall.model.SmsFlashPromotionSessionExample;
import com.macro.mall.model.UmsMember;
import com.macro.mall.model.UmsMemberReceiveAddress;
import com.macro.mall.portal.component.CancelOrderSender;
import com.macro.mall.portal.component.PromotionActivityOrderSender;
import com.macro.mall.portal.dao.HomeDao;
import com.macro.mall.portal.domain.HomePromotionActivity;
import com.macro.mall.portal.domain.PromotionActivityOrderMessage;
import com.macro.mall.portal.domain.PromotionActivityOrderParam;
import com.macro.mall.portal.domain.PromotionActivityOrderResult;
import com.macro.mall.portal.domain.PromotionActivityProduct;
import com.macro.mall.portal.service.PromotionActivityService;
import com.macro.mall.portal.service.UmsMemberService;
import com.macro.mall.portal.util.DateUtil;
import com.macro.mall.portal.util.PromotionActivityCacheKey;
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
 * Promotion activity service implementation.
 */
@Service
public class PromotionActivityServiceImpl implements PromotionActivityService {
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
    private PromotionActivityOrderSender promotionActivityOrderSender;
    @Autowired
    private CancelOrderSender cancelOrderSender;
    @Value("${redis.key.orderId}")
    private String redisOrderIdKey;
    @Value("${redis.database}")
    private String redisDatabase;

    @Override
    public HomePromotionActivity getCurrentPromotionActivity() {
        HomePromotionActivity promotionActivity = new HomePromotionActivity();
        Date now = new Date();
        SmsFlashPromotion flashPromotion = getFlashPromotion(now);
        if (flashPromotion == null) {
            return promotionActivity;
        }
        SmsFlashPromotionSession session = getFlashPromotionSession(now);
        if (session == null) {
            return promotionActivity;
        }
        promotionActivity.setActivityId(flashPromotion.getId());
        promotionActivity.setSessionId(session.getId());
        promotionActivity.setStartTime(session.getStartTime());
        promotionActivity.setEndTime(session.getEndTime());
        SmsFlashPromotionSession nextSession = getNextFlashPromotionSession(promotionActivity.getStartTime());
        if (nextSession != null) {
            promotionActivity.setNextStartTime(nextSession.getStartTime());
            promotionActivity.setNextEndTime(nextSession.getEndTime());
        }
        List<PromotionActivityProduct> productList = homeDao.getPromotionProductList(flashPromotion.getId(), session.getId());
        for (PromotionActivityProduct product : productList) {
            product.setCurrentStock(getOrLoadActivityStock(product.getRelationId(), product.getActivityStock()));
        }
        promotionActivity.setProductList(productList);
        return promotionActivity;
    }

    @Override
    public PromotionActivityOrderResult generatePromotionActivityOrder(PromotionActivityOrderParam orderParam) {
        UmsMember member = memberService.getCurrentMember();
        int quantity = orderParam.getQuantity() == null ? 1 : orderParam.getQuantity();
        if (quantity <= 0) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "invalid purchase quantity", null);
        }
        SmsFlashPromotionProductRelation relation = validateRelation(orderParam.getRelationId(), new Date());
        if (relation == null) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "promotion activity is not active", null);
        }
        if (relation.getFlashPromotionLimit() != null && quantity > relation.getFlashPromotionLimit()) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "promotion activity limit exceeded", null);
        }
        PmsSkuStock skuStock = skuStockMapper.selectByPrimaryKey(orderParam.getProductSkuId());
        if (skuStock == null || !relation.getProductId().equals(skuStock.getProductId())) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "promotion activity sku not found", null);
        }
        UmsMemberReceiveAddress address = memberReceiveAddressMapper.selectByPrimaryKey(orderParam.getMemberReceiveAddressId());
        if (address == null || !member.getId().equals(address.getMemberId())) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "shipping address not found", null);
        }
        getOrLoadActivityStock(relation.getId(), relation.getFlashPromotionCount());
        Long luaResult = executeLua(member.getId(), relation.getId(), quantity);
        if (luaResult == null) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "promotion activity request failed", null);
        }
        if (luaResult == -1L) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "promotion activity stock not enough", null);
        }
        if (luaResult == -2L) {
            return new PromotionActivityOrderResult(RESULT_FAILED, "duplicate promotion activity request", null);
        }
        redisService.set(PromotionActivityCacheKey.resultKey(member.getId(), relation.getId()), RESULT_WAITING_VALUE, USER_LOCK_EXPIRE_SECONDS);
        PromotionActivityOrderMessage message = new PromotionActivityOrderMessage();
        message.setMemberId(member.getId());
        message.setMemberUsername(member.getUsername());
        message.setRelationId(relation.getId());
        message.setProductSkuId(orderParam.getProductSkuId());
        message.setMemberReceiveAddressId(orderParam.getMemberReceiveAddressId());
        message.setPayType(orderParam.getPayType() == null ? 1 : orderParam.getPayType());
        message.setQuantity(quantity);
        try {
            promotionActivityOrderSender.sendMessage(message);
            return new PromotionActivityOrderResult(RESULT_WAITING, "promotion activity request queued", null);
        } catch (Exception ex) {
            compensateActivityStock(member.getId(), relation.getId(), quantity, "promotion activity order submit failed");
            return new PromotionActivityOrderResult(RESULT_FAILED, "promotion activity order submit failed", null);
        }
    }

    @Override
    public PromotionActivityOrderResult getPromotionActivityOrderResult(Long relationId) {
        UmsMember member = memberService.getCurrentMember();
        Object cacheObject = redisService.get(PromotionActivityCacheKey.resultKey(member.getId(), relationId));
        if (cacheObject == null) {
            OmsOrder order = getPromotionActivityOrder(member.getId(), relationId);
            if (order == null) {
                return new PromotionActivityOrderResult(RESULT_NOT_FOUND, "no promotion activity record", null);
            }
            return new PromotionActivityOrderResult(RESULT_SUCCESS, "promotion activity order created", order.getId());
        }
        String cacheValue = cacheObject.toString();
        if (RESULT_WAITING_VALUE.equals(cacheValue)) {
            return new PromotionActivityOrderResult(RESULT_WAITING, "promotion activity request queued", null);
        }
        if (cacheValue.startsWith(RESULT_PREFIX_SUCCESS)) {
            return new PromotionActivityOrderResult(RESULT_SUCCESS, "promotion activity order created", Long.valueOf(cacheValue.substring(RESULT_PREFIX_SUCCESS.length())));
        }
        if (cacheValue.startsWith(RESULT_PREFIX_FAILED)) {
            return new PromotionActivityOrderResult(RESULT_FAILED, cacheValue.substring(RESULT_PREFIX_FAILED.length()), null);
        }
        return new PromotionActivityOrderResult(RESULT_NOT_FOUND, "no promotion activity record", null);
    }

    @Override
    @Transactional
    public Long createPromotionActivityOrder(PromotionActivityOrderMessage message) {
        OmsOrder existedOrder = getPromotionActivityOrder(message.getMemberId(), message.getRelationId());
        if (existedOrder != null) {
            cacheSuccessResult(message.getMemberId(), message.getRelationId(), existedOrder.getId());
            return existedOrder.getId();
        }
        SmsFlashPromotionProductRelation relation = relationMapper.selectByPrimaryKey(message.getRelationId());
        PmsProduct product = relation == null ? null : productMapper.selectByPrimaryKey(relation.getProductId());
        PmsSkuStock skuStock = skuStockMapper.selectByPrimaryKey(message.getProductSkuId());
        UmsMemberReceiveAddress address = memberReceiveAddressMapper.selectByPrimaryKey(message.getMemberReceiveAddressId());
        if (relation == null || product == null || skuStock == null || address == null) {
            compensateActivityStock(message.getMemberId(), message.getRelationId(), message.getQuantity(), "promotion activity order payload is incomplete");
            throw new ApiException("promotion activity order payload is incomplete");
        }
        if (!product.getId().equals(skuStock.getProductId())) {
            compensateActivityStock(message.getMemberId(), message.getRelationId(), message.getQuantity(), "promotion activity sku does not match product");
            throw new ApiException("promotion activity sku does not match product");
        }
        int availableStock = (skuStock.getStock() == null ? 0 : skuStock.getStock()) - (skuStock.getLockStock() == null ? 0 : skuStock.getLockStock());
        if (availableStock < message.getQuantity()) {
            compensateActivityStock(message.getMemberId(), message.getRelationId(), message.getQuantity(), "database stock not enough");
            throw new ApiException("database stock not enough");
        }
        skuStock.setLockStock((skuStock.getLockStock() == null ? 0 : skuStock.getLockStock()) + message.getQuantity());
        skuStockMapper.updateByPrimaryKeySelective(skuStock);

        BigDecimal activityPrice = relation.getFlashPromotionPrice();
        BigDecimal totalAmount = activityPrice.multiply(BigDecimal.valueOf(message.getQuantity())).setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal originPrice = skuStock.getPrice() == null ? activityPrice : skuStock.getPrice();
        BigDecimal promotionAmount = originPrice.subtract(activityPrice).max(BigDecimal.ZERO)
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
        order.setPromotionInfo(PromotionActivityCacheKey.orderMark(message.getRelationId()));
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
        order.setNote("promotion activity order");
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
        orderItem.setProductPrice(activityPrice);
        orderItem.setProductQuantity(message.getQuantity());
        orderItem.setProductSkuId(skuStock.getId());
        orderItem.setProductSkuCode(skuStock.getSkuCode());
        orderItem.setProductCategoryId(product.getProductCategoryId());
        orderItem.setPromotionName("promotionActivity:" + message.getRelationId());
        orderItem.setPromotionAmount(originPrice.subtract(activityPrice).max(BigDecimal.ZERO));
        orderItem.setCouponAmount(BigDecimal.ZERO);
        orderItem.setIntegrationAmount(BigDecimal.ZERO);
        orderItem.setRealAmount(activityPrice);
        orderItem.setGiftIntegration(0);
        orderItem.setGiftGrowth(0);
        orderItem.setProductAttr(skuStock.getSpData());
        orderItemMapper.insert(orderItem);

        sendDelayMessageCancelOrder(order.getId());
        cacheSuccessResult(message.getMemberId(), message.getRelationId(), order.getId());
        return order.getId();
    }

    @Override
    public void cancelPromotionActivityOrder(OmsOrder order) {
        if (order == null || order.getOrderType() == null || order.getOrderType() != 1) {
            return;
        }
        Long relationId = PromotionActivityCacheKey.parseRelationId(order.getPromotionInfo());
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
        compensateActivityStock(order.getMemberId(), relationId, quantity, "promotion activity order closed");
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

    private OmsOrder getPromotionActivityOrder(Long memberId, Long relationId) {
        OmsOrderExample example = new OmsOrderExample();
        example.createCriteria()
                .andMemberIdEqualTo(memberId)
                .andOrderTypeEqualTo(1)
                .andPromotionInfoEqualTo(PromotionActivityCacheKey.orderMark(relationId))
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

    private Integer getOrLoadActivityStock(Long relationId, Integer relationStock) {
        Integer safeStock = relationStock == null ? 0 : relationStock;
        Object cacheValue = redisService.get(PromotionActivityCacheKey.stockKey(relationId));
        if (cacheValue == null) {
            redisService.set(PromotionActivityCacheKey.stockKey(relationId), safeStock);
            return safeStock;
        }
        return Integer.parseInt(cacheValue.toString());
    }

    private Long executeLua(Long memberId, Long relationId, Integer quantity) {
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
                List.of(PromotionActivityCacheKey.stockKey(relationId), PromotionActivityCacheKey.userKey(memberId, relationId)),
                quantity,
                "LOCKED",
                USER_LOCK_EXPIRE_SECONDS
        );
    }

    private void cacheSuccessResult(Long memberId, Long relationId, Long orderId) {
        redisService.set(PromotionActivityCacheKey.resultKey(memberId, relationId), RESULT_PREFIX_SUCCESS + orderId, USER_LOCK_EXPIRE_SECONDS);
    }

    private void compensateActivityStock(Long memberId, Long relationId, Integer quantity, String reason) {
        if (quantity != null && quantity > 0) {
            redisService.incr(PromotionActivityCacheKey.stockKey(relationId), quantity);
        }
        redisService.del(PromotionActivityCacheKey.userKey(memberId, relationId));
        redisService.set(PromotionActivityCacheKey.resultKey(memberId, relationId), RESULT_PREFIX_FAILED + reason, USER_LOCK_EXPIRE_SECONDS);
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
