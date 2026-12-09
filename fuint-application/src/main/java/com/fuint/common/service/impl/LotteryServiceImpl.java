package com.fuint.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fuint.common.dto.lottery.LotteryActivityDto;
import com.fuint.common.dto.lottery.LotteryRecordDto;
import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.enums.CouponExpireTypeEnum;
import com.fuint.common.enums.LotteryActivityLevelEnum;
import com.fuint.common.enums.LotteryPrizeTypeEnum;
import com.fuint.common.enums.LotteryScopeEnum;
import com.fuint.common.enums.LotterySendStatusEnum;
import com.fuint.common.enums.StatusEnum;
import com.fuint.common.enums.UserCouponStatusEnum;
import com.fuint.common.param.LotteryPage;
import com.fuint.common.param.LotteryRecordPage;
import com.fuint.common.service.BalanceService;
import com.fuint.common.service.CouponService;
import com.fuint.common.service.LotteryService;
import com.fuint.common.service.MemberService;
import com.fuint.common.service.PointService;
import com.fuint.common.util.DateUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.repository.mapper.MtLotteryActivityMapper;
import com.fuint.repository.mapper.MtLotteryChanceMapper;
import com.fuint.repository.mapper.MtLotteryPrizeMapper;
import com.fuint.repository.mapper.MtLotteryRecordMapper;
import com.fuint.repository.mapper.MtUserCouponMapper;
import com.fuint.repository.model.MtBalance;
import com.fuint.repository.model.MtCoupon;
import com.fuint.repository.model.MtLotteryActivity;
import com.fuint.repository.model.MtLotteryChance;
import com.fuint.repository.model.MtLotteryPrize;
import com.fuint.repository.model.MtLotteryRecord;
import com.fuint.repository.model.MtPoint;
import com.fuint.repository.model.MtUser;
import com.fuint.repository.model.MtUserCoupon;
import com.fuint.utils.StringUtil;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 大转盘抽奖业务实现类（活动归属店铺维度）
 * 扣减/状态推进/入账全部由数据库原子操作兜底
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Service
@AllArgsConstructor(onConstructor_= {@Lazy})
public class LotteryServiceImpl extends ServiceImpl<MtLotteryActivityMapper, MtLotteryActivity> implements LotteryService {

    private static final Logger logger = LoggerFactory.getLogger(LotteryServiceImpl.class);

    /**
     * 抽奖活动删除标记：STATUS 用 D 表示「停用」（见 mt_lottery_activity 表注释），
     * 删除需与停用区分，故单列 X 作为删除标记，列表只排除 X，停用(D)仍正常展示。
     */
    private static final String ACTIVITY_STATUS_DELETED = "X";

    /**
     * 转盘固定格位数
     */
    private static final int WHEEL_SLOT_SIZE = 8;

    private MtLotteryActivityMapper mtLotteryActivityMapper;

    private MtLotteryPrizeMapper mtLotteryPrizeMapper;

    private MtLotteryChanceMapper mtLotteryChanceMapper;

    private MtLotteryRecordMapper mtLotteryRecordMapper;

    private MtUserCouponMapper mtUserCouponMapper;

    private MemberService memberService;

    private PointService pointService;

    private BalanceService balanceService;

    private CouponService couponService;

    /**
     * 分页查询活动列表（店铺维度过滤，含抽奖/中奖统计数）
     */
    @Override
    public PaginationResponse<LotteryActivityDto> queryActivityListByPagination(LotteryPage page) {
        Page<MtLotteryActivity> pageHelper = PageHelper.startPage(page.getPage(), page.getPageSize());
        LambdaQueryWrapper<MtLotteryActivity> wrapper = Wrappers.lambdaQuery();
        // 仅排除真正删除的活动；停用(D)属于正常状态，需在列表中可见（状态列展示「停用」）
        wrapper.ne(MtLotteryActivity::getStatus, ACTIVITY_STATUS_DELETED);
        if (page.getMerchantId() != null && page.getMerchantId() > 0) {
            wrapper.eq(MtLotteryActivity::getMerchantId, page.getMerchantId());
        }
        if (page.getStoreId() != null && page.getStoreId() > 0) {
            applyStoreScope(wrapper, page.getStoreId());
        }
        if (StringUtil.isNotBlank(page.getName())) {
            wrapper.like(MtLotteryActivity::getName, page.getName());
        }
        if (StringUtil.isNotBlank(page.getStatus())) {
            wrapper.eq(MtLotteryActivity::getStatus, page.getStatus());
        }
        wrapper.orderByDesc(MtLotteryActivity::getId);

        List<MtLotteryActivity> activityList = mtLotteryActivityMapper.selectList(wrapper);
        List<LotteryActivityDto> dataList = new ArrayList<>();
        if (activityList != null && activityList.size() > 0) {
            for (MtLotteryActivity activity : activityList) {
                LotteryActivityDto dto = new LotteryActivityDto();
                BeanUtils.copyProperties(activity, dto);
                Long drawCount = mtLotteryRecordMapper.selectCount(Wrappers.<MtLotteryRecord>lambdaQuery()
                        .eq(MtLotteryRecord::getActivityId, activity.getId()));
                Long winCount = mtLotteryRecordMapper.selectCount(Wrappers.<MtLotteryRecord>lambdaQuery()
                        .eq(MtLotteryRecord::getActivityId, activity.getId())
                        .eq(MtLotteryRecord::getIsWin, "Y"));
                dto.setDrawCount(drawCount == null ? 0L : drawCount);
                dto.setWinCount(winCount == null ? 0L : winCount);
                dataList.add(dto);
            }
        }
        PageRequest pageRequest = PageRequest.of(page.getPage(), page.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<LotteryActivityDto> paginationResponse = new PaginationResponse(pageImpl, LotteryActivityDto.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);
        return paginationResponse;
    }

    /**
     * 新增/编辑活动
     * 店铺账号：强制店铺级、仅限本店；商户账号：可选商户级（多店铺参与）或店铺级（单店）
     */
    @Override
    public void saveActivity(MtLotteryActivity activity, Integer accountStoreId) throws BusinessCheckException {
        if (StringUtil.isBlank(activity.getName())) {
            throw new BusinessCheckException("请填写活动名称");
        }
        if (activity.getBeginTime() == null || activity.getEndTime() == null) {
            throw new BusinessCheckException("请填写活动起止时间");
        }
        if (activity.getEndTime().before(activity.getBeginTime())) {
            throw new BusinessCheckException("活动结束时间不能早于开始时间");
        }
        // 活动级别与参与店铺
        if (accountStoreId != null && accountStoreId > 0) {
            // 店铺账号：只能创建本店店铺级活动
            activity.setActivityLevel(LotteryActivityLevelEnum.STORE.getKey());
            activity.setStoreId(accountStoreId);
            activity.setStoreIds("");
        } else if (LotteryActivityLevelEnum.MERCHANT.getKey().equals(activity.getActivityLevel())) {
            // 商户级：须选择参与店铺
            String storeIds = normalizeStoreIds(activity.getStoreIds());
            if (StringUtil.isBlank(storeIds)) {
                throw new BusinessCheckException("商户级活动请选择参与店铺");
            }
            // 含 0 表示全部店铺，统一存为 0，不再冗余存储具体店铺
            if (("," + storeIds + ",").contains(",0,")) {
                storeIds = "0";
            }
            activity.setStoreIds(storeIds);
            activity.setStoreId(0);
        } else {
            // 店铺级：须指定单店
            if (activity.getStoreId() == null || activity.getStoreId() <= 0) {
                throw new BusinessCheckException("请选择活动所属店铺");
            }
            activity.setActivityLevel(LotteryActivityLevelEnum.STORE.getKey());
            activity.setStoreIds("");
        }
        if (activity.getPerOrderTimes() == null || activity.getPerOrderTimes() < 1) {
            activity.setPerOrderTimes(1);
        }
        if (activity.getDailyLimit() == null) {
            activity.setDailyLimit(0);
        }
        if (StringUtil.isBlank(activity.getUserScope())) {
            activity.setUserScope(LotteryScopeEnum.ALL.getKey());
        }
        if (LotteryScopeEnum.GRADE.getKey().equals(activity.getUserScope()) && StringUtil.isBlank(activity.getGradeIds())) {
            throw new BusinessCheckException("指定会员等级时请选择等级");
        }
        if (StringUtil.isBlank(activity.getNotWinTip())) {
            activity.setNotWinTip("谢谢参与");
        }
        Date now = new Date();
        if (activity.getId() != null && activity.getId() > 0) {
            MtLotteryActivity exist = mtLotteryActivityMapper.selectById(activity.getId());
            if (exist == null) {
                throw new BusinessCheckException("活动不存在");
            }
            // 商户级活动由商户统一维护，店铺账号不得编辑（避免被降级为本店活动）
            if (accountStoreId != null && accountStoreId > 0
                    && LotteryActivityLevelEnum.MERCHANT.getKey().equals(exist.getActivityLevel())) {
                throw new BusinessCheckException("商户级活动仅商户账号可编辑");
            }
            activity.setUpdateTime(now);
            mtLotteryActivityMapper.updateById(activity);
        } else {
            activity.setStatus(StringUtil.isBlank(activity.getStatus()) ? StatusEnum.ENABLED.getKey() : activity.getStatus());
            activity.setCreateTime(now);
            activity.setUpdateTime(now);
            mtLotteryActivityMapper.insert(activity);
        }
    }

    @Override
    public MtLotteryActivity queryActivityById(Integer id) {
        return mtLotteryActivityMapper.selectById(id);
    }

    /**
     * 店铺账号是否有权查看/管理该活动：本店店铺级，或商户级且参与店铺包含本店
     */
    @Override
    public boolean canViewActivity(MtLotteryActivity activity, Integer storeId) {
        if (activity == null) {
            return false;
        }
        if (storeId == null || storeId <= 0) {
            return true;
        }
        if (LotteryActivityLevelEnum.MERCHANT.getKey().equals(activity.getActivityLevel())) {
            String storeIds = StringUtil.isBlank(activity.getStoreIds()) ? "" : activity.getStoreIds().replace(" ", "");
            // 参与店铺含 0 表示全部店铺，任何店铺都可见
            if (("," + storeIds + ",").contains(",0,")) {
                return true;
            }
            return StringUtil.isNotBlank(storeIds) && ("," + storeIds + ",").contains("," + storeId + ",");
        }
        return storeId.equals(activity.getStoreId());
    }

    /**
     * 规范化参与店铺ID串：去空格、去重、仅保留非负整数（0 表示全部店铺）
     */
    private String normalizeStoreIds(String storeIds) {
        if (StringUtil.isBlank(storeIds)) {
            return "";
        }
        Set<Integer> idSet = new LinkedHashSet<>();
        for (String id : storeIds.split(",")) {
            try {
                int value = Integer.parseInt(id.trim());
                if (value >= 0) {
                    idSet.add(value);
                }
            } catch (NumberFormatException e) {
                logger.warn("参与店铺ID格式错误：{}", id);
            }
        }
        StringBuilder builder = new StringBuilder();
        for (Integer id : idSet) {
            if (builder.length() > 0) {
                builder.append(",");
            }
            builder.append(id);
        }
        return builder.toString();
    }

    /**
     * 店铺可见性条件：本店店铺级活动，或商户级且参与店铺包含本店或为全部店铺（0）
     */
    private void applyStoreScope(LambdaQueryWrapper<MtLotteryActivity> wrapper, Integer storeId) {
        wrapper.apply("((IFNULL(ACTIVITY_LEVEL,'S') = {0} AND (FIND_IN_SET('0', IFNULL(STORE_IDS,'')) > 0 "
                        + "OR FIND_IN_SET({1}, IFNULL(STORE_IDS,'')) > 0)) "
                        + "OR (IFNULL(ACTIVITY_LEVEL,'S') <> {0} AND STORE_ID = {1}))",
                LotteryActivityLevelEnum.MERCHANT.getKey(), storeId);
    }

    @Override
    public void updateStatus(Integer id, String status, String operator) throws BusinessCheckException {
        MtLotteryActivity activity = mtLotteryActivityMapper.selectById(id);
        if (activity == null) {
            throw new BusinessCheckException("活动不存在");
        }
        activity.setStatus(status);
        activity.setOperator(operator);
        activity.setUpdateTime(new Date());
        mtLotteryActivityMapper.updateById(activity);
    }

    @Override
    public void deleteActivity(Integer id, String operator) throws BusinessCheckException {
        // 删除用独立的 X 标记，避免与「停用(D)」混用导致停用活动从列表消失
        updateStatus(id, ACTIVITY_STATUS_DELETED, operator);
    }

    @Override
    public List<MtLotteryPrize> queryPrizeList(Integer activityId, String status) {
        LambdaQueryWrapper<MtLotteryPrize> wrapper = Wrappers.lambdaQuery();
        wrapper.ne(MtLotteryPrize::getStatus, StatusEnum.DISABLE.getKey());
        if (activityId != null && activityId > 0) {
            wrapper.eq(MtLotteryPrize::getActivityId, activityId);
        }
        if (StringUtil.isNotBlank(status)) {
            wrapper.eq(MtLotteryPrize::getStatus, status);
        }
        wrapper.orderByAsc(MtLotteryPrize::getSort).orderByAsc(MtLotteryPrize::getId);
        return mtLotteryPrizeMapper.selectList(wrapper);
    }

    /**
     * 转盘奖品列表（draw 命中与 queryWheelPrizes 展示共用，保证「转到的格子」=「中的奖品」）：
     * 1) 真实奖品排在「谢谢参与」(N) 型装饰奖品之前，避免装饰格挤掉真奖；
     * 2) 只取前 8 格，与转盘格子数一致。
     */
    private List<MtLotteryPrize> getWheelPrizeList(Integer activityId) {
        List<MtLotteryPrize> all = queryPrizeList(activityId, StatusEnum.ENABLED.getKey());
        List<MtLotteryPrize> real = new ArrayList<>();
        List<MtLotteryPrize> none = new ArrayList<>();
        for (MtLotteryPrize prize : all) {
            if (LotteryPrizeTypeEnum.NONE.getKey().equals(prize.getType())) {
                none.add(prize);
            } else {
                real.add(prize);
            }
        }
        real.addAll(none);
        // 至少留 1 格给「谢谢参与」补位，确保未中奖时转盘有格子可停、stopIndex 能对上
        int maxReal = Math.max(WHEEL_SLOT_SIZE - 1, 1);
        if (real.size() > maxReal) {
            return real.subList(0, maxReal);
        }
        return real;
    }

    /**
     * 新增/编辑奖品（概率合计校验：所有非谢谢参与奖品概率之和 ≤ 10000 万分比）
     */
    @Override
    public void savePrize(MtLotteryPrize prize) throws BusinessCheckException {
        if (prize.getActivityId() == null || prize.getActivityId() <= 0) {
            throw new BusinessCheckException("请指定活动");
        }
        MtLotteryActivity activity = mtLotteryActivityMapper.selectById(prize.getActivityId());
        if (activity == null) {
            throw new BusinessCheckException("活动不存在");
        }
        String type = StringUtil.isBlank(prize.getType()) ? LotteryPrizeTypeEnum.NONE.getKey() : prize.getType();
        prize.setType(type);
        if (StringUtil.isBlank(prize.getName()) && !LotteryPrizeTypeEnum.NONE.getKey().equals(type)) {
            throw new BusinessCheckException("请填写奖品名称");
        }
        if (LotteryPrizeTypeEnum.COUPON.getKey().equals(type)) {
            if (prize.getCouponId() == null || prize.getCouponId() <= 0) {
                throw new BusinessCheckException("卡券奖品需选择具体卡券");
            }
        }
        if (prize.getProbability() == null || prize.getProbability() < 0) {
            prize.setProbability(0);
        }
        if (prize.getTotal() == null || prize.getTotal() < 0) {
            prize.setTotal(0);
        }
        prize.setStoreId(activity.getStoreId());
        prize.setMerchantId(activity.getMerchantId());

        // 概率合计校验（排除自身）
        List<MtLotteryPrize> prizeList = queryPrizeList(prize.getActivityId(), StatusEnum.ENABLED.getKey());
        int sum = 0;
        for (MtLotteryPrize item : prizeList) {
            if (prize.getId() != null && prize.getId().equals(item.getId())) {
                continue;
            }
            if (LotteryPrizeTypeEnum.NONE.getKey().equals(item.getType())) {
                continue;
            }
            sum += item.getProbability() == null ? 0 : item.getProbability();
        }
        if (!LotteryPrizeTypeEnum.NONE.getKey().equals(type)) {
            sum += prize.getProbability();
        }
        if (sum > 10000) {
            throw new BusinessCheckException("中奖概率合计超过100%，请调整后保存");
        }

        Date now = new Date();
        if (prize.getId() != null && prize.getId() > 0) {
            prize.setUpdateTime(now);
            mtLotteryPrizeMapper.updateById(prize);
        } else {
            prize.setStatus(StringUtil.isBlank(prize.getStatus()) ? StatusEnum.ENABLED.getKey() : prize.getStatus());
            prize.setSent(0);
            prize.setCreateTime(now);
            prize.setUpdateTime(now);
            mtLotteryPrizeMapper.insert(prize);
        }
    }

    @Override
    public void updatePrizeStatus(Integer id, String status) throws BusinessCheckException {
        MtLotteryPrize prize = mtLotteryPrizeMapper.selectById(id);
        if (prize == null) {
            throw new BusinessCheckException("奖品不存在");
        }
        prize.setStatus(status);
        prize.setUpdateTime(new Date());
        mtLotteryPrizeMapper.updateById(prize);
    }

    /**
     * 抽奖核心（事务内）
     * ① 校验活动状态/时间/用户范围 ② 校验当日限次 ③ 原子扣减机会 ④ 万分比命中 ⑤ 原子扣库存 ⑥ 写记录+发奖
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public MtLotteryRecord draw(Integer activityId, Integer userId, Integer storeId) throws BusinessCheckException {
        MtLotteryActivity activity = mtLotteryActivityMapper.selectById(activityId);
        if (activity == null || StatusEnum.DISABLE.getKey().equals(activity.getStatus())) {
            throw new BusinessCheckException("活动不存在或已停用");
        }
        if (!canViewActivity(activity, storeId)) {
            throw new BusinessCheckException("该活动未在当前店铺开展");
        }
        // 业务归属店铺：商户级活动取会员当前店铺，店铺级活动取活动所属店铺
        int bizStoreId = (LotteryActivityLevelEnum.MERCHANT.getKey().equals(activity.getActivityLevel())
                && storeId != null && storeId > 0) ? storeId : (activity.getStoreId() == null ? 0 : activity.getStoreId());
        Date now = new Date();
        if (!StatusEnum.ENABLED.getKey().equals(activity.getStatus())) {
            throw new BusinessCheckException("活动已停用");
        }
        if (activity.getBeginTime() != null && now.before(activity.getBeginTime())) {
            throw new BusinessCheckException("活动未开始");
        }
        if (activity.getEndTime() != null && now.after(activity.getEndTime())) {
            throw new BusinessCheckException("活动已结束");
        }
        MtUser user = memberService.queryMemberById(userId);
        if (user == null) {
            throw new BusinessCheckException("会员不存在");
        }
        if (!matchUserScope(activity, user)) {
            throw new BusinessCheckException("您不在活动参与范围内");
        }
        // 每日限次（0=不限）
        if (activity.getDailyLimit() != null && activity.getDailyLimit() > 0) {
            Long todayCount = getTodayDrawCount(activityId, userId);
            if (todayCount != null && todayCount >= activity.getDailyLimit()) {
                throw new BusinessCheckException("今日抽奖次数已达上限");
            }
        }
        // ② 原子扣减机会（0行 = 机会不足，防连点、防并发超额）
        int chanceRows = mtLotteryChanceMapper.useChance(activityId, userId);
        if (chanceRows <= 0) {
            throw new BusinessCheckException("抽奖机会不足");
        }
        // ④ 万分比随机命中（按格子顺序累加区间）
        MtLotteryPrize hitPrize = null;
        // 与转盘展示使用同一份、同一顺序的奖品列表，避免「转到谢谢参与却显示中奖」
        List<MtLotteryPrize> prizeList = getWheelPrizeList(activityId);
        int random = ThreadLocalRandom.current().nextInt(10000);
        int accumulate = 0;
        for (MtLotteryPrize prize : prizeList) {
            if (LotteryPrizeTypeEnum.NONE.getKey().equals(prize.getType())) {
                continue;
            }
            accumulate += prize.getProbability() == null ? 0 : prize.getProbability();
            if (random < accumulate) {
                hitPrize = prize;
                break;
            }
        }
        MtLotteryRecord record = new MtLotteryRecord();
        record.setActivityId(activityId);
        record.setMerchantId(activity.getMerchantId());
        record.setStoreId(bizStoreId);
        record.setUserId(userId);
        record.setCreateTime(now);
        if (hitPrize == null) {
            // 未命中任何奖品，落入谢谢参与
            record.setIsWin("N");
            record.setPrizeType(LotteryPrizeTypeEnum.NONE.getKey());
            record.setPrizeName(activity.getNotWinTip() == null ? "谢谢参与" : activity.getNotWinTip());
            record.setSendStatus(LotterySendStatusEnum.SUCCESS.getKey());
            mtLotteryRecordMapper.insert(record);
            return record;
        }
        // ⑤ 原子扣减奖品库存（0行 = 已抽完，降级谢谢参与；机会已扣不返还）
        int sentRows = mtLotteryPrizeMapper.increaseSent(hitPrize.getId());
        if (sentRows <= 0) {
            logger.info("抽奖活动{}奖品{}库存已抽完，降级为谢谢参与", activityId, hitPrize.getId());
            record.setIsWin("N");
            record.setPrizeType(LotteryPrizeTypeEnum.NONE.getKey());
            record.setPrizeName(activity.getNotWinTip() == null ? "谢谢参与" : activity.getNotWinTip());
            record.setSendStatus(LotterySendStatusEnum.SUCCESS.getKey());
            mtLotteryRecordMapper.insert(record);
            return record;
        }
        // ⑥ 写中奖记录 + 即时发奖（发奖异常不回滚抽奖记录，后台可重发）
        record.setIsWin("Y");
        record.setPrizeId(hitPrize.getId());
        record.setPrizeType(hitPrize.getType());
        record.setPrizeName(hitPrize.getName());
        try {
            sendPrize(activity, hitPrize, user, record, bizStoreId);
            // 实物奖在 sendPrize 里已设为 WAIT（待核销领取），不能被覆盖成 SUCCESS；
            // 积分/余额/卡券即时到账，才设为 SUCCESS
            if (!LotteryPrizeTypeEnum.GOODS.getKey().equals(hitPrize.getType())) {
                record.setSendStatus(LotterySendStatusEnum.SUCCESS.getKey());
            }
        } catch (Exception e) {
            logger.error("抽奖发奖失败：activityId=" + activityId + ", prizeId=" + hitPrize.getId() + ", userId=" + userId, e);
            record.setSendStatus(LotterySendStatusEnum.FAIL.getKey());
            record.setRemark(e.getMessage() == null ? "发放异常" : e.getMessage());
        }
        mtLotteryRecordMapper.insert(record);
        return record;
    }

    /**
     * 发奖：积分/余额即时入账，卡券即时入库，实物生成领奖凭证待核销
     */
    private void sendPrize(MtLotteryActivity activity, MtLotteryPrize prize, MtUser user, MtLotteryRecord record, int bizStoreId) throws BusinessCheckException {
        String type = prize.getType();
        if (LotteryPrizeTypeEnum.POINT.getKey().equals(type)) {
            MtPoint mtPoint = new MtPoint();
            mtPoint.setMerchantId(activity.getMerchantId());
            mtPoint.setStoreId(bizStoreId);
            mtPoint.setUserId(user.getId());
            mtPoint.setAmount(prize.getPoint() == null ? 0 : prize.getPoint());
            mtPoint.setDescription("大转盘抽奖获得" + prize.getPoint() + "积分");
            mtPoint.setOperator("lottery");
            pointService.addPoint(mtPoint);
        } else if (LotteryPrizeTypeEnum.BALANCE.getKey().equals(type)) {
            MtBalance balance = new MtBalance();
            balance.setMerchantId(activity.getMerchantId());
            balance.setStoreId(bizStoreId);
            balance.setUserId(user.getId());
            balance.setMobile(user.getMobile());
            balance.setAmount(prize.getBalance() == null ? BigDecimal.ZERO : prize.getBalance());
            balance.setDescription("大转盘抽奖获得" + prize.getBalance() + "元余额");
            balance.setOperator("lottery");
            balanceService.addBalance(balance, true);
        } else if (LotteryPrizeTypeEnum.COUPON.getKey().equals(type)) {
            sendCouponPrize(activity, prize, user, bizStoreId);
        } else if (LotteryPrizeTypeEnum.GOODS.getKey().equals(type)) {
            // 实物奖：生成领奖凭证号，待后台核销发放
            record.setAwardSn(genAwardSn());
            record.setSendStatus(LotterySendStatusEnum.WAIT.getKey());
        }
    }

    /**
     * 卡券发奖：直接入库（不走 buyCouponItem 的订单幂等，每次中奖均发放）
     */
    private void sendCouponPrize(MtLotteryActivity activity, MtLotteryPrize prize, MtUser user, int bizStoreId) throws BusinessCheckException {
        MtCoupon coupon = couponService.queryCouponById(prize.getCouponId());
        if (coupon == null) {
            throw new BusinessCheckException("卡券不存在或已下架");
        }
        int num = prize.getCouponNum() == null || prize.getCouponNum() < 1 ? 1 : prize.getCouponNum();
        for (int j = 0; j < num; j++) {
            MtUserCoupon userCoupon = new MtUserCoupon();
            userCoupon.setCouponId(coupon.getId());
            userCoupon.setGroupId(coupon.getGroupId());
            userCoupon.setType(coupon.getType());
            userCoupon.setImage(coupon.getImage());
            userCoupon.setAmount(coupon.getAmount());
            userCoupon.setBalance(coupon.getAmount());
            userCoupon.setMerchantId(activity.getMerchantId());
            userCoupon.setStoreId(bizStoreId);
            userCoupon.setMobile(user.getMobile());
            userCoupon.setUserId(user.getId());
            userCoupon.setStatus(UserCouponStatusEnum.UNUSED.getKey());
            userCoupon.setCreateTime(new Date());
            userCoupon.setUpdateTime(new Date());
            userCoupon.setExpireTime(coupon.getEndTime());
            if (CouponExpireTypeEnum.FLEX.getKey().equals(coupon.getExpireType())) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(new Date());
                cal.add(Calendar.DATE, coupon.getExpireTime());
                userCoupon.setExpireTime(cal.getTime());
            }
            userCoupon.setOrderId(0);
            userCoupon.setOperator("lottery");
            mtUserCouponMapper.insert(userCoupon);
        }
    }

    /**
     * 生成领奖凭证号
     */
    private String genAwardSn() {
        String sn = "LP" + DateUtil.formatDate(new Date(), "yyyyMMddHHmmssSSS");
        return sn + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    /**
     * 用户范围匹配：A 全部会员 / G 指定等级 / N 仅新注册会员（注册时间晚于活动开始）
     */
    private boolean matchUserScope(MtLotteryActivity activity, MtUser user) {
        String scope = activity.getUserScope() == null ? LotteryScopeEnum.ALL.getKey() : activity.getUserScope();
        if (LotteryScopeEnum.ALL.getKey().equals(scope)) {
            return true;
        }
        if (LotteryScopeEnum.GRADE.getKey().equals(scope)) {
            if (StringUtil.isBlank(activity.getGradeIds()) || user.getGradeId() == null) {
                return false;
            }
            String[] gradeIds = activity.getGradeIds().split(",");
            for (String gradeId : gradeIds) {
                try {
                    if (Integer.valueOf(gradeId.trim()).equals(user.getGradeId())) {
                        return true;
                    }
                } catch (NumberFormatException e) {
                    logger.warn("活动{}会员等级配置异常：{}", activity.getId(), activity.getGradeIds());
                }
            }
            return false;
        }
        if (LotteryScopeEnum.NEW.getKey().equals(scope)) {
            if (user.getCreateTime() == null || activity.getBeginTime() == null) {
                return false;
            }
            return !user.getCreateTime().before(activity.getBeginTime());
        }
        return false;
    }

    /**
     * 支付成功链路发放抽奖机会（店铺维度匹配活动）
     * 调用点在支付幂等守门之后，不会重复发放；异常不影响支付主流程
     */
    @Override
    public void grantChanceByOrder(UserOrderDto orderInfo) {
        try {
            if (orderInfo == null || orderInfo.getUserId() == null || orderInfo.getStoreId() == null) {
                return;
            }
            BigDecimal payAmount = orderInfo.getPayAmount();
            if (payAmount == null || payAmount.compareTo(BigDecimal.ZERO) <= 0) {
                payAmount = orderInfo.getAmount();
            }
            if (payAmount == null || payAmount.compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            Date now = new Date();
            // 遍历该店铺可参与的进行中活动（本店店铺级 + 商户级且包含本店）
            LambdaQueryWrapper<MtLotteryActivity> wrapper = Wrappers.lambdaQuery();
            applyStoreScope(wrapper, orderInfo.getStoreId());
            wrapper.eq(MtLotteryActivity::getStatus, StatusEnum.ENABLED.getKey())
                    .le(MtLotteryActivity::getBeginTime, now)
                    .ge(MtLotteryActivity::getEndTime, now);
            List<MtLotteryActivity> activityList = mtLotteryActivityMapper.selectList(wrapper);
            if (activityList == null || activityList.isEmpty()) {
                return;
            }
            MtUser user = memberService.queryMemberById(orderInfo.getUserId());
            if (user == null) {
                return;
            }
            for (MtLotteryActivity activity : activityList) {
                BigDecimal minPay = activity.getMinPayAmount() == null ? BigDecimal.ZERO : activity.getMinPayAmount();
                if (payAmount.compareTo(minPay) < 0) {
                    continue;
                }
                if (!matchUserScope(activity, user)) {
                    continue;
                }
                int num = activity.getPerOrderTimes() == null ? 1 : activity.getPerOrderTimes();
                mtLotteryChanceMapper.grantChance(activity.getId(), orderInfo.getUserId(), num);
                logger.info("订单{}支付成功，发放抽奖活动{}机会", orderInfo.getOrderSn(), activity.getId());
            }
        } catch (Exception e) {
            logger.error("发放抽奖机会失败：orderSn={}", orderInfo == null ? "" : orderInfo.getOrderSn(), e);
        }
    }

    /**
     * 分页查询抽奖记录（中奖名单）
     */
    @Override
    public PaginationResponse<LotteryRecordDto> queryRecordListByPagination(LotteryRecordPage page) {
        Page<MtLotteryRecord> pageHelper = PageHelper.startPage(page.getPage(), page.getPageSize());
        List<MtLotteryRecord> recordList = queryRecordWrapper(page);
        List<LotteryRecordDto> dataList = new ArrayList<>();
        if (recordList != null && recordList.size() > 0) {
            for (MtLotteryRecord record : recordList) {
                LotteryRecordDto dto = new LotteryRecordDto();
                BeanUtils.copyProperties(record, dto);
                MtUser user = memberService.queryMemberById(record.getUserId());
                if (user != null) {
                    dto.setUserName(user.getName());
                    dto.setMobile(user.getMobile());
                }
                maskAwardSnIfNeeded(page, dto);
                dataList.add(dto);
            }
        }
        PageRequest pageRequest = PageRequest.of(page.getPage(), page.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<LotteryRecordDto> paginationResponse = new PaginationResponse(pageImpl, LotteryRecordDto.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);
        return paginationResponse;
    }

    /**
     * 后台查询时隐藏待发放(W)奖品的领奖凭证号，防止管理员凭凭证号冒领。
     * 已发放(S)/发放失败(F)保留凭证号便于追溯；会员端查询不传 hideAwardSn，不受影响。
     */
    private void maskAwardSnIfNeeded(LotteryRecordPage page, LotteryRecordDto dto) {
        if (page.isHideAwardSn()
                && LotterySendStatusEnum.WAIT.getKey().equals(dto.getSendStatus())) {
            dto.setAwardSn(null);
        }
    }

    /**
     * 名单导出数据（不分页）
     */
    @Override
    public List<LotteryRecordDto> queryRecordListForExport(LotteryRecordPage page) {
        List<LotteryRecordDto> dataList = new ArrayList<>();
        List<MtLotteryRecord> recordList = queryRecordWrapper(page);
        if (recordList != null && recordList.size() > 0) {
            for (MtLotteryRecord record : recordList) {
                LotteryRecordDto dto = new LotteryRecordDto();
                BeanUtils.copyProperties(record, dto);
                MtUser user = memberService.queryMemberById(record.getUserId());
                if (user != null) {
                    dto.setUserName(user.getName());
                    dto.setMobile(user.getMobile());
                }
                maskAwardSnIfNeeded(page, dto);
                dataList.add(dto);
            }
        }
        return dataList;
    }

    private List<MtLotteryRecord> queryRecordWrapper(LotteryRecordPage page) {
        LambdaQueryWrapper<MtLotteryRecord> wrapper = Wrappers.lambdaQuery();
        if (page.getMerchantId() != null && page.getMerchantId() > 0) {
            wrapper.eq(MtLotteryRecord::getMerchantId, page.getMerchantId());
        }
        if (page.getStoreId() != null && page.getStoreId() > 0) {
            wrapper.eq(MtLotteryRecord::getStoreId, page.getStoreId());
        }
        if (page.getActivityId() != null && page.getActivityId() > 0) {
            wrapper.eq(MtLotteryRecord::getActivityId, page.getActivityId());
        }
        if (page.getUserId() != null && page.getUserId() > 0) {
            wrapper.eq(MtLotteryRecord::getUserId, page.getUserId());
        }
        if (StringUtil.isNotBlank(page.getPrizeType())) {
            wrapper.eq(MtLotteryRecord::getPrizeType, page.getPrizeType());
        }
        if (StringUtil.isNotBlank(page.getIsWin())) {
            wrapper.eq(MtLotteryRecord::getIsWin, page.getIsWin());
        }
        if (StringUtil.isNotBlank(page.getSendStatus())) {
            wrapper.eq(MtLotteryRecord::getSendStatus, page.getSendStatus());
        }
        if (StringUtil.isNotBlank(page.getBeginTime())) {
            try {
                wrapper.ge(MtLotteryRecord::getCreateTime, new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(page.getBeginTime() + " 00:00:00"));
            } catch (Exception e) {
                logger.warn("名单筛选开始时间格式错误：{}", page.getBeginTime());
            }
        }
        if (StringUtil.isNotBlank(page.getEndTime())) {
            try {
                wrapper.le(MtLotteryRecord::getCreateTime, new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(page.getEndTime() + " 23:59:59"));
            } catch (Exception e) {
                logger.warn("名单筛选结束时间格式错误：{}", page.getEndTime());
            }
        }
        wrapper.orderByDesc(MtLotteryRecord::getId);
        return mtLotteryRecordMapper.selectList(wrapper);
    }

    /**
     * 发放失败重发 / 实物确认发放
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resendPrize(Integer recordId) throws BusinessCheckException {
        MtLotteryRecord record = mtLotteryRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessCheckException("记录不存在");
        }
        if (!"Y".equals(record.getIsWin())) {
            throw new BusinessCheckException("未中奖记录无需发放");
        }
        if (LotterySendStatusEnum.FAIL.getKey().equals(record.getSendStatus())) {
            MtLotteryActivity activity = mtLotteryActivityMapper.selectById(record.getActivityId());
            MtLotteryPrize prize = mtLotteryPrizeMapper.selectById(record.getPrizeId());
            MtUser user = memberService.queryMemberById(record.getUserId());
            if (activity == null || prize == null || user == null) {
                throw new BusinessCheckException("活动、奖品或会员信息缺失，无法重发");
            }
            record.setRemark("");
            try {
                sendPrize(activity, prize, user, record, record.getStoreId() == null ? activity.getStoreId() : record.getStoreId());
                record.setSendStatus(LotterySendStatusEnum.SUCCESS.getKey());
            } catch (Exception e) {
                logger.error("重发奖品失败：recordId={}", recordId, e);
                record.setSendStatus(LotterySendStatusEnum.FAIL.getKey());
                record.setRemark(e.getMessage() == null ? "发放异常" : e.getMessage());
            }
            mtLotteryRecordMapper.updateById(record);
        } else if (LotterySendStatusEnum.WAIT.getKey().equals(record.getSendStatus())) {
            // 实物奖确认发放
            record.setSendStatus(LotterySendStatusEnum.SUCCESS.getKey());
            mtLotteryRecordMapper.updateById(record);
        } else {
            throw new BusinessCheckException("当前状态无需发放");
        }
    }

    /**
     * 会员端：当前店铺可参与的活动 + 我的剩余机会 + 规则
     */
    @Override
    public Map<String, Object> getClientActivityInfo(Integer storeId, Integer userId) throws BusinessCheckException {
        Map<String, Object> result = new HashMap<>();
        if (storeId == null || storeId <= 0) {
            result.put("statusFlag", "N");
            return result;
        }
        Date now = new Date();
        LambdaQueryWrapper<MtLotteryActivity> wrapper = Wrappers.lambdaQuery();
        applyStoreScope(wrapper, storeId);
        wrapper.eq(MtLotteryActivity::getStatus, StatusEnum.ENABLED.getKey())
                .le(MtLotteryActivity::getBeginTime, now)
                .ge(MtLotteryActivity::getEndTime, now)
                .orderByDesc(MtLotteryActivity::getId)
                .last("limit 1");
        List<MtLotteryActivity> activityList = mtLotteryActivityMapper.selectList(wrapper);
        if (activityList == null || activityList.isEmpty()) {
            result.put("statusFlag", "N");
            return result;
        }
        MtLotteryActivity activity = activityList.get(0);
        result.put("statusFlag", "A");
        result.put("activity", activity);
        result.put("remainChance", queryRemainChance(activity, userId));
        result.put("wheelPrizes", queryWheelPrizes(activity.getId()));
        return result;
    }

    /**
     * 我的剩余机会：不超过活动设置的每人每日上限（dailyLimit=0 不限）
     * 每日口径按「当日已抽记录数」，与 draw 的限次校验保持一致
     */
    private Integer queryRemainChance(MtLotteryActivity activity, Integer userId) {
        MtLotteryChance chance = mtLotteryChanceMapper.selectOne(Wrappers.<MtLotteryChance>lambdaQuery()
                .eq(MtLotteryChance::getActivityId, activity.getId())
                .eq(MtLotteryChance::getUserId, userId)
                .last("limit 1"));
        int total = chance == null ? 0 : (chance.getTotal() == null ? 0 : chance.getTotal());
        int used = chance == null ? 0 : (chance.getUsed() == null ? 0 : chance.getUsed());
        int remain = Math.max(total - used, 0);
        Integer dailyLimit = activity.getDailyLimit();
        if (dailyLimit != null && dailyLimit > 0) {
            Long todayCount = getTodayDrawCount(activity.getId(), userId);
            int todayRemain = (int) Math.max(dailyLimit - (todayCount == null ? 0 : todayCount), 0);
            remain = Math.min(remain, todayRemain);
        }
        return remain;
    }

    /**
     * 当日已抽奖次数
     */
    private Long getTodayDrawCount(Integer activityId, Integer userId) {
        Long todayCount = mtLotteryRecordMapper.selectCount(Wrappers.<MtLotteryRecord>lambdaQuery()
                .eq(MtLotteryRecord::getActivityId, activityId)
                .eq(MtLotteryRecord::getUserId, userId)
                .ge(MtLotteryRecord::getCreateTime, DateUtil.getDayBegin())
                .le(MtLotteryRecord::getCreateTime, DateUtil.getDayEnd()));
        return todayCount == null ? 0L : todayCount;
    }

    /**
     * 转盘格子列表（8格）：奖品尽量均匀分布，中间穿插「谢谢参与」。
     * 排列规则：n 个真实奖品、8-n 个空位，空位平均分配到每个奖品之后，
     * 因此 3 个奖品落在 0/3/6、4 个落在 0/2/4/6，不会出现奖品连排。
     * 注意：draw 命中后 controller 在本列表里按 prizeId 定位 stopIndex，
     * 因此展示与停止位置天然一致，无需额外换算。
     */
    @Override
    public List<Map<String, Object>> queryWheelPrizes(Integer activityId) throws BusinessCheckException {
        MtLotteryActivity activity = mtLotteryActivityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessCheckException("活动不存在");
        }
        List<MtLotteryPrize> prizeList = getWheelPrizeList(activityId);
        String tip = activity.getNotWinTip() == null ? "谢谢参与" : activity.getNotWinTip();

        // 真实奖品（非 NONE 型），保持原概率顺序
        List<MtLotteryPrize> real = new ArrayList<>();
        for (MtLotteryPrize prize : prizeList) {
            if (!LotteryPrizeTypeEnum.NONE.getKey().equals(prize.getType())) {
                real.add(prize);
            }
        }
        if (real.size() > WHEEL_SLOT_SIZE) {
            real = real.subList(0, WHEEL_SLOT_SIZE);
        }

        // 构造展示序列：每个奖品后跟平均分配到的空位，null 代表「谢谢参与」空位
        List<MtLotteryPrize> sequence = new ArrayList<>();
        int n = real.size();
        int emptyCount = WHEEL_SLOT_SIZE - n;
        int base = n > 0 ? emptyCount / n : emptyCount;
        int remainder = n > 0 ? emptyCount % n : 0;
        for (int i = 0; i < n; i++) {
            sequence.add(real.get(i));
            int blanks = base + (i < remainder ? 1 : 0);
            for (int b = 0; b < blanks; b++) {
                sequence.add(null);
            }
        }
        while (sequence.size() < WHEEL_SLOT_SIZE) {
            sequence.add(null);
        }

        List<Map<String, Object>> slots = new ArrayList<>();
        for (int index = 0; index < WHEEL_SLOT_SIZE; index++) {
            Map<String, Object> slot = new HashMap<>();
            MtLotteryPrize prize = index < sequence.size() ? sequence.get(index) : null;
            slot.put("index", index);
            if (prize == null) {
                slot.put("prizeId", null);
                slot.put("name", tip);
                slot.put("img", "");
                slot.put("type", LotteryPrizeTypeEnum.NONE.getKey());
            } else {
                slot.put("prizeId", prize.getId());
                slot.put("name", prize.getName());
                slot.put("img", prize.getImg() == null ? "" : prize.getImg());
                slot.put("type", prize.getType());
            }
            slots.add(slot);
        }
        return slots;
    }
}
