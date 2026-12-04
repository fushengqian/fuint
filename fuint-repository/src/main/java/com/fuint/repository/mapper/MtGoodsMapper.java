package com.fuint.repository.mapper;

import com.fuint.repository.bean.GoodsBean;
import com.fuint.repository.bean.GoodsTopBean;
import com.fuint.repository.model.MtGoods;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.Date;
import java.util.List;

/**
 *  商品 Mapper 接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface MtGoodsMapper extends BaseMapper<MtGoods> {

    List<MtGoods> getStoreGoodsList(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId, @Param("cateId") Integer cateId, @Param("platform") String platform);

    List<MtGoods> searchStoreGoodsList(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId, @Param("keyword") String keyword, @Param("platform") String platform);

    MtGoods getByGoodsNo(@Param("merchantId") Integer merchantId, @Param("goodsNo") String goodsNo);

    List<MtGoods> getByGoodsName(@Param("merchantId") Integer merchantId, @Param("goodsName") String goodsName);

    Boolean updateInitSale(@Param("goodsId") Integer goodsId, @Param("saleNum") Double saleNum);

    List<GoodsBean> selectGoodsList(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId, @Param("cateId") Integer cateId, @Param("keyword") String keyword);

    List<GoodsBean> selectGoodsListOnly(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId, @Param("cateId") Integer cateId, @Param("keyword") String keyword);

    List<GoodsTopBean> getGoodsSaleTopList(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId, @Param("startTime") Date startTime, @Param("endTime") Date endTime);

    void removeMerchantGoods(@Param("merchantId") Integer merchantId);
    /**
     * 原子扣减库存（stock >= num 才扣减，返回受影响行数，0 表示库存不足，防止并发超卖）
     */
    @Update("UPDATE mt_goods SET stock = stock - #{num} WHERE ID = #{goodsId} AND stock >= #{num}")
    int reduceStock(@Param("goodsId") Integer goodsId, @Param("num") Double num);

    /**
     * 原子回补库存
     */
    @Update("UPDATE mt_goods SET stock = stock + #{num} WHERE ID = #{goodsId}")
    int restoreStock(@Param("goodsId") Integer goodsId, @Param("num") Double num);


    /**
     * 库存预警商品数（无SKU按商品库存，有SKU按SKU库存合计，少于10个）
     */
    @Select("<script>select count(0) from mt_goods g where g.STATUS != 'D' and ((not exists (select 1 from mt_goods_sku s where s.GOODS_ID = g.ID and (s.STATUS is null or s.STATUS != 'D')) and g.STOCK &lt; 10) or (exists (select 1 from mt_goods_sku s where s.GOODS_ID = g.ID and (s.STATUS is null or s.STATUS != 'D')) and (select COALESCE(sum(s.STOCK),0) from mt_goods_sku s where s.GOODS_ID = g.ID and (s.STATUS is null or s.STATUS != 'D')) &lt; 10))" +
            "<if test='merchantId != null and merchantId > 0'>AND g.MERCHANT_ID = #{merchantId}</if>" +
            "<if test='storeId != null and storeId > 0'>AND g.STORE_ID = #{storeId}</if></script>")
    Integer countStockWarningGoods(@Param("merchantId") Integer merchantId, @Param("storeId") Integer storeId);

}
