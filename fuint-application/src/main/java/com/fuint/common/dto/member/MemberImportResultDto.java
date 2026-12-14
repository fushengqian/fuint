package com.fuint.common.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 会员导入结果
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@Schema(name="会员导入结果", description="会员导入结果")
public class MemberImportResultDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="导入总数")
    private Integer total = 0;

    @Schema(description="成功数")
    private Integer success = 0;

    @Schema(description="失败数")
    private Integer fail = 0;

    @Schema(description="失败明细")
    private List<MemberImportFailDto> failures;

}
