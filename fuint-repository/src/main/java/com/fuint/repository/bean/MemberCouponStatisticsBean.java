package com.fuint.repository.bean;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 会员卡券统计对象
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@Schema(name="会员卡券统计对象", description="会员卡券统计对象")
public class MemberCouponStatisticsBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="优惠券数量")
    private Long couponCount;

    @Schema(description="储值卡总金额（剩余余额）")
    private BigDecimal prestoreAmount;

    @Schema(description="次卡数量")
    private Long timerCount;

}
