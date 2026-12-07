package com.fuint.repository.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 大转盘抽奖记录表（中奖名单）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@TableName("mt_lottery_record")
@Schema(name="MtLotteryRecord对象", description="大转盘抽奖记录表")
public class MtLotteryRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="自增ID")
    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    @Schema(description="活动ID")
    private Integer activityId;

    @Schema(description="商户ID")
    private Integer merchantId;

    @Schema(description="店铺ID")
    private Integer storeId;

    @Schema(description="会员ID")
    private Integer userId;

    @Schema(description="触发机会的订单号（可空）")
    private String orderSn;

    @Schema(description="命中奖品ID（谢谢参与为空）")
    private Integer prizeId;

    @Schema(description="奖品类型快照")
    private String prizeType;

    @Schema(description="奖品名称快照")
    private String prizeName;

    @Schema(description="是否中奖 Y中奖 N谢谢参与")
    private String isWin;

    @Schema(description="发放状态 W待发放 S已发放 F发放失败")
    private String sendStatus;

    @Schema(description="领奖凭证号（实物奖核销用）")
    private String awardSn;

    @Schema(description="备注（如发放失败原因）")
    private String remark;

    @Schema(description="抽奖时间")
    private Date createTime;
}
