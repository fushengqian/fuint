package com.fuint.common.dto.lottery;

import com.fuint.repository.model.MtLotteryRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 抽奖记录列表项（含会员信息）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LotteryRecordDto extends MtLotteryRecord {

    private static final long serialVersionUID = 1L;

    @Schema(description="会员昵称")
    private String userName;

    @Schema(description="会员手机号")
    private String mobile;
}
