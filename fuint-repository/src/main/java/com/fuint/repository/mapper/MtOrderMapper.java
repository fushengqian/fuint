package com.fuint.repository.mapper;

import com.fuint.repository.model.MtOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 订单表 Mapper 接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface MtOrderMapper extends BaseMapper<MtOrder> {

    BigDecimal getOrderCount(@Param("merchantId") Integer merchantId);

    BigDecimal getStoreOrderCount(@Param("storeId") Integer storeId);

    BigDecimal getOrderCountByTime(@Param("merchantId") Integer merchantId, @Param("beginTime") Date beginTime, @Param("endTime") Date endTime);

    BigDecimal getStoreOrderCountByTime(@Param("storeId") Integer storeId, @Param("beginTime") Date beginTime, @Param("endTime") Date endTime);

    MtOrder findByOrderSn(@Param("orderSn") String orderSn);

    BigDecimal getPayMoney(@Param("merchantId") Integer merchantId);

    BigDecimal getPayMoneyByTime(@Param("merchantId") Integer merchantId, @Param("beginTime") Date beginTime, @Param("endTime") Date endTime);

    BigDecimal getStorePayMoneyByTime(@Param("storeId") Integer storeId, @Param("beginTime") Date beginTime, @Param("endTime") Date endTime);

    BigDecimal getStorePayMoney(@Param("storeId") Integer storeId);

    Integer getPayUserCount(@Param("merchantId") Integer merchantId);

    Integer getStorePayUserCount(@Param("storeId") Integer storeId);

    BigDecimal getUserPayMoney(@Param("userId") Integer userId);

    Integer getUserPayOrderCount(@Param("userId") Integer userId);

    List<MtOrder> getTobeCommissionOrderList(@Param("dateTime") String dateTime);

    /**
     * 支付状态条件更新守门：仅当支付状态仍为 fromStatus 时更新为 payStatus
     * 返回 0 行表示已被其它请求（回调重试/定时查单/其它支付路径）处理过，调用方应幂等返回
     */
    @Update("UPDATE mt_order SET PAY_STATUS = #{payStatus} WHERE ID = #{orderId} AND PAY_STATUS = #{fromStatus}")
    int updatePayStatusGuard(@Param("orderId") Integer orderId, @Param("payStatus") String payStatus, @Param("fromStatus") String fromStatus);

    /**
     * 订单应收金额（含未支付，口径与订单数统计一致）
     */
    @Select("<script>select COALESCE(sum(t.AMOUNT),0) from mt_order t inner join mt_store s on t.STORE_ID = s.ID where t.CREATE_TIME >= #{beginTime} and t.CREATE_TIME &lt;= #{endTime} and t.STATUS not in('C', 'G', 'H') and s.STATUS != 'D'" +
            "<if test='merchantId != null and merchantId > 0'>AND t.MERCHANT_ID = #{merchantId}</if>" +
            "<if test='storeId != null and storeId > 0'>AND t.STORE_ID = #{storeId}</if></script>")
    BigDecimal getOrderAmountByTime(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId, @Param("beginTime") Date beginTime, @Param("endTime") Date endTime);

    /**
     * 订单商品成本合计（已支付订单，SKU成本优先，无SKU用商品成本）
     */
    @Select("<script>select COALESCE(sum(og.NUM * COALESCE(sk.COST_PRICE, g.COST_PRICE, 0)),0) from mt_order t inner join mt_store s on t.STORE_ID = s.ID inner join mt_order_goods og on og.ORDER_ID = t.ID and (og.STATUS is null or og.STATUS != 'D') left join mt_goods g on g.ID = og.GOODS_ID left join mt_goods_sku sk on sk.ID = og.SKU_ID where t.PAY_STATUS = 'B' and t.CREATE_TIME >= #{beginTime} and t.CREATE_TIME &lt;= #{endTime} and t.STATUS not in('C', 'G', 'H') and s.STATUS != 'D'" +
            "<if test='merchantId != null and merchantId > 0'>AND t.MERCHANT_ID = #{merchantId}</if>" +
            "<if test='storeId != null and storeId > 0'>AND t.STORE_ID = #{storeId}</if></script>")
    BigDecimal getOrderGoodsCostByTime(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId, @Param("beginTime") Date beginTime, @Param("endTime") Date endTime);

}
