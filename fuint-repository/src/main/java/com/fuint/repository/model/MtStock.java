package com.fuint.repository.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 库存管理记录表
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@TableName("mt_stock")
@Schema(name="MtStock对象", description="库存管理记录表")
public class MtStock implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="自增")
    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    @Schema(description="商户ID")
    private Integer merchantId;

    @Schema(description="店铺ID")
    private Integer storeId;

    @Schema(description="类型，increase:入库，reduce:出库")
    private String type;

    @Schema(description="备注说明")
    private String description;

    @Schema(description="赠送时间")
    private Date createTime;

    @Schema(description="更新时间")
    private Date updateTime;

    @Schema(description="最后操作人")
    private String operator;

    @Schema(description="状态，A正常；U待审核；N已拒绝；D删除")
    private String status;

    @Schema(description="入库单号")
    private String inNo;

    @Schema(description="来源，manual手工；scan扫码")
    private String source;

    @Schema(description="审核人")
    private String auditor;

    @Schema(description="审核备注")
    private String auditRemark;

    @Schema(description="审核时间")
    private Date auditTime;

}
