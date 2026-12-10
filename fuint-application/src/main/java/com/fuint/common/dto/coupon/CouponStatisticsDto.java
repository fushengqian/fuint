package com.fuint.common.dto.coupon;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 卡券统计数据
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@Schema(name="卡券统计数据", description="卡券统计数据")
public class CouponStatisticsDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="卡券ID")
    private Integer couponId;

    @Schema(description="券类型，C优惠券；P储值卡；T计次卡")
    private String type;

    @Schema(description="发行总数")
    private Integer totalNum;

    @Schema(description="领取张数")
    private Long receiveNum;

    @Schema(description="领取人数")
    private Long receiveUserNum;

    @Schema(description="领取总金额（优惠券、储值卡）")
    private BigDecimal receiveAmount;

    @Schema(description="核销张数")
    private Long confirmNum;

    @Schema(description="核销总金额（优惠券、储值卡）")
    private BigDecimal confirmAmount;

    @Schema(description="核销总次数（计次卡）")
    private Long confirmCount;

    @Schema(description="未核销总金额（优惠券、储值卡）")
    private BigDecimal unConfirmAmount;

    @Schema(description="未核销总次数（计次卡）")
    private Long unConfirmCount;

}
