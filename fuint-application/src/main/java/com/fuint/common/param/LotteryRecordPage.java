package com.fuint.common.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 抽奖记录分页查询参数
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class LotteryRecordPage extends PageParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="活动ID")
    private Integer activityId;

    @Schema(description="奖品类型")
    private String prizeType;

    @Schema(description="是否中奖 Y/N")
    private String isWin;

    @Schema(description="发放状态")
    private String sendStatus;

    @Schema(description="开始时间")
    private String beginTime;

    @Schema(description="结束时间")
    private String endTime;

    @Schema(description="会员ID（会员端我的记录用）")
    private Integer userId;

    @Schema(description="后台查询时隐藏待发放奖品的领奖凭证号，防止管理员冒领")
    private boolean hideAwardSn;
}
