package com.fuint.module.clientApi.controller;

import com.fuint.common.dto.member.UserInfo;
import com.fuint.common.dto.order.ExpressTraceResultDto;
import com.fuint.common.dto.order.OrderDto;
import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.enums.OrderStatusEnum;
import com.fuint.common.param.OrderListParam;
import com.fuint.common.service.ExpressService;
import com.fuint.common.service.OrderService;
import com.fuint.common.util.QRCodeUtil;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.MtOrder;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayOutputStream;
import java.util.*;

/**
 * 订单类controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="会员端-订单相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/clientApi/order")
public class ClientOrderController extends BaseController {

    private static final Logger logger = LoggerFactory.getLogger(ClientOrderController.class);

    /**
     * 订单服务接口
     * */
    private OrderService orderService;

    /**
     * 物流查询服务接口
     * */
    private ExpressService expressService;

    /**
     * 获取我的订单列表
     */
    @Operation(summary="获取我的订单列表")
    @RequestMapping(value = "/list", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject list(@RequestBody OrderListParam orderListParam) throws BusinessCheckException {
        UserInfo userInfo = TokenUtil.getUserInfo();
        if (userInfo == null) {
            PaginationResponse empty = new PaginationResponse();
            empty.setContent(Collections.emptyList());
            empty.setTotalElements(0);
            return getSuccessResult(empty);
        }
        orderListParam.setUserId(userInfo.getId());
        PaginationResponse orderData = orderService.getUserOrderList(orderListParam);
        return getSuccessResult(orderData);
    }

    /**
     * 获取订单详情
     */
    @Operation(summary="获取订单详情")
    @RequestMapping(value = "/detail", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject detail(HttpServletRequest request) throws BusinessCheckException {
        UserInfo mtUser = TokenUtil.getUserInfo();
        if (mtUser == null) {
            return getFailureResult(1001, "请先登录");
        }
        UserOrderDto order = getOrderInfo(request);
        // 只能查看本人的订单
        if (order == null || !mtUser.getId().equals(order.getUserId())) {
            return getFailureResult(201, "订单信息有误");
        }
        return getSuccessResult(order);
    }

    /**
     * 查询订单物流信息(快递100)
     */
    @Operation(summary="查询订单物流信息")
    @RequestMapping(value = "/express", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject express(HttpServletRequest request) {
        UserInfo mtUser = TokenUtil.getUserInfo();
        if (mtUser == null) {
            return getFailureResult(1001, "请先登录");
        }

        String orderId = request.getParameter("orderId");
        if (StringUtil.isEmpty(orderId)) {
            return getFailureResult(201, "订单不能为空");
        }

        try {
            ExpressTraceResultDto result;
            if (orderId.length() >= 12) {
                result = expressService.queryExpressTraceByOrderSn(orderId, mtUser);
            } else {
                result = expressService.queryExpressTrace(Integer.parseInt(orderId), mtUser);
            }
            return getSuccessResult(result);
        } catch (BusinessCheckException e) {
            return getFailureResult(201, e.getMessage());
        } catch (Exception e) {
            logger.error("查询订单物流信息失败：{}", e.getMessage());
            return getFailureResult(201, "物流信息查询失败，请稍后再试");
        }
    }

    /**
     * 取消订单
     */
    @Operation(summary="取消订单")
    @RequestMapping(value = "/cancel", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject cancel(HttpServletRequest request) throws BusinessCheckException {
        UserInfo mtUser = TokenUtil.getUserInfo();

        UserOrderDto order = getOrderInfo(request);
        if (!order.getUserId().equals(mtUser.getId())) {
            return getFailureResult(201, "订单信息有误");
        }

        MtOrder orderInfo = orderService.cancelOrder(order.getId(), "会员取消");
        return getSuccessResult(orderInfo);
    }

    /**
     * 确认收货
     */
    @Operation(summary="确认收货")
    @RequestMapping(value = "/receipt", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject receipt(HttpServletRequest request) throws BusinessCheckException {
        UserInfo mtUser = TokenUtil.getUserInfo();

        UserOrderDto order = getOrderInfo(request);
        if (!order.getUserId().equals(mtUser.getId())) {
            return getFailureResult(2000, "订单信息有误");
        }

        // 仅已支付、已发货订单可确认收货；已收货视为幂等处理，其余状态不允许
        if (!order.getStatus().equals(OrderStatusEnum.PAID.getKey())
                && !order.getStatus().equals(OrderStatusEnum.DELIVERED.getKey())
                && !order.getStatus().equals(OrderStatusEnum.RECEIVED.getKey())) {
            return getFailureResult(201, "该订单状态不允许确认收货");
        }

        OrderDto reqDto = new OrderDto();
        reqDto.setId(order.getId());
        reqDto.setStatus(OrderStatusEnum.RECEIVED.getKey());
        MtOrder orderInfo = orderService.updateOrder(reqDto);

        return getSuccessResult(orderInfo);
    }

    /**
     * 获取待办订单数量
     */
    @Operation(summary="获取待办订单数量")
    @RequestMapping(value = "/todoCounts", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject todoCounts() {
        UserInfo userInfo = TokenUtil.getUserInfo();

        Map<String, Object> result = new HashMap<>();
        if (userInfo != null) {
            Map<String, Object> param = new HashMap<>();
            param.put("status", OrderStatusEnum.CREATED.getKey());
            param.put("user_id", userInfo.getId());
            List<MtOrder> data = orderService.getOrderListByParams(param);
            result.put("toPay", data.size());
            // 待评价数量：复用订单列表 comment 口径（已完成且存在未评价商品）
            OrderListParam commentParam = new OrderListParam();
            commentParam.setUserId(userInfo.getId());
            commentParam.setDataType("comment");
            commentParam.setPage(1);
            commentParam.setPageSize(1);
            PaginationResponse commentData = orderService.getUserOrderList(commentParam);
            result.put("comment", commentData.getTotalElements());
        }

        return getSuccessResult(result);
    }

    /**
     * 生成订单核销二维码
     */
    @Operation(summary="生成订单核销二维码")
    @RequestMapping(value = "/verifyQrCode", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject verifyQrCode(HttpServletRequest request) throws BusinessCheckException {
        UserInfo mtUser = TokenUtil.getUserInfo();
        UserOrderDto orderInfo = getOrderInfo(request);

        if (!orderInfo.getUserId().equals(mtUser.getId())) {
            return getFailureResult(201, "订单信息有误");
        }

        if (orderInfo.getVerifyCode() == null || StringUtil.isEmpty(orderInfo.getVerifyCode())) {
            return getFailureResult(201, "该订单无需核销");
        }

        // 构建二维码内容：JSON格式包含订单ID和核销码
        String qrContent = "{\"orderId\":" + orderInfo.getId() + ",\"code\":\"" + orderInfo.getVerifyCode() + "\"}";

        // 生成二维码图片并编码为base64
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            QRCodeUtil.createQrCode(outputStream, qrContent, 400, 400, "png", null);
            String base64QrCode = "data:image/png;base64," + Base64.getEncoder().encodeToString(outputStream.toByteArray());
            outputStream.close();

            Map<String, Object> result = new HashMap<>();
            result.put("qrCode", base64QrCode);
            result.put("verifyCode", orderInfo.getVerifyCode());
            return getSuccessResult(result);
        } catch (Exception e) {
            logger.error("生成核销二维码失败：{}", e.getMessage());
            return getFailureResult(201, "生成核销二维码失败");
        }
    }

    private UserOrderDto getOrderInfo(HttpServletRequest request) throws BusinessCheckException {
        String orderId = request.getParameter("orderId");
        if (StringUtil.isEmpty(orderId)) {
            throw new BusinessCheckException("订单不能为空");
        }
        UserOrderDto orderInfo;
        if (orderId.length() >= 12) {
            orderInfo = orderService.getOrderByOrderSn(orderId);
        } else {
            orderInfo = orderService.getMyOrderById(Integer.parseInt(orderId));
        }
        return orderInfo;
    }
}
