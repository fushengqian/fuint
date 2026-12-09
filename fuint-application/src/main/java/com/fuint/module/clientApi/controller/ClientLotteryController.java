package com.fuint.module.clientApi.controller;

import com.fuint.common.dto.member.UserInfo;
import com.fuint.common.param.LotteryDrawParam;
import com.fuint.common.param.LotteryRecordPage;
import com.fuint.common.service.LotteryService;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.MtLotteryRecord;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 大转盘抽奖会员端接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@RestController
@RequestMapping(value = "/clientApi/lottery")
public class ClientLotteryController extends BaseController {

    @Autowired
    private LotteryService lotteryService;

    /**
     * 当前店铺可参与的活动 + 我的剩余机会 + 转盘奖品 + 规则
     */
    @Operation(summary="获取当前抽奖活动信息", method="GET")
    @RequestMapping(value = "/info", method = RequestMethod.GET)
    public ResponseObject info(HttpServletRequest request) throws BusinessCheckException {
        UserInfo userInfo = TokenUtil.getUserInfo();
        Integer storeId = StringUtil.isEmpty(request.getHeader("storeId")) ? 0 : Integer.parseInt(request.getHeader("storeId"));
        Map<String, Object> info = lotteryService.getClientActivityInfo(storeId, userInfo.getId());
        return getSuccessResult(info);
    }

    /**
     * 抽奖
     */
    @Operation(summary="抽奖", method="POST")
    @RequestMapping(value = "/draw", method = RequestMethod.POST)
    public ResponseObject draw(HttpServletRequest request, @RequestBody LotteryDrawParam drawParam) throws BusinessCheckException {
        UserInfo userInfo = TokenUtil.getUserInfo();
        if (drawParam == null || drawParam.getActivityId() == null) {
            return getFailureResult(3001, "请指定抽奖活动");
        }
        Integer storeId = StringUtil.isEmpty(request.getHeader("storeId")) ? 0 : Integer.parseInt(request.getHeader("storeId"));
        MtLotteryRecord record = lotteryService.draw(drawParam.getActivityId(), userInfo.getId(), storeId);
        // 定位转盘停止格位：中奖按奖品ID匹配，未中奖落入第一个谢谢参与补位格
        List<Map<String, Object>> wheelPrizes = lotteryService.queryWheelPrizes(drawParam.getActivityId());
        Integer stopIndex = 0;
        for (Map<String, Object> slot : wheelPrizes) {
            boolean noneSlot = "N".equals(slot.get("type")) && slot.get("prizeId") == null;
            if (record.getPrizeId() != null && record.getPrizeId().equals(slot.get("prizeId"))) {
                stopIndex = (Integer) slot.get("index");
                break;
            }
            if (record.getPrizeId() == null && noneSlot) {
                stopIndex = (Integer) slot.get("index");
                break;
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("record", record);
        result.put("stopIndex", stopIndex);
        return getSuccessResult(result);
    }

    /**
     * 我的抽奖/中奖记录
     */
    @Operation(summary="我的抽奖记录", method="GET")
    @RequestMapping(value = "/myRecord", method = RequestMethod.GET)
    public ResponseObject myRecord(HttpServletRequest request,
                                   @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
                                   @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
                                   @RequestParam(value = "activityId", required = false) Integer activityId,
                                   @RequestParam(value = "isWin", required = false) String isWin) throws BusinessCheckException {
        UserInfo userInfo = TokenUtil.getUserInfo();
        Integer storeId = StringUtil.isEmpty(request.getHeader("storeId")) ? 0 : Integer.parseInt(request.getHeader("storeId"));
        LotteryRecordPage recordPage = new LotteryRecordPage();
        recordPage.setUserId(userInfo.getId());
        recordPage.setStoreId(storeId > 0 ? storeId : null);
        recordPage.setPage(page);
        recordPage.setPageSize(pageSize);
        recordPage.setIsWin(isWin);
        if (activityId != null) {
            recordPage.setActivityId(activityId);
        }
        return getSuccessResult(lotteryService.queryRecordListByPagination(recordPage));
    }

    /**
     * 转盘奖品展示列表（含补位谢谢参与格）
     */
    @Operation(summary="转盘奖品列表", method="GET")
    @RequestMapping(value = "/prizeList", method = RequestMethod.GET)
    public ResponseObject prizeList(@RequestParam(value = "activityId") Integer activityId) throws BusinessCheckException {
        return getSuccessResult(lotteryService.queryWheelPrizes(activityId));
    }
}
