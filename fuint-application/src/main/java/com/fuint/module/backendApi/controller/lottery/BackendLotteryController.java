package com.fuint.module.backendApi.controller.lottery;

import com.fuint.common.dto.lottery.LotteryActivityDto;
import com.fuint.common.dto.lottery.LotteryRecordDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.LotteryActivityLevelEnum;
import com.fuint.common.enums.LotteryPrizeTypeEnum;
import com.fuint.common.enums.LotterySendStatusEnum;
import com.fuint.common.param.LotteryPage;
import com.fuint.common.param.LotteryPrizePage;
import com.fuint.common.param.LotteryRecordPage;
import com.fuint.common.service.LotteryService;
import com.fuint.common.util.CommonUtil;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.MtLotteryActivity;
import com.fuint.repository.model.MtLotteryPrize;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 大转盘抽奖后台管理接口（活动归属店铺维度）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@RestController
@RequestMapping(value = "/backendApi/lottery")
public class BackendLotteryController extends BaseController {

    @Autowired
    private LotteryService lotteryService;

    @Operation(summary="活动分页列表（含抽奖/中奖统计数）", method="GET")
    @RequestMapping(value = "/list", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:index')")
    public ResponseObject list(@ModelAttribute LotteryPage lotteryPage) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        // 店铺维度隔离：店铺账号只看本店活动
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            lotteryPage.setStoreId(accountInfo.getStoreId());
        }
        lotteryPage.setMerchantId(accountInfo.getMerchantId());
        PaginationResponse<LotteryActivityDto> paginationResponse = lotteryService.queryActivityListByPagination(lotteryPage);
        return getSuccessResult(paginationResponse);
    }

    @Operation(summary="新增/编辑活动", method="POST")
    @RequestMapping(value = "/save", method = RequestMethod.POST)
    @PreAuthorize("@pms.hasPermission('lottery:edit')")
    public ResponseObject save(@RequestBody MtLotteryActivity activity) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        // 平台管理员（merchantId 为空或为0）无抽奖操作权限
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() == 0) {
            throw new BusinessCheckException("平台管理员无操作权限");
        }
        activity.setMerchantId(accountInfo.getMerchantId());
        activity.setOperator(accountInfo.getAccountName());
        // 店铺账号由服务层强制为本店店铺级活动；商户账号可选商户级（多店铺参与）或店铺级（单店）
        lotteryService.saveActivity(activity, accountInfo.getStoreId());
        return getSuccessResult(true);
    }

    @Operation(summary="活动详情", method="GET")
    @RequestMapping(value = "/info/{id}", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:index')")
    public ResponseObject info(@PathVariable("id") Integer id) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        MtLotteryActivity activity = lotteryService.queryActivityById(id);
        if (activity != null && !lotteryService.canViewActivity(activity, accountInfo.getStoreId())) {
            return getFailureResult(2001, "无权查看其它店铺活动");
        }
        return getSuccessResult(activity);
    }

    @Operation(summary="启用/停用活动", method="GET")
    @RequestMapping(value = "/status/{id}/{status}", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:edit')")
    public ResponseObject status(@PathVariable("id") Integer id, @PathVariable("status") String status) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        // 平台管理员（merchantId 为空或为0）无抽奖操作权限
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() == 0) {
            throw new BusinessCheckException("平台管理员无操作权限");
        }
        MtLotteryActivity activity = lotteryService.queryActivityById(id);
        if (!lotteryService.canViewActivity(activity, accountInfo.getStoreId())) {
            return getFailureResult(2001, "无权操作该活动");
        }
        // 商户级活动启停影响所有参与店铺，仅商户账号可操作
        if (activity != null && accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0
                && LotteryActivityLevelEnum.MERCHANT.getKey().equals(activity.getActivityLevel())) {
            return getFailureResult(2001, "商户级活动仅商户账号可操作");
        }
        lotteryService.updateStatus(id, status, accountInfo.getAccountName());
        return getSuccessResult(true);
    }

    @Operation(summary="删除活动", method="GET")
    @RequestMapping(value = "/delete/{id}", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:edit')")
    public ResponseObject delete(@PathVariable("id") Integer id) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        // 平台管理员（merchantId 为空或为0）无抽奖操作权限
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() == 0) {
            throw new BusinessCheckException("平台管理员无操作权限");
        }
        MtLotteryActivity activity = lotteryService.queryActivityById(id);
        if (!lotteryService.canViewActivity(activity, accountInfo.getStoreId())) {
            return getFailureResult(2001, "无权操作该活动");
        }
        // 商户级活动删除影响所有参与店铺，仅商户账号可操作
        if (activity != null && accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0
                && LotteryActivityLevelEnum.MERCHANT.getKey().equals(activity.getActivityLevel())) {
            return getFailureResult(2001, "商户级活动仅商户账号可操作");
        }
        lotteryService.deleteActivity(id, accountInfo.getAccountName());
        return getSuccessResult(true);
    }

    @Operation(summary="奖品列表（按活动）", method="GET")
    @RequestMapping(value = "/prizeList", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:prize')")
    public ResponseObject prizeList(@ModelAttribute LotteryPrizePage prizePage) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        List<MtLotteryPrize> prizeList = lotteryService.queryPrizeList(prizePage.getActivityId(), prizePage.getStatus());
        return getSuccessResult(prizeList);
    }

    @Operation(summary="奖品新增/编辑", method="POST")
    @RequestMapping(value = "/prizeSave", method = RequestMethod.POST)
    @PreAuthorize("@pms.hasPermission('lottery:prize')")
    public ResponseObject prizeSave(@RequestBody MtLotteryPrize prize) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        // 平台管理员（merchantId 为空或为0）无抽奖操作权限
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() == 0) {
            throw new BusinessCheckException("平台管理员无操作权限");
        }
        MtLotteryActivity activity = lotteryService.queryActivityById(prize.getActivityId());
        if (activity != null && !lotteryService.canViewActivity(activity, accountInfo.getStoreId())) {
            return getFailureResult(2001, "无权维护该活动奖品");
        }
        lotteryService.savePrize(prize);
        return getSuccessResult(true);
    }

    @Operation(summary="奖品上下架", method="GET")
    @RequestMapping(value = "/prizeStatus/{id}/{status}", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:prize')")
    public ResponseObject prizeStatus(@PathVariable("id") Integer id, @PathVariable("status") String status) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        // 平台管理员（merchantId 为空或为0）无抽奖操作权限
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() == 0) {
            throw new BusinessCheckException("平台管理员无操作权限");
        }
        lotteryService.updatePrizeStatus(id, status);
        return getSuccessResult(true);
    }

    @Operation(summary="抽奖记录分页（中奖名单）", method="GET")
    @RequestMapping(value = "/recordList", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:record')")
    public ResponseObject recordList(@ModelAttribute LotteryRecordPage recordPage) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            recordPage.setStoreId(accountInfo.getStoreId());
        }
        recordPage.setMerchantId(accountInfo.getMerchantId());
        // 后台查询隐藏待发放奖品的领奖凭证号，防止管理员冒领
        recordPage.setHideAwardSn(true);
        PaginationResponse<LotteryRecordDto> paginationResponse = lotteryService.queryRecordListByPagination(recordPage);
        // 中奖名单手机号脱敏（保留前3后4）
        if (paginationResponse != null && paginationResponse.getContent() != null) {
            for (LotteryRecordDto record : paginationResponse.getContent()) {
                record.setMobile(CommonUtil.hidePhone(record.getMobile()));
            }
        }
        return getSuccessResult(paginationResponse);
        }

        @Operation(summary="发放失败重发/实物确认发放", method="GET")
    @RequestMapping(value = "/resend/{id}", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:record')")
    public ResponseObject resend(@PathVariable("id") Integer id) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001, "请先登录");
        }
        // 平台管理员（merchantId 为空或为0）无抽奖操作权限
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() == 0) {
            throw new BusinessCheckException("平台管理员无操作权限");
        }
        lotteryService.resendPrize(id);
        return getSuccessResult(true);
    }

    @Operation(summary="中奖名单导出", method="GET")
    @RequestMapping(value = "/export", method = RequestMethod.GET)
    @PreAuthorize("@pms.hasPermission('lottery:record')")
    public void export(@ModelAttribute LotteryRecordPage recordPage, HttpServletResponse response) throws Exception {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return;
        }
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            recordPage.setStoreId(accountInfo.getStoreId());
        }
        recordPage.setMerchantId(accountInfo.getMerchantId());
        // 导出同样隐藏待发放奖品的领奖凭证号
        recordPage.setHideAwardSn(true);
        List<LotteryRecordDto> recordList = lotteryService.queryRecordListForExport(recordPage);

        response.setContentType("text/csv;charset=UTF-8");
        String fileName = URLEncoder.encode("中奖名单_" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()) + ".csv", String.valueOf(StandardCharsets.UTF_8));
        response.setHeader("Content-Disposition", "attachment; filename=" + fileName);

        List<String> lines = new ArrayList<>();
        lines.add("抽奖时间,会员昵称,手机号,奖品,类型,是否中奖,发放状态,领奖凭证号,订单号");
        if (recordList != null) {
            for (LotteryRecordDto record : recordList) {
                String time = record.getCreateTime() == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(record.getCreateTime());
                lines.add(String.join(",",
                        time,
                        nullSafe(record.getUserName()),
                        nullSafe(CommonUtil.hidePhone(record.getMobile())),
                        nullSafe(record.getPrizeName()),
                        nullSafe(LotteryPrizeTypeEnum.getValue(record.getPrizeType())),
                        "Y".equals(record.getIsWin()) ? "中奖" : "谢谢参与",
                        nullSafe(LotterySendStatusEnum.getValue(record.getSendStatus())),
                        nullSafe(record.getAwardSn()),
                        nullSafe(record.getOrderSn())));
            }
        }
        StringBuilder builder = new StringBuilder();
        builder.append('\ufeff');
        for (String line : lines) {
            builder.append(line).append(System.lineSeparator());
        }
        response.getWriter().write(builder.toString());
    }

    private String nullSafe(String value) {
        return value == null ? "" : value.replace(",", "，");
    }
}
