package com.fuint.common.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 抽奖活动分页查询参数
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class LotteryPage extends PageParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="活动名称")
    private String name;

    @Schema(description="状态")
    private String status;
}
