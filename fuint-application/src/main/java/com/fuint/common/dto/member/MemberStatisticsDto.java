package com.fuint.common.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 会员统计数据
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@Schema(name="会员统计数据", description="会员统计数据")
public class MemberStatisticsDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="余额")
    private BigDecimal balance;

    @Schema(description="积分")
    private Integer point;

    @Schema(description="订单笔数")
    private Integer orderCount;

    @Schema(description="累计消费金额")
    private BigDecimal consumeAmount;

    @Schema(description="登录次数")
    private Long loginCount;

    @Schema(description="优惠券数量")
    private Long couponCount;

    @Schema(description="储值卡总金额（剩余余额）")
    private BigDecimal prestoreAmount;

    @Schema(description="次卡数量")
    private Long timerCount;

}
