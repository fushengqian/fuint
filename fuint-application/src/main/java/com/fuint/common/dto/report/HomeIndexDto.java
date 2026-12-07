package com.fuint.common.dto.report;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 后台首页运营概况与待办事项
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class HomeIndexDto implements Serializable {

    @Schema(description="今日新增会员数")
    private Long todayUser;

    @Schema(description="总会员数")
    private Long totalUser;

    @Schema(description="今日订单数")
    private BigDecimal todayOrder;

    @Schema(description="总订单数")
    private BigDecimal totalOrder;

    @Schema(description="今日实收金额")
    private BigDecimal todayPay;

    @Schema(description="总交易金额")
    private BigDecimal totalPay;

    @Schema(description="今日活跃会员数")
    private Long todayActiveUser;

    @Schema(description="总支付人数")
    private Integer totalPayUser;

    @Schema(description="今日交易金额（应收，含未支付）")
    private BigDecimal todayOrderAmount;

    @Schema(description="当月交易金额（应收，本月1日至今）")
    private BigDecimal monthOrderAmount;

    @Schema(description="上月同期交易金额（上月1日至上月今日此刻）")
    private BigDecimal lastMonthOrderAmount;

    @Schema(description="今日商品成本")
    private BigDecimal todayCost;

    @Schema(description="今日毛利润（实收金额 - 商品成本）")
    private BigDecimal todayProfit;

    @Schema(description="昨日同时段新增会员数")
    private Long yesterdayUser;

    @Schema(description="昨日同时段订单数")
    private BigDecimal yesterdayOrder;

    @Schema(description="昨日同时段实收金额")
    private BigDecimal yesterdayPay;

    @Schema(description="昨日同时段活跃会员数")
    private Long yesterdayActiveUser;

    @Schema(description="昨日同时段交易金额（应收）")
    private BigDecimal yesterdayOrderAmount;

    @Schema(description="昨日同时段商品成本")
    private BigDecimal yesterdayCost;

    @Schema(description="昨日同时段毛利润")
    private BigDecimal yesterdayProfit;

    @Schema(description="待处理售后订单数")
    private Integer todoRefund;

    @Schema(description="预约待确认数")
    private Integer todoBook;

    @Schema(description="待核销订单数")
    private Integer todoVerify;

    @Schema(description="商品库存预警数（库存少于10个）")
    private Integer todoStock;

    /**
     * 从报表概览 Map 构造（今日 + 昨日同时段），把字符串键收拢在此处
     */
    public static HomeIndexDto fromOverview(Map<String, Object> today, Map<String, Object> yesterday) {
        HomeIndexDto dto = new HomeIndexDto();
        dto.setTodayUser(asLong(today.get("userCount")));
        dto.setTotalUser(asLong(today.get("totalUserCount")));
        dto.setTodayOrder(asDecimal(today.get("orderCount")));
        dto.setTotalOrder(asDecimal(today.get("totalOrderCount")));
        dto.setTodayPay(asDecimal(today.get("payAmount")));
        dto.setTotalPay(asDecimal(today.get("totalPayAmount")));
        dto.setTodayActiveUser(asLong(today.get("activeUserCount")));
        dto.setTotalPayUser(asInt(today.get("totalPayUserCount")));
        dto.setYesterdayUser(asLong(yesterday.get("userCount")));
        dto.setYesterdayOrder(asDecimal(yesterday.get("orderCount")));
        dto.setYesterdayPay(asDecimal(yesterday.get("payAmount")));
        dto.setYesterdayActiveUser(asLong(yesterday.get("activeUserCount")));
        return dto;
    }

    private static Long asLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    private static BigDecimal asDecimal(Object value) {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        return value instanceof Number ? new BigDecimal(value.toString()) : null;
    }

    private static Integer asInt(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : null;
    }
}
