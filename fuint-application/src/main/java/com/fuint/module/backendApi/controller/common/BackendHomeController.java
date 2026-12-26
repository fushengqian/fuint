package com.fuint.module.backendApi.controller.common;

import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.dto.report.HomeIndexDto;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fuint.common.enums.BookStatusEnum;
import com.fuint.common.enums.OrderModeEnum;
import com.fuint.common.enums.OrderTypeEnum;
import com.fuint.common.enums.PayStatusEnum;
import com.fuint.common.enums.RefundStatusEnum;
import com.fuint.common.enums.YesOrNoEnum;
import com.fuint.repository.mapper.MtBookItemMapper;
import com.fuint.repository.mapper.MtGoodsMapper;
import com.fuint.repository.mapper.MtOrderMapper;
import com.fuint.repository.mapper.MtRefundMapper;
import com.fuint.repository.model.MtBookItem;
import com.fuint.repository.model.MtOrder;
import com.fuint.repository.model.MtRefund;
import com.fuint.common.service.OrderService;
import com.fuint.common.service.ReportService;
import com.fuint.common.util.DateUtil;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.text.ParseException;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * 首页控制器
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="管理端-首页相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/backendApi/home")
public class BackendHomeController extends BaseController {

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(BackendHomeController.class);

    /**
     * 订单服务接口
     * */
    private OrderService orderService;

    /**
     * 待办事项与财务概况统计 Mapper
     * */
    private MtRefundMapper mtRefundMapper;

    private MtBookItemMapper mtBookItemMapper;

    private MtOrderMapper mtOrderMapper;

    private MtGoodsMapper mtGoodsMapper;

    /**
     * 报表服务接口
     * */
    private ReportService reportService;

    /**
     * 首页统计数据
     */
    @Operation(summary="首页统计数据")
    @RequestMapping(value = "/index", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject index() throws ParseException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();

        String startTime = DateUtil.formatDate(DateUtil.getDayBegin(), "yyyy-MM-dd HH:mm:ss");
        String endTime = DateUtil.formatDate(DateUtil.getDayEnd(), "yyyy-MM-dd HH:mm:ss");

        Map<String, Object> data = reportService.getReportOverview(accountInfo.getMerchantId(), accountInfo.getStoreId(), startTime, endTime);

        Integer merchantId = accountInfo.getMerchantId() == null ? 0 : accountInfo.getMerchantId();
        Integer storeId = accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId();
        Date dayBegin = DateUtil.getDayBegin();
        Date dayEnd = DateUtil.getDayEnd();
        Calendar yesterdayCal = Calendar.getInstance();
        yesterdayCal.add(Calendar.DATE, -1);
        Date yesterdaySame = yesterdayCal.getTime();
        Date yesterdayBegin = DateUtil.getDayBegin(-1);
        // 昨日同时段（昨天 00:00 ~ 昨天此刻）
        Map<String, Object> yesterdayData = reportService.getReportOverview(merchantId, storeId,
                DateUtil.formatDate(yesterdayBegin, "yyyy-MM-dd HH:mm:ss"), DateUtil.formatDate(yesterdaySame, "yyyy-MM-dd HH:mm:ss"));
        HomeIndexDto result = HomeIndexDto.fromOverview(data, yesterdayData);

        // ===== 运营概况扩展：昨日同时段对比、实收/成本/毛利、待办事项 =====

        // 今日交易金额（应收，含未支付；实收金额沿用 todayPay）
        BigDecimal todayOrderAmount = mtOrderMapper.getOrderAmountByTime(merchantId, storeId, dayBegin, dayEnd);
        BigDecimal yesterdayOrderAmount = mtOrderMapper.getOrderAmountByTime(merchantId, storeId, yesterdayBegin, yesterdaySame);
        result.setTodayOrderAmount(todayOrderAmount == null ? BigDecimal.ZERO : todayOrderAmount);
        result.setYesterdayOrderAmount(yesterdayOrderAmount == null ? BigDecimal.ZERO : yesterdayOrderAmount);

        // 当月交易金额（应收，本月1日至今）
        Calendar monthCal = Calendar.getInstance();
        monthCal.set(Calendar.DAY_OF_MONTH, 1);
        monthCal.set(Calendar.HOUR_OF_DAY, 0);
        monthCal.set(Calendar.MINUTE, 0);
        monthCal.set(Calendar.SECOND, 0);
        monthCal.set(Calendar.MILLISECOND, 0);
        BigDecimal monthOrderAmount = mtOrderMapper.getOrderAmountByTime(merchantId, storeId, monthCal.getTime(), new Date());
        result.setMonthOrderAmount(monthOrderAmount == null ? BigDecimal.ZERO : monthOrderAmount);

        // 上月同期（上月1日00:00 ~ 上月今日此刻）
        Calendar lastMonthBeginCal = (Calendar) monthCal.clone();
        lastMonthBeginCal.add(Calendar.MONTH, -1);
        Calendar lastMonthSameCal = Calendar.getInstance();
        lastMonthSameCal.add(Calendar.MONTH, -1);
        BigDecimal lastMonthOrderAmount = mtOrderMapper.getOrderAmountByTime(merchantId, storeId, lastMonthBeginCal.getTime(), lastMonthSameCal.getTime());
        result.setLastMonthOrderAmount(lastMonthOrderAmount == null ? BigDecimal.ZERO : lastMonthOrderAmount);

        // 今日商品成本与毛利润（毛利润 = 实收金额 - 商品成本）
        BigDecimal todayPayMoney = orderService.getPayMoney(merchantId, storeId, dayBegin, dayEnd);
        BigDecimal yesterdayPayMoney = orderService.getPayMoney(merchantId, storeId, yesterdayBegin, yesterdaySame);
        BigDecimal todayCost = mtOrderMapper.getOrderGoodsCostByTime(merchantId, storeId, dayBegin, dayEnd);
        BigDecimal yesterdayCost = mtOrderMapper.getOrderGoodsCostByTime(merchantId, storeId, yesterdayBegin, yesterdaySame);
        result.setTodayCost(todayCost == null ? BigDecimal.ZERO : todayCost);
        result.setYesterdayCost(yesterdayCost == null ? BigDecimal.ZERO : yesterdayCost);
        result.setTodayProfit((todayPayMoney == null ? BigDecimal.ZERO : todayPayMoney).subtract(todayCost == null ? BigDecimal.ZERO : todayCost));
        result.setYesterdayProfit((yesterdayPayMoney == null ? BigDecimal.ZERO : yesterdayPayMoney).subtract(yesterdayCost == null ? BigDecimal.ZERO : yesterdayCost));

        // 待办事项：售后待处理、预约待确认、待核销订单、库存预警
        LambdaQueryWrapper<MtRefund> refundWrapper = Wrappers.lambdaQuery();
        refundWrapper.eq(MtRefund::getStatus, RefundStatusEnum.CREATED.getKey());
        if (storeId != null && storeId > 0) {
            refundWrapper.eq(MtRefund::getStoreId, storeId);
        } else if (merchantId != null && merchantId > 0) {
            refundWrapper.eq(MtRefund::getMerchantId, merchantId);
        }
        result.setTodoRefund(Math.toIntExact(mtRefundMapper.selectCount(refundWrapper)));

        // 预约待确认 = 待确认的预约记录（mt_book_item status=A），不是预约项目数
        LambdaQueryWrapper<MtBookItem> bookItemWrapper = Wrappers.lambdaQuery();
        bookItemWrapper.eq(MtBookItem::getStatus, BookStatusEnum.CREATED.getKey());
        if (storeId != null && storeId > 0) {
            bookItemWrapper.eq(MtBookItem::getStoreId, storeId);
        } else if (merchantId != null && merchantId > 0) {
            bookItemWrapper.eq(MtBookItem::getMerchantId, merchantId);
        }
        result.setTodoBook(Math.toIntExact(mtBookItemMapper.selectCount(bookItemWrapper)));

        LambdaQueryWrapper<MtOrder> verifyWrapper = Wrappers.lambdaQuery();
        verifyWrapper.eq(MtOrder::getPayStatus, PayStatusEnum.SUCCESS.getKey());
        verifyWrapper.eq(MtOrder::getConfirmStatus, YesOrNoEnum.NO.getKey());
        verifyWrapper.in(MtOrder::getType, OrderTypeEnum.GOODS.getKey(), OrderTypeEnum.EXCHANGE.getKey());
        verifyWrapper.eq(MtOrder::getOrderMode, OrderModeEnum.ONESELF.getKey());
        if (storeId != null && storeId > 0) {
            verifyWrapper.eq(MtOrder::getStoreId, storeId);
        } else if (merchantId != null && merchantId > 0) {
            verifyWrapper.eq(MtOrder::getMerchantId, merchantId);
        }
        result.setTodoVerify(Math.toIntExact(mtOrderMapper.selectCount(verifyWrapper)));

        result.setTodoStock(mtGoodsMapper.countStockWarningGoods(merchantId, storeId));
        return getSuccessResult(result);
    }

    /**
     * 首页图表统计数据
     */
    @Operation(summary="首页图表统计数据")
    @RequestMapping(value = "/statistic", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject statistic(HttpServletRequest request) {
        String tag = request.getParameter("tag") == null ? "order,user_active" : request.getParameter("tag");
        Integer storeId = StringUtil.isEmpty(request.getParameter("storeId")) ? 0 : Integer.parseInt(request.getParameter("storeId"));
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer merchantId = accountInfo.getMerchantId() == null ? 0 : accountInfo.getMerchantId();
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            storeId = accountInfo.getStoreId();
        }
        Map<String, Object> result = reportService.getChartData(tag, merchantId, storeId);
        return getSuccessResult(result);
    }

    /**
     * 获取收款结果
     */
    @Operation(summary="获取收款结果")
    @RequestMapping(value = "/cashierResult", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject cashierResult(HttpServletRequest request) {
        Integer orderId = request.getParameter("orderId") == null ? 0 : Integer.parseInt(request.getParameter("orderId"));

        UserOrderDto orderInfo = orderService.getOrderById(orderId);
        Map<String, Object> result = new HashMap<>();
        result.put("orderInfo", orderInfo);

        return getSuccessResult(result);
    }
    /**
     * 交易额趋势（日：截至所选日期近30日；月：所选年份12个月）
     */
    @Operation(summary="交易额趋势")
    @RequestMapping(value = "/tradeTrend", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject tradeTrend(HttpServletRequest request) {
        String type = request.getParameter("type") == null ? "day" : request.getParameter("type");
        String dateStr = request.getParameter("date");
        String yearStr = request.getParameter("year");

        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer merchantId = accountInfo.getMerchantId() == null ? 0 : accountInfo.getMerchantId();
        Integer storeId = accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId();

        List<String> labels = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();

        if ("month".equals(type)) {
            int year = Calendar.getInstance().get(Calendar.YEAR);
            if (StringUtil.isNotEmpty(yearStr)) {
                try {
                    year = Integer.parseInt(yearStr);
                } catch (NumberFormatException e) {
                    logger.warn("交易额趋势年份参数非法: {}", yearStr);
                }
            }
            for (int month = 1; month <= 12; month++) {
                Calendar cal = Calendar.getInstance();
                cal.clear();
                cal.set(year, month - 1, 1, 0, 0, 0);
                Date beginTime = cal.getTime();
                cal.add(Calendar.MONTH, 1);
                cal.add(Calendar.MILLISECOND, -1);
                Date endTime = cal.getTime();
                labels.add(String.format("%d-%02d", year, month));
                BigDecimal payMoney = orderService.getPayMoney(merchantId, storeId, beginTime, endTime);
                values.add(payMoney == null ? BigDecimal.ZERO : payMoney);
            }
        } else {
            Date endDate = new Date();
            if (StringUtil.isNotEmpty(dateStr)) {
                try {
                    endDate = new SimpleDateFormat("yyyy-MM-dd").parse(dateStr);
                } catch (Exception e) {
                    logger.warn("交易额趋势日期参数非法: {}", dateStr);
                }
            }
            for (int i = 29; i >= 0; i--) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(endDate);
                cal.add(Calendar.DATE, -i);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                Date beginTime = cal.getTime();
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);
                cal.set(Calendar.MILLISECOND, 999);
                Date endTime = cal.getTime();
                labels.add(DateUtil.formatDate(beginTime, "yyyy-MM-dd"));
                BigDecimal payMoney = orderService.getPayMoney(merchantId, storeId, beginTime, endTime);
                values.add(payMoney == null ? BigDecimal.ZERO : payMoney);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("labels", labels);
        result.put("data", values);
        return getSuccessResult(result);
    }
}
