package com.fuint.common.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fuint.common.dto.lottery.LotteryActivityDto;
import com.fuint.common.dto.lottery.LotteryRecordDto;
import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.param.LotteryPage;
import com.fuint.common.param.LotteryRecordPage;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.repository.model.MtLotteryActivity;
import com.fuint.repository.model.MtLotteryPrize;
import com.fuint.repository.model.MtLotteryRecord;

import java.util.List;
import java.util.Map;

/**
 * 大转盘抽奖业务接口（活动归属店铺维度）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface LotteryService extends IService<MtLotteryActivity> {

    /**
     * 分页查询活动列表（店铺维度过滤，含抽奖/中奖统计数）
     */
    PaginationResponse<LotteryActivityDto> queryActivityListByPagination(LotteryPage page);

    /**
     * 新增/编辑活动
     *
     * @param activity 活动信息
     * @param accountStoreId 操作账号所属店铺ID（0/空=商户账号，可创建商户级活动；>0=店铺账号，仅限本店店铺级活动）
     */
    void saveActivity(MtLotteryActivity activity, Integer accountStoreId) throws BusinessCheckException;

    /**
     * 活动详情
     */
    MtLotteryActivity queryActivityById(Integer id);

    /**
     * 店铺账号是否有权查看/管理该活动（本店店铺级，或商户级且参与店铺包含本店）
     */
    boolean canViewActivity(MtLotteryActivity activity, Integer storeId);

    /**
     * 启用/停用活动
     */
    void updateStatus(Integer id, String status, String operator) throws BusinessCheckException;

    /**
     * 删除活动
     */
    void deleteActivity(Integer id, String operator) throws BusinessCheckException;

    /**
     * 奖品列表（按活动）
     */
    List<MtLotteryPrize> queryPrizeList(Integer activityId, String status);

    /**
     * 新增/编辑奖品（概率合计校验）
     */
    void savePrize(MtLotteryPrize prize) throws BusinessCheckException;

    /**
     * 奖品上下架
     */
    void updatePrizeStatus(Integer id, String status) throws BusinessCheckException;

    /**
     * 抽奖（事务内：校验→原子扣机会→概率命中→原子扣库存→写记录→发奖）
     *
     * @param activityId 活动ID
     * @param userId 会员ID
     * @param storeId 会员当前所在店铺ID（商户级活动按该店铺归属记录与发奖）
     * @return 抽奖记录
     */
    MtLotteryRecord draw(Integer activityId, Integer userId, Integer storeId) throws BusinessCheckException;

    /**
     * 支付成功链路发放抽奖机会（订单实付≥门槛且用户在活动范围内，按订单店铺匹配活动）
     */
    void grantChanceByOrder(UserOrderDto orderInfo);

    /**
     * 分页查询抽奖记录（中奖名单）
     */
    PaginationResponse<LotteryRecordDto> queryRecordListByPagination(LotteryRecordPage page);

    /**
     * 名单导出数据（不分页）
     */
    List<LotteryRecordDto> queryRecordListForExport(LotteryRecordPage page);

    /**
     * 发放失败重发 / 实物确认发放
     */
    void resendPrize(Integer recordId) throws BusinessCheckException;

    /**
     * 会员端：当前店铺可参与的活动 + 我的剩余机会 + 规则
     */
    Map<String, Object> getClientActivityInfo(Integer storeId, Integer userId) throws BusinessCheckException;

    /**
     * 会员端：转盘格子列表（8格，奖品不足自动用谢谢参与补位）
     */
    List<Map<String, Object>> queryWheelPrizes(Integer activityId) throws BusinessCheckException;
}
