package com.fuint.module.backendApi.controller.order;

import java.util.stream.Collectors;
import java.util.Objects;
import java.io.IOException;
import com.fuint.common.vo.OrderExportVo;
import com.fuint.common.Constants;
import com.fuint.common.dto.common.ParamDto;
import com.fuint.common.dto.order.ExpressDto;
import com.fuint.common.dto.order.OrderDto;
import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.*;
import com.fuint.common.param.OrderListParam;
import com.fuint.common.service.*;
import com.fuint.common.util.DateUtil;
import com.fuint.common.util.ExcelUtil;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.MtSetting;
import com.fuint.repository.model.MtStaff;
import com.fuint.repository.model.MtStore;
import com.fuint.repository.model.MtUser;
import com.fuint.utils.StringUtil;
import com.fuint.utils.TimeUtils;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.*;

import static com.fuint.common.util.XlsUtil.objectConvertToString;

/**
 * 订单管理controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="管理端-订单相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/backendApi/order")
public class BackendOrderController extends BaseController {

    private static final Logger logger = LoggerFactory.getLogger(BackendOrderController.class);

    /**
     * 订单服务接口
     * */
    private OrderService orderService;

    /**
     * 会员服务接口
     * */
    private MemberService memberService;

    /**
     * 微信服务接口
     * */
    private WeixinService weixinService;

    /**
     * 店铺服务接口
     */
    private StoreService storeService;

    /**
     * 员工服务接口
     */
    private StaffService staffService;

    /**
     * 配置服务接口
     * */
    private SettingService settingService;

    /**
     * 订单列表查询
     **/
    @Operation(summary="订单列表查询")
    @RequestMapping(value = "/list", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:index')")
    public ResponseObject list(@RequestBody OrderListParam orderListParam) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0) {
            orderListParam.setMerchantId(accountInfo.getMerchantId());
        }
        Integer storeId = accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId();
        if (storeId > 0) {
            orderListParam.setStoreId(storeId);
        }
        PaginationResponse response = orderService.getUserOrderList(orderListParam);
        // 订单类型列表
        List<ParamDto> typeList = OrderTypeEnum.getOrderTypeList();

        // 订单状态列表
        List<ParamDto> statusList = OrderStatusEnum.getOrderStatusList();

        // 支付状态列表
        List<ParamDto> payStatusList = PayStatusEnum.getPayStatusList();

        // 配送类型列表
        List<ParamDto> orderModeList = OrderModeEnum.getOrderModeList();

        // 店铺列表
        List<MtStore> storeList = storeService.getMyStoreList(accountInfo.getMerchantId(), accountInfo.getStoreId(), StatusEnum.ENABLED.getKey());

        // 支付方式列表
        List<ParamDto> payTypeList = PayTypeEnum.getPayTypeList();

        // 物流公司列表
        List<ParamDto> expressCompanyList = ExpressCompanyEnum.getExpressCompanyList();

        // 员工列表（订单关联员工查询条件）
        List<MtStaff> staffList = staffService.queryStaffList(accountInfo.getMerchantId(), storeId);

        Map<String, Object> result = new HashMap<>();
        result.put("typeList", typeList);
        result.put("statusList", statusList);
        result.put("payStatusList", payStatusList);
        result.put("orderModeList", orderModeList);
        result.put("storeList", storeList);
        result.put("staffList", staffList);
        result.put("payTypeList", payTypeList);
        result.put("expressCompanyList", expressCompanyList);
        result.put("paginationResponse", response);

        return getSuccessResult(result);
    }

    /**
     * 获取订单详情
     * */
    @Operation(summary="获取订单详情")
    @RequestMapping(value = "/info/{orderId}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:detail')")
    public ResponseObject info(@PathVariable("orderId") Integer orderId) throws BusinessCheckException {
        UserOrderDto orderInfo = orderService.getOrderById(orderId);
        // 支付方式列表
        List<ParamDto> payTypeList = PayTypeEnum.getPayTypeList();

        // 支付状态列表
        List<ParamDto> payStatusList = PayStatusEnum.getPayStatusList();

        Map<String, Object> result = new HashMap<>();
        result.put("orderInfo", orderInfo);
        result.put("payTypeList", payTypeList);
        result.put("payStatusList", payStatusList);

        return getSuccessResult(result);
    }

    /**
     * 确认发货
     * */
    @Operation(summary="确认发货")
    @RequestMapping(value = "/delivered", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:delivery')")
    public ResponseObject delivered(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        Integer orderId = param.get("orderId") == null ? 0 : Integer.parseInt(param.get("orderId").toString());
        String expressCompany = param.get("expressCompany") == null ? "" : param.get("expressCompany").toString();
        String expressNo = param.get("expressNo") == null ? "" : param.get("expressNo").toString();

        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (orderId < 0) {
            return getFailureResult(201, "系统出错啦，订单ID不能为空");
        }

        UserOrderDto orderInfo = orderService.getOrderById(orderId);
        MtUser userInfo = memberService.queryMemberById(orderInfo.getUserId());

        OrderDto dto = new OrderDto();
        dto.setId(orderId);
        dto.setStatus(OrderStatusEnum.DELIVERED.getKey());
        dto.setOperator(accountInfo.getAccountName());
        if (StringUtil.isNotEmpty(expressCompany) || StringUtil.isNotEmpty(expressNo)) {
            ExpressDto expressInfo = new ExpressDto();
            String time = TimeUtils.formatDate(new Date(), "yyyy-MM-dd HH:mm");
            expressInfo.setExpressTime(time);
            expressInfo.setExpressNo(expressNo);
            expressInfo.setExpressCompany(expressCompany);
            ExpressCompanyEnum[] expressCompanyEnums = ExpressCompanyEnum.values();
            for (ExpressCompanyEnum expressCompanyEnum : expressCompanyEnums) {
                 if (expressCompanyEnum.getValue().equals(expressCompany)) {
                     expressInfo.setExpressCode(expressCompanyEnum.getKey());
                     break;
                 }
            }
            dto.setExpressInfo(expressInfo);
        }

        orderService.updateOrder(dto);

        // 发送小程序订阅消息
        if (orderInfo != null && userInfo != null && orderInfo.getAddress() != null) {
            Date nowTime = new Date();
            Map<String, Object> params = new HashMap<>();
            params.put("receiver", orderInfo.getAddress().getName());
            params.put("orderSn", orderInfo.getOrderSn());
            params.put("expressCompany", expressCompany);
            params.put("expressNo", expressNo);
            weixinService.sendSubscribeMessage(userInfo.getMerchantId(), userInfo.getId(), userInfo.getOpenId(), WxMessageEnum.DELIVER_GOODS.getKey(), "pages/order/index", params, nowTime);
        }

        return getSuccessResult(true);
    }

    /**
     * 修改订单
     * */
    @Operation(summary="修改订单")
    @RequestMapping(value = "/save", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:edit')")
    public ResponseObject save(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        Integer orderId = param.get("orderId") == null ? 0 : Integer.parseInt(param.get("orderId").toString());
        String status = param.get("status") == null ? "" : param.get("status").toString();
        String amount = param.get("amount") == null ? "" : param.get("amount").toString();
        String discount = param.get("discount") == null ? "" : param.get("discount").toString();
        String remark = param.get("remark") == null ? "" : param.get("remark").toString();
        String orderMode = param.get("orderMode") == null ? "" : param.get("orderMode").toString();
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (orderId < 0) {
            return getFailureResult(201, "系统出错啦，订单ID不能为空");
        }

        UserOrderDto orderInfo = orderService.getOrderById(orderId);
        if (!orderInfo.getMerchantId().equals(accountInfo.getMerchantId())) {
            return getFailureResult(1004);
        }

        OrderDto orderDto = new OrderDto();
        orderDto.setId(orderId);
        orderDto.setOperator(accountInfo.getAccountName());
        if (StringUtil.isNotEmpty(status)) {
            orderDto.setStatus(status);
            if (status.equals(OrderStatusEnum.PAID.getKey())) {
                orderDto.setPayType(PayTypeEnum.CASH.getKey());
                orderDto.setRemark("后台修改订单状态为已支付");
            }
        }
        if (StringUtil.isNotEmpty(amount)) {
            orderDto.setAmount(new BigDecimal(amount));
        }
        if (StringUtil.isNotEmpty(discount)) {
            orderDto.setDiscount(new BigDecimal(discount));
        }
        if (StringUtil.isNotEmpty(remark)) {
            orderDto.setRemark(remark);
        }
        if (StringUtil.isNotEmpty(orderMode)) {
            orderDto.setOrderMode(orderMode);
        }

        orderService.updateOrder(orderDto);
        return getSuccessResult(true);
    }

    /**
     * 验证并核销订单
     * */
    @Operation(summary="验证并核销订单")
    @RequestMapping(value = "/verify", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:edit')")
    public ResponseObject verify(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        Integer orderId = param.get("orderId") == null ? 0 : Integer.parseInt(param.get("orderId").toString());
        String remark = param.get("remark") == null ? "" : param.get("remark").toString();
        String verifyCode = param.get("verifyCode") == null ? "" : param.get("verifyCode").toString();
        String verifyImage = param.get("verifyImage") == null ? "" : param.get("verifyImage").toString();

        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (orderId < 0) {
            return getFailureResult(201, "系统出错啦，订单ID不能为空");
        }

        UserOrderDto orderInfo = orderService.getOrderById(orderId);
        if (!orderInfo.getMerchantId().equals(accountInfo.getMerchantId())) {
            return getFailureResult(1004);
        }

        OrderDto orderDto = new OrderDto();
        orderDto.setId(orderId);
        orderDto.setOperator(accountInfo.getAccountName());
        if (StringUtil.isNotEmpty(remark)) {
            orderDto.setConfirmRemark(remark);
        }
        if (StringUtil.isNotEmpty(verifyCode)) {
            orderDto.setVerifyCode(verifyCode);
        }
        if (StringUtil.isNotEmpty(verifyImage)) {
            orderDto.setVerifyImage(verifyImage);
        }

        orderService.updateOrder(orderDto);
        return getSuccessResult(true);
    }

    /**
     * 最新订单列表查询
     */
    @Operation(summary="最新订单列表查询")
    @RequestMapping(value = "/latest", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject latest(@RequestBody OrderListParam orderListParam) {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();

        Map<String, Object> result = new HashMap<>();
        if (accountInfo == null) {
            result.put("goodsList", new ArrayList<>());
            return getSuccessResult(result);
        }

        Integer storeId = accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId();
        Integer staffId = accountInfo.getStaffId();
        if (storeId > 0) {
            orderListParam.setStoreId(storeId);
        }
        if (staffId > 0) {
            orderListParam.setStaffId(staffId.toString());
        }

        PaginationResponse response = orderService.getUserOrderList(orderListParam);
        return getSuccessResult(response);
    }

    /**
     * 删除订单
     */
    @Operation(summary="删除订单")
    @RequestMapping(value = "/delete/{id}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:delete')")
    public ResponseObject delete(@PathVariable("id") Integer id) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        orderService.deleteOrder(id, accountInfo);
        return getSuccessResult(true);
    }

    /**
     * 订单设置详情
     */
    @Operation(summary="订单设置详情")
    @RequestMapping(value = "/setting", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:setting')")
    public ResponseObject setting() throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();

        List<MtSetting> settingList = settingService.getSettingList(accountInfo.getMerchantId(), SettingTypeEnum.ORDER.getKey());
        Map<String, Object> result = new HashMap();
        String deliveryFee = "";
        String isClose = "";
        String deliveryMinAmount = "";
        String mpUploadShipping = "";
        String payOffLine = "off";
        String deliveryRange = "0";

        for (MtSetting setting : settingList) {
            if (setting.getName().equals(OrderSettingEnum.DELIVERY_FEE.getKey())) {
                deliveryFee = setting.getValue();
            } else if (setting.getName().equals(OrderSettingEnum.IS_CLOSE.getKey())) {
                isClose = setting.getValue();
            } else if (setting.getName().equals(OrderSettingEnum.DELIVERY_MIN_AMOUNT.getKey())) {
                deliveryMinAmount = setting.getValue();
            } else if (setting.getName().equals(OrderSettingEnum.MP_UPLOAD_SHIPPING.getKey())) {
                mpUploadShipping = setting.getValue();
            } else if (setting.getName().equals(OrderSettingEnum.PAY_OFF_LINE.getKey())) {
                payOffLine = setting.getValue();
            } else if (setting.getName().equals(OrderSettingEnum.DELIVERY_RANGE.getKey())) {
                deliveryRange = setting.getValue();
            }
        }

        result.put("deliveryFee", deliveryFee);
        result.put("isClose", isClose);
        result.put("deliveryMinAmount", deliveryMinAmount);
        result.put("mpUploadShipping", mpUploadShipping);
        result.put("payOffLine", payOffLine);
        result.put("deliveryRange", deliveryRange);

        return getSuccessResult(result);
    }

    /**
     * 保存交易设置
     */
    @Operation(summary="保存交易设置")
    @RequestMapping(value = "/saveSetting", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:setting')")
    public ResponseObject saveSetting(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        String deliveryFee = param.get("deliveryFee") != null ? param.get("deliveryFee").toString() : "0";
        String isClose = param.get("isClose") != null ? param.get("isClose").toString() : YesOrNoEnum.FALSE.getKey();
        String deliveryMinAmount = param.get("deliveryMinAmount") != null ? param.get("deliveryMinAmount").toString() : "0";
        String payOffLine = param.get("payOffLine") != null ? param.get("payOffLine").toString() : "off";
        String deliveryRange = param.get("deliveryRange") != null ? param.get("deliveryRange").toString() : "";

        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        OrderSettingEnum[] settingList = OrderSettingEnum.values();
        for (OrderSettingEnum setting : settingList) {
            MtSetting info = new MtSetting();
            info.setType(SettingTypeEnum.ORDER.getKey());
            info.setName(setting.getKey());
            if (setting.getKey().equals(OrderSettingEnum.DELIVERY_FEE.getKey())) {
                info.setValue(deliveryFee);
            } else if (setting.getKey().equals(OrderSettingEnum.IS_CLOSE.getKey())) {
                info.setValue(isClose);
            } else if (setting.getKey().equals(OrderSettingEnum.DELIVERY_MIN_AMOUNT.getKey())) {
                info.setValue(deliveryMinAmount);
            } else if (setting.getKey().equals(OrderSettingEnum.PAY_OFF_LINE.getKey())) {
                info.setValue(payOffLine);
            } else if (setting.getKey().equals(OrderSettingEnum.DELIVERY_RANGE.getKey())) {
                info.setValue(deliveryRange);
            }
            info.setMerchantId(accountInfo.getMerchantId());
            info.setStoreId(accountInfo.getStoreId());
            info.setDescription(setting.getValue());
            info.setStatus(StatusEnum.ENABLED.getKey());
            info.setOperator(accountInfo.getAccountName());
            info.setUpdateTime(new Date());

            settingService.saveSetting(info);
        }

        return getSuccessResult(true);
    }

    /**
     * 快递100配置详情
     */
    @Operation(summary="快递100配置详情")
    @RequestMapping(value = "/expressSetting", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:setting')")
    public ResponseObject expressSetting() {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();

        List<MtSetting> settingList = settingService.getSettingList(accountInfo.getMerchantId(), SettingTypeEnum.KUAIDI100.getKey());
        Map<String, Object> result = new HashMap();
        String customer = "";
        String secretKey = "";
        String enable = StatusEnum.ENABLED.getKey();

        for (MtSetting setting : settingList) {
            if (setting.getName().equals(Kuaidi100SettingEnum.CUSTOMER.getKey())) {
                customer = setting.getValue();
            } else if (setting.getName().equals(Kuaidi100SettingEnum.SECRET_KEY.getKey())) {
                secretKey = setting.getValue();
            } else if (setting.getName().equals(Kuaidi100SettingEnum.ENABLE.getKey())) {
                enable = setting.getValue();
            }
        }

        result.put("customer", customer);
        result.put("secretKey", secretKey);
        result.put("enable", enable);

        return getSuccessResult(result);
    }

    /**
     * 保存快递100配置
     */
    @Operation(summary="保存快递100配置")
    @RequestMapping(value = "/saveExpressSetting", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:setting')")
    public ResponseObject saveExpressSetting(@RequestBody Map<String, Object> param) {
        String customer = param.get("customer") != null ? param.get("customer").toString() : "";
        String secretKey = param.get("secretKey") != null ? param.get("secretKey").toString() : "";
        String enable = param.get("enable") != null ? param.get("enable").toString() : StatusEnum.ENABLED.getKey();

        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Kuaidi100SettingEnum[] settingList = Kuaidi100SettingEnum.values();
        for (Kuaidi100SettingEnum setting : settingList) {
            MtSetting info = new MtSetting();
            info.setType(SettingTypeEnum.KUAIDI100.getKey());
            info.setName(setting.getKey());
            if (setting.getKey().equals(Kuaidi100SettingEnum.CUSTOMER.getKey())) {
                info.setValue(customer);
            } else if (setting.getKey().equals(Kuaidi100SettingEnum.SECRET_KEY.getKey())) {
                info.setValue(secretKey);
            } else if (setting.getKey().equals(Kuaidi100SettingEnum.ENABLE.getKey())) {
                info.setValue(enable);
            }
            info.setMerchantId(accountInfo.getMerchantId());
            info.setStoreId(accountInfo.getStoreId());
            info.setDescription(setting.getValue());
            info.setStatus(StatusEnum.ENABLED.getKey());
            info.setOperator(accountInfo.getAccountName());
            info.setUpdateTime(new Date());

            settingService.saveSetting(info);
        }

        return getSuccessResult(true);
    }

    /**
     * 导出订单
     */
    @Operation(summary="导出订单")
    @RequestMapping(value = "/export", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('order:index')")
    public void export(HttpServletRequest request, HttpServletResponse response, OrderListParam params) throws IOException {
        AccountInfo accountInfo = TokenUtil.getAccountInfoByToken(request.getParameter("token"));

        params.setPage(Constants.PAGE_NUMBER);
        params.setPageSize(Constants.MAX_ROWS);
        if (accountInfo.getMerchantId() != null) {
            params.setMerchantId(accountInfo.getMerchantId());
        }
        if (accountInfo.getStoreId() != null) {
            params.setStoreId(accountInfo.getStoreId());
        }

        PaginationResponse<UserOrderDto> result = orderService.getUserOrderList(params);

        // 组装导出数据（表头由 OrderExportVo 的 @ExcelProperty 声明）
        List<OrderExportVo> data = result.getContent().stream().filter(Objects::nonNull).map(orderDto -> {
            String storeName = "";
            String userName = "";
            String mobile = "";
            String orderModeText = "";
            String staffName = "";
            if (orderDto.getStoreInfo() != null) {
                storeName = orderDto.getStoreInfo().getName();
            }
            if (orderDto.getUserInfo() != null) {
                userName = orderDto.getUserInfo().getName();
            }
            if (orderDto.getAddress() != null) {
                mobile = orderDto.getAddress().getMobile();
            } else if (orderDto.getUserInfo() != null) {
                mobile = orderDto.getUserInfo().getMobile();
            }
            if (orderDto.getOrderMode() != null) {
                for (OrderModeEnum mode : OrderModeEnum.values()) {
                    if (mode.getKey().equals(orderDto.getOrderMode())) {
                        orderModeText = mode.getValue();
                        break;
                    }
                }
            }
            if (orderDto.getStaffInfo() != null) {
                staffName = orderDto.getStaffInfo().getRealName();
            }
            OrderExportVo vo = new OrderExportVo();
            vo.setOrderSn(objectConvertToString(orderDto.getOrderSn()));
            vo.setUserName(objectConvertToString(userName));
            vo.setMobile(objectConvertToString(mobile));
            vo.setTypeName(objectConvertToString(orderDto.getTypeName()));
            vo.setOrderMode(objectConvertToString(orderModeText));
            vo.setStoreName(objectConvertToString(storeName));
            vo.setAmount(objectConvertToString(orderDto.getAmount()));
            vo.setPayStatus(objectConvertToString(orderDto.getPayStatus()));
            vo.setStatusText(objectConvertToString(orderDto.getStatusText()));
            vo.setPayAmount(objectConvertToString(orderDto.getPayAmount()));
            vo.setDiscount(objectConvertToString(orderDto.getDiscount()));
            vo.setPointAmount(objectConvertToString(orderDto.getPointAmount()));
            vo.setStaffName(objectConvertToString(staffName));
            vo.setCreateTime(objectConvertToString(orderDto.getCreateTime()));
            vo.setUpdateTime(objectConvertToString(orderDto.getUpdateTime()));
            return vo;
        }).collect(Collectors.toList());

        ExcelUtil.exportXlsx(response, "订单列表" + DateUtil.formatDate(new Date(), "yyyy.MM.dd_HHmm"), "订单列表", OrderExportVo.class, data);

        logger.info("导出订单成功...");
    }
}
