package com.fuint.common.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 会员导入失败明细
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@Schema(name="会员导入失败明细", description="会员导入失败明细")
public class MemberImportFailDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="Excel行号（含表头，从2开始）")
    private Integer row;

    @Schema(description="会员名称")
    private String name;

    @Schema(description="会员号")
    private String userNo;

    @Schema(description="手机号")
    private String mobile;

    @Schema(description="失败原因")
    private String reason;

}
