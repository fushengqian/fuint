package com.fuint.repository.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 大转盘抽奖奖品表
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@TableName("mt_lottery_prize")
@Schema(name="MtLotteryPrize对象", description="大转盘抽奖奖品表")
public class MtLotteryPrize implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="自增ID")
    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    @Schema(description="所属活动ID")
    private Integer activityId;

    @Schema(description="商户ID")
    private Integer merchantId;

    @Schema(description="店铺ID")
    private Integer storeId;

    @Schema(description="奖品名称")
    private String name;

    @Schema(description="奖品图（转盘格子）")
    private String img;

    @Schema(description="类型 P积分 B余额 C卡券 G实物 N谢谢参与")
    private String type;

    @Schema(description="积分数（TYPE=P）")
    private Integer point;

    @Schema(description="余额金额（TYPE=B）")
    private BigDecimal balance;

    @Schema(description="卡券ID（TYPE=C）")
    private Integer couponId;

    @Schema(description="卡券数量（TYPE=C）")
    private Integer couponNum;

    @Schema(description="实物说明（TYPE=G）")
    private String goodsInfo;

    @Schema(description="总数量，0=不限")
    private Integer total;

    @Schema(description="已发放数量")
    private Integer sent;

    @Schema(description="中奖概率，万分比（500=5%）")
    private Integer probability;

    @Schema(description="转盘格子顺序")
    private Integer sort;

    @Schema(description="状态 A启用 D停用")
    private String status;

    @Schema(description="创建时间")
    private Date createTime;

    @Schema(description="更新时间")
    private Date updateTime;
}
