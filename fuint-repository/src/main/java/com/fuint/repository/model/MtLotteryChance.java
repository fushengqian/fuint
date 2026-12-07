package com.fuint.repository.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 大转盘抽奖机会表
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@TableName("mt_lottery_chance")
@Schema(name="MtLotteryChance对象", description="大转盘抽奖机会表")
public class MtLotteryChance implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="自增ID")
    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    @Schema(description="活动ID")
    private Integer activityId;

    @Schema(description="会员ID")
    private Integer userId;

    @Schema(description="累计获得次数")
    private Integer total;

    @Schema(description="累计已用次数")
    private Integer used;

    @Schema(description="更新时间")
    private Date updateTime;
}
