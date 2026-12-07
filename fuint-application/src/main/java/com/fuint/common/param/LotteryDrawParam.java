package com.fuint.common.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 抽奖请求参数
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class LotteryDrawParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="活动ID")
    private Integer activityId;
}
