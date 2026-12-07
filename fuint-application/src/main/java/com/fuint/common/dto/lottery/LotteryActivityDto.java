package com.fuint.common.dto.lottery;

import com.fuint.repository.model.MtLotteryActivity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 抽奖活动列表项（含统计数）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LotteryActivityDto extends MtLotteryActivity {

    private static final long serialVersionUID = 1L;

    @Schema(description="累计抽奖次数")
    private Long drawCount;

    @Schema(description="累计中奖次数")
    private Long winCount;
}
