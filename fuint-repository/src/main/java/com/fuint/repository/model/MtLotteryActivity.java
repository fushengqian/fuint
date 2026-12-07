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
 * 大转盘抽奖活动表
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@TableName("mt_lottery_activity")
@Schema(name="MtLotteryActivity对象", description="大转盘抽奖活动表")
public class MtLotteryActivity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="自增ID")
    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    @Schema(description="商户ID")
    private Integer merchantId;

    @Schema(description="店铺ID（店铺级=活动归属店铺；商户级=0）")
    private Integer storeId;

    @Schema(description="活动级别 M商户级（多店铺参与）S店铺级")
    private String activityLevel;

    @Schema(description="参与店铺ID串，逗号分隔（商户级）")
    private String storeIds;

    @Schema(description="活动名称")
    private String name;

    @Schema(description="活动封面图")
    private String cover;

    @Schema(description="开始时间")
    private Date beginTime;

    @Schema(description="结束时间")
    private Date endTime;

    @Schema(description="状态 A启用 D停用")
    private String status;

    @Schema(description="单笔订单实付满X元可抽奖")
    private BigDecimal minPayAmount;

    @Schema(description="每笔合格订单获得抽奖次数")
    private Integer perOrderTimes;

    @Schema(description="用户范围 A全部会员 G指定等级 N仅新注册会员")
    private String userScope;

    @Schema(description="会员等级ID串，逗号分隔")
    private String gradeIds;

    @Schema(description="每人每日抽奖次数上限，0=不限")
    private Integer dailyLimit;

    @Schema(description="抽奖规则")
    private String ruleText;

    @Schema(description="未中奖提示语")
    private String notWinTip;

    @Schema(description="备注")
    private String remark;

    @Schema(description="操作人")
    private String operator;

    @Schema(description="创建时间")
    private Date createTime;

    @Schema(description="更新时间")
    private Date updateTime;
}
