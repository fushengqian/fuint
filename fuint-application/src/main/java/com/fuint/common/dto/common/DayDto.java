package com.fuint.common.dto.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;

/**
 * 日期Dto
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class DayDto implements Serializable {

    @Schema(description="星期")
    private String week;

    @Schema(description="日期（展示用，如 12-09）")
    private String date;

    @Schema(description="日期原始值（yyyy-MM-dd），提交预约使用，已过滤非法脏数据")
    private String value;

    @Schema(description="是否可预订")
    private Boolean enable;
}
