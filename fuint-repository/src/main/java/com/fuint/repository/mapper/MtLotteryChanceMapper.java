package com.fuint.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuint.repository.model.MtLotteryChance;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 大转盘抽奖机会 Mapper 接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface MtLotteryChanceMapper extends BaseMapper<MtLotteryChance> {

    /**
     * 原子发放抽奖机会（ACTIVITY_ID+USER_ID 唯一索引，存在则累加，天然幂等防重复发放）
     */
    @Insert("INSERT INTO mt_lottery_chance (ACTIVITY_ID, USER_ID, TOTAL, USED, UPDATE_TIME) " +
            "VALUES (#{activityId}, #{userId}, #{num}, 0, now()) " +
            "ON DUPLICATE KEY UPDATE TOTAL = TOTAL + #{num}, UPDATE_TIME = now()")
    int grantChance(@Param("activityId") Integer activityId, @Param("userId") Integer userId, @Param("num") Integer num);

    /**
     * 原子扣减一次机会（防连点、防并发超额）
     * 返回 0 行 = 机会不足
     */
    @Update("UPDATE mt_lottery_chance SET USED = USED + 1, UPDATE_TIME = now() " +
            "WHERE ACTIVITY_ID = #{activityId} AND USER_ID = #{userId} AND TOTAL - USED > 0")
    int useChance(@Param("activityId") Integer activityId, @Param("userId") Integer userId);
}
