package com.fuint.module.backendApi.controller.common;

import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.dto.system.AccountInfo;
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

        Map<String, Object> result = new HashMap<>();
        result.put("todayUser", data.get("userCount"));
        result.put("totalUser", data.get("totalUserCount"));
        result.put("todayOrder", data.get("orderCount"));
        result.put("totalOrder", data.get("totalOrderCount"));
        result.put("todayPay", data.get("payAmount"));
        result.put("totalPay", data.get("totalPayAmount"));
        result.put("todayActiveUser", data.get("activeUserCount"));
        result.put("totalPayUser", data.get("totalPayUserCount"));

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
