package com.fuint.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuint.repository.model.MtLotteryPrize;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 大转盘抽奖奖品 Mapper 接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface MtLotteryPrizeMapper extends BaseMapper<MtLotteryPrize> {

    /**
     * 原子累加已发放数量（并发抢最后一个奖品）
     * 返回 0 行 = 已抽完或已停用，调用方降级为谢谢参与
     */
    @Update("UPDATE mt_lottery_prize SET SENT = SENT + 1, UPDATE_TIME = now() " +
            "WHERE ID = #{prizeId} AND STATUS = 'A' AND (TOTAL = 0 OR SENT < TOTAL)")
    int increaseSent(@Param("prizeId") Integer prizeId);
}
