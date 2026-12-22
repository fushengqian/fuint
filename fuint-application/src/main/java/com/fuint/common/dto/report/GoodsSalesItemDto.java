package com.fuint.common.dto.report;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品单品销量报表明细实体类
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class GoodsSalesItemDto implements Serializable {

    @Schema(description="商品ID")
    private Integer goodsId;

    @Schema(description="商品条码")
    private String goodsNo;

    @Schema(description="商品名称")
    private String goodsName;

    @Schema(description="销售量")
    private Integer salesCount;

    @Schema(description="销售金额")
    private BigDecimal salesAmount;
}
