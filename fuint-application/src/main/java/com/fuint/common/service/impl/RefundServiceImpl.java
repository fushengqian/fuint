package com.fuint.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fuint.common.dto.order.AddressDto;
import com.fuint.common.dto.order.OrderDto;
import com.fuint.common.dto.order.RefundDto;
import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.*;
import com.fuint.common.param.RefundPage;
import com.fuint.common.service.*;
import com.fuint.common.util.DateUtil;
import com.fuint.framework.annoation.OperationServiceLog;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.ResponseObject;
import com.fuint.module.clientApi.request.RefundListRequest;
import org.springframework.beans.factory.annotation.Autowired;
import com.fuint.repository.mapper.*;
import com.fuint.repository.model.*;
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

import java.math.BigDecimal;
import java.util.*;

/**
 * 售后接口实现类
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Service
@AllArgsConstructor(onConstructor_= {@Lazy})
public class RefundServiceImpl extends ServiceImpl<MtRefundMapper, MtRefund> implements RefundService {

    private static final Logger logger = LoggerFactory.getLogger(RefundServiceImpl.class);

    private MtPointMapper mtPointMapper;

    @Autowired
    private MtUserMapper mtUserMapper;

    private MtRefundMapper mtRefundMapper;

    private MtConfirmLogMapper mtConfirmLogMapper;

    private MtUserCouponMapper mtUserCouponMapper;

    private MtGoodsSkuMapper mtGoodsSkuMapper;

    private MtGoodsMapper mtGoodsMapper;

    private MtOrderGoodsMapper mtOrderGoodsMapper;

    /**
     * 卡券接口
     * */
    private CouponService couponService;

    /**
     * 积分相关接口
     * */
    private PointService pointService;

    /**
     * 订单服务接口
     * */
    private OrderService orderService;

    /**
     * 系统设置服务接口
     * */
    private SettingService settingService;

    /**
     * 订单支付单服务接口
     * */
    private OrderPayService orderPayService;

    /**
     * 余额服务接口
     * */
    private BalanceService balanceService;

    /**
     * 分佣记录服务接口（推荐奖励追回）
     * */
    private CommissionLogService commissionLogService;

    /**
     * 微信服务接口
     * */
    private WeixinService weixinService;

    /**
     * 支付宝服务接口
     * */
    private AlipayService alipayService;

    /**
     * 店铺接口
     */
    private StoreService storeService;

    /**
     * 会员服务接口
     * */
    private MemberService memberService;

    /**
     * 库存服务接口
     * */
    private StockService stockService;

    /**
     * 分页查询售后订单列表
     *
     * @param refundPage
     * @return
     */
    @Override
    public PaginationResponse<RefundDto> getRefundListByPagination(RefundPage refundPage) {
        Page<MtBanner> pageHelper = PageHelper.startPage(refundPage.getPage(), refundPage.getPageSize());
        LambdaQueryWrapper<MtRefund> lambdaQueryWrapper = Wrappers.lambdaQuery();
        lambdaQueryWrapper.ne(MtRefund::getStatus, StatusEnum.DISABLE.getKey());
        Integer merchantId = refundPage.getMerchantId();
        if (merchantId != null) {
            lambdaQueryWrapper.eq(MtRefund::getMerchantId, merchantId);
        }
        String remark = refundPage.getRemark();
        if (StringUtils.isNotBlank(remark)) {
            lambdaQueryWrapper.like(MtRefund::getRemark, remark);
        }
        String status = refundPage.getStatus();
        if (StringUtils.isNotBlank(status)) {
            lambdaQueryWrapper.eq(MtRefund::getStatus, status);
        }
        Integer orderId = refundPage.getOrderId();
        if (orderId != null) {
            lambdaQueryWrapper.eq(MtRefund::getOrderId, orderId);
        }
        Integer userId = refundPage.getUserId();
        if (userId != null && userId > 0) {
            lambdaQueryWrapper.eq(MtRefund::getUserId, userId);
        }
        Integer storeId = refundPage.getStoreId();
        if (storeId != null) {
            lambdaQueryWrapper.eq(MtRefund::getStoreId, storeId);
        }
        String startTime = refundPage.getStartTime();
        String endTime = refundPage.getEndTime();
        if (StringUtil.isNotEmpty(startTime)) {
            lambdaQueryWrapper.ge(MtRefund::getCreateTime, startTime);
        }
        if (StringUtil.isNotEmpty(endTime)) {
            lambdaQueryWrapper.le(MtRefund::getCreateTime, endTime);
        }
        lambdaQueryWrapper.orderByDesc(MtRefund::getId);
        List<MtRefund> refundList = mtRefundMapper.selectList(lambdaQueryWrapper);
        List<RefundDto> dataList = new ArrayList<>();
        if (refundList != null && refundList.size() > 0) {
            for (MtRefund mtRefund : refundList) {
                 RefundDto refundDto = new RefundDto();
                 BeanUtils.copyProperties(mtRefund, refundDto);
                 refundDto.setCreateTime(DateUtil.formatDate(mtRefund.getCreateTime(), "yyyy-MM-dd HH:mm"));
                 refundDto.setUpdateTime(DateUtil.formatDate(mtRefund.getCreateTime(), "yyyy-MM-dd HH:mm"));
                 if (refundDto.getStoreId() != null && refundDto.getStoreId() > 0) {
                     MtStore mtStore = storeService.queryStoreById(refundDto.getStoreId());
                     refundDto.setStoreInfo(mtStore);
                 }
                 if (refundDto.getOrderId() != null && refundDto.getOrderId() > 0) {
                     UserOrderDto orderDto = orderService.getOrderById(refundDto.getOrderId());
                     refundDto.setOrderInfo(orderDto);
                 }
                 dataList.add(refundDto);
            }
        }
        PageRequest pageRequest = PageRequest.of(refundPage.getPage(), refundPage.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<RefundDto> paginationResponse = new PaginationResponse(pageImpl, RefundDto.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);

        return paginationResponse;
    }

    /**
     * 获取用户售后订单列表
     *
     * @param  param 查询参数
     * @return
     * */
    @Override
    public ResponseObject getUserRefundList(RefundListRequest param) {
        Page<MtBanner> pageHelper = PageHelper.startPage(param.getPage(), param.getPageSize());
        LambdaQueryWrapper<MtRefund> lambdaQueryWrapper = Wrappers.lambdaQuery();

        Integer merchantId = param.getMerchantId();
        if (merchantId != null && merchantId > 0) {
            lambdaQueryWrapper.like(MtRefund::getMerchantId, merchantId);
        }

        Integer storeId = param.getStoreId();
        if (storeId != null && storeId > 0) {
            lambdaQueryWrapper.eq(MtRefund::getStoreId, storeId);
        }

        Integer userId = param.getUserId();
        if (userId != null && userId > 0) {
            lambdaQueryWrapper.eq(MtRefund::getUserId, userId);
        }

        String status = param.getStatus();
        if (StringUtils.isNotBlank(status)) {
            lambdaQueryWrapper.eq(MtRefund::getStatus, status);
        }

        String keyword = param.getKeyword();
        if (StringUtils.isNotBlank(keyword)) {
            MtUser userInfo = memberService.queryMemberByMobile(merchantId, keyword);
            MtOrder orderInfo = orderService.getOrderInfoByOrderSn(keyword);
            if (userInfo != null) {
                lambdaQueryWrapper.eq(MtRefund::getUserId, userInfo.getId());
            } else if (orderInfo != null) {
                lambdaQueryWrapper.eq(MtRefund::getOrderId, orderInfo.getId());
            } else {
                lambdaQueryWrapper.eq(MtRefund::getOrderId, -1);
            }
        }

        lambdaQueryWrapper.orderByDesc(MtRefund::getId);
        List<MtRefund> refundList = mtRefundMapper.selectList(lambdaQueryWrapper);

        List<RefundDto> dataList = new ArrayList<>();
        if (refundList != null && refundList.size() > 0) {
            for (MtRefund mtRefund : refundList) {
                 RefundDto refundDto = new RefundDto();
                 BeanUtils.copyProperties(mtRefund, refundDto);
                 UserOrderDto orderDto = orderService.getOrderById(mtRefund.getOrderId());
                 if (mtRefund.getImages() != null && StringUtil.isNotEmpty(mtRefund.getImages())) {
                     refundDto.setImageList(buildRefundImageList(mtRefund.getImages()));
                 }
                 refundDto.setOrderInfo(orderDto);
                 refundDto.setCreateTime(DateUtil.formatDate(mtRefund.getCreateTime(), "yyyy.MM.dd HH:mm"));
                 refundDto.setUpdateTime(DateUtil.formatDate(mtRefund.getUpdateTime(), "yyyy.MM.dd HH:mm"));

                 if (mtRefund.getStatus().equals(RefundStatusEnum.CREATED.getKey())) {
                     refundDto.setStatusText(RefundStatusEnum.CREATED.getValue());
                 }
                 if (mtRefund.getStatus().equals(RefundStatusEnum.APPROVED.getKey())) {
                     refundDto.setStatusText(RefundStatusEnum.APPROVED.getValue());
                 }
                 if (mtRefund.getStatus().equals(RefundStatusEnum.REJECT.getKey())) {
                     refundDto.setStatusText(RefundStatusEnum.REJECT.getValue());
                 }
                 if (mtRefund.getStatus().equals(RefundStatusEnum.CANCEL.getKey())) {
                     refundDto.setStatusText(RefundStatusEnum.CANCEL.getValue());
                 }
                 if (mtRefund.getStatus().equals(RefundStatusEnum.COMPLETE.getKey())) {
                     refundDto.setStatusText(RefundStatusEnum.COMPLETE.getValue());
                 }
                 dataList.add(refundDto);
            }
        }

        PageRequest pageRequest = PageRequest.of(param.getPage(), param.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<RefundDto> paginationResponse = new PaginationResponse(pageImpl, RefundDto.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);

        return new ResponseObject(200, "查询成功", paginationResponse);
    }

    /**
     * 创建售后订单
     *
     * @param refundDto 订单参数
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "提交售后订单")
    public MtRefund createRefund(RefundDto refundDto) {
        MtRefund refund = new MtRefund();
        if (refundDto.getId() != null) {
            refund.setId(refund.getId());
        }
        refund.setMerchantId(refundDto.getMerchantId());
        refund.setStoreId(refundDto.getStoreId());

        // 检查是否已存在
        Map<String, Object> params = new HashMap<>();
        params.put("USER_ID", refundDto.getUserId().toString());
        params.put("ORDER_ID", refundDto.getOrderId().toString());
        List<MtRefund> result = mtRefundMapper.selectByMap(params);

        if (result.size() > 0) {
            refund = result.get(0);
            refund.setUpdateTime(new Date());
            if (refundDto.getRemark() != null && StringUtil.isNotEmpty(refundDto.getRemark())) {
                refund.setRemark(refund.getRemark() + "|" + refundDto.getRemark());
            }
            mtRefundMapper.updateById(refund);
            return refund;
        }

        refund.setOrderId(refundDto.getOrderId());
        refund.setUserId(refundDto.getUserId());
        refund.setRemark(refundDto.getRemark());
        refund.setType(refundDto.getType());
        refund.setMerchantId(refundDto.getMerchantId());
        refund.setStoreId(refundDto.getStoreId());
        refund.setAmount(refundDto.getAmount());
        if (refundDto.getImages() != null && StringUtil.isNotEmpty(refundDto.getImages()) && refundDto.getImages().length() > 5) {
            refund.setImages(String.join(",", refundDto.getImages()));
        }
        refund.setStatus(RefundStatusEnum.CREATED.getKey());
        refund.setUpdateTime(new Date());
        refund.setCreateTime(new Date());

        mtRefundMapper.insert(refund);
        return refund;
    }

    /**
     * 根据ID获取订单详情
     *
     * @param  id 售后订单ID
     * @return
     */
    /**
     * 组装售后凭证图片访问地址：相对路径拼上传前缀，已是完整URL则保留，过滤无效数据
     */
    private List<String> buildRefundImageList(String raw) {
        String basePath = settingService.getUploadBasePath();
        List<String> images = new ArrayList<>();
        if (StringUtil.isBlank(raw)) {
            return images;
        }
        for (String item : raw.split(",")) {
            String img = item.trim();
            if (StringUtil.isBlank(img) || img.contains("[object Object]")) {
                continue;
            }
            if (img.indexOf("http") != 0 && StringUtil.isNotEmpty(basePath) && img.indexOf(basePath) != 0) {
                img = basePath + img;
            }
            images.add(img);
        }
        return images;
    }

    @Override
    public RefundDto getRefundById(Integer id) {
        MtRefund mtRefund = mtRefundMapper.selectById(id);
        if (mtRefund != null) {
            RefundDto refundDto = new RefundDto();
            BeanUtils.copyProperties(mtRefund, refundDto);
            UserOrderDto orderDto = orderService.getOrderById(mtRefund.getOrderId());
            if (mtRefund.getImages() != null && StringUtil.isNotEmpty(mtRefund.getImages())) {
                refundDto.setImageList(buildRefundImageList(mtRefund.getImages()));
            }
            refundDto.setOrderInfo(orderDto);
            // 退货地址
            AddressDto address = new AddressDto();
            if (orderDto.getStoreInfo() != null) {
                address.setMobile(orderDto.getStoreInfo().getPhone());
                address.setName(orderDto.getStoreInfo().getContact());
                address.setDetail(orderDto.getStoreInfo().getAddress());
            }
            refundDto.setAddress(address);
            return refundDto;
        }
        return null;
    }

    /**
     * 根据订单ID获取售后订单信息
     *
     * @param  orderId 订单ID
     * @return
     */
    @Override
    public MtRefund getRefundByOrderId(Integer orderId) {
        Map<String, Object> params = new HashMap<>();
        params.put("ORDER_ID", orderId.toString());
        List<MtRefund> refunds = mtRefundMapper.selectByMap(params);
        if (refunds != null && refunds.size() > 0) {
            return refunds.get(0);
        }
        return null;
    }

    /**
     * 修改售后订单
     *
     * @param  refundDto
     * @throws BusinessCheckException
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "更新售后订单")
    public MtRefund updateRefund(RefundDto refundDto, AccountInfo accountInfo) throws BusinessCheckException {
        MtRefund mtRefund = mtRefundMapper.selectById(refundDto.getId());
        if (mtRefund == null) {
            throw new BusinessCheckException("该售后订单状态异常");
        }

        if (accountInfo.getMerchantId() > 0 && !accountInfo.getMerchantId().equals(mtRefund.getMerchantId())) {
            throw new BusinessCheckException("不同商户，没有操作权限");
        }

        // 已同意的不能再设置为已拒绝
        if ((refundDto.getStatus() != null) && (!refundDto.getStatus().equals(RefundStatusEnum.COMPLETE.getKey())) && (mtRefund.getStatus().equals(RefundStatusEnum.COMPLETE.getKey()))) {
            throw new BusinessCheckException("该售后订单已完成，不能再改成其他状态");
        }

        mtRefund.setId(refundDto.getId());
        mtRefund.setUpdateTime(new Date());

        if (null != refundDto.getOperator()) {
            mtRefund.setOperator(refundDto.getOperator());
        }
        if (null != refundDto.getStatus()) {
            mtRefund.setStatus(refundDto.getStatus());
        }
        if (null != refundDto.getRemark()) {
            mtRefund.setRemark(refundDto.getRemark());
        }
        if (null != refundDto.getExpressName()) {
            mtRefund.setExpressName(refundDto.getExpressName());
        }
        if (null != refundDto.getExpressNo()) {
            mtRefund.setExpressNo(refundDto.getExpressNo());
        }
        if (null != refundDto.getRejectReason()) {
            mtRefund.setRejectReason(refundDto.getRejectReason());
        }

        mtRefundMapper.updateById(mtRefund);
        return mtRefund;
    }

    /**
     * 同意售后订单
     *
     * @param  refundDto
     * @throws BusinessCheckException
     * @return
     * */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "同意售后订单")
    public MtRefund agreeRefund(RefundDto refundDto, AccountInfo accountInfo) throws BusinessCheckException {
        MtRefund refund = mtRefundMapper.selectById(refundDto.getId());
        if (null == refund) {
            throw new BusinessCheckException("该售后订单状态异常");
        }

        if (accountInfo.getMerchantId() > 0 && !accountInfo.getMerchantId().equals(refund.getMerchantId())) {
            throw new BusinessCheckException("不同商户，没有操作权限");
        }

        // 绑定具体门店的账户只能操作本门店的售后单
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0
                && refund.getStoreId() != null && !accountInfo.getStoreId().equals(refund.getStoreId())) {
            throw new BusinessCheckException("不同门店，没有操作权限");
        }

        // 已经同意过了
        if (refund.getStatus().equals(RefundStatusEnum.COMPLETE.getKey())) {
            if (StringUtil.isNotEmpty(refundDto.getRemark())) {
                refund.setRemark(refundDto.getRemark());
            }
            mtRefundMapper.updateById(refund);
            return refund;
        }

        refund.setId(refundDto.getId());
        refund.setUpdateTime(new Date());

        if (null != refundDto.getOperator()) {
            refund.setOperator(refundDto.getOperator());
        }

        if (null != refundDto.getStatus()) {
            refund.setStatus(refundDto.getStatus());
        }

        mtRefundMapper.updateById(refund);
        MtRefund mtRefund = mtRefundMapper.selectById(refund.getId());
        UserOrderDto orderInfo = orderService.getOrderById(mtRefund.getOrderId());

        if (mtRefund.getAmount().compareTo(orderInfo.getAmount()) > 0) {
            throw new BusinessCheckException("退款金额不能大于订单总金额");
        }

        // 推荐奖励追回校验：任一奖励无法追回（券已被推荐人使用 / 推荐人积分不足）则禁止退款
        Map<String, Object> clawbackCheck = commissionLogService.checkRewardClawback(orderInfo.getId());
        if (!Boolean.TRUE.equals(clawbackCheck.get("canRefund"))) {
            Object blockers = clawbackCheck.get("blockers");
            String detail = blockers instanceof List ? String.join("；", (List<String>) blockers) : "";
            throw new BusinessCheckException("该订单存在无法追回的推荐奖励，禁止退款" + (StringUtil.isEmpty(detail) ? "" : "：" + detail));
        }

        OrderDto reqDto = new OrderDto();
        reqDto.setId(orderInfo.getId());
        reqDto.setStatus(OrderStatusEnum.REFUND.getKey());
        orderService.updateOrder(reqDto);

        // 换货
        if (refund.getType().equals(RefundTypeEnum.EXCHANGE.getKey())) {
            return refund;
        }

        // 如果是余额支付，返还余额
        if (orderInfo.getPayType().equals(PayTypeEnum.BALANCE.getKey())) {
            List<MtBalance> balanceList = balanceService.getBalanceListByOrderSn(orderInfo.getOrderSn());
            if (balanceList.size() > 0) {
                BigDecimal refundAmount = new BigDecimal("0");
                for (MtBalance mtBalance : balanceList) {
                    if (mtBalance.getAmount().compareTo(new BigDecimal("0")) < 0) {
                        refundAmount = refundAmount.add(mtBalance.getAmount());
                    }
                }
                MtBalance balanceReq = new MtBalance();
                balanceReq.setUserId(orderInfo.getUserId());
                balanceReq.setMerchantId(orderInfo.getMerchantId());
                balanceReq.setStoreId(orderInfo.getStoreId());
                balanceReq.setOrderSn(orderInfo.getOrderSn());
                balanceReq.setMobile(orderInfo.getUserInfo().getMobile());
                balanceReq.setOrderSn(orderInfo.getOrderSn());
                if (mtRefund.getAmount() != null && mtRefund.getAmount().compareTo(new BigDecimal("0")) > 0) {
                    balanceReq.setAmount(mtRefund.getAmount());
                } else {
                    balanceReq.setAmount(refundAmount.negate());
                }
                balanceService.addBalance(balanceReq, true);
            }
        }

        // 充值订单退款
        if (orderInfo.getType().equals(OrderTypeEnum.RECHARGE.getKey())) {
            String param = orderInfo.getParam();
            MtBalance mtBalance = new MtBalance();
            mtBalance.setMerchantId(orderInfo.getMerchantId());
            mtBalance.setUserId(orderInfo.getUserId());
            mtBalance.setStoreId(orderInfo.getStoreId());
            mtBalance.setMobile(orderInfo.getUserInfo().getMobile());
            mtBalance.setOrderSn(orderInfo.getOrderSn());
            mtBalance.setCreateTime(new Date());
            mtBalance.setUpdateTime(new Date());
            BigDecimal amount = new BigDecimal("0");
            if (StringUtil.isNotEmpty(param)) {
                String params[] = param.split("_");
                if (params.length == 2) {
                    amount = new BigDecimal(params[0]).add(new BigDecimal(params[1]));
                }
            } else {
                amount = orderInfo.getPayAmount();
            }
            MtUser mtUser = memberService.queryMemberById(orderInfo.getUserId());
            if (mtUser.getBalance().compareTo(amount) < 0) {
                throw new BusinessCheckException("当前用户余额不足以退款");
            }
            mtBalance.setAmount(amount.negate());
            mtBalance.setOperator(refundDto.getOperator());
            balanceService.addBalance(mtBalance, true);
        }

        // 返还积分
        if (orderInfo.getUsePoint() != null && orderInfo.getUsePoint() > 0) {
            MtPoint reqPointDto = new MtPoint();
            reqPointDto.setUserId(orderInfo.getUserId());
            reqPointDto.setAmount(orderInfo.getUsePoint());
            reqPointDto.setDescription("售后订单" + orderInfo.getOrderSn() + "退回"+ orderInfo.getUsePoint() +"积分");
            reqPointDto.setOrderSn(orderInfo.getOrderSn());
            reqPointDto.setOperator("");
            pointService.addPoint(reqPointDto);
        }

        // 返还卡券
        List<MtConfirmLog> confirmLogList = mtConfirmLogMapper.getOrderConfirmLogList(orderInfo.getId());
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

        // 退回积分
        Map<String, Object> params = new HashMap<>();
        params.put("USER_ID", orderInfo.getUserId());
        params.put("ORDER_SN", orderInfo.getOrderSn());
        List<MtPoint> pointList = mtPointMapper.selectByMap(params);
        if (pointList != null && pointList.size() > 0) {
            Integer pointNum = pointList.get(0).getAmount();
            if (pointNum > 0) {
                MtUser refundUser = mtUserMapper.selectById(orderInfo.getUserId());
                // 会员积分可能已被消费，不足时不再收回，避免卡住退款流程
                if (refundUser == null || refundUser.getPoint() == null || refundUser.getPoint() < pointNum) {
                    logger.warn("退款收回积分时会员积分不足或会员不存在，跳过收回: orderId={}, need={}, userId={}", orderInfo.getId(), pointNum, orderInfo.getUserId());
                } else {
                    Integer amount = pointNum - (pointNum) * 2;
                    MtPoint mtPoint = new MtPoint();
                    mtPoint.setAmount(amount.intValue());
                    mtPoint.setUserId(orderInfo.getUserId());
                    mtPoint.setOrderSn(orderInfo.getOrderSn());
                    mtPoint.setDescription("退款￥" + orderInfo.getPayAmount() + "退回" + pointNum + "积分");
                    mtPoint.setOperator(refundDto.getOperator() == null ? "系统" : refundDto.getOperator());
                    pointService.addPoint(mtPoint);
                }
            }
        }

        // 返还库存
        Map<String, Object> eParam = new HashMap<>();
        eParam.put("ORDER_ID", orderInfo.getId());
        List<MtOrderGoods> orderGoodsList = mtOrderGoodsMapper.selectByMap(eParam);
        if (orderGoodsList != null && orderGoodsList.size() > 0) {
            for (MtOrderGoods mtOrderGoods : orderGoodsList) {
                 MtGoods mtGoods = mtGoodsMapper.selectById(mtOrderGoods.getGoodsId());
                 // 商品已不存在，跳过库存回补
                 if (mtGoods == null) {
                     continue;
                 }
                 // 原子回补库存
                 mtGoodsMapper.restoreStock(mtOrderGoods.getGoodsId(), mtOrderGoods.getNum());
                 if (mtOrderGoods.getSkuId() != null && mtOrderGoods.getSkuId() > 0) {
                     mtGoodsSkuMapper.restoreStock(mtOrderGoods.getSkuId(), mtOrderGoods.getNum());
                 }
                 // 生成入库记录
                 stockService.addStockRecord(orderInfo.getMerchantId(), orderInfo.getStoreId(), mtOrderGoods.getGoodsId(), mtOrderGoods.getSkuId(), "increase", mtOrderGoods.getNum().doubleValue(), "订单退款恢复库存，订单号：" + orderInfo.getOrderSn());
            }
        }

        // 回收购买商品附赠的卡券
        LambdaQueryWrapper<MtUserCoupon> giftCouponWrapper = Wrappers.lambdaQuery();
        giftCouponWrapper.eq(MtUserCoupon::getOrderId, orderInfo.getId());
        List<MtUserCoupon> giftCouponList = mtUserCouponMapper.selectList(giftCouponWrapper);
        if (giftCouponList != null && giftCouponList.size() > 0) {
            for (MtUserCoupon giftCoupon : giftCouponList) {
                if (giftCoupon.getStatus().equals(UserCouponStatusEnum.UNUSED.getKey())) {
                    giftCoupon.setStatus(UserCouponStatusEnum.DISABLE.getKey());
                    giftCoupon.setUpdateTime(new Date());
                    giftCoupon.setOperator(refundDto.getOperator() == null ? "" : refundDto.getOperator());
                    mtUserCouponMapper.updateById(giftCoupon);
                }
            }
        }

        // 渠道退款按支付单号发起：订单号在支付后不会变动，但渠道侧的交易号是 pay_sn，
        // 同时以支付单锁定的应付金额作为 total_fee，避免运营改价后与渠道实际收款金额不符
        String paySn = StringUtil.isNotEmpty(orderInfo.getPaySn()) ? orderInfo.getPaySn() : orderInfo.getOrderSn();
        BigDecimal paidAmount = orderInfo.getPayAmount();
        MtOrderPay orderPay = orderPayService.getPayLogByPaySn(paySn);
        if (orderPay != null && orderPay.getAmount() != null) {
            paidAmount = orderPay.getAmount();
        }

        // 微信支付发起退款
        if (orderInfo.getPayType().equals(PayTypeEnum.JSAPI.getKey()) || orderInfo.getPayType().equals(PayTypeEnum.MICROPAY.getKey())) {
            weixinService.doRefund(orderInfo.getStoreInfo() != null ? orderInfo.getStoreInfo().getId() : 0, paySn, paidAmount, mtRefund.getAmount(), PlatformTypeEnum.MP_WEIXIN.getCode());
        }

        // 支付宝发起退款
        if (orderInfo.getPayType().equals(PayTypeEnum.ALISCAN.getKey())) {
            alipayService.doRefund(orderInfo.getStoreInfo() != null ? orderInfo.getStoreInfo().getId() : 0, paySn, paidAmount, mtRefund.getAmount(), PlatformTypeEnum.PC.getCode());
        }

        // 渠道退款成功后追回推荐奖励：未使用券作废、积分扣回、过期券仅记录
        try {
            commissionLogService.clawbackOrderReward(orderInfo.getId(), refundDto.getOperator() == null ? "系统" : refundDto.getOperator());
        } catch (Exception e) {
            logger.error("追回推荐奖励失败，orderId = {}", orderInfo.getId(), e);
        }

        return mtRefund;
    }

    /**
     * 发起退款
     * @param orderId 订单ID
     * @param refundAmount 售后金额
     * @param remark 备注
     * @param accountInfo 后台管理信息
     * throws BusinessCheckException
     * @return
     * */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "发起退款")
    public Boolean doRefund(Integer orderId, String refundAmount, String remark, AccountInfo accountInfo) throws BusinessCheckException {
        UserOrderDto orderInfo = orderService.getOrderById(orderId);
        if (orderInfo == null) {
            logger.error("退款订单为空，orderId = " + orderId + orderInfo.getId());
            throw new BusinessCheckException("该订单状态异常！");
        }

        MtRefund refund = mtRefundMapper.findByOrderId(orderId);
        if (refund != null) {
            logger.error("售后订单已存在，orderId = " + orderId);
            throw new BusinessCheckException("该售后订单已存在，请查询售后订单列表！");
        }

        // 绑定具体门店的账户只能操作本门店的订单
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0
                && orderInfo.getStoreInfo() != null && !accountInfo.getStoreId().equals(orderInfo.getStoreInfo().getId())) {
            throw new BusinessCheckException("不同门店，没有操作权限");
        }

        if (new BigDecimal(refundAmount).compareTo(orderInfo.getAmount()) > 0) {
            throw new BusinessCheckException("退款金额不能大于订单总金额！");
        }

        // 创建售后订单
        RefundDto refundDto = new RefundDto();
        refundDto.setUserId(orderInfo.getUserId());
        refundDto.setOrderId(orderInfo.getId());
        refundDto.setMerchantId(orderInfo.getMerchantId());
        if (orderInfo.getStoreInfo() != null) {
            refundDto.setStoreId(orderInfo.getStoreInfo().getId());
        }
        refundDto.setRemark(remark);
        refundDto.setType(RefundTypeEnum.RETURN.getKey());
        if (orderInfo.getStoreInfo() != null) {
            refundDto.setStoreId(orderInfo.getStoreInfo().getId());
        }
        refundDto.setAmount(new BigDecimal(refundAmount));
        refundDto.setOperator(accountInfo.getAccountName());
        refundDto.setImages(null);
        MtRefund mtRefund = createRefund(refundDto);
        if (mtRefund != null) {
            // 审核同意
            RefundDto agreeDto = new RefundDto();
            agreeDto.setId(mtRefund.getId());
            agreeDto.setOperator(accountInfo.getAccountName());
            agreeDto.setStatus(RefundStatusEnum.COMPLETE.getKey());
            MtRefund refundInfo = agreeRefund(agreeDto, accountInfo);
            if (refundInfo == null) {
                logger.error("退款审核失败，orderId = " + orderId + ", refundId = " + mtRefund.getId());
                throw new BusinessCheckException("退款审核失败！");
            }
        } else {
            logger.error("退款生成售后订单失败，orderId = " + orderId);
            throw new BusinessCheckException("生成售后订单失败！");
        }
        return true;
    }

    /**
     * 获取售后订单数量
     *
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return
     * */
    @Override
    public Long getRefundCount(Date beginTime, Date endTime) {
        return mtRefundMapper.getRefundCount(beginTime, endTime);
    }

    /**
     * 获取待审核售后单数量（全部待审核，用于商户端首页角标；时间参数保留兼容）
     * */
    @Override
    public Long getRefundTodoCount(Integer merchantId, Integer storeId, Date beginTime, Date endTime) {
        LambdaQueryWrapper<MtRefund> lambdaQueryWrapper = Wrappers.lambdaQuery();
        lambdaQueryWrapper.eq(MtRefund::getMerchantId, merchantId);
        if (storeId != null && storeId > 0) {
            lambdaQueryWrapper.eq(MtRefund::getStoreId, storeId);
        }
        lambdaQueryWrapper.eq(MtRefund::getStatus, RefundStatusEnum.CREATED.getKey());
        return mtRefundMapper.selectCount(lambdaQueryWrapper);
    }
}
