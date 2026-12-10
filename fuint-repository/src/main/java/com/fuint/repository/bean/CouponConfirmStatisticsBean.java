package com.fuint.repository.bean;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 卡券核销统计对象
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@Schema(name="卡券核销统计对象", description="卡券核销统计对象")
public class CouponConfirmStatisticsBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="核销张数")
    private Long confirmNum;

    @Schema(description="核销总金额")
    private BigDecimal confirmAmount;

    @Schema(description="核销总次数")
    private Long confirmCount;

}
