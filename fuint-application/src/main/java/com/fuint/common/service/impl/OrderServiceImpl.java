package com.fuint.common.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fuint.common.Constants;
import com.fuint.common.dto.coupon.CouponDto;
import com.fuint.common.dto.coupon.UserCouponDto;
import com.fuint.common.dto.goods.GoodsSpecValueDto;
import com.fuint.common.dto.member.UserInfo;
import com.fuint.common.dto.order.*;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.*;
import com.fuint.common.param.OrderListParam;
import com.fuint.common.param.RechargeParam;
import com.fuint.common.param.SettlementParam;
import com.fuint.common.service.*;
import com.fuint.common.util.CommonUtil;
import com.fuint.common.util.DateUtil;
import com.fuint.common.util.SeqUtil;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.annoation.OperationServiceLog;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.mapper.*;
import com.fuint.repository.model.*;
import com.fuint.utils.PropertiesUtil;
import com.fuint.utils.StringUtil;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import weixin.popular.util.JsonUtil;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单接口实现类
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Service
@AllArgsConstructor(onConstructor_= {@Lazy})
public class OrderServiceImpl extends ServiceImpl<MtOrderMapper, MtOrder> implements OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderServiceImpl.class);

    private MtOrderMapper mtOrderMapper;

    private MtGoodsMapper mtGoodsMapper;

    private MtOrderGoodsMapper mtOrderGoodsMapper;

    private MtCartMapper mtCartMapper;

    private MtOrderAddressMapper mtOrderAddressMapper;

    private MtConfirmLogMapper mtConfirmLogMapper;

    private MtUserCouponMapper mtUserCouponMapper;

    private MtGoodsSkuMapper mtGoodsSkuMapper;

    private MtRegionMapper mtRegionMapper;

    private MtUserGradeMapper mtUserGradeMapper;

    private MtCouponGoodsMapper mtCouponGoodsMapper;

    /**
     * 系统设置服务接口
     * */
    private SettingService settingService;

    /**
     * 卡券服务接口
     * */
    private CouponService couponService;

    /**
     * 会员卡券服务接口
     * */
    private UserCouponService userCouponService;

    /**
     * 收货地址服务接口
     * */
    private AddressService addressService;

    /**
     * 会员服务接口
     * */
    private MemberService memberService;

    private LotteryService lotteryService;

    /**
     * 积分服务接口
     * */
    private PointService pointService;

    /**
     * 分佣记录服务接口（推荐奖励）
     * */
    private CommissionLogService commissionLogService;

    /**
     * 购物车服务接口
     * */
    private CartService cartService;

    /**
     * 商品服务接口
     * */
    private GoodsService goodsService;

    /**
     * 店铺服务接口
     * */
    private StoreService storeService;

    /**
     * 会员等级服务接口
     * */
    private UserGradeService userGradeService;

    /**
     * 售后服务接口
     * */
    private RefundService refundService;

    /**
     * 余额服务接口
     * */
    private BalanceService balanceService;

    /**
     * 微信相关服务接口
     * */
    private WeixinService weixinService;

    /**
     * 支付宝服务接口
     * */
    private AlipayService alipayService;

    /**
     * 短信发送服务接口
     * */
    private SendSmsService sendSmsService;

    /**
     * 开卡赠礼服务接口
     * */
    private OpenGiftService openGiftService;

    /**
     * 商户服务接口
     * */
    private MerchantService merchantService;

    /**
     * 店铺员工服务接口
     * */
    private StaffService staffService;

    /**
     * 订单支付单服务接口
     * */
    private OrderPayService orderPayService;

    /**
     * 支付服务接口
     * */
    private PaymentService paymentService;

    /**
     * 云打印服务接口
     * */
    private PrinterService printerService;

    /**
     * 商品分类服务接口
     */
    private StockService stockService;

    /**
     * 预约单服务接口
     */
    private BookItemService bookItemService;

    /**
     * 获取用户订单列表
     * @param  orderListParam
     * @throws BusinessCheckException
     * @return
     * */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaginationResponse getUserOrderList(OrderListParam orderListParam) {
        Integer page = orderListParam.getPage() == null ? Constants.PAGE_NUMBER : orderListParam.getPage();
        Integer pageSize = orderListParam.getPageSize() == null ? Constants.PAGE_SIZE : orderListParam.getPageSize();
        Integer userId = orderListParam.getUserId() == null ? 0 : orderListParam.getUserId();
        Integer merchantId = orderListParam.getMerchantId() == null ? 0 : orderListParam.getMerchantId();
        Integer storeId = orderListParam.getStoreId() == null ? 0 : orderListParam.getStoreId();
        String status =  orderListParam.getStatus() == null ? "": orderListParam.getStatus();
        String payStatus =  orderListParam.getPayStatus() == null ? "": orderListParam.getPayStatus();
        String settleStatus = orderListParam.getSettleStatus() == null ? "": orderListParam.getSettleStatus();
        String dataType = orderListParam.getDataType() == null ? "": orderListParam.getDataType();
        String type = orderListParam.getType() == null ? "": orderListParam.getType();
        String orderSn = orderListParam.getOrderSn() == null ? "": orderListParam.getOrderSn();
        String mobile = orderListParam.getMobile() == null ? "": orderListParam.getMobile();
        String orderMode = orderListParam.getOrderMode() == null ? "" : orderListParam.getOrderMode();
        String staffId = orderListParam.getStaffId() == null ? "" : orderListParam.getStaffId();
        String couponId = orderListParam.getCouponId() == null ? "" : orderListParam.getCouponId();
        String storeIds = orderListParam.getStoreIds() == null ? "" : orderListParam.getStoreIds();
        String startTime = orderListParam.getStartTime() == null ? "" : orderListParam.getStartTime();
        String endTime = orderListParam.getEndTime() == null ? "" : orderListParam.getEndTime();
        String keyword = orderListParam.getKeyword() == null ? "" : orderListParam.getKeyword();
        String confirmStatus = orderListParam.getConfirmStatus() == null ? "" : orderListParam.getConfirmStatus();
        List<String> payType = orderListParam.getPayType();

        LambdaQueryWrapper<MtOrder> lambdaQueryWrapper = Wrappers.lambdaQuery();
        lambdaQueryWrapper.ne(MtOrder::getStatus, OrderStatusEnum.DELETED.getKey());

        if (dataType.equals("toPay")) {
            status = OrderStatusEnum.CREATED.getKey(); // 待支付
        } else if (dataType.equals("paid")) {
            status = "";
            payStatus = PayStatusEnum.SUCCESS.getKey(); // 已支付
        } else if(dataType.equals("cancel")) {
            status = OrderStatusEnum.CANCEL.getKey();  // 已取消
        } else if (dataType.equals("todo")) {
            // 待核销
            payStatus = PayStatusEnum.SUCCESS.getKey();
            lambdaQueryWrapper.eq(MtOrder::getConfirmStatus, YesOrNoEnum.NO.getKey());
            lambdaQueryWrapper.in(MtOrder::getType, OrderTypeEnum.GOODS.getKey(), OrderTypeEnum.EXCHANGE.getKey());
            lambdaQueryWrapper.eq(MtOrder::getOrderMode, OrderModeEnum.ONESELF.getKey());
        } else if (dataType.equals("confirm")) {
            // 已核销
            payStatus = PayStatusEnum.SUCCESS.getKey();
            lambdaQueryWrapper.in(MtOrder::getType, OrderTypeEnum.GOODS.getKey(), OrderTypeEnum.EXCHANGE.getKey());
            lambdaQueryWrapper.eq(MtOrder::getConfirmStatus, YesOrNoEnum.YES.getKey());
            lambdaQueryWrapper.eq(MtOrder::getOrderMode, OrderModeEnum.ONESELF.getKey());
        } else if (dataType.equals("unShipped")) {
            // 待发货
            payStatus = PayStatusEnum.SUCCESS.getKey();
            lambdaQueryWrapper.eq(MtOrder::getType, OrderTypeEnum.GOODS.getKey());
            lambdaQueryWrapper.eq(MtOrder::getStatus, OrderStatusEnum.DELIVERY.getKey());
            lambdaQueryWrapper.eq(MtOrder::getOrderMode, OrderModeEnum.EXPRESS.getKey());
        } else if (dataType.equals("received")) {
            // 已收货
            payStatus = PayStatusEnum.SUCCESS.getKey();
            lambdaQueryWrapper.eq(MtOrder::getType, OrderTypeEnum.GOODS.getKey());
            lambdaQueryWrapper.eq(MtOrder::getStatus, OrderStatusEnum.RECEIVED.getKey());
            lambdaQueryWrapper.eq(MtOrder::getOrderMode, OrderModeEnum.EXPRESS.getKey());
        } else if (dataType.equals("shipped")) {
            // 已发货
            payStatus = PayStatusEnum.SUCCESS.getKey();
            lambdaQueryWrapper.eq(MtOrder::getType, OrderTypeEnum.GOODS.getKey());
            lambdaQueryWrapper.eq(MtOrder::getStatus, OrderStatusEnum.DELIVERED.getKey());
            lambdaQueryWrapper.eq(MtOrder::getOrderMode, OrderModeEnum.EXPRESS.getKey());
        } else if (dataType.equals("completed")) {
            // 已完成
            payStatus = PayStatusEnum.SUCCESS.getKey();
            lambdaQueryWrapper.eq(MtOrder::getStatus, OrderStatusEnum.COMPLETE.getKey());
        } else if (dataType.equals("comment")) {
            // 待评价：已完成订单中存在未评价的商品
            status = OrderStatusEnum.COMPLETE.getKey();
            payStatus = PayStatusEnum.SUCCESS.getKey();
            lambdaQueryWrapper.exists("SELECT 1 FROM mt_order_goods og " +
                    "LEFT JOIN mt_goods_comment c ON c.ORDER_GOODS_ID = og.ID AND (c.STATUS IS NULL OR c.STATUS <> 'D') " +
                    "WHERE og.ORDER_ID = mt_order.ID AND (og.STATUS IS NULL OR og.STATUS <> 'D') AND c.ID IS NULL");
        }

        if (StringUtil.isNotEmpty(orderSn)) {
            lambdaQueryWrapper.eq(MtOrder::getOrderSn, orderSn);
        }
        if (StringUtil.isNotEmpty(status)) {
            lambdaQueryWrapper.eq(MtOrder::getStatus, status);
        }
        if (StringUtil.isNotEmpty(payStatus)) {
            lambdaQueryWrapper.eq(MtOrder::getPayStatus, payStatus);
        }
        if (StringUtil.isNotEmpty(settleStatus)) {
            lambdaQueryWrapper.eq(MtOrder::getSettleStatus, settleStatus);
        }
        if (StringUtil.isNotEmpty(keyword)) {
            MtUser userInfo = memberService.queryMemberByMobile(merchantId, keyword);
            if (userInfo != null) {
                lambdaQueryWrapper.and(wq -> wq
                        .like(MtOrder::getOrderSn, keyword)
                        .or()
                        .eq(MtOrder::getUserId, userInfo.getId().toString()));
            } else {
                lambdaQueryWrapper.like(MtOrder::getOrderSn, keyword);
            }
        }
        if (StringUtil.isNotEmpty(mobile)) {
            MtUser userInfo = memberService.queryMemberByMobile(merchantId, mobile);
            if (userInfo != null) {
                userId = userInfo.getId();
            }
        }
        if (userId != null && userId > 0) {
            lambdaQueryWrapper.eq(MtOrder::getUserId, userId);
        }
        if (merchantId != null && merchantId > 0) {
            lambdaQueryWrapper.eq(MtOrder::getMerchantId, merchantId);
        }
        if (storeId != null && storeId > 0) {
            lambdaQueryWrapper.eq(MtOrder::getStoreId, storeId);
        }
        if (StringUtil.isNotEmpty(staffId)) {
            lambdaQueryWrapper.eq(MtOrder::getStaffId, staffId);
        }
        if (StringUtil.isNotEmpty(type)) {
            lambdaQueryWrapper.eq(MtOrder::getType, type);
        }
        if (StringUtil.isNotEmpty(orderMode)) {
            lambdaQueryWrapper.eq(MtOrder::getOrderMode, orderMode);
        }
        if (StringUtils.isNotBlank(couponId)) {
            lambdaQueryWrapper.eq(MtOrder::getCouponId, couponId);
        }
        if (StringUtils.isNotBlank(storeIds)) {
            List<String> idList = Arrays.asList(storeIds.split(","));
            if (idList.size() > 0) {
                lambdaQueryWrapper.in(MtOrder::getStoreId, idList);
            }
        }
        if (StringUtil.isNotEmpty(startTime)) {
            lambdaQueryWrapper.ge(MtOrder::getCreateTime, startTime);
        }
        if (StringUtil.isNotEmpty(endTime)) {
            lambdaQueryWrapper.le(MtOrder::getCreateTime, endTime);
        }
        if (payType != null && payType.size() > 0) {
            lambdaQueryWrapper.in(MtOrder::getPayType, payType);
        }
        if (StringUtil.isNotEmpty(confirmStatus)) {
            lambdaQueryWrapper.eq(MtOrder::getConfirmStatus, confirmStatus);
            lambdaQueryWrapper.eq(MtOrder::getPayStatus, PayStatusEnum.SUCCESS.getKey());
            lambdaQueryWrapper.eq(MtOrder::getType, OrderTypeEnum.GOODS.getKey());
        }
        lambdaQueryWrapper.orderByDesc(MtOrder::getId);
        Page<MtOrder> pageHelper = PageHelper.startPage(page, pageSize);
        List<MtOrder> orderList = mtOrderMapper.selectList(lambdaQueryWrapper);

        List<UserOrderDto> dataList = new ArrayList<>();
        if (orderList.size() > 0) {
            for (MtOrder order : orderList) {
                 UserOrderDto dto = getOrderDetail(order,false, false);
                 dataList.add(dto);
            }
        }

        PageRequest pageRequest = PageRequest.of(page, pageSize);
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<UserOrderDto> paginationResponse = new PaginationResponse(pageImpl, UserOrderDto.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);

        return paginationResponse;
    }

    /**
     * 保存订单信息
     *
     * @param  orderDto 订单参数
     * @throws BusinessCheckException
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "提交订单信息")
    public MtOrder saveOrder(OrderDto orderDto) throws BusinessCheckException {
        logger.info("orderService.saveOrder orderDto = {}", JsonUtil.toJSONString(orderDto));
        MtOrder mtOrder;
        if (null != orderDto.getId() && orderDto.getId() > 0) {
            mtOrder = mtOrderMapper.selectById(orderDto.getId());
        } else {
            mtOrder = new MtOrder();
        }

        // 检查店铺是否已被禁用
        if (orderDto.getStoreId() != null && orderDto.getStoreId() > 0) {
            MtStore storeInfo = storeService.queryStoreById(orderDto.getStoreId());
            if (storeInfo != null) {
                if (!storeInfo.getStatus().equals(StatusEnum.ENABLED.getKey())) {
                    orderDto.setStoreId(0);
                }
            }
        }

        String orderSn;
        if (orderDto.getId() == null || orderDto.getId() < 1) {
            orderSn = CommonUtil.createOrderSN(orderDto.getUserId() + "");
            mtOrder.setOrderSn(orderSn);
        } else {
            orderSn = mtOrder.getOrderSn();
        }

        mtOrder.setUserId(orderDto.getUserId());
        mtOrder.setMerchantId(orderDto.getMerchantId());
        mtOrder.setStoreId(orderDto.getStoreId());
        mtOrder.setCouponId(orderDto.getCouponId());
        mtOrder.setParam(orderDto.getParam());
        mtOrder.setRemark(orderDto.getRemark());
        if (orderDto.getStatus() != null) {
            mtOrder.setStatus(orderDto.getStatus());
        } else {
            mtOrder.setStatus(OrderStatusEnum.CREATED.getKey());
        }
        mtOrder.setType(orderDto.getType());
        mtOrder.setAmount(orderDto.getAmount());
        mtOrder.setPayAmount(orderDto.getPayAmount());
        mtOrder.setDiscount(orderDto.getDiscount());
        if (orderDto.getPayStatus() != null) {
            mtOrder.setPayStatus(orderDto.getPayStatus());
        } else {
            mtOrder.setPayStatus(PayStatusEnum.WAIT.getKey());
        }
        mtOrder.setPlatform(orderDto.getPlatform());
        mtOrder.setPointAmount(orderDto.getPointAmount());
        mtOrder.setUsePoint(orderDto.getUsePoint());
        mtOrder.setOrderMode(orderDto.getOrderMode());
        mtOrder.setPayType(orderDto.getPayType());
        mtOrder.setOperator(orderDto.getOperator());
        mtOrder.setStaffId(orderDto.getStaffId());
        mtOrder.setIsVisitor(orderDto.getIsVisitor());
        mtOrder.setUpdateTime(new Date());
        mtOrder.setDeliveryFee(orderDto.getDeliveryFee() == null ? new BigDecimal(0) : orderDto.getDeliveryFee());
        mtOrder.setSettleStatus(SettleStatusEnum.WAIT.getKey());
        mtOrder.setConfirmStatus(YesOrNoEnum.NO.getKey());

        if (mtOrder.getId() == null || mtOrder.getId() <= 0) {
            mtOrder.setCreateTime(new Date());
        }
        if (orderDto.getPlatform() == null) {
            orderDto.setPlatform("");
        }
        // 核销码
        if (mtOrder.getVerifyCode() == null && !orderDto.getPlatform().equals(PlatformTypeEnum.PC.getCode())) {
            mtOrder.setVerifyCode(SeqUtil.getRandomNumber(4));
        } else {
            mtOrder.setVerifyCode("");
            if (mtOrder.getPayStatus().equals(PayStatusEnum.SUCCESS.getKey())) {
                mtOrder.setConfirmStatus(YesOrNoEnum.YES.getKey());
            }
        }

        // 首先生成订单
        mtOrderMapper.insert(mtOrder);
        MtOrder orderInfo = mtOrderMapper.selectById(mtOrder.getId());
        mtOrder.setId(orderInfo.getId());

        // 会员相关信息
        MtUser userInfo = memberService.queryMemberById(orderDto.getUserId());
        MtUserGrade userGrade = userGradeService.queryUserGradeById(orderDto.getMerchantId(), userInfo.getGradeId() != null ? userInfo.getGradeId() : 1, orderDto.getUserId());
        BigDecimal percent = new BigDecimal("0");
        if (userGrade != null && userGrade.getDiscount() != null && userGrade.getDiscount() > 0 && !userInfo.getIsStaff().equals(YesOrNoEnum.YES.getKey())) {
            // 会员折扣
            percent = new BigDecimal(userGrade.getDiscount()).divide(new BigDecimal("10"), BigDecimal.ROUND_CEILING, 4);
            if (percent.compareTo(new BigDecimal("0")) <= 0) {
                percent = new BigDecimal("1");
            }
        }

        // 如果没有指定店铺，则读取默认的店铺
        if (orderDto.getStoreId() == null || orderDto.getStoreId() <= 0) {
            Map<String, Object> params = new HashMap<>();
            params.put("status", StatusEnum.ENABLED.getKey());
            params.put("is_default", YesOrNoEnum.YES.getKey());
            List<MtStore> storeList = storeService.queryStoresByParams(params);
            if (storeList.size() > 0) {
                mtOrder.setStoreId(storeList.get(0).getId());
            } else {
                mtOrder.setStoreId(0);
            }
        }

        mtOrder.setUpdateTime(new Date());
        if (mtOrder.getCreateTime() == null) {
            mtOrder.setCreateTime(new Date());
        }

        // 计算商品订单总金额（积分兑换订单同样需要取商品/购物车数据）
        List<MtCart> cartList = new ArrayList<>();
        Map<String, Object> cartData = new HashMap<>();
        if (orderDto.getType().equals(OrderTypeEnum.GOODS.getKey()) || orderDto.getType().equals(OrderTypeEnum.EXCHANGE.getKey())) {
            if (StringUtil.isNotEmpty(orderDto.getCartIds())) {
                Map<String, Object> param = new HashMap<>();
                param.put("status", StatusEnum.ENABLED.getKey());
                param.put("ids", orderDto.getCartIds());
                cartList = cartService.queryCartListByParams(param);
                if (cartList.size() < 1) {
                    throw new BusinessCheckException("生成订单失败，请稍后重试");
                }
            } else {
                if (orderDto.getGoodsId() == null || orderDto.getGoodsId() <= 0) {
                    throw new BusinessCheckException("生成订单失败，请稍后重试");
                }
                // 直接购买
                MtCart mtCart = new MtCart();
                mtCart.setGoodsId(orderDto.getGoodsId());
                mtCart.setSkuId(orderDto.getSkuId());
                mtCart.setNum(orderDto.getBuyNum());
                mtCart.setId(0);
                mtCart.setUserId(orderDto.getUserId());
                mtCart.setStatus(StatusEnum.ENABLED.getKey());
                cartList.add(mtCart);
            }

            // 校验会员等级购买限制
            if (!userInfo.getIsStaff().equals(YesOrNoEnum.YES.getKey()) && !orderDto.getIsVisitor().equals(YesOrNoEnum.YES.getKey())) {
                for (MtCart cart : cartList) {
                    MtGoods goods = mtGoodsMapper.selectById(cart.getGoodsId());
                    if (goods != null && StringUtil.isNotEmpty(goods.getGradeIds())) {
                        boolean gradeAllowed = false;
                        String[] restrictIds = goods.getGradeIds().split(",");
                        Integer gradeId = userInfo.getGradeId();
                        if (gradeId == null) {
                            MtUserGrade initGrade = userGradeService.getInitUserGrade(orderDto.getMerchantId());
                            gradeId = (initGrade != null) ? initGrade.getId() : null;
                        }
                        if (gradeId != null) {
                            for (String id : restrictIds) {
                                if (StringUtil.isNotEmpty(id.trim()) && id.trim().equals(gradeId.toString())) {
                                    gradeAllowed = true;
                                    break;
                                }
                            }
                        }
                        if (!gradeAllowed) {
                            StringBuilder gradeNames = new StringBuilder();
                            for (String id : restrictIds) {
                                if (StringUtil.isNotEmpty(id.trim())) {
                                    MtUserGrade grade = userGradeService.queryUserGradeById(orderDto.getMerchantId(), Integer.parseInt(id.trim()), null);
                                    if (grade != null) {
                                        if (gradeNames.length() > 0) {
                                            gradeNames.append("、");
                                        }
                                        gradeNames.append(grade.getName());
                                    }
                                }
                            }
                            throw new BusinessCheckException(goods.getName() + "是" + (gradeNames.length() > 0 ? gradeNames.toString() : "指定等级") + "会员专属");
                        }
                    }
                }
            }

            boolean isUsePoint = orderDto.getUsePoint() > 0 ? true : false;
            // 游客订单按原价计价（订单归属不变）
            Integer calcUserId = YesOrNoEnum.YES.getKey().equals(orderDto.getIsVisitor()) ? 0 : orderDto.getUserId();
            cartData = calculateCartGoods(orderInfo.getMerchantId(), calcUserId, cartList, orderDto.getCouponId(), isUsePoint, orderDto.getPlatform(), orderInfo.getOrderMode(), orderDto.getCouponIds());

            mtOrder.setAmount(new BigDecimal(cartData.get("totalPrice").toString()));
            mtOrder.setUsePoint(Integer.parseInt(cartData.get("usePoint").toString()));
            mtOrder.setDiscount(new BigDecimal(cartData.get("couponAmount").toString()));

            // 实付金额（先加上配送费，会员折扣在后面统一处理）
            BigDecimal payAmount = mtOrder.getAmount().subtract(mtOrder.getPointAmount()).subtract(mtOrder.getDiscount()).add(mtOrder.getDeliveryFee());
            if (payAmount.compareTo(new BigDecimal("0")) > 0) {
                mtOrder.setPayAmount(payAmount);
            } else {
                mtOrder.setPayAmount(new BigDecimal("0"));
            }

            // 购物使用了卡券（支持多卡叠加）
            List<Integer> useCouponIds = parseCouponIds(orderDto.getCouponIds(), orderDto.getCouponId());
            Map<Integer, MtUserCoupon> useUserCouponMap = cartData.get("useUserCouponMap") != null
                    ? (Map<Integer, MtUserCoupon>) cartData.get("useUserCouponMap") : new HashMap<>();
            if (!useCouponIds.isEmpty()) {
                // 保存第一张卡券ID到订单（兼容旧版）
                mtOrder.setCouponId(useCouponIds.get(0));

                // 检查适用商品
                for (Integer cid : useCouponIds) {
                    MtUserCoupon userCoupon = mtUserCouponMapper.selectById(cid);
                    if (userCoupon != null) {
                        MtCoupon couponInfo = couponService.queryCouponById(userCoupon.getCouponId());
                        if (couponInfo.getApplyGoods() != null && couponInfo.getApplyGoods().equals(ApplyGoodsEnum.PARK_GOODS.getKey())) {
                            List<MtCouponGoods> couponGoodsList = mtCouponGoodsMapper.getCouponGoods(couponInfo.getId());
                            if (couponGoodsList != null && couponGoodsList.size() > 0 && cartList.size() > 0) {
                                List<Integer> applyGoodsIds = new ArrayList<>();
                                List<Integer> goodsIds = new ArrayList<>();
                                for (MtCouponGoods mtCouponGoods : couponGoodsList) {
                                    applyGoodsIds.add(mtCouponGoods.getGoodsId());
                                }
                                for (MtCart mtCart : cartList) {
                                    goodsIds.add(mtCart.getGoodsId());
                                }
                                List<Integer> intersection = applyGoodsIds.stream()
                                        .filter(goodsIds::contains)
                                        .collect(Collectors.toList());
                                if (intersection.size() == 0) {
                                    throw new BusinessCheckException("卡券\"" + couponInfo.getName() + "\"不适用于购买的商品列表");
                                }
                            }
                        }
                    }
                }
                updateOrder(mtOrder);

                // 依次核销多张卡券
                BigDecimal totalCouponAmount = new BigDecimal(cartData.get("couponAmount").toString());
                BigDecimal remainingDiscount = totalCouponAmount;
                BigDecimal totalDeducted = new BigDecimal("0");
                boolean allSuccess = true;

                for (Integer cid : useCouponIds) {
                    if (remainingDiscount.compareTo(BigDecimal.ZERO) <= 0) break;
                    MtUserCoupon userCouponInfo = useUserCouponMap.get(cid);
                    if (userCouponInfo == null) {
                        userCouponInfo = mtUserCouponMapper.selectById(cid);
                    }
                    if (userCouponInfo != null && userCouponInfo.getBalance().compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal deductAmount = remainingDiscount.min(userCouponInfo.getBalance());
                        String useCode = couponService.useCoupon(cid, mtOrder.getUserId(), mtOrder.getStoreId(), mtOrder.getId(), deductAmount, "购物使用卡券", orderDto.getOperator());
                        if (StringUtil.isNotEmpty(useCode)) {
                            totalDeducted = totalDeducted.add(deductAmount);
                            remainingDiscount = remainingDiscount.subtract(deductAmount);
                        } else {
                            allSuccess = false;
                            break;
                        }
                    }
                }

                // 卡券使用失败则清除折扣
                if (!allSuccess) {
                    mtOrder.setDiscount(new BigDecimal("0"));
                    mtOrder.setCouponId(0);
                }
            }
        }

        // 会员付款类订单
        if (orderDto.getType().equals(OrderTypeEnum.PAYMENT.getKey())) {
            if (userInfo != null && userInfo.getGradeId() != null && orderDto.getIsVisitor().equals(YesOrNoEnum.NO.getKey())) {
                if (percent.compareTo(new BigDecimal("0")) > 0 && !userInfo.getIsStaff().equals(YesOrNoEnum.YES.getKey())) {
                    // 会员折扣
                    BigDecimal payAmountDiscount = mtOrder.getAmount().multiply(percent);
                    if (payAmountDiscount.compareTo(new BigDecimal("0")) > 0) {
                        mtOrder.setDiscount(mtOrder.getDiscount().add(mtOrder.getAmount().subtract(payAmountDiscount)));
                        mtOrder.setPayAmount(payAmountDiscount);
                    } else {
                        mtOrder.setPayAmount(new BigDecimal("0"));
                    }
                }
            }
        }

        // 再次更新订单
        try {
             orderInfo = updateOrder(mtOrder);
        } catch (Exception e) {
             logger.error("OrderService 生成订单失败...");
             throw new BusinessCheckException("生成订单失败，请稍后重试");
        }

        // 扣减积分
        if (orderDto.getUsePoint() != null && orderDto.getUsePoint() > 0) {
            try {
                MtPoint reqPointDto = new MtPoint();
                reqPointDto.setUserId(orderDto.getUserId());
                reqPointDto.setAmount(-orderDto.getUsePoint());
                reqPointDto.setOrderSn(orderSn);
                reqPointDto.setDescription("支付扣除" + orderDto.getUsePoint() + "积分");
                reqPointDto.setOperator("");
                pointService.addPoint(reqPointDto);
            } catch (BusinessCheckException e) {
                logger.error("OrderService 扣减积分失败...{}", e.getMessage());
                throw new BusinessCheckException("扣减积分失败，请稍后重试");
            }
        }

        // 如果是商品订单或积分兑换订单，生成订单商品
        if ((orderDto.getType().equals(OrderTypeEnum.GOODS.getKey()) || orderDto.getType().equals(OrderTypeEnum.EXCHANGE.getKey())) && cartList.size() > 0) {
            Object listObject = cartData.get("list");
            List<ResCartDto> lists =(ArrayList<ResCartDto>)listObject;
            BigDecimal memberDiscount = new BigDecimal("0");
            for (ResCartDto cart : lists) {
                 MtOrderGoods orderGoods = new MtOrderGoods();
                 orderGoods.setOrderId(orderInfo.getId());
                 orderGoods.setGoodsId(cart.getGoodsId());
                 orderGoods.setSkuId(cart.getSkuId());
                 orderGoods.setNum(cart.getNum());
                 // 计算会员折扣
                 BigDecimal price = cart.getGoodsInfo().getPrice();
                 // 已按基础会员价计价的商品，行价已含等级折扣，不再叠加原价折扣
                 BigDecimal cartMemberPrice = cart.getGoodsInfo().getMemberPrice();
                 boolean usedMemberPrice = cartMemberPrice != null && cartMemberPrice.compareTo(new BigDecimal("0")) > 0;
                 boolean isDiscount = cart.getGoodsInfo().getIsMemberDiscount().equals(YesOrNoEnum.YES.getKey()) ? true : false;
                 if (percent.compareTo(new BigDecimal("0")) > 0 && isDiscount && !usedMemberPrice) {
                     orderGoods.setPrice(price.multiply(percent));
                     BigDecimal discount = price.subtract(price.multiply(percent)).multiply(new BigDecimal(cart.getNum()));
                     orderGoods.setDiscount(discount);
                     memberDiscount = memberDiscount.add(discount);
                 } else {
                     orderGoods.setPrice(price);
                     orderGoods.setDiscount(new BigDecimal("0"));
                 }
                 orderGoods.setStatus(StatusEnum.ENABLED.getKey());
                 orderGoods.setCreateTime(new Date());
                 orderGoods.setUpdateTime(new Date());
                 mtOrderGoodsMapper.insert(orderGoods);
                 // 扣减库存（原子操作：stock >= num 才扣减，防止并发超卖）
                 MtGoods goodsInfo = mtGoodsMapper.selectById(cart.getGoodsId());
                 if (YesOrNoEnum.YES.getKey().equals(goodsInfo.getIsSingleSpec())) {
                     // 单规格：原子扣减商品库存，0 行表示库存不足
                     if (mtGoodsMapper.reduceStock(cart.getGoodsId(), cart.getNum()) == 0) {
                         throw new BusinessCheckException("商品“" + goodsInfo.getName() + "”库存不足，订单提交失败");
                     }
                 } else {
                     // 多规格：原子扣减SKU库存
                     MtGoodsSku mtGoodsSku = mtGoodsSkuMapper.selectById(cart.getSkuId());
                     if (mtGoodsSku != null) {
                         if (mtGoodsSkuMapper.reduceStock(cart.getSkuId(), cart.getNum()) == 0) {
                             throw new BusinessCheckException("商品sku编码“" + mtGoodsSku.getSkuNo() +"”库存不足，订单提交失败");
                         }
                         // 同步扣减主商品冗余库存（不足时跳过，仅用于展示汇总）
                         mtGoodsMapper.reduceStock(cart.getGoodsId(), cart.getNum());
                     }
                 }
                 // 生成库存记录
                 stockService.addStockRecord(orderInfo.getMerchantId(), orderInfo.getStoreId(), cart.getGoodsId(), cart.getSkuId(), "reduce", cart.getNum(), "订单扣减库存，订单号："+orderInfo.getOrderSn());

                 // 删除购物车
                 if (cart.getId() > 0) {
                     mtCartMapper.deleteById(cart.getId());
                 }
            }

            // 会员折扣（discount字段只记录卡券折扣，不叠加会员折扣，避免doSettle时重复计算）
            if (memberDiscount.compareTo(new BigDecimal("0")) > 0 && !userInfo.getIsStaff().equals(YesOrNoEnum.YES.getKey())) {
                if (orderInfo.getPayAmount().subtract(memberDiscount).compareTo(new BigDecimal("0")) > 0) {
                    orderInfo.setPayAmount(orderInfo.getPayAmount().subtract(memberDiscount));
                } else {
                    orderInfo.setPayAmount(new BigDecimal("0"));
                }
                orderInfo.setUpdateTime(new Date());
                orderInfo = updateOrder(orderInfo);
            }

            // 需要配送的订单，生成配送地址
            if (orderDto.getOrderMode().equals(OrderModeEnum.EXPRESS.getKey())) {
                Map<String, Object> params = new HashMap<>();
                params.put("userId", orderDto.getUserId().toString());
                params.put("isDefault", YesOrNoEnum.YES.getKey());
                List<MtAddress> addressList = addressService.queryListByParams(params);
                MtAddress mtAddress;
                if (addressList.size() > 0) {
                    mtAddress = addressList.get(0);
                } else {
                    throw new BusinessCheckException("配送地址出错了，请重新选择配送地址");
                }

                // 是否超出起送范围
                MtSetting deliveryRange = settingService.querySettingByName(orderInfo.getMerchantId(), SettingTypeEnum.ORDER.getKey(), OrderSettingEnum.DELIVERY_RANGE.getKey());
                if (deliveryRange != null && StringUtil.isNotEmpty(deliveryRange.getValue()) && (Double.parseDouble(deliveryRange.getValue()) > 0)) {
                    MtStore mtStore = storeService.queryStoreById(orderInfo.getStoreId());
                    if (mtStore != null && StringUtil.isNotEmpty(mtStore.getLatitude()) && StringUtil.isNotEmpty(mtStore.getLongitude())) {
                        String address = "";
                        if (mtAddress.getProvinceId() != null && mtAddress.getProvinceId() > 0) {
                            MtRegion mtProvince = mtRegionMapper.selectById(mtAddress.getProvinceId());
                            if (mtProvince != null) {
                                address = mtProvince.getName();
                            }
                        }
                        if (mtAddress.getCityId() != null && mtAddress.getCityId() > 0) {
                            MtRegion mtCity = mtRegionMapper.selectById(mtAddress.getCityId());
                            if (mtCity != null) {
                                address = address + mtCity.getName();
                            }
                        }
                        if (mtAddress.getRegionId() != null && mtAddress.getRegionId() > 0) {
                            MtRegion mtRegion = mtRegionMapper.selectById(mtAddress.getRegionId());
                            if (mtRegion != null) {
                                address = address + mtRegion.getName();
                            }
                        }
                        address = address + mtAddress.getDetail();
                        Map<String, Object> latAndLng = storeService.getLatAndLngByAddress(address);
                        if (StringUtil.isNotEmpty(latAndLng.get("lat").toString()) && StringUtil.isNotEmpty(latAndLng.get("lng").toString())) {
                            Double distance = storeService.getDistance(mtStore.getLongitude() + "," + mtStore.getLatitude(), latAndLng.get("lng").toString() + "," + latAndLng.get("lat").toString());
                            Double limitDistance = Double.parseDouble(deliveryRange.getValue());
                            logger.info("订单地址：{},配送距离为：{}", address, distance);
                            if (distance > limitDistance) {
                                throw new BusinessCheckException("抱歉，配送距离超过了" + limitDistance + "公里，请重新选择配送地址！");
                            }
                        }
                    }
                }
                MtOrderAddress orderAddress = new MtOrderAddress();
                orderAddress.setOrderId(orderInfo.getId());
                orderAddress.setUserId(orderDto.getUserId());
                orderAddress.setName(mtAddress.getName());
                orderAddress.setMobile(mtAddress.getMobile());
                orderAddress.setCityId(mtAddress.getCityId());
                orderAddress.setProvinceId(mtAddress.getProvinceId());
                orderAddress.setRegionId(mtAddress.getRegionId());
                orderAddress.setDetail(mtAddress.getDetail());
                orderAddress.setCreateTime(new Date());
                mtOrderAddressMapper.insert(orderAddress);
            }
        }

        return orderInfo;
    }

    /**
     * 统计会员已兑换某商品的数量（积分兑换订单，排除已取消订单）
     *
     * @param userId 会员ID
     * @param goodsId 商品ID
     * @return 已兑换数量
     */
    private int queryExchangeNum(Integer userId, Integer goodsId) {
        if (userId == null || goodsId == null) {
            return 0;
        }
        LambdaQueryWrapper<MtOrder> orderWrapper = Wrappers.lambdaQuery();
        orderWrapper.eq(MtOrder::getUserId, userId);
        orderWrapper.eq(MtOrder::getType, OrderTypeEnum.EXCHANGE.getKey());
        orderWrapper.ne(MtOrder::getStatus, OrderStatusEnum.CANCEL.getKey());
        List<MtOrder> orderList = mtOrderMapper.selectList(orderWrapper);
        if (orderList == null || orderList.size() == 0) {
            return 0;
        }
        double total = 0;
        for (MtOrder mtOrder : orderList) {
            Map<String, Object> params = new HashMap<>();
            params.put("order_id", mtOrder.getId());
            List<MtOrderGoods> goodsList = mtOrderGoodsMapper.selectByMap(params);
            if (goodsList != null) {
                for (MtOrderGoods orderGoods : goodsList) {
                    if (orderGoods.getGoodsId() != null && orderGoods.getGoodsId().equals(goodsId) && orderGoods.getNum() != null) {
                        total = total + orderGoods.getNum();
                    }
                }
            }
        }
        return (int) Math.round(total);
    }

    /**
     * 订单结算
     * @param request
     * @param param 结算参数
     * @throws BusinessCheckException
     * @return
     * */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> doSettle(HttpServletRequest request, SettlementParam param) throws BusinessCheckException {
        String token = request.getHeader("Access-Token");
        String isWechat = request.getHeader("isWechat") == null ? YesOrNoEnum.NO.getKey() : request.getHeader("isWechat");
        Integer storeId = StringUtil.isEmpty(request.getHeader("storeId")) ? 0 : Integer.parseInt(request.getHeader("storeId"));
        String platform = request.getHeader("platform") == null ? "" : request.getHeader("platform");
        String merchantNo = request.getHeader("merchantNo") == null ? "" : request.getHeader("merchantNo");
        String ip = CommonUtil.getIPFromHttpRequest(request);
        String cartIds = param.getCartIds() == null ? "" : param.getCartIds();
        Integer targetId = param.getTargetId() == null ? 0 : Integer.parseInt(param.getTargetId()); // 储值卡、升级等级必填
        String selectNum = param.getSelectNum() == null ? "" : param.getSelectNum(); // 储值卡必填
        String remark = param.getRemark() == null ? "" : param.getRemark();
        String type = param.getType() == null ? "" : param.getType(); // 订单类型
        String payAmount = param.getPayAmount() == null ? "0" : StringUtil.isEmpty(param.getPayAmount()) ? "0" : param.getPayAmount(); // 支付金额
        Integer usePoint = param.getUsePoint() == null ? 0 : param.getUsePoint(); // 使用积分数量
        Integer couponId = param.getCouponId() == null ? 0 : param.getCouponId(); // 会员卡券ID
        String couponIds = param.getCouponIds(); // 多卡叠加使用的卡券ID列表
        String payType = param.getPayType() == null ? PayTypeEnum.JSAPI.getKey() : param.getPayType();
        String authCode = param.getAuthCode() == null ? "" : param.getAuthCode();
        Integer userId = param.getUserId() == null ? 0 : param.getUserId(); // 指定下单会员 eg:收银功能
        String cashierPayAmount = param.getCashierPayAmount() == null ? "" : param.getCashierPayAmount(); // 收银台实付金额
        String cashierDiscountAmount = param.getCashierDiscountAmount() == null ? "" : param.getCashierDiscountAmount(); // 收银台优惠金额
        Integer goodsId = param.getGoodsId() == null ? 0 : param.getGoodsId(); // 立即购买商品ID
        Integer skuId = param.getSkuId() == null ? 0 : param.getSkuId(); // 立即购买商品skuId
        Double buyNum = param.getBuyNum() == null ? 1.0 : param.getBuyNum(); // 立即购买商品数量
        String orderMode = StringUtil.isEmpty(param.getOrderMode()) ? OrderModeEnum.ONESELF.getKey() : param.getOrderMode(); // 订单模式(配送or自取)
        Integer orderId = param.getOrderId() == null ? null : param.getOrderId(); // 订单ID
        Integer merchantId = merchantService.getMerchantId(merchantNo);
        UserInfo loginInfo = TokenUtil.getUserInfoByToken(token);
        MtUser userInfo = null;
        if (loginInfo != null) {
            userInfo = memberService.queryMemberById(loginInfo.getId());
        }

        // 后台管理员或店员操作
        String operator = null;
        Integer staffId = 0;
        String isVisitor = YesOrNoEnum.NO.getKey();
        AccountInfo accountInfo = TokenUtil.getAccountInfoByToken(token);
        if (accountInfo != null) {
            operator = accountInfo.getAccountName();
            staffId = accountInfo.getStaffId() == null ? 0 : accountInfo.getStaffId();

            if (param.getStaffId() != null && param.getStaffId() > 0) {
                staffId = param.getStaffId();
            }

            storeId = accountInfo.getStoreId();
            merchantId = accountInfo.getMerchantId();
            if (storeId <= 0) {
                MtMerchant mtMerchant = merchantService.queryMerchantById(merchantId);
                if (mtMerchant != null) {
                    MtStore mtStore = storeService.getDefaultStore(mtMerchant.getNo());
                    if (mtStore != null) {
                        storeId = mtStore.getId();
                    }
                }
            }
            if (userId < 1) {
                isVisitor = YesOrNoEnum.YES.getKey();
            }
        }

        if (userInfo == null) {
            MtUser user = memberService.getCurrentUserInfo(request, userId, token);
            if (user != null) {
                userInfo = memberService.queryMemberById(user.getId());
            }
        } else {
            MtStaff mtStaff = staffService.queryStaffByUserId(userInfo.getId());
            if (mtStaff == null) {
                mtStaff = staffService.queryStaffByMobile(userInfo.getMobile());
            }
            if (mtStaff != null) {
                operator = mtStaff.getRealName();
            }
        }

        MtSetting config = settingService.querySettingByName(merchantId, storeId, SettingTypeEnum.ORDER.getKey(), OrderSettingEnum.IS_CLOSE.getKey());
        if (config != null && config.getValue().equals(YesOrNoEnum.TRUE.getKey())) {
            throw new BusinessCheckException("系统已关闭交易功能，请稍后再试！");
        }

        // 收银台通过手机号自动注册会员信息
        if ((userInfo == null || StringUtil.isEmpty(token))) {
            String mobile = param.getMobile() == null ? "" : param.getMobile();
            if (StringUtil.isNotEmpty(operator) && StringUtil.isNotEmpty(mobile)) {
                userInfo = memberService.queryMemberByMobile(merchantId, mobile);
                // 自动注册会员
                if (userInfo == null) {
                    userInfo = memberService.addMemberByMobile(merchantId, mobile, "0", ip);
                }
            }
        }

        if (userInfo == null) {
            if (StringUtil.isNotEmpty(operator)) {
                throw new BusinessCheckException("该管理员还未关联店铺员工");
            } else {
                throw new BusinessCheckException("请先登录");
            }
        }

        if (userId <= 0) {
            userId = userInfo.getId();
        } else {
            if (StringUtil.isNotEmpty(operator)) {
                userInfo = memberService.queryMemberById(userId);
            }
        }
        param.setUserId(userId);

        // 订单所属店铺
        if (storeId < 1) {
            if (userInfo.getStoreId() > 0) {
                storeId = userInfo.getStoreId();
            }
        }

        if (merchantId == null || merchantId <= 0) {
            throw new BusinessCheckException("系统异常，商户ID不能为空");
        }

        // 生成订单数据
        OrderDto orderDto = new OrderDto();
        orderDto.setId(orderId);
        orderDto.setRemark(remark);
        orderDto.setUserId(userId);
        orderDto.setMerchantId(merchantId);
        orderDto.setStoreId(storeId);
        orderDto.setType(type);
        orderDto.setGoodsId(goodsId);
        orderDto.setSkuId(skuId);
        orderDto.setBuyNum(buyNum);
        orderDto.setOrderMode(orderMode);
        orderDto.setOperator(operator);
        orderDto.setPayType(payType);
        orderDto.setCouponId(0);
        orderDto.setCouponIds(couponIds);
        orderDto.setStaffId(staffId);
        orderDto.setIsVisitor(isVisitor);
        orderDto.setPlatform(platform);

        MtSetting pointSetting = settingService.querySettingByName(merchantId, SettingTypeEnum.POINT.getKey(), PointSettingEnum.CAN_USE_AS_MONEY.getKey());
        // 使用积分数量
        if (pointSetting != null && pointSetting.getValue().equals(YesOrNoEnum.TRUE.getKey())) {
            orderDto.setUsePoint(usePoint);
        } else {
            orderDto.setUsePoint(0);
            usePoint = 0;
        }

        orderDto.setPointAmount(new BigDecimal("0"));
        orderDto.setDiscount(new BigDecimal("0"));
        orderDto.setPayAmount(new BigDecimal("0"));
        orderDto.setAmount(new BigDecimal("0"));
        orderDto.setCartIds(cartIds);

        // 积分兑换订单：后端按商品重算所需积分（防止前端篡改），并校验库存、积分余额与限购
        boolean isPointExchange = PayTypeEnum.POINT.getKey().equals(payType) || OrderTypeEnum.EXCHANGE.getKey().equals(type);
        if (isPointExchange) {
            MtGoods exchangeGoods = goodsService.queryGoodsById(goodsId);
            if (exchangeGoods == null || !YesOrNoEnum.YES.getKey().equals(exchangeGoods.getIsPointGoods())) {
                throw new BusinessCheckException("该商品不支持积分兑换");
            }
            Integer pointPrice = exchangeGoods.getPointPrice() == null ? 0 : exchangeGoods.getPointPrice();
            if (pointPrice <= 0) {
                throw new BusinessCheckException("该商品未设置兑换所需积分");
            }
            double num = buyNum == null || buyNum <= 0 ? 1 : buyNum;
            if (exchangeGoods.getStock() != null && exchangeGoods.getStock() < num) {
                throw new BusinessCheckException("库存不足，无法兑换");
            }
            usePoint = new BigDecimal(pointPrice).multiply(new BigDecimal(num)).intValue();
            Integer limit = exchangeGoods.getExchangeLimit() == null ? 0 : exchangeGoods.getExchangeLimit();
            if (limit > 0 && userInfo != null && userInfo.getId() != null) {
                int exchangedNum = queryExchangeNum(userInfo.getId(), goodsId);
                if ((exchangedNum + num) > limit) {
                    throw new BusinessCheckException("该商品每人限兑" + limit + "件，你已兑换" + exchangedNum + "件");
                }
            }
            if (userInfo == null || userInfo.getPoint() == null || userInfo.getPoint() < usePoint) {
                throw new BusinessCheckException("积分不足，兑换该商品需要" + usePoint + "积分");
            }
            orderDto.setType(OrderTypeEnum.EXCHANGE.getKey());
            orderDto.setPayType(PayTypeEnum.POINT.getKey());
            orderDto.setUsePoint(usePoint);
        }

        // 储值卡的订单
        if (orderDto.getType().equals(OrderTypeEnum.PRESTORE.getKey())) {
            orderDto.setCouponId(targetId);
            String orderParam = "";
            BigDecimal totalAmount = new BigDecimal(0);

            MtCoupon couponInfo = couponService.queryCouponById(targetId);
            String inRule = couponInfo.getInRule();
            String[] selectNumArr = selectNum.split(",");
            String[] ruleArr = inRule.split(",");
            for (int i = 0; i < ruleArr.length; i++) {
                String item = ruleArr[i] + "_" + (StringUtil.isNotEmpty(selectNumArr[i]) ? selectNumArr[i] : 0);
                String[] itemArr = item.split("_");
                // 预存金额
                BigDecimal price = new BigDecimal(itemArr[0]);
                // 预存数量
                BigDecimal num = new BigDecimal(selectNumArr[i]);
                BigDecimal amount = price.multiply(num);
                totalAmount = totalAmount.add(amount);
                orderParam = StringUtil.isEmpty(orderParam) ?  item : orderParam + ","+item;
            }

            orderDto.setParam(orderParam);
            orderDto.setAmount(totalAmount);
            // 预存订单应付金额 = 预存本金合计，必须写入 payAmount，
            // 否则订单 payAmount 为 0，会被判定为"无需支付"直接置为已支付
            orderDto.setPayAmount(totalAmount);
            payAmount = totalAmount.toString();
        }

        // 付款订单
        if (orderDto.getType().equals(OrderTypeEnum.PAYMENT.getKey())) {
            orderDto.setAmount(new BigDecimal(payAmount));
            orderDto.setPayAmount(new BigDecimal(payAmount));
            orderDto.setDiscount(new BigDecimal("0"));
            orderDto.setDeliveryFee(new BigDecimal("0"));
        }

        // 会员升级订单
        if (orderDto.getType().equals(OrderTypeEnum.MEMBER.getKey())) {
            orderDto.setParam(targetId.toString());
            orderDto.setCouponId(couponId);
            MtUserGrade userGrade = userGradeService.queryUserGradeById(merchantId, targetId, orderDto.getUserId());
            if (userGrade == null || !StatusEnum.ENABLED.getKey().equals(userGrade.getStatus())
                    || !UserGradeCatchTypeEnum.PAY.getKey().equals(userGrade.getCatchType())) {
                throw new BusinessCheckException("该会员等级不存在或已停用");
            }
            // 已拥有该等级（或更高等级）时不允许重复购买
            if (userInfo != null && userInfo.getGradeId() != null && userInfo.getGradeId() > 0) {
                MtUserGrade myGrade = userGradeService.queryUserGradeById(merchantId, userInfo.getGradeId(), orderDto.getUserId());
                if (myGrade != null && myGrade.getGrade() != null && userGrade.getGrade() != null
                        && userGrade.getGrade() <= myGrade.getGrade()) {
                    throw new BusinessCheckException("您已是" + myGrade.getName() + "，无需重复购买该会员等级");
                }
            }
            orderDto.setRemark("付费升级" + userGrade.getName());
            orderDto.setAmount(new BigDecimal(userGrade.getCatchValue().toString()));
            orderDto.setPayAmount(orderDto.getAmount());
        }

        // 商品订单
        if (orderDto.getType().equals(OrderTypeEnum.GOODS.getKey())) {
            orderDto.setCouponId(couponId);
        }

        // 商品订单且配送要加上配送费用（积分兑换订单选择物流配送时同样计费）
        if ((orderDto.getType().equals(OrderTypeEnum.GOODS.getKey()) || orderDto.getType().equals(OrderTypeEnum.EXCHANGE.getKey())) && orderDto.getOrderMode().equals(OrderModeEnum.EXPRESS.getKey())) {
            MtSetting mtSetting = settingService.querySettingByName(merchantId, SettingTypeEnum.ORDER.getKey(), OrderSettingEnum.DELIVERY_FEE.getKey());
            if (mtSetting != null && StringUtil.isNotEmpty(mtSetting.getValue())) {
                BigDecimal deliveryFee = new BigDecimal(mtSetting.getValue());
                if (deliveryFee.compareTo(new BigDecimal("0")) > 0) {
                    orderDto.setDeliveryFee(deliveryFee);
                }
            }
        }

        // 使用积分抵扣（积分兑换订单的积分是兑换商品的对价，不能再当现金抵扣，否则会吃掉运费）
        if (usePoint > 0 && !isPointExchange) {
            List<MtSetting> settingList = settingService.getSettingList(merchantId, SettingTypeEnum.POINT.getKey());
            String canUsedAsMoney = YesOrNoEnum.FALSE.getKey();
            String exchangeNeedPoint = "0";
            for (MtSetting setting : settingList) {
                if (setting.getName().equals("canUsedAsMoney")) {
                    canUsedAsMoney = setting.getValue();
                } else if (setting.getName().equals("exchangeNeedPoint")) {
                    exchangeNeedPoint = setting.getValue();
                }
            }
            // 是否可以使用积分，并且积分数量足够
            if (canUsedAsMoney.equals(YesOrNoEnum.TRUE.getKey()) && Float.parseFloat(exchangeNeedPoint) > 0 && (userInfo.getPoint() >= usePoint)) {
                orderDto.setUsePoint(usePoint);
                orderDto.setPointAmount(new BigDecimal(usePoint).divide(new BigDecimal(exchangeNeedPoint), BigDecimal.ROUND_CEILING, 4));
                if (orderDto.getPayAmount().compareTo(orderDto.getPointAmount()) > 0) {
                    orderDto.setPayAmount(orderDto.getPayAmount().subtract(orderDto.getPointAmount()));
                } else {
                    orderDto.setPayAmount(new BigDecimal("0"));
                }
            }
        }

        // 首先生成订单，拿到订单ID
        MtOrder orderInfo;
        try {
            orderInfo = saveOrder(orderDto);
        } catch (BusinessCheckException e) {
            throw new BusinessCheckException(e.getMessage() == null ?  "生成订单失败" : e.getMessage());
        }

        orderDto.setId(orderInfo.getId());
        param.setOrderId(orderInfo.getId());

        // 收银台实付金额、优惠金额
        if ((StringUtil.isNotEmpty(cashierPayAmount) || StringUtil.isNotEmpty(cashierDiscountAmount)) && StringUtil.isNotEmpty(operator)) {
            OrderDto reqOrder = new OrderDto();
            reqOrder.setId(orderInfo.getId());
            if (orderInfo.getAmount().compareTo(new BigDecimal("0")) <= 0) {
                reqOrder.setAmount(new BigDecimal(cashierPayAmount).add(new BigDecimal(cashierDiscountAmount)));
            } else {
                reqOrder.setAmount(orderInfo.getAmount());
            }
            if (new BigDecimal(cashierDiscountAmount).compareTo(new BigDecimal("0")) > 0) {
                reqOrder.setDiscount(new BigDecimal(cashierDiscountAmount).add(orderInfo.getDiscount()));
            } else {
                reqOrder.setDiscount(orderInfo.getDiscount());
            }
            BigDecimal realPayAmount = reqOrder.getAmount().subtract(reqOrder.getDiscount());
            if (realPayAmount.compareTo(new BigDecimal("0")) < 0) {
                realPayAmount = new BigDecimal("0");
            }
            reqOrder.setPayAmount(realPayAmount);
            updateOrder(reqOrder);
            orderInfo = getOrderInfo(orderInfo.getId());
        }

        // 订单中使用卡券抵扣(付款订单、会员升级订单) —— 支持多卡叠加
        List<Integer> paymentCouponIds = parseCouponIds(couponIds, couponId);
        boolean needCouponProcess = (!paymentCouponIds.isEmpty() && (orderDto.getType().equals(OrderTypeEnum.PAYMENT.getKey())))
                || orderDto.getType().equals(OrderTypeEnum.MEMBER.getKey());
        if (needCouponProcess && orderDto.getAmount().compareTo(new BigDecimal("0")) > 0) {
            BigDecimal remainPayAmount = orderInfo.getPayAmount() != null ? orderInfo.getPayAmount() : orderDto.getAmount();
            BigDecimal totalCouponDiscount = new BigDecimal("0");
            boolean hasProcessed = false;

            for (Integer cid : paymentCouponIds) {
                if (remainPayAmount.compareTo(BigDecimal.ZERO) <= 0) break;

                MtUserCoupon userCouponInfo = userCouponService.getUserCouponDetail(cid);
                if (userCouponInfo != null) {
                    MtCoupon couponInfo = couponService.queryCouponById(userCouponInfo.getCouponId());
                    if (couponInfo != null) {
                        boolean isEffective = couponService.isCouponEffective(couponInfo, userCouponInfo);
                        if (isEffective && userCouponInfo.getUserId().equals(orderDto.getUserId())) {
                            // 优惠券：仅处理一次
                            if (couponInfo.getType().equals(CouponTypeEnum.COUPON.getKey()) && !hasProcessed) {
                                boolean canUse = true;
                                if (couponInfo.getUseFor() != null && StringUtil.isNotEmpty(couponInfo.getUseFor())) {
                                    if (orderDto.getType().equals(OrderTypeEnum.MEMBER.getKey())) {
                                        if (!couponInfo.getUseFor().equals(CouponUseForEnum.MEMBER_GRADE.getKey())) {
                                            canUse = false;
                                        }
                                    }
                                }
                                if (canUse) {
                                    String useCode = couponService.useCoupon(cid, orderDto.getUserId(), orderDto.getStoreId(), orderInfo.getId(), userCouponInfo.getAmount(), "核销", operator);
                                    if (StringUtil.isNotEmpty(useCode)) {
                                        hasProcessed = true;
                                        orderDto.setCouponId(cid);
                                        if (couponInfo.getContent().equals(CouponContentEnum.PERCENT.getKey())) {
                                            BigDecimal percent = userCouponInfo.getAmount().divide(new BigDecimal("100"), BigDecimal.ROUND_CEILING, 4);
                                            BigDecimal discount = orderInfo.getAmount().multiply(new BigDecimal("1").subtract(percent));
                                            if (discount.compareTo(new BigDecimal("0")) > 0) {
                                                totalCouponDiscount = discount;
                                            }
                                        } else {
                                            totalCouponDiscount = userCouponInfo.getAmount();
                                        }
                                    }
                                }
                            } else if (couponInfo.getType().equals(CouponTypeEnum.PRESTORE.getKey())) {
                                // 储值卡：依次扣减，支持叠加
                                BigDecimal deductAmount = remainPayAmount.min(userCouponInfo.getBalance());
                                try {
                                    String useCode = couponService.useCoupon(cid, orderDto.getUserId(), orderDto.getStoreId(), orderInfo.getId(), deductAmount, "核销", operator);
                                    if (StringUtil.isNotEmpty(useCode)) {
                                        hasProcessed = true;
                                        if (totalCouponDiscount.compareTo(BigDecimal.ZERO) == 0) {
                                            orderDto.setCouponId(cid);
                                        }
                                        totalCouponDiscount = totalCouponDiscount.add(deductAmount);
                                        remainPayAmount = remainPayAmount.subtract(deductAmount);
                                    }
                                } catch (BusinessCheckException e) {
                                    throw new BusinessCheckException(e.getMessage() == null ? "生成订单失败" : e.getMessage());
                                }
                            }
                        }
                    }
                }
            }

            if (hasProcessed && totalCouponDiscount.compareTo(BigDecimal.ZERO) > 0) {
                // discount字段只存卡券折扣，计算差额避免重复扣减
                BigDecimal diff = totalCouponDiscount.subtract(orderInfo.getDiscount());
                orderDto.setDiscount(totalCouponDiscount);
                BigDecimal newPayAmount = orderInfo.getPayAmount().subtract(diff);
                if (newPayAmount.compareTo(new BigDecimal("0")) < 0) {
                    newPayAmount = new BigDecimal("0");
                }
                orderDto.setPayAmount(newPayAmount);
                updateOrder(orderDto);
            }
        }

        // 生成支付订单
        orderInfo = getOrderInfo(orderInfo.getId());
        BigDecimal realPayAmount = orderInfo.getPayAmount();
        if (realPayAmount == null || realPayAmount.compareTo(new BigDecimal("0")) < 0) {
            realPayAmount = new BigDecimal("0");
        }

        logger.info("doSettle结算参数 => orderId={}, userId={}, type={}, payType={}, amount={}, discount={}, pointAmount={}, deliveryFee={}, realPayAmount={}",
                orderInfo.getId(), userId, type, payType, orderInfo.getAmount(), orderInfo.getDiscount(), orderInfo.getPointAmount(), orderInfo.getDeliveryFee(), realPayAmount);

        // 支付类的订单，检查余额是否充足（实付金额大于0才需要检查）
        if (type.equals(OrderTypeEnum.PAYMENT.getKey()) && payType.equals(PayTypeEnum.BALANCE.getKey())) {
            if (realPayAmount.compareTo(new BigDecimal("0")) > 0) {
                if (userInfo.getBalance() == null || realPayAmount.compareTo(userInfo.getBalance()) > 0) {
                    throw new BusinessCheckException("会员余额不足");
                }
                if (StringUtil.isNotEmpty(cashierPayAmount)) {
                    if (userInfo.getBalance() == null || new BigDecimal(cashierPayAmount).compareTo(userInfo.getBalance()) > 0) {
                        throw new BusinessCheckException("会员余额不足");
                    }
                }
            }
        }

        MtSetting delivery = settingService.querySettingByName(merchantId, SettingTypeEnum.ORDER.getKey(),OrderSettingEnum.DELIVERY_MIN_AMOUNT.getKey());
        // 积分兑换订单商品金额为0，不校验起送金额
        if (delivery != null && orderInfo.getOrderMode().equals(OrderModeEnum.EXPRESS.getKey()) && !OrderTypeEnum.EXCHANGE.getKey().equals(orderInfo.getType())) {
            BigDecimal deliveryMinAmount = new BigDecimal(delivery.getValue());
            if (deliveryMinAmount.compareTo(new BigDecimal("0")) > 0 && deliveryMinAmount.compareTo(orderInfo.getAmount()) > 0) {
                throw new BusinessCheckException("订单起送金额：" + deliveryMinAmount + "元");
            }
        }

        ResponseObject paymentInfo = null;
        String errorMessage = "";

        // 应付金额大于0才提交微信支付
        if (realPayAmount.compareTo(new BigDecimal("0")) > 0) {
            if (payType.equals(PayTypeEnum.CASH.getKey()) && StringUtil.isNotEmpty(operator)) {
                // 收银台现金支付，更新为已支付
                setOrderPayed(orderInfo.getId(), null);
            } else  if (payType.equals(PayTypeEnum.STORE.getKey())) {
                // 门店支付，不做任何操作
            } else if(payType.equals(PayTypeEnum.BALANCE.getKey())) {
                // 余额支付：实际支付方式为余额，需同步订单 payType。
                // 积分兑换订单的 payType 会被记为 POINT，不纠正会导致后续按"积分支付"处理（如误返积分）
                if (!PayTypeEnum.BALANCE.getKey().equals(orderInfo.getPayType())) {
                    OrderDto payTypeDto = new OrderDto();
                    payTypeDto.setId(orderInfo.getId());
                    payTypeDto.setPayType(PayTypeEnum.BALANCE.getKey());
                    updateOrder(payTypeDto);
                    orderInfo.setPayType(PayTypeEnum.BALANCE.getKey());
                }
                MtBalance balance = new MtBalance();
                balance.setMobile(userInfo.getMobile());
                balance.setOrderSn(orderInfo.getOrderSn());
                balance.setUserId(userInfo.getId());
                balance.setMerchantId(userInfo.getMerchantId());
                balance.setStoreId(orderInfo.getStoreId());
                BigDecimal balanceAmount = realPayAmount.subtract(realPayAmount).subtract(realPayAmount);
                balance.setAmount(balanceAmount);
                boolean isPay = balanceService.addBalance(balance, true);
                if (isPay) {
                    setOrderPayed(orderInfo.getId(), realPayAmount);
                } else {
                    errorMessage = PropertiesUtil.getResponseErrorMessageByCode(5001);
                }
            } else {
                BigDecimal wxPayAmount = realPayAmount.multiply(new BigDecimal("100"));
                // 扫码支付，先返回不处理，后面拿到支付二维码再处理
                if ((payType.equals(PayTypeEnum.MICROPAY.getKey()) || payType.equals(PayTypeEnum.ALISCAN.getKey())) && StringUtil.isEmpty(authCode)) {
                    paymentInfo = new ResponseObject(200, "请求成功", new HashMap<>());
                } else {
                    paymentInfo = paymentService.createPrepayOrder(userInfo, orderInfo, (wxPayAmount.intValue()), authCode, 0, ip, platform, isWechat);
                }
                if (paymentInfo.getData() == null) {
                    errorMessage = StringUtil.isNotEmpty(paymentInfo.getMessage()) ? paymentInfo.getMessage() : PropertiesUtil.getResponseErrorMessageByCode(3000);
                }
            }
        } else {
            // 应付金额是0，直接更新为已支付
            setOrderPayed(orderInfo.getId(), null);
        }

        orderInfo = getOrderInfo(orderInfo.getId());
        Map<String, Object> outParams = new HashMap();
        outParams.put("isCreated", true);
        outParams.put("orderInfo", orderInfo);
        outParams.put("payType", payType);

        if (paymentInfo != null) {
            outParams.put("payment", paymentInfo.getData());
        } else {
            outParams.put("payment", null);
        }

        // 发送小程序订阅消息
        Date nowTime = new Date();
        Map<String, Object> params = new HashMap<>();
        String dateTime = DateUtil.formatDate(Calendar.getInstance().getTime(), "yyyy-MM-dd HH:mm");
        params.put("time", dateTime);
        params.put("orderSn", orderInfo.getOrderSn());
        params.put("remark", "您的订单已生成，请留意~");
        weixinService.sendSubscribeMessage(merchantId, userInfo.getId(), userInfo.getOpenId(), WxMessageEnum.ORDER_CREATED.getKey(), "pages/order/index", params, nowTime);

        if (StringUtil.isNotEmpty(errorMessage)) {
            logger.error("doSettle支付失败 => orderId={}, userId={}, type={}, payType={}, couponId={}, realPayAmount={}, errorMessage={}",
                    orderInfo.getId(), userId, type, payType, couponId, realPayAmount, errorMessage);
            throw new BusinessCheckException(errorMessage);
        } else {
            return outParams;
        }
    }

    /**
     * 获取订单详情
     *
     * @param  orderId 订单ID
     * @return
     */
    @Override
    public MtOrder getOrderInfo(Integer orderId) {
        if (orderId == null || orderId <= 0) {
            return null;
        }
        return mtOrderMapper.selectById(orderId);
    }

    /**
     * 根据ID获取订单详情
     *
     * @param orderId 订单ID
     * @return
     */
    @Override
    public UserOrderDto getOrderById(Integer orderId) {
        if (orderId == null || orderId <= 0) {
            return null;
        }
        MtOrder mtOrder = mtOrderMapper.selectById(orderId);
        return getOrderDetail(mtOrder, true, true);
    }

    /**
     * 根据ID获取我的订单详情
     *
     * @param  orderId 订单ID
     * @return
     */
    @Override
    public UserOrderDto getMyOrderById(Integer orderId) {
        if (orderId == null || orderId <= 0) {
            return null;
        }
        MtOrder mtOrder = mtOrderMapper.selectById(orderId);
        UserOrderDto orderInfo = getOrderDetail(mtOrder, true, true);

        // 售后订单
        MtRefund refund = refundService.getRefundByOrderId(orderId);
        orderInfo.setRefundInfo(refund);

        orderInfo.setVerifyCode(mtOrder.getVerifyCode());
        return orderInfo;
    }

    /**
     * 取消订单
     *
     * @param orderId 订单ID
     * @param remark 取消备注
     * @throws BusinessCheckException
     * @return
     * */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "取消订单")
    public MtOrder cancelOrder(Integer orderId, String remark) throws BusinessCheckException {
        MtOrder mtOrder = mtOrderMapper.selectById(orderId);
        logger.info("orderService.cancelOrder orderId = {}, remark = {}", orderId, remark);

        if (mtOrder != null && mtOrder.getStatus().equals(OrderStatusEnum.CREATED.getKey()) && mtOrder.getPayStatus().equals(PayStatusEnum.WAIT.getKey())) {
            if (StringUtil.isNotEmpty(remark)) {
                mtOrder.setRemark(remark);
            }

            mtOrder.setStatus(OrderStatusEnum.CANCEL.getKey());
            mtOrderMapper.updateById(mtOrder);

            // 返还积分
            if (mtOrder.getPointAmount() != null && mtOrder.getUsePoint() > 0) {
                MtPoint reqPointDto = new MtPoint();
                reqPointDto.setUserId(mtOrder.getUserId());
                reqPointDto.setAmount(mtOrder.getUsePoint());
                reqPointDto.setDescription("订单取消" + mtOrder.getOrderSn() + "退回"+ mtOrder.getUsePoint() +"积分");
                reqPointDto.setOrderSn(mtOrder.getOrderSn());
                reqPointDto.setOperator("");
                pointService.addPoint(reqPointDto);
            }

            // 返还卡券
            List<MtConfirmLog> confirmLogList = mtConfirmLogMapper.getOrderConfirmLogList(mtOrder.getId());
            if (confirmLogList.size() > 0) {
                for (MtConfirmLog log : confirmLogList) {
                    MtCoupon couponInfo = couponService.queryCouponById(log.getCouponId());
                    MtUserCoupon userCouponInfo = mtUserCouponMapper.selectById(log.getUserCouponId());

                    if (userCouponInfo != null) {
                        // 优惠券直接置为未使用
                        if (couponInfo.getType().equals(CouponTypeEnum.COUPON.getKey())) {
                            userCouponInfo.setStatus(UserCouponStatusEnum.UNUSED.getKey());
                            mtUserCouponMapper.updateById(userCouponInfo);
                        }

                        // 储值卡把余额加回去
                        if (couponInfo.getType().equals(CouponTypeEnum.PRESTORE.getKey())) {
                            BigDecimal balance = userCouponInfo.getBalance();
                            BigDecimal newBalance = balance.add(log.getAmount());
                            if (newBalance.compareTo(userCouponInfo.getAmount()) <= 0) {
                                userCouponInfo.setBalance(newBalance);
                                userCouponInfo.setStatus(UserCouponStatusEnum.UNUSED.getKey());
                            }
                            mtUserCouponMapper.updateById(userCouponInfo);
                        }

                        // 撤销核销记录
                        log.setStatus(StatusEnum.DISABLE.getKey());
                        mtConfirmLogMapper.updateById(log);
                    }
                }
            }

            // 返还库存
            Map<String, Object> params = new HashMap<>();
            params.put("ORDER_ID", mtOrder.getId());
            List<MtOrderGoods> orderGoodsList = mtOrderGoodsMapper.selectByMap(params);
            if (orderGoodsList != null && orderGoodsList.size() > 0) {
                for (MtOrderGoods mtOrderGoods : orderGoodsList) {
                     MtGoods mtGoods = mtGoodsMapper.selectById(mtOrderGoods.getGoodsId());
                     // 商品已不存在
                     if (mtGoods == null) {
                         continue;
                     }
                     // 原子回补库存
                     mtGoodsMapper.restoreStock(mtOrderGoods.getGoodsId(), mtOrderGoods.getNum());
                     if (mtOrderGoods.getSkuId() != null && mtOrderGoods.getSkuId() > 0) {
                         mtGoodsSkuMapper.restoreStock(mtOrderGoods.getSkuId(), mtOrderGoods.getNum());
                     }
                     // 生成入库记录
                     stockService.addStockRecord(mtOrder.getMerchantId(), mtOrder.getStoreId(), mtOrderGoods.getGoodsId(), mtOrderGoods.getSkuId(), "increase", mtOrderGoods.getNum().doubleValue(), "订单取消恢复库存，订单号：" + mtOrder.getOrderSn());
                }
            }
        }

        return mtOrder;
    }

    /**
     * 根据订单ID删除
     *
     * @param orderId 订单ID
     * @param accountInfo 操作人
     * @throws BusinessCheckException
     * @return
     */
    @Override
    @OperationServiceLog(description = "删除订单信息")
    public void deleteOrder(Integer orderId, AccountInfo accountInfo) throws BusinessCheckException {
        logger.info("orderService.deleteOrder orderId = {}, operator = {}", orderId, accountInfo.getAccountName());
        MtOrder mtOrder = mtOrderMapper.selectById(orderId);
        if (mtOrder == null) {
            throw new BusinessCheckException("订单不存在");
        }

        if (!mtOrder.getMerchantId().equals(accountInfo.getMerchantId())) {
            throw new BusinessCheckException("不同商户，无操作权限");
        }

        mtOrder.setStatus(OrderStatusEnum.DELETED.getKey());
        mtOrder.setUpdateTime(new Date());
        mtOrder.setOperator(accountInfo.getAccountName());

        mtOrderMapper.updateById(mtOrder);
    }

    /**
     * 根据订单号获取订单详情
     *
     * @param  orderSn 订单号
     * @return
     */
    @Override
    public UserOrderDto getOrderByOrderSn(String orderSn) {
        MtOrder orderInfo = mtOrderMapper.findByOrderSn(orderSn);
        if (orderInfo == null) {
            return null;
        }
        return getOrderDetail(orderInfo, true, true);
    }

    /**
     * 根据订单号获取订单信息
     *
     * @param  orderSn 订单号
     * @return
     */
    @Override
    public MtOrder getOrderInfoByOrderSn(String orderSn) {
        return mtOrderMapper.findByOrderSn(orderSn);
    }

    /**
     * 根据支付单号获取订单详情
     *
     * @param paySn 支付单号
     * @return
     */
    @Override
    public UserOrderDto getOrderByPaySn(String paySn) {
        MtOrder orderInfo = getOrderInfoByPaySn(paySn);
        if (orderInfo == null) {
            return null;
        }
        return getOrderDetail(orderInfo, true, true);
    }

    /**
     * 根据支付单号获取订单信息
     *
     * @param paySn 支付单号
     * @return
     * */
    @Override
    public MtOrder getOrderInfoByPaySn(String paySn) {
        if (StringUtil.isEmpty(paySn)) {
            return null;
        }
        // 优先按支付单号反查，支持同一订单的多笔支付单（运营改价后重新发起支付）
        MtOrderPay mtOrderPay = orderPayService.getPayLogByPaySn(paySn);
        if (mtOrderPay != null && mtOrderPay.getOrderId() != null) {
            return mtOrderMapper.selectById(mtOrderPay.getOrderId());
        }
        // 兼容历史数据：老订单没有支付单，退化为按订单号匹配
        return mtOrderMapper.findByOrderSn(paySn);
    }

    /**
     * 更新订单
     *
     * @param  orderDto 订单参数
     * @throws BusinessCheckException
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "更新订单信息")
    public MtOrder updateOrder(OrderDto orderDto) throws BusinessCheckException {
        logger.info("orderService.updateOrder orderDto = {}", JsonUtil.toJSONString(orderDto));
        MtOrder mtOrder = mtOrderMapper.selectById(orderDto.getId());
        if (null == mtOrder || OrderStatusEnum.DELETED.getKey().equals(mtOrder.getStatus())) {
            throw new BusinessCheckException("该订单状态异常");
        }

        mtOrder.setId(orderDto.getId());
        mtOrder.setUpdateTime(new Date());

        if (null != orderDto.getOperator()) {
            mtOrder.setOperator(orderDto.getOperator());
        }

        if (null != orderDto.getStatus()) {
            if (orderDto.getStatus().equals(OrderStatusEnum.CANCEL.getKey()) || orderDto.getStatus().equals(OrderStatusEnum.CREATED.getKey())) {
                orderDto.setPayStatus(PayStatusEnum.WAIT.getKey());
            }
            if (orderDto.getStatus().equals(OrderStatusEnum.CANCEL.getKey())) {
                cancelOrder(orderDto.getId(), "取消订单");
            } else {
                mtOrder.setStatus(orderDto.getStatus());
            }
            if (orderDto.getStatus().equals(OrderStatusEnum.PAID.getKey())) {
                mtOrder.setPayStatus(PayStatusEnum.SUCCESS.getKey());
                mtOrder.setPayTime(new Date());
            }
        }

        if (null != orderDto.getPayAmount()) {
            if (orderDto.getPayAmount().compareTo(new BigDecimal("0")) < 0) {
                mtOrder.setPayAmount(new BigDecimal("0"));
            } else {
                mtOrder.setPayAmount(orderDto.getPayAmount());
            }
        }

        if (null != orderDto.getAmount()) {
            mtOrder.setAmount(orderDto.getAmount());
        }

        if (StringUtil.isNotBlank(orderDto.getVerifyCode())) {
            // 订单无核销码时不允许核销
            if (StringUtil.isEmpty(mtOrder.getVerifyCode())) {
                throw new BusinessCheckException("该订单无核销码，不允许核销！");
            }
            if (orderDto.getVerifyCode().equals(mtOrder.getVerifyCode())) {
                mtOrder.setStatus(OrderStatusEnum.DELIVERED.getKey());
                mtOrder.setVerifyCode("");
                mtOrder.setConfirmStatus(YesOrNoEnum.YES.getKey());
                mtOrder.setConfirmTime(new Date());
                mtOrder.setConfirmRemark(orderDto.getConfirmRemark());
                String verifyImage = sanitizeVerifyImage(orderDto.getVerifyImage());
                if (StringUtil.isNotBlank(verifyImage)) {
                    mtOrder.setVerifyImage(verifyImage);
                }
                mtOrder.setStatus(OrderStatusEnum.COMPLETE.getKey());
            } else {
                throw new BusinessCheckException("核销码错误，请确认！");
            }
        }

        if (null != orderDto.getDiscount()) {
            mtOrder.setDiscount(orderDto.getDiscount());
        }

        if (null != orderDto.getPayTime()) {
            mtOrder.setPayTime(orderDto.getPayTime());
        }

        if (null != orderDto.getPayType()) {
            mtOrder.setPayType(orderDto.getPayType());
        }

        if (null != orderDto.getPayStatus()) {
            mtOrder.setPayStatus(orderDto.getPayStatus());
        }

        if (null != orderDto.getExpressInfo()) {
            mtOrder.setExpressInfo(JSONObject.toJSONString(orderDto.getExpressInfo()));
        }

        if (null != orderDto.getOrderMode()) {
            mtOrder.setOrderMode(orderDto.getOrderMode());
        }

        if (null != orderDto.getRemark()) {
            mtOrder.setRemark(orderDto.getRemark());
        }

        mtOrderMapper.updateById(mtOrder);
        return mtOrder;
    }

    /**
     * 更新订单
     *
     * @param  mtOrder 订单信息
     * @throws BusinessCheckException
     * @return
     * */
    @Override
    @OperationServiceLog(description = "修改订单信息")
    @Transactional(rollbackFor = Exception.class)
    public MtOrder updateOrder(MtOrder mtOrder) throws BusinessCheckException {
        if (mtOrder.getId() == null || mtOrder.getId() <= 0) {
            throw new BusinessCheckException("订单ID无效，更新订单失败.");
        }
        mtOrder.setUpdateTime(new Date());
        Integer id = mtOrderMapper.updateById(mtOrder);
        if (id > 0) {
            mtOrder = mtOrderMapper.selectById(mtOrder.getId());
        }
        return mtOrder;
    }

    /**
     * 把订单置为已支付
     *
     * @param orderId 订单ID
     * @param payAmount 支付金额
     * @throws BusinessCheckException
     * @return
     * */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "修改订单为已支付")
    public Boolean setOrderPayed(Integer orderId, BigDecimal payAmount) throws BusinessCheckException {
        MtOrder mtOrder = mtOrderMapper.selectById(orderId);
        if (mtOrder == null) {
            return false;
        }
        if (mtOrder.getPayStatus().equals(PayStatusEnum.SUCCESS.getKey())) {
            return true;
        }

        // 条件更新守门：并发下只有一个请求能把支付状态从待支付推进到已支付，其余幂等返回，防止重复入账
        int guardRows = mtOrderMapper.updatePayStatusGuard(orderId, PayStatusEnum.SUCCESS.getKey(), PayStatusEnum.WAIT.getKey());
        if (guardRows <= 0) {
            logger.info("订单{}支付状态已被其它请求更新，跳过重复入账", orderId);
            return true;
        }
        OrderDto reqDto = new OrderDto();
        Date nowDate = new Date();
        reqDto.setId(orderId);
        reqDto.setStatus(OrderStatusEnum.PAID.getKey());
        reqDto.setPayStatus(PayStatusEnum.SUCCESS.getKey());
        if (payAmount != null) {
            reqDto.setPayAmount(payAmount);
        }
        if (mtOrder.getPlatform().equals(PlatformTypeEnum.PC.getCode())) {
            reqDto.setConfirmStatus(YesOrNoEnum.YES.getKey());
            reqDto.setConfirmTime(nowDate);
        }
        reqDto.setPayTime(nowDate);
        reqDto.setUpdateTime(nowDate);
        updateOrder(reqDto);

        // 支付成功发放大转盘抽奖机会（店铺级活动、实付满门槛；位于幂等守门之后，不会重复发放）
        lotteryService.grantChanceByOrder(getOrderByOrderSn(mtOrder.getOrderSn()));

        // 处理会员升级订单
        if (mtOrder.getType().equals(OrderTypeEnum.MEMBER.getKey())) {
            openGiftService.openGift(mtOrder.getUserId(), Integer.parseInt(mtOrder.getParam()), false);
        }

        // 处理购物订单
        UserOrderDto orderInfo = getOrderByOrderSn(mtOrder.getOrderSn());
        if (orderInfo.getType().equals(OrderTypeEnum.GOODS.getKey())) {
            List<OrderGoodsDto> goodsList = orderInfo.getGoods();
            if (goodsList != null && goodsList.size() > 0) {
                for (OrderGoodsDto goodsDto : goodsList) {
                    MtGoods mtGoods = goodsService.queryGoodsById(goodsDto.getGoodsId());
                    if (mtGoods != null) {
                        // 购买卡券商品或商品关联卡券发放处理
                        if (mtGoods.getCouponIds() != null && StringUtil.isNotEmpty(mtGoods.getCouponIds())) {
                            String couponIds[] = mtGoods.getCouponIds().split(",");
                            if (couponIds.length > 0) {
                                for (int i = 0; i < couponIds.length; i++) {
                                     userCouponService.buyCouponItem(orderInfo.getId(), Integer.parseInt(couponIds[i]), orderInfo.getUserId(), orderInfo.getUserInfo().getMobile(), goodsDto.getNum());
                                }
                            }
                        }

                        // 购买商品SKU附赠卡券发放处理
                        if (goodsDto.getSkuId() != null && goodsDto.getSkuId() > 0) {
                            MtGoodsSku mtGoodsSku = mtGoodsSkuMapper.selectById(goodsDto.getSkuId());
                            if (mtGoodsSku != null && StringUtil.isNotEmpty(mtGoodsSku.getCouponIds())) {
                                String skuCouponIds[] = mtGoodsSku.getCouponIds().split(",");
                                if (skuCouponIds.length > 0) {
                                    for (int i = 0; i < skuCouponIds.length; i++) {
                                        userCouponService.buyCouponItem(orderInfo.getId(), Integer.parseInt(skuCouponIds[i]), orderInfo.getUserId(), orderInfo.getUserInfo().getMobile(), goodsDto.getNum());
                                    }
                                }
                            }
                        }
                        // 将已销售数量+1
                        goodsService.updateInitSale(mtGoods.getId(), goodsDto.getNum());
                    }
                }
            }
        }

        // 处理充值订单：支付成功后把充值金额（含赠送金额）写入会员余额
        // 说明：入账放在这里而不是支付回调里，收银台现金充值、余额充值等不走回调的场景也能正确到账
        if (mtOrder.getType().equals(OrderTypeEnum.RECHARGE.getKey())) {
            String rechargeParam = mtOrder.getParam();
            if (StringUtil.isNotEmpty(rechargeParam)) {
                String params[] = rechargeParam.split("_");
                if (params.length >= 2) {
                    MtUser rechargeUser = memberService.queryMemberById(mtOrder.getUserId());
                    MtBalance mtBalance = new MtBalance();
                    if (rechargeUser != null && StringUtil.isNotEmpty(rechargeUser.getMobile())) {
                        mtBalance.setMobile(rechargeUser.getMobile());
                    }
                    mtBalance.setOrderSn(mtOrder.getOrderSn());
                    mtBalance.setUserId(mtOrder.getUserId());
                    mtBalance.setMerchantId(mtOrder.getMerchantId());
                    mtBalance.setStoreId(mtOrder.getStoreId());
                    BigDecimal amount = new BigDecimal(params[0]).add(new BigDecimal(params[1]));
                    mtBalance.setAmount(amount);
                    balanceService.addBalance(mtBalance, true);
                    // 充值赠送卡券
                    if (params.length == 3 && StringUtil.isNotEmpty(params[2])) {
                        try {
                            String[] couponIds = params[2].split("\\|");
                            if (couponIds.length > 0) {
                                for (String couponId : couponIds) {
                                     ResponseObject result = couponService.sendCoupon(Integer.parseInt(couponId), mtOrder.getUserId(), 1, true, null, null);
                                     if (!result.getCode().equals(200)) {
                                         logger.error("充值赠送卡券失败：", result.getMessage());
                                     }
                                }
                            }
                        } catch (Exception e) {
                            logger.error("sendCoupon error", e);
                        }
                    }
                }
            }
        }

        // 处理消费返积分，查询返1积分所需消费金额
        MtSetting setting = settingService.querySettingByName(mtOrder.getMerchantId(), SettingTypeEnum.POINT.getKey(), PointSettingEnum.POINT_NEED_CONSUME.getKey());
        // 积分兑换订单不返积分：兑换本身已消耗会员积分，即便运费是用微信/余额支付的也不再返
        boolean isPointExchangeOrder = PayTypeEnum.POINT.getKey().equals(orderInfo.getPayType())
                || OrderTypeEnum.EXCHANGE.getKey().equals(orderInfo.getType());
        if (setting != null && !isPointExchangeOrder && !orderInfo.getPayType().equals(PayTypeEnum.BALANCE.getKey()) && orderInfo.getIsVisitor().equals(YesOrNoEnum.NO.getKey())) {
            String needPayAmount = setting.getValue();
            Integer needPayAmountInt = Math.round(Integer.parseInt(needPayAmount));
            Double pointNum = 0d;
            if (needPayAmountInt > 0 && orderInfo.getPayAmount().compareTo(new BigDecimal(needPayAmountInt)) >= 0) {
                BigDecimal point = orderInfo.getPayAmount().divide(new BigDecimal(needPayAmountInt), BigDecimal.ROUND_CEILING, 4);
                pointNum = Math.ceil(point.doubleValue());
            }
            logger.info("PaymentService paymentCallback Point orderSn = {} , pointNum ={}", orderInfo.getOrderSn(), pointNum);
            if (pointNum > 0) {
                // 充值是否加倍返积分
                if (orderInfo.getType().equals(OrderTypeEnum.RECHARGE.getKey())) {
                    MtSetting pointSpeedSetting = settingService.querySettingByName(mtOrder.getMerchantId(), SettingTypeEnum.POINT.getKey(), PointSettingEnum.RECHARGE_POINT_SPEED.getKey());
                    if (pointSpeedSetting != null && StringUtil.isNotEmpty(pointSpeedSetting.getValue())) {
                        BigDecimal pointSpeed = new BigDecimal(pointSpeedSetting.getValue());
                        if (pointSpeed.compareTo(new BigDecimal("0")) > 0) {
                            pointNum = pointNum * new Double(pointSpeedSetting.getValue());
                        }
                    }
                }
                MtUser userInfo = memberService.queryMemberById(orderInfo.getUserId());
                MtUserGrade userGrade = userGradeService.queryUserGradeById(orderInfo.getMerchantId(), userInfo.getGradeId(), orderInfo.getUserId());
                // 是否会员积分加倍
                if (userGrade != null && userGrade.getSpeedPoint() > 1) {
                    pointNum = pointNum * userGrade.getSpeedPoint();
                }
                MtPoint reqPointDto = new MtPoint();
                reqPointDto.setAmount(pointNum.intValue());
                reqPointDto.setUserId(orderInfo.getUserId());
                reqPointDto.setOrderSn(orderInfo.getOrderSn());
                reqPointDto.setDescription("支付￥"+orderInfo.getPayAmount()+"返"+pointNum+"积分");
                reqPointDto.setOperator("系统");
                pointService.addPoint(reqPointDto);
            }
        }

        // 计算是否要升级（购物订单、付款订单、充值订单）
        if (orderInfo.getIsVisitor().equals(YesOrNoEnum.NO.getKey()) && orderInfo.getType().equals(OrderTypeEnum.GOODS.getKey()) || orderInfo.getType().equals(OrderTypeEnum.PAYMENT.getKey()) || orderInfo.getType().equals(OrderTypeEnum.RECHARGE.getKey())) {
            try {
                if (orderInfo.getIsVisitor().equals(YesOrNoEnum.NO.getKey())) {
                    Map<String, Object> param = new HashMap<>();
                    param.put("STATUS", StatusEnum.ENABLED.getKey());
                    param.put("MERCHANT_ID", mtOrder.getMerchantId());
                    MtUser mtUser = memberService.queryMemberById(orderInfo.getUserId());
                    MtUserGrade mtUserGrade = mtUserGradeMapper.selectById(mtUser.getGradeId());
                    if (mtUserGrade == null) {
                        mtUserGrade = userGradeService.getInitUserGrade(orderInfo.getMerchantId());
                    }
                    List<MtUserGrade> userGradeList = mtUserGradeMapper.selectByMap(param);
                    if (mtUserGrade != null && userGradeList != null && userGradeList.size() > 0) {
                        // 会员已支付金额
                        BigDecimal payMoney = getUserPayMoney(orderInfo.getUserId());
                        // 会员支付订单笔数
                        Integer payOrderCount = getUserPayOrderCount(orderInfo.getUserId());
                        BigDecimal payOrderCountValue = new BigDecimal(payOrderCount);
                        for (MtUserGrade grade : userGradeList) {
                            if (grade.getCatchValue() != null && grade.getCatchType() != null) {
                                // 累计消费金额已达到
                                if (grade.getCatchType().equals(UserGradeCatchTypeEnum.AMOUNT.getKey())) {
                                    if (grade.getGrade().compareTo(mtUserGrade.getGrade()) > 0 && payMoney.compareTo(grade.getCatchValue()) >= 0) {
                                        openGiftService.openGift(mtOrder.getUserId(), grade.getId(), false);
                                    }
                                }
                                // 累计消费次数已达到
                                if (grade.getCatchType().equals(UserGradeCatchTypeEnum.FREQUENCY.getKey()) && payOrderCountValue.compareTo(grade.getCatchValue()) >= 0) {
                                    if (grade.getGrade().compareTo(mtUserGrade.getGrade()) > 0) {
                                        openGiftService.openGift(mtOrder.getUserId(), grade.getId(), false);
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                logger.error("会员升级出错啦，userId = {}，message = {}", orderInfo.getUserId(), ex.getMessage());
            }
        }

        // 打印订单与短信通知涉及外部 HTTP 调用，放到事务提交之后执行。
        // 否则外部调用会把事务拉长，长时间占用 mt_user 行锁，导致其它请求 Lock wait timeout
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    printOrderAndSendSms(orderInfo, mtOrder);
                    // 推荐奖励（券/积分）：事务提交后发放，内部自带幂等与开关校验
                    try {
                        commissionLogService.grantOrderReward(orderId);
                    } catch (Exception e) {
                        logger.error("触发推荐交易奖励失败，orderId = {}", orderId, e);
                    }
                }
            });
        } else {
            printOrderAndSendSms(orderInfo, mtOrder);
            try {
                commissionLogService.grantOrderReward(orderId);
            } catch (Exception e) {
                logger.error("触发推荐交易奖励失败，orderId = {}", orderId, e);
            }
        }

        return true;
    }

    /**
     * 打印订单并给商家发送通知短信
     * 说明：包含外部 HTTP 调用，必须在事务提交之后执行，避免长事务占用行锁
     *
     * @param orderInfo 订单信息
     * @param mtOrder 订单实体
     */
    private void printOrderAndSendSms(UserOrderDto orderInfo, MtOrder mtOrder) {
        try {
            // 打印订单
            printerService.printOrder(orderInfo, true);

            // 给商家发送通知短信
            MtStore mtStore = storeService.queryStoreById(mtOrder.getStoreId());
            if (mtStore != null && orderInfo.getIsVisitor().equals(YesOrNoEnum.NO.getKey())) {
                Map<String, String> params = new HashMap<>();
                params.put("orderSn", mtOrder.getOrderSn());
                List<String> mobileList = new ArrayList<>();
                mobileList.add(mtStore.getPhone());
                sendSmsService.sendSms(mtOrder.getMerchantId(), "new-order", mobileList, params);
            }
        } catch (Exception e) {
            logger.info("打印订单或给商家发送短信出错啦，message = {}", e.getMessage());
        }
    }

    /**
     * 根据条件搜索订单
     *
     * @param params 查询参数
     * @return
     * */
    @Override
    public List<MtOrder> getOrderListByParams(Map<String, Object> params) {
        return mtOrderMapper.selectByMap(params);
    }

    /**
     * 处理订单详情
     *
     * @param  orderInfo 订单信息
     * @param  needAddress 是否获取订单地址
     * @param  getPayStatus 是否获取支付状态
     * @return UserOrderDto
     * */
    /**
     * 清洗核销照片：过滤无效值，剥离图片域名前缀，统一存相对路径（多张逗号分隔）
     */
    private String sanitizeVerifyImage(String raw) {
        if (StringUtil.isBlank(raw)) {
            return "";
        }
        String baseImage = settingService.getUploadBasePath();
        List<String> images = new ArrayList<>();
        for (String item : raw.split(",")) {
            String img = item.trim();
            if (StringUtil.isBlank(img) || img.contains("[object Object]")) {
                continue;
            }
            if (StringUtil.isNotEmpty(baseImage) && img.indexOf(baseImage) == 0) {
                img = img.substring(baseImage.length());
            }
            images.add(img);
        }
        return String.join(",", images);
    }

    private UserOrderDto getOrderDetail(MtOrder orderInfo, boolean needAddress, boolean getPayStatus) {
        UserOrderDto userOrderDto = new UserOrderDto();

        userOrderDto.setId(orderInfo.getId());
        userOrderDto.setMerchantId(orderInfo.getMerchantId());
        userOrderDto.setStoreId(orderInfo.getStoreId());
        userOrderDto.setUserId(orderInfo.getUserId());
        userOrderDto.setCouponId(orderInfo.getCouponId());
        userOrderDto.setOrderSn(orderInfo.getOrderSn());
        userOrderDto.setPaySn(orderInfo.getPaySn());
        userOrderDto.setRemark(orderInfo.getRemark());
        userOrderDto.setType(orderInfo.getType());
        userOrderDto.setPayType(orderInfo.getPayType());
        userOrderDto.setOrderMode(orderInfo.getOrderMode());
        userOrderDto.setCreateTime(DateUtil.formatDate(orderInfo.getCreateTime(), "yyyy.MM.dd HH:mm"));
        userOrderDto.setUpdateTime(DateUtil.formatDate(orderInfo.getUpdateTime(), "yyyy.MM.dd HH:mm"));
        userOrderDto.setAmount(orderInfo.getAmount() == null ? new BigDecimal("0") : orderInfo.getAmount());
        userOrderDto.setIsVisitor(orderInfo.getIsVisitor());
        userOrderDto.setStaffId(orderInfo.getStaffId());
        userOrderDto.setVerifyCode("");
        userOrderDto.setDeliveryFee(orderInfo.getDeliveryFee());
        userOrderDto.setPlatform(orderInfo.getPlatform());
        userOrderDto.setConfirmRemark(orderInfo.getConfirmRemark());
        userOrderDto.setConfirmStatus(orderInfo.getConfirmStatus());
        if (orderInfo.getConfirmTime() != null) {
            userOrderDto.setConfirmTime(DateUtil.formatDate(orderInfo.getConfirmTime(), "yyyy.MM.dd HH:mm"));
        }

        if ((orderInfo.getType().equals(OrderTypeEnum.GOODS.getKey()) || orderInfo.getType().equals(OrderTypeEnum.EXCHANGE.getKey())) && orderInfo.getPayStatus().equals(PayStatusEnum.SUCCESS.getKey()) && orderInfo.getConfirmStatus().equals(YesOrNoEnum.NO.getKey())) {
            userOrderDto.setIsVerify(false);
        } else {
            userOrderDto.setIsVerify(true);
        }

        if (orderInfo.getPayAmount() != null) {
            userOrderDto.setPayAmount(orderInfo.getPayAmount());
        } else {
            userOrderDto.setPayAmount(new BigDecimal("0"));
        }

        if (orderInfo.getDiscount() != null) {
            userOrderDto.setDiscount(orderInfo.getDiscount());
        } else {
            userOrderDto.setDiscount(new BigDecimal("0"));
        }

        if (orderInfo.getPointAmount() != null) {
            userOrderDto.setPointAmount(orderInfo.getPointAmount());
        } else {
            userOrderDto.setPointAmount(new BigDecimal("0"));
        }

        userOrderDto.setStatus(orderInfo.getStatus());
        userOrderDto.setParam(orderInfo.getParam());
        userOrderDto.setPayStatus(orderInfo.getPayStatus());

        if (orderInfo.getUsePoint() != null) {
            userOrderDto.setUsePoint(orderInfo.getUsePoint());
        } else {
            userOrderDto.setUsePoint(0);
        }
        if (orderInfo.getPayTime() != null) {
            userOrderDto.setPayTime(DateUtil.formatDate(orderInfo.getPayTime(), "yyyy.MM.dd HH:mm"));
        }

        userOrderDto.setTypeName(OrderTypeEnum.getValue(userOrderDto.getType()));
        userOrderDto.setStatusText(OrderStatusEnum.getValue(userOrderDto.getStatus()));

        // 订单所属店铺
        MtStore storeInfo = storeService.queryStoreById(orderInfo.getStoreId());
        userOrderDto.setStoreInfo(storeInfo);

        // 关联员工
        if (orderInfo.getStaffId() != null && orderInfo.getStaffId() > 0) {
            MtStaff staffInfo = staffService.queryStaffById(orderInfo.getStaffId());
            userOrderDto.setStaffInfo(staffInfo);
        }

        // 下单用户信息直接取会员个人信息
        OrderUserDto userInfo = new OrderUserDto();
        MtUser user = memberService.queryMemberById(orderInfo.getUserId());
        if (user != null) {
            userInfo.setId(user.getId());
            userInfo.setNo(user.getUserNo());
            userInfo.setName(user.getName());
            if (StringUtil.isNotBlank(user.getMobile())) {
                userInfo.setMobile(CommonUtil.hidePhone(user.getMobile()));
            }
            userInfo.setCardNo(user.getIdcard());
            userInfo.setAddress(user.getAddress());
            userInfo.setOpenId(user.getOpenId());
            userOrderDto.setUserInfo(userInfo);
        }

        List<OrderGoodsDto> goodsList = new ArrayList<>();
        String baseImage = settingService.getUploadBasePath();

        // 核销照片：统一拼接图片前缀（兼容相对路径与完整URL）
        String verifyImage = orderInfo.getVerifyImage();
        if (StringUtil.isNotBlank(verifyImage)) {
            List<String> imageUrls = new ArrayList<>();
            for (String img : verifyImage.split(",")) {
                String url = img.trim();
                if (StringUtil.isBlank(url)) {
                    continue;
                }
                if (url.indexOf("http") != 0 && StringUtil.isNotEmpty(baseImage) && url.indexOf(baseImage) != 0) {
                    url = baseImage + url;
                }
                imageUrls.add(url);
            }
            userOrderDto.setVerifyImage(String.join(",", imageUrls));
        }

        // 储值卡的订单
        if (orderInfo.getType().equals(OrderTypeEnum.PRESTORE.getKey())) {
            MtCoupon coupon = couponService.queryCouponById(orderInfo.getCouponId());
            if (coupon != null) {
                String[] paramArr = orderInfo.getParam().split(",");
                for (int i = 0; i < paramArr.length; i++) {
                    String[] item = paramArr[i].split("_");
                    if (Integer.parseInt(item[2]) > 0) {
                        OrderGoodsDto goodsDto = new OrderGoodsDto();
                        goodsDto.setId(coupon.getId());
                        goodsDto.setType(OrderTypeEnum.PRESTORE.getKey());
                        goodsDto.setName("预存￥" + item[0] + "到账￥" + item[1]);
                        goodsDto.setNum(Double.parseDouble(item[2]));
                        goodsDto.setPrice(item[0]);
                        goodsDto.setDiscount("0");
                        if (coupon.getImage().indexOf(baseImage) == -1) {
                            goodsDto.setImage(baseImage + coupon.getImage());
                        }
                        goodsList.add(goodsDto);
                    }
                }
            }
        }

        // 商品订单（积分兑换订单同样需要返回商品明细）
        if (orderInfo.getType().equals(OrderTypeEnum.GOODS.getKey()) || orderInfo.getType().equals(OrderTypeEnum.EXCHANGE.getKey())) {
            Map<String, Object> params = new HashMap<>();
            params.put("ORDER_ID", orderInfo.getId());
            List<MtOrderGoods> orderGoodsList = mtOrderGoodsMapper.selectByMap(params);
            for (MtOrderGoods orderGoods : orderGoodsList) {
                 MtGoods goodsInfo = mtGoodsMapper.selectById(orderGoods.getGoodsId());
                 if (goodsInfo != null) {
                    OrderGoodsDto orderGoodsDto = new OrderGoodsDto();
                    orderGoodsDto.setId(orderGoods.getId());
                    orderGoodsDto.setName(goodsInfo.getName());
                    if (goodsInfo.getLogo().indexOf(baseImage) == -1) {
                        orderGoodsDto.setImage(baseImage + goodsInfo.getLogo());
                    }
                    orderGoodsDto.setType(OrderTypeEnum.GOODS.getKey());
                    orderGoodsDto.setNum(orderGoods.getNum());
                    orderGoodsDto.setSkuId(orderGoods.getSkuId());
                    orderGoodsDto.setPrice(orderGoods.getPrice().toString());
                    orderGoodsDto.setDiscount(orderGoods.getDiscount().toString());
                    orderGoodsDto.setGoodsId(orderGoods.getGoodsId());
                    orderGoodsDto.setBookId(goodsInfo.getBookId());
                    if (goodsInfo.getBookId() != null && goodsInfo.getBookId() > 0) {
                        MtBookItem bookItem = bookItemService.getUserBookItem(goodsInfo.getBookId(), orderInfo.getUserId(), orderGoods.getId());
                        if (bookItem != null) {
                            orderGoodsDto.setMyBookId(bookItem.getId());
                        }
                   }
                    if (orderGoods.getSkuId() > 0) {
                        List<GoodsSpecValueDto> specList = goodsService.getSpecListBySkuId(orderGoods.getSkuId());
                        orderGoodsDto.setSpecList(specList);
                    }
                    goodsList.add(orderGoodsDto);
                 }
            }
        }

        // 配送地址
        if (orderInfo.getOrderMode().equals(OrderModeEnum.EXPRESS.getKey()) && needAddress) {
            List<MtOrderAddress> orderAddressList = mtOrderAddressMapper.getOrderAddress(orderInfo.getId());
            MtOrderAddress orderAddress = null;
            if (orderAddressList.size() > 0) {
                orderAddress = orderAddressList.get(0);
            }
            if (orderAddress != null) {
                AddressDto address = new AddressDto();
                address.setId(orderAddress.getId());
                address.setName(orderAddress.getName());
                address.setMobile(orderAddress.getMobile());
                address.setDetail(orderAddress.getDetail());
                address.setProvinceId(orderAddress.getProvinceId());
                address.setCityId(orderAddress.getCityId());
                address.setRegionId(orderAddress.getRegionId());

                if (orderAddress.getProvinceId() > 0) {
                    MtRegion mtProvince = mtRegionMapper.selectById(orderAddress.getProvinceId());
                    if (mtProvince != null) {
                        address.setProvinceName(mtProvince.getName());
                    }
                }
                if (orderAddress.getCityId() > 0) {
                    MtRegion mtCity = mtRegionMapper.selectById(orderAddress.getCityId());
                    if (mtCity != null) {
                        address.setCityName(mtCity.getName());
                    }
                }
                if (orderAddress.getRegionId() > 0) {
                    MtRegion mtRegion = mtRegionMapper.selectById(orderAddress.getRegionId());
                    if (mtRegion != null) {
                        address.setRegionName(mtRegion.getName());
                    }
                }

                userOrderDto.setAddress(address);
            }
        }

        // 物流信息
        if (StringUtil.isNotEmpty(orderInfo.getExpressInfo())) {
            JSONObject express = JSONObject.parseObject(orderInfo.getExpressInfo());
            ExpressDto expressInfo = new ExpressDto();
            expressInfo.setExpressNo(express.get("expressNo").toString());
            expressInfo.setExpressCompany(express.get("expressCompany").toString());
            expressInfo.setExpressTime(express.get("expressTime").toString());
            expressInfo.setExpressCode(express.get("expressCode") == null ? "" : express.get("expressCode").toString());
            userOrderDto.setExpressInfo(expressInfo);
        }

        // 使用的卡券（通过核销流水表获取多卡叠加信息）
        List<MtConfirmLog> confirmLogs = mtConfirmLogMapper.getOrderConfirmLogList(orderInfo.getId());
        if (confirmLogs != null && !confirmLogs.isEmpty()) {
            List<UserCouponDto> couponInfoList = new ArrayList<>();
            for (MtConfirmLog log : confirmLogs) {
                MtUserCoupon mtUserCoupon = userCouponService.getUserCouponDetail(log.getUserCouponId());
                if (mtUserCoupon != null) {
                    MtCoupon mtCoupon = couponService.queryCouponById(mtUserCoupon.getCouponId());
                    if (mtCoupon != null) {
                        UserCouponDto couponInfo = new UserCouponDto();
                        couponInfo.setId(mtUserCoupon.getId());
                        couponInfo.setCouponId(mtCoupon.getId());
                        couponInfo.setName(mtCoupon.getName());
                        couponInfo.setAmount(mtUserCoupon.getAmount());
                        couponInfo.setBalance(mtUserCoupon.getBalance());
                        couponInfo.setStatus(mtUserCoupon.getStatus());
                        couponInfo.setType(mtCoupon.getType());
                        couponInfo.setContent(mtCoupon.getContent());
                        // 本次核销金额
                        couponInfo.setConfirmLogs(Collections.singletonList(log));
                        couponInfoList.add(couponInfo);
                    }
                }
            }
            userOrderDto.setCouponInfoList(couponInfoList);
            // 兼容旧版：保留第一张卡券信息
            if (!couponInfoList.isEmpty()) {
                userOrderDto.setCouponInfo(couponInfoList.get(0));
            }
        } else {
            // 兼容旧逻辑：无核销流水时通过订单couponId查询
            if (userOrderDto.getCouponId() != null && userOrderDto.getCouponId() > 0) {
                MtUserCoupon mtUserCoupon = userCouponService.getUserCouponDetail(userOrderDto.getCouponId());
                if (mtUserCoupon != null) {
                    MtCoupon mtCoupon = couponService.queryCouponById(mtUserCoupon.getCouponId());
                    if (mtCoupon != null) {
                        UserCouponDto couponInfo = new UserCouponDto();
                        couponInfo.setId(mtUserCoupon.getId());
                        couponInfo.setCouponId(mtCoupon.getId());
                        couponInfo.setName(mtCoupon.getName());
                        couponInfo.setAmount(mtUserCoupon.getAmount());
                        couponInfo.setBalance(mtUserCoupon.getBalance());
                        couponInfo.setStatus(mtUserCoupon.getStatus());
                        couponInfo.setType(mtCoupon.getType());
                        couponInfo.setContent(mtCoupon.getContent());
                        userOrderDto.setCouponInfo(couponInfo);
                    }
                }
            }
        }

        // 查询支付状态
        if (getPayStatus && !orderInfo.getPayStatus().equals(PayStatusEnum.SUCCESS.getKey())) {
            // 渠道侧的交易号是支付单号 paySn，用业务订单号 orderSn 查询会返回订单不存在
            String paySn = StringUtil.isNotEmpty(orderInfo.getPaySn()) ? orderInfo.getPaySn() : orderInfo.getOrderSn();
            // 微信支付
            if (orderInfo.getPayType().equals(PayTypeEnum.MICROPAY.getKey()) || orderInfo.getPayType().equals(PayTypeEnum.JSAPI.getKey())) {
                try {
                    Map<String, String> payResult = weixinService.queryPaidOrder(orderInfo.getStoreId(), "", paySn);
                    if (payResult != null && "SUCCESS".equals(payResult.get("trade_state"))) {
                        String totalFee = payResult.get("total_fee");
                        if (StringUtil.isNotEmpty(totalFee)) {
                            BigDecimal payAmount = new BigDecimal(totalFee).divide(new BigDecimal("100"));
                            setOrderPayed(orderInfo.getId(), payAmount);
                            userOrderDto.setPayStatus(PayStatusEnum.SUCCESS.getKey());
                        } else {
                            logger.error("微信支付订单查询成功但未返回金额，orderSn = {}, paySn = {}", orderInfo.getOrderSn(), paySn);
                        }
                    }
                } catch (Exception e) {
                    logger.error("查询微信支付订单异常，orderSn = {}, paySn = {}", orderInfo.getOrderSn(), paySn, e);
                }
            }
            // 支付宝支付
            if (orderInfo.getPayType().equals(PayTypeEnum.ALISCAN.getKey())) {
                try {
                    Map<String, String> payResult = alipayService.queryPaidOrder(orderInfo.getStoreId(), "", paySn);
                    if (payResult != null) {
                        BigDecimal payAmount = new BigDecimal(payResult.get("payAmount"));
                        setOrderPayed(orderInfo.getId(), payAmount);
                        userOrderDto.setPayStatus(PayStatusEnum.SUCCESS.getKey());
                    }
                } catch (Exception e) {
                    logger.error("查询支付宝支付订单异常，orderSn = {}, paySn = {}", orderInfo.getOrderSn(), paySn, e);
                }
            }
        }
        userOrderDto.setGoods(goodsList);
        return userOrderDto;
    }

    /**
     * 获取订单总数
     *
     * @param merchantId 商户ID
     * @param storeId 店铺ID
     * @return
     * */
    @Override
    public BigDecimal getOrderCount(Integer merchantId, Integer storeId) {
        if (storeId != null && storeId > 0) {
            return mtOrderMapper.getStoreOrderCount(storeId);
        } else {
            return mtOrderMapper.getOrderCount(merchantId);
        }
    }

    /**
     * 获取订单数量
     *
     * @param merchantId 商户ID
     * @param storeId 店铺ID
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return
     * */
    @Override
    public BigDecimal getOrderCount(Integer merchantId, Integer storeId, Date beginTime, Date endTime) {
        if (storeId != null && storeId > 0) {
            return mtOrderMapper.getStoreOrderCountByTime(storeId, beginTime, endTime);
        } else {
            return mtOrderMapper.getOrderCountByTime(merchantId, beginTime, endTime);
        }
    }

    /**
     * 获取支付金额
     *
     * @param merchantId 商户ID
     * @param storeId 店铺ID
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return
     * */
    @Override
    public BigDecimal getPayMoney(Integer merchantId, Integer storeId, Date beginTime, Date endTime) {
        BigDecimal payMoney;
        if (storeId != null && storeId > 0) {
            payMoney = mtOrderMapper.getStorePayMoneyByTime(storeId, beginTime, endTime);
        } else {
            payMoney = mtOrderMapper.getPayMoneyByTime(merchantId, beginTime, endTime);
        }
        if (payMoney == null) {
            return new BigDecimal("0");
        }
        return payMoney;
    }

    /**
     * 获取支付人数
     *
     * @param merchantId 商户ID
     * @param storeId 店铺ID
     * @return
     * */
    @Override
    public Integer getPayUserCount(Integer merchantId, Integer storeId) {
        if (storeId != null && storeId > 0) {
            return mtOrderMapper.getStorePayUserCount(storeId);
        } else {
            return mtOrderMapper.getPayUserCount(merchantId);
        }
    }

    /**
     * 获取支付总金额
     *
     * @param merchantId 商户ID
     * @param storeId 店铺ID
     * @return
     * */
    @Override
    public BigDecimal getPayMoney(Integer merchantId, Integer storeId) {
        if (storeId != null && storeId > 0) {
            return mtOrderMapper.getStorePayMoney(storeId);
        } else {
            return mtOrderMapper.getPayMoney(merchantId);
        }
    }

    /**
     * 计算商品总价
     *
     * @param merchantId 商户ID
     * @param userId 会员ID
     * @param cartList 购物车列表
     * @param couponId 卡券ID
     * @param isUsePoint 使用积分数量
     * @param orderMode 订单模式
     * @return
     * */
    @Override
    public Map<String, Object> calculateCartGoods(Integer merchantId, Integer userId, List<MtCart> cartList, Integer couponId, boolean isUsePoint, String platform, String orderMode, String couponIds) {
        // 解析多卡叠加的卡券ID列表
        List<Integer> useCouponIds = parseCouponIds(couponIds, couponId);
        MtUser userInfo = memberService.queryMemberById(userId);

        // 设置是否不能用积分抵扣
        MtSetting pointSetting = settingService.querySettingByName(merchantId, SettingTypeEnum.POINT.getKey(), PointSettingEnum.CAN_USE_AS_MONEY.getKey());
        if (pointSetting != null && !pointSetting.getValue().equals(YesOrNoEnum.TRUE.getKey())) {
            isUsePoint = false;
        }

        List<ResCartDto> cartDtoList = new ArrayList<>();
        String basePath = settingService.getUploadBasePath();
        Double totalNum = 0.0;
        BigDecimal totalPrice = new BigDecimal("0");
        BigDecimal totalCanUsePointAmount = new BigDecimal("0");
        // 积分兑换商品：累计兑换所需积分、购物车是否含积分商品
        Integer totalExchangePoint = 0;
        Boolean hasPointGoods = false;
        BigDecimal memberDiscount = new BigDecimal("0");
        BigDecimal percent = new BigDecimal("0");
        Integer storeId = 0;
        if (cartList.size() > 0) {
            // 会员折扣（游客不参与）
            if (userInfo != null) {
                MtUserGrade userGrade = userGradeService.queryUserGradeById(userInfo.getMerchantId(), userInfo.getGradeId() != null ? userInfo.getGradeId() : 1, userId);
                if (userGrade != null && userGrade.getDiscount() != null && userGrade.getDiscount() > 0 && !YesOrNoEnum.YES.getKey().equals(userInfo.getIsStaff())) {
                    percent = new BigDecimal(userGrade.getDiscount()).divide(new BigDecimal("10"), BigDecimal.ROUND_CEILING, 4);
                    if (percent.compareTo(new BigDecimal("0")) <= 0) {
                        percent = new BigDecimal("1");
                    }
                }
            }
            for (MtCart cart : cartList) {
                if (storeId <= 0 && cart.getStoreId() != null) {
                    storeId = cart.getStoreId();
                }
                // 购物车商品信息
                MtGoods mtGoodsInfo = goodsService.queryGoodsById(cart.getGoodsId());
                if (mtGoodsInfo == null || !mtGoodsInfo.getStatus().equals(StatusEnum.ENABLED.getKey())) {
                    continue;
                }
                // 商品原价（SKU价格覆盖前，用于会员价差价换算）
                BigDecimal originalPrice = mtGoodsInfo.getPrice();
                // 取对应sku的价格
                MtGoodsSku cartSku = null;
                if (cart.getSkuId() != null && cart.getSkuId() > 0) {
                    cartSku = mtGoodsSkuMapper.selectById(cart.getSkuId());
                    if (cartSku != null && cartSku.getPrice().compareTo(new BigDecimal("0")) > 0) {
                        mtGoodsInfo.setPrice(cartSku.getPrice());
                    }
                }
                // 基础会员价基数：SKU级会员价优先，其次商品级会员价（多规格按差价平移到SKU）
                BigDecimal goodsMemberPrice = mtGoodsInfo.getMemberPrice();
                BigDecimal memberBase = null;
                BigDecimal skuMemberPrice = cartSku != null ? cartSku.getMemberPrice() : null;
                if (skuMemberPrice != null && skuMemberPrice.compareTo(new BigDecimal("0")) > 0) {
                    memberBase = skuMemberPrice;
                } else if (goodsMemberPrice != null && goodsMemberPrice.compareTo(new BigDecimal("0")) > 0) {
                    if (cartSku != null) {
                        memberBase = cartSku.getPrice().subtract(originalPrice.subtract(goodsMemberPrice));
                    } else {
                        memberBase = goodsMemberPrice;
                    }
                }
                // 基础会员价：有等级折扣时行价=会员价基数×等级折扣，否则按会员价原价；游客不享受会员价
                boolean useMemberPrice = memberBase != null && userInfo != null;
                if (memberBase != null && !useMemberPrice) {
                    mtGoodsInfo.setMemberPrice(new BigDecimal("0"));
                }
                if (useMemberPrice) {
                    if (memberBase.compareTo(new BigDecimal("0.01")) < 0) {
                        memberBase = new BigDecimal("0.01");
                    }
                    if (percent.compareTo(new BigDecimal("0")) > 0) {
                        mtGoodsInfo.setPrice(memberBase.multiply(percent).setScale(2, BigDecimal.ROUND_HALF_UP));
                    } else {
                        mtGoodsInfo.setPrice(memberBase.setScale(2, BigDecimal.ROUND_HALF_UP));
                    }
                    mtGoodsInfo.setMemberPrice(memberBase);
                }
                // 会员支付折扣（按原价打折；已按会员价计价的商品不叠加，避免双重优惠）
                boolean isDiscount = mtGoodsInfo.getIsMemberDiscount().equals(YesOrNoEnum.YES.getKey()) ? true : false;
                if (percent.compareTo(new BigDecimal("0")) > 0 && isDiscount && !useMemberPrice) {
                    BigDecimal discount = mtGoodsInfo.getPrice().subtract(mtGoodsInfo.getPrice().multiply(percent)).multiply(new BigDecimal(cart.getNum()));
                    memberDiscount = memberDiscount.add(discount);
                }
                totalNum = totalNum + cart.getNum();
                ResCartDto cartDto = new ResCartDto();
                cartDto.setId(cart.getId());
                cartDto.setGoodsId(cart.getGoodsId());
                cartDto.setNum(cart.getNum());
                cartDto.setSkuId(cart.getSkuId());
                cartDto.setUserId(cart.getUserId());
                // 购物车是否有效
                Boolean isEffect = true;
                if (cart.getSkuId() > 0) {
                    List<GoodsSpecValueDto> specList = goodsService.getSpecListBySkuId(cart.getSkuId());
                    cartDto.setSpecList(specList);
                }
                if (StringUtil.isNotEmpty(mtGoodsInfo.getLogo()) && (mtGoodsInfo.getLogo().indexOf(basePath) == -1)) {
                    mtGoodsInfo.setLogo(basePath + mtGoodsInfo.getLogo());
                }
                // 读取sku的数据
                if (cart.getSkuId() > 0) {
                    MtGoods mtGoods = new MtGoods();
                    BeanUtils.copyProperties(mtGoodsInfo, mtGoods);
                    MtGoodsSku mtGoodsSku = mtGoodsSkuMapper.selectById(cart.getSkuId());
                    if (mtGoodsSku != null) {
                        if (StringUtil.isNotEmpty(mtGoodsSku.getLogo()) && (mtGoodsSku.getLogo().indexOf(basePath) == -1)) {
                            mtGoods.setLogo(basePath + mtGoodsSku.getLogo());
                        }
                        if (mtGoodsSku.getWeight().compareTo(new BigDecimal("0")) > 0) {
                            mtGoods.setWeight(mtGoodsSku.getWeight());
                        }
                        // 已按会员价计价的商品保留会员价，不覆盖回SKU原价
                        if (!useMemberPrice) {
                            mtGoods.setPrice(mtGoodsSku.getPrice());
                        }
                        mtGoods.setLinePrice(mtGoodsSku.getLinePrice());
                        mtGoods.setStock(mtGoodsSku.getStock());
                    }
                    cartDto.setGoodsInfo(mtGoods);
                } else {
                    cartDto.setGoodsInfo(mtGoodsInfo);
                }
                if (mtGoodsInfo.getStock() != null && mtGoodsInfo.getStock() < cartDto.getNum()) {
                    isEffect = false;
                }
                cartDto.setIsEffect(isEffect);
                // 计算总价：积分兑换商品只累计所需积分，不参与现金金额计算
                if (YesOrNoEnum.YES.getKey().equals(mtGoodsInfo.getIsPointGoods())) {
                    hasPointGoods = true;
                    Integer pointPrice = mtGoodsInfo.getPointPrice() == null ? 0 : mtGoodsInfo.getPointPrice();
                    totalExchangePoint = totalExchangePoint + new BigDecimal(pointPrice).multiply(new BigDecimal(cart.getNum())).intValue();
                } else {
                    totalPrice = totalPrice.add(cartDto.getGoodsInfo().getPrice().multiply(new BigDecimal(cart.getNum())));
                    // 累加可用积分去抵扣的金额
                    if (mtGoodsInfo.getCanUsePoint() != null && mtGoodsInfo.getCanUsePoint().equals(YesOrNoEnum.YES.getKey())) {
                        totalCanUsePointAmount = totalCanUsePointAmount.add(cartDto.getGoodsInfo().getPrice().multiply(new BigDecimal(cart.getNum())));
                    }
                }
                cartDtoList.add(cartDto);
            }
        }

        Map<String, Object> result = new HashMap<>();

        // 可用卡券列表
        List<CouponDto> couponList = new ArrayList<>();
        List<String> statusList = Arrays.asList(UserCouponStatusEnum.UNUSED.getKey());
        List<MtUserCoupon> userCouponList = userCouponService.getUserCouponList(userId, statusList);
        if (userCouponList.size() > 0) {
            for (MtUserCoupon userCoupon : userCouponList) {
                MtCoupon couponInfo = couponService.queryCouponById(userCoupon.getCouponId());
                // 优惠券和储值卡才能使用
                if (couponInfo.getType().equals(CouponTypeEnum.COUPON.getKey()) || couponInfo.getType().equals(CouponTypeEnum.PRESTORE.getKey())) {
                    CouponDto couponDto = new CouponDto();
                    couponDto.setId(couponInfo.getId());
                    couponDto.setUserCouponId(userCoupon.getId());
                    couponDto.setName(couponInfo.getName());
                    couponDto.setAmount(userCoupon.getAmount());
                    couponDto.setStatus(UserCouponStatusEnum.DISABLE.getKey());
                    couponDto.setContent(couponInfo.getContent());
                    // 购物不能用专用的卡券
                    if (couponInfo.getUseFor() != null && StringUtil.isNotEmpty(couponInfo.getUseFor())) {
                        if (couponInfo.getUseFor().equals(CouponUseForEnum.MEMBER_GRADE.getKey())) {
                            continue;
                        }
                        if (couponInfo.getUseFor().equals(CouponUseForEnum.OFF_LINE_PAYMENT.getKey())) {
                            // 只有PC收银端能用
                            if (!platform.equals(PlatformTypeEnum.PC.getCode())) {
                                continue;
                            }
                        }
                    }
                    // 判断在当前门店是否适用
                    if (StringUtil.isNotEmpty(couponInfo.getStoreIds())) {
                        String[] storeIds = couponInfo.getStoreIds().split(",");
                        if (storeIds.length > 0 && storeId != null && !Arrays.asList(storeIds).contains(storeId.toString())) {
                            continue;
                        }
                    }
                    boolean isEffective = couponService.isCouponEffective(couponInfo, userCoupon);
                    // 优惠券
                    if (couponInfo.getType().equals(CouponTypeEnum.COUPON.getKey())) {
                        couponDto.setType(CouponTypeEnum.COUPON.getValue());
                        if (StringUtil.isEmpty(couponInfo.getOutRule()) || couponInfo.getOutRule().equals("0")) {
                            couponDto.setDescription("无使用门槛");
                            if (isEffective) {
                                couponDto.setStatus(UserCouponStatusEnum.UNUSED.getKey());
                            }
                        } else {
                            couponDto.setDescription("满" + couponInfo.getOutRule() + "元可用");
                            BigDecimal conditionAmount = new BigDecimal(couponInfo.getOutRule());
                            // 指定商品卡券的满减门槛基于适用商品金额判断
                            BigDecimal checkAmount = totalPrice;
                            if (couponInfo.getApplyGoods() != null && couponInfo.getApplyGoods().equals(ApplyGoodsEnum.PARK_GOODS.getKey())) {
                                checkAmount = getApplicableGoodsAmount(cartList, couponInfo.getId());
                            }
                            if (checkAmount.compareTo(conditionAmount) >= 0 && isEffective) {
                                couponDto.setStatus(UserCouponStatusEnum.UNUSED.getKey());
                            }
                        }
                    } else if (couponInfo.getType().equals(CouponTypeEnum.PRESTORE.getKey())) {
                        // 储值卡
                        couponDto.setType(CouponTypeEnum.PRESTORE.getValue());
                        couponDto.setDescription("无使用门槛");
                        couponDto.setAmount(userCoupon.getBalance());
                        // 余额须大于0
                        if (isEffective && (userCoupon.getBalance().compareTo(new BigDecimal("0")) > 0)) {
                            couponDto.setStatus(UserCouponStatusEnum.UNUSED.getKey());
                        }
                    }
                    // 适用商品
                    if (userCoupon != null) {
                        if (couponInfo.getApplyGoods() != null && couponInfo.getApplyGoods().equals(ApplyGoodsEnum.PARK_GOODS.getKey())) {
                            List<MtCouponGoods> couponGoodsList = mtCouponGoodsMapper.getCouponGoods(couponInfo.getId());
                            if (couponGoodsList != null && couponGoodsList.size() > 0 && cartList.size() > 0) {
                                List<Integer> applyGoodsIds = new ArrayList<>();
                                List<Integer> goodsIds = new ArrayList<>();
                                for (MtCouponGoods mtCouponGoods : couponGoodsList) {
                                    applyGoodsIds.add(mtCouponGoods.getGoodsId());
                                }
                                for (MtCart mtCart : cartList) {
                                    goodsIds.add(mtCart.getGoodsId());
                                }
                                List<Integer> intersection = applyGoodsIds.stream()
                                        .filter(goodsIds::contains)
                                        .collect(Collectors.toList());
                                if (intersection.size() == 0) {
                                    couponDto.setStatus(UserCouponStatusEnum.DISABLE.getKey());
                                }
                            }
                        }
                    }
                    if (couponInfo.getExpireType().equals(CouponExpireTypeEnum.FIX.getKey())) {
                        couponDto.setEffectiveDate(DateUtil.formatDate(couponInfo.getBeginTime(), "yyyy.MM.dd HH:mm") + "~" + DateUtil.formatDate(couponInfo.getEndTime(), "yyyy.MM.dd HH:mm"));
                    }
                    if (couponInfo.getExpireType().equals(CouponExpireTypeEnum.FLEX.getKey())) {
                        couponDto.setEffectiveDate(DateUtil.formatDate(userCoupon.getCreateTime(), "yyyy.MM.dd HH:mm") + "~" + DateUtil.formatDate(userCoupon.getExpireTime(), "yyyy.MM.dd HH:mm"));
                    }
                    if (couponDto.getStatus().equals(UserCouponStatusEnum.UNUSED.getKey())) {
                        couponList.add(couponDto);
                    }
                }
            }
        }

        // 使用的卡券（支持多卡叠加）
        Map<Integer, MtUserCoupon> useUserCouponMap = new HashMap<>();
        Map<Integer, MtCoupon> useCouponInfoMap = new HashMap<>();
        BigDecimal couponAmount = new BigDecimal("0");
        BigDecimal couponApplyGoodsAmount = new BigDecimal("0");

        if (!useCouponIds.isEmpty()) {
            for (Integer cid : useCouponIds) {
                MtUserCoupon userCouponInfo = userCouponService.getUserCouponDetail(cid);
                if (userCouponInfo != null) {
                    MtCoupon couponInfo = couponService.queryCouponById(userCouponInfo.getCouponId());
                    if (couponInfo != null) {
                        boolean isEffective = couponService.isCouponEffective(couponInfo, userCouponInfo);
                        if (isEffective && userCouponInfo.getUserId().equals(userId)) {
                            // 计算卡券适用商品的金额（指定商品时，抵扣上限为适用商品小计）
                            BigDecimal applicableAmount = totalPrice;
                            if (couponInfo.getApplyGoods() != null && couponInfo.getApplyGoods().equals(ApplyGoodsEnum.PARK_GOODS.getKey())) {
                                applicableAmount = getApplicableGoodsAmount(cartList, couponInfo.getId());
                                if (applicableAmount.compareTo(BigDecimal.ZERO) <= 0) {
                                    continue;
                                }
                                couponApplyGoodsAmount = couponApplyGoodsAmount.add(applicableAmount);
                            }
                            // 只允许储值卡叠加
                            if (couponInfo.getType().equals(CouponTypeEnum.PRESTORE.getKey()) && userCouponInfo.getBalance().compareTo(BigDecimal.ZERO) > 0) {
                                useUserCouponMap.put(cid, userCouponInfo);
                                useCouponInfoMap.put(cid, couponInfo);
                                BigDecimal availableBalance = userCouponInfo.getBalance();
                                BigDecimal remaining = totalPrice.subtract(couponAmount);
                                // 抵扣上限 = min(剩余应付金额, 适用商品金额)
                                BigDecimal maxDeduct = remaining.min(applicableAmount);
                                if (availableBalance.compareTo(maxDeduct) > 0) {
                                    couponAmount = couponAmount.add(maxDeduct);
                                } else {
                                    couponAmount = couponAmount.add(availableBalance);
                                }
                            } else if (couponInfo.getType().equals(CouponTypeEnum.COUPON.getKey())) {
                                // 优惠券仅支持单张，取第一张有效优惠券
                                if (useUserCouponMap.isEmpty() && useCouponInfoMap.isEmpty()) {
                                    useUserCouponMap.put(cid, userCouponInfo);
                                    useCouponInfoMap.put(cid, couponInfo);
                                    if (couponInfo.getContent().equals(CouponContentEnum.PERCENT.getKey())) {
                                        // 折扣券计算：基于适用商品金额计算折扣
                                        BigDecimal disc = userCouponInfo.getAmount().divide(new BigDecimal("100"), BigDecimal.ROUND_CEILING, 4);
                                        couponAmount = applicableAmount.multiply(new BigDecimal("1").subtract(disc));
                                    } else {
                                        // 满减券：面额上限为适用商品金额
                                        couponAmount = couponInfo.getAmount().min(applicableAmount);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 支付金额 = 商品总额 - 卡券抵扣金额
        BigDecimal payPrice = totalPrice.subtract(couponAmount);

        // 可用积分、可用积分金额
        Integer myPoint = userInfo != null && userInfo.getPoint() != null ? userInfo.getPoint() : 0;
        Integer usePoint = 0;
        BigDecimal usePointAmount = new BigDecimal("0");
        if (hasPointGoods) {
            // 积分兑换商品：本单直接消耗 totalExchangePoint 积分，不做"积分抵现金"换算
            usePoint = totalExchangePoint;
        } else {
            MtSetting setting = settingService.querySettingByName(merchantId, SettingTypeEnum.POINT.getKey(), PointSettingEnum.EXCHANGE_NEED_POINT.getKey());
            if (myPoint > 0 && setting != null && isUsePoint) {
                if (StringUtil.isNotEmpty(setting.getValue()) && !setting.getValue().equals("0")) {
                    BigDecimal usePoints = new BigDecimal(myPoint);
                    usePointAmount = usePoints.divide(new BigDecimal(setting.getValue()), BigDecimal.ROUND_CEILING, 4);
                    usePoint = myPoint;
                    if (usePointAmount.compareTo(totalCanUsePointAmount) >= 0) {
                        usePointAmount = totalCanUsePointAmount;
                        usePoint = totalCanUsePointAmount.multiply(new BigDecimal(setting.getValue())).intValue();
                    }
                }
            }

            // 积分金额不能大于支付金额
            if (usePointAmount.compareTo(payPrice) > 0 && isUsePoint) {
                usePointAmount = payPrice;
                BigDecimal usePoints = payPrice.multiply(new BigDecimal(setting.getValue()));
                usePoint = usePoints.intValue();
            }

            // 支付金额 = 商品总额 - 积分抵扣金额
            payPrice = payPrice.subtract(usePointAmount);
        }

        // 配送费用
        BigDecimal deliveryFee = new BigDecimal("0");
        MtSetting mtSetting = settingService.querySettingByName(merchantId, SettingTypeEnum.ORDER.getKey(), OrderSettingEnum.DELIVERY_FEE.getKey());
        if (mtSetting != null && StringUtil.isNotEmpty(mtSetting.getValue()) && orderMode.equals(OrderModeEnum.EXPRESS.getKey())) {
            deliveryFee = new BigDecimal(mtSetting.getValue());
        }

        payPrice = payPrice.add(deliveryFee).subtract(memberDiscount);
        BigDecimal discount = totalPrice.subtract(payPrice).divide(new BigDecimal("10"), BigDecimal.ROUND_CEILING, 2);

        if (payPrice.compareTo(new BigDecimal("0")) < 0) {
            payPrice = new BigDecimal("0");
        }

        result.put("list", cartDtoList);
        result.put("totalNum", totalNum);
        result.put("totalPrice", totalPrice);
        result.put("payPrice", payPrice);
        result.put("couponList", couponList);
        // 兼容旧版：返回第一张卡券信息
        if (!useCouponInfoMap.isEmpty()) {
            Map.Entry<Integer, MtCoupon> firstEntry = useCouponInfoMap.entrySet().iterator().next();
            result.put("useCouponInfo", firstEntry.getValue());
            result.put("useCouponInfoList", useCouponInfoMap);
            result.put("useUserCouponMap", useUserCouponMap);
        } else {
            result.put("useCouponInfo", null);
            result.put("useCouponInfoList", new HashMap<>());
            result.put("useUserCouponMap", new HashMap<>());
        }
        result.put("usePoint", usePoint);
        result.put("myPoint", myPoint);
        result.put("exchangePoint", totalExchangePoint);
        result.put("hasPointGoods", hasPointGoods);
        result.put("couponAmount", couponAmount);
        result.put("usePointAmount", usePointAmount);
        result.put("deliveryFee", deliveryFee);
        result.put("discount", discount);
        if (memberDiscount.compareTo(new BigDecimal("0")) > 0) {
            result.put("memberDiscount", (new BigDecimal("10").multiply(percent)));
        } else {
            result.put("memberDiscount", 0);
        }

        return result;
    }

    /**
     * 计算卡券适用商品的总金额（指定商品类型的卡券）
     *
     * @param cartList 购物车列表
     * @param couponId 卡券ID
     * @return 适用商品的总金额
     * */
    private BigDecimal getApplicableGoodsAmount(List<MtCart> cartList, Integer couponId) {
        List<MtCouponGoods> couponGoodsList = mtCouponGoodsMapper.getCouponGoods(couponId);
        if (couponGoodsList == null || couponGoodsList.isEmpty()) {
            return BigDecimal.ZERO;
        }
        List<Integer> applyGoodsIds = couponGoodsList.stream()
                .map(MtCouponGoods::getGoodsId)
                .collect(Collectors.toList());
        BigDecimal applicableAmount = BigDecimal.ZERO;
        for (MtCart cart : cartList) {
            if (applyGoodsIds.contains(cart.getGoodsId())) {
                MtGoods mtGoodsInfo = goodsService.queryGoodsById(cart.getGoodsId());
                if (mtGoodsInfo == null || !mtGoodsInfo.getStatus().equals(StatusEnum.ENABLED.getKey())) {
                    continue;
                }
                // 取对应sku的价格
                if (cart.getSkuId() != null && cart.getSkuId() > 0) {
                    MtGoodsSku mtGoodsSku = mtGoodsSkuMapper.selectById(cart.getSkuId());
                    if (mtGoodsSku != null && mtGoodsSku.getPrice().compareTo(BigDecimal.ZERO) > 0) {
                        mtGoodsInfo.setPrice(mtGoodsSku.getPrice());
                    }
                }
                applicableAmount = applicableAmount.add(mtGoodsInfo.getPrice().multiply(new BigDecimal(cart.getNum())));
            }
        }
        return applicableAmount;
    }

    /**
     * 获取会员支付金额
     *
     * @param userId 会员ID
     * @return
     * */
    @Override
    public BigDecimal getUserPayMoney(Integer userId) {
        return mtOrderMapper.getUserPayMoney(userId);
    }

    /**
     * 获取会员订单数
     *
     * @param userId 会员ID
     * @return
     * */
    @Override
    public Integer getUserPayOrderCount(Integer userId) {
        return mtOrderMapper.getUserPayOrderCount(userId);
    }

    /**
     * 获取等待分佣的订单列表
     *
     * @param dateTime 时间
     * @return
     * */
    @Override
    public List<MtOrder> getTobeCommissionOrderList(String dateTime) {
        return mtOrderMapper.getTobeCommissionOrderList(dateTime);
    }

    /**
     * 提交充值订单
     * */
    @Override
    public MtOrder doRecharge(HttpServletRequest request, RechargeParam rechargeParam) throws BusinessCheckException {
        Integer storeId = StringUtil.isEmpty(request.getHeader("storeId")) ? 0 : Integer.parseInt(request.getHeader("storeId"));
        String platform = request.getHeader("platform") == null ? "" : request.getHeader("platform");
        String merchantNo = request.getHeader("merchantNo") == null ? "" : request.getHeader("merchantNo");

        String rechargeAmount = rechargeParam.getRechargeAmount() == null ? "" : rechargeParam.getRechargeAmount();
        String customAmount = rechargeParam.getCustomAmount() == null ? "" : rechargeParam.getCustomAmount();
        if (StringUtil.isEmpty(rechargeAmount) && StringUtil.isEmpty(customAmount)) {
            throw new BusinessCheckException("请确认充值金额");
        }
        if (rechargeParam.getMemberId() == null || rechargeParam.getMemberId() < 1) {
            throw new BusinessCheckException("请确认充值会员信息");
        }

        Integer merchantId = merchantService.getMerchantId(merchantNo);
        // 收银台等后台场景不会传 merchantNo，此时取当前登录账号所属商户、店铺
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if ((merchantId == null || merchantId <= 0) && accountInfo != null) {
            merchantId = accountInfo.getMerchantId();
        }
        if ((storeId == null || storeId <= 0) && accountInfo != null && accountInfo.getStoreId() != null) {
            storeId = accountInfo.getStoreId();
        }

        // 充值赠送金额
        String ruleParam = "";
        MtSetting mtSetting = settingService.querySettingByName(merchantId, SettingTypeEnum.BALANCE.getKey(), BalanceSettingEnum.RECHARGE_RULE.getKey());
        if (StringUtil.isNotEmpty(rechargeAmount) && mtSetting != null) {
            if (!mtSetting.getStatus().equals(StatusEnum.ENABLED.getKey())) {
                throw new BusinessCheckException("当前未开启充值功能");
            }
            if (mtSetting.getValue() != null && StringUtil.isNotEmpty(mtSetting.getValue())) {
                String rules[] = mtSetting.getValue().split(",");
                for (String rule : rules) {
                    String amountArr[] = rule.split("_");
                    if (amountArr.length >= 2) {
                        if (amountArr[0].equals(rechargeAmount)) {
                            ruleParam = rule;
                            break;
                        }
                    }
                }
            }
        }

        // 自定义充值没有赠送金额（金额支持小数，不能用整型解析否则会抛异常）
        BigDecimal customAmountDecimal = new BigDecimal("0");
        if (StringUtil.isNotEmpty(customAmount)) {
            try {
                customAmountDecimal = new BigDecimal(customAmount);
            } catch (Exception e) {
                throw new BusinessCheckException("请确认充值金额");
            }
        }
        BigDecimal planAmount = new BigDecimal("0");
        if (StringUtil.isNotEmpty(rechargeAmount)) {
            try {
                planAmount = new BigDecimal(rechargeAmount);
            } catch (Exception e) {
                throw new BusinessCheckException("请确认充值金额");
            }
        }
        if (customAmountDecimal.compareTo(new BigDecimal("0")) > 0 && planAmount.compareTo(new BigDecimal("0")) <= 0) {
            rechargeAmount = customAmountDecimal.toPlainString();
            ruleParam = rechargeAmount + "_0";
        }

        if (StringUtil.isEmpty(ruleParam)) {
            ruleParam = rechargeAmount + "_0";
        }

        BigDecimal amount = new BigDecimal(rechargeAmount);
        if (amount.compareTo(new BigDecimal("0")) <= 0) {
            throw new BusinessCheckException("请确认充值金额");
        }

        OrderDto orderDto = new OrderDto();
        orderDto.setType(OrderTypeEnum.RECHARGE.getKey());
        orderDto.setUserId(rechargeParam.getMemberId());
        orderDto.setStoreId(storeId);
        orderDto.setAmount(amount);
        // 充值订单应付金额 = 充值金额，避免 payAmount 为 0 被当作无需支付
        orderDto.setPayAmount(amount);
        orderDto.setDiscount(new BigDecimal("0"));
        orderDto.setDeliveryFee(new BigDecimal("0"));
        orderDto.setOperator(accountInfo == null ? "" : accountInfo.getAccountName());
        orderDto.setUsePoint(0);
        orderDto.setRemark("会员充值");
        orderDto.setParam(ruleParam);
        orderDto.setStatus(OrderStatusEnum.CREATED.getKey());
        orderDto.setPayStatus(PayStatusEnum.WAIT.getKey());
        orderDto.setPointAmount(new BigDecimal("0"));
        orderDto.setOrderMode("");
        orderDto.setCouponId(0);
        orderDto.setPlatform(platform);
        orderDto.setMerchantId(merchantId);

        return saveOrder(orderDto);
    }

    /**
     * 解析卡券ID列表（支持逗号分隔的多卡叠加使用）
     * @param couponIds  逗号分隔的卡券ID字符串，如 "101,102,103"
     * @param couponId   单卡券ID（兼容旧版）
     * @return 卡券ID列表
     */
    private List<Integer> parseCouponIds(String couponIds, Integer couponId) {
        List<Integer> idList = new ArrayList<>();
        if (StringUtil.isNotEmpty(couponIds)) {
            String[] ids = couponIds.split(",");
            Set<Integer> idSet = new HashSet<>();
            for (String id : ids) {
                if (StringUtil.isNotEmpty(id.trim())) {
                    try {
                        int uid = Integer.parseInt(id.trim());
                        if (uid > 0 && !idSet.contains(uid)) {
                            idList.add(uid);
                            idSet.add(uid);
                        }
                    } catch (NumberFormatException e) {
                        // 跳过非法格式
                    }
                }
            }
        } else if (couponId != null && couponId > 0) {
            // 兼容旧版单卡参数
            idList.add(couponId);
        }
        return idList;
    }

    /**
     * 获取待核销订单数量（已支付、到店自提、未核销的实物订单）
     *
     * @param merchantId 商户ID
     * @param storeId 店铺ID
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 待核销订单数量
     * */
    @Override
    public Long getTodoOrderCount(Integer merchantId, Integer storeId, Date beginTime, Date endTime) {
        LambdaQueryWrapper<MtOrder> lambdaQueryWrapper = Wrappers.lambdaQuery();
        lambdaQueryWrapper.ne(MtOrder::getStatus, OrderStatusEnum.DELETED.getKey());
        lambdaQueryWrapper.eq(MtOrder::getPayStatus, PayStatusEnum.SUCCESS.getKey());
        lambdaQueryWrapper.eq(MtOrder::getConfirmStatus, YesOrNoEnum.NO.getKey());
        lambdaQueryWrapper.in(MtOrder::getType, OrderTypeEnum.GOODS.getKey(), OrderTypeEnum.EXCHANGE.getKey());
        lambdaQueryWrapper.eq(MtOrder::getOrderMode, OrderModeEnum.ONESELF.getKey());
        lambdaQueryWrapper.eq(MtOrder::getMerchantId, merchantId);
        if (storeId != null && storeId > 0) {
            lambdaQueryWrapper.eq(MtOrder::getStoreId, storeId);
        }
        lambdaQueryWrapper.ge(MtOrder::getCreateTime, beginTime);
        lambdaQueryWrapper.le(MtOrder::getCreateTime, endTime);
        return mtOrderMapper.selectCount(lambdaQueryWrapper);
    }
}
