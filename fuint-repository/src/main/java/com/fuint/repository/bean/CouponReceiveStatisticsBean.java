package com.fuint.repository.bean;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 卡券领取统计对象
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@Schema(name="卡券领取统计对象", description="卡券领取统计对象")
public class CouponReceiveStatisticsBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="领取张数")
    private Long receiveNum;

    @Schema(description="领取人数")
    private Long receiveUserNum;

    @Schema(description="领取总金额")
    private BigDecimal receiveAmount;

    @Schema(description="未核销总金额（优惠券按面额）")
    private BigDecimal unConfirmAmount;

    @Schema(description="未核销总金额（储值卡按余额）")
    private BigDecimal unConfirmBalance;

}
