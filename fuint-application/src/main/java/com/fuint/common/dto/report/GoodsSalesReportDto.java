package com.fuint.common.dto.report;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 商品单品销量报表实体类
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class GoodsSalesReportDto implements Serializable {

    @Schema(description="总销售量")
    private Integer totalSalesCount;

    @Schema(description="总销售金额")
    private BigDecimal totalSalesAmount;

    @Schema(description="列表数据")
    private List<GoodsSalesItemDto> dataList;

    @Schema(description="总数量")
    private Integer total;
}
