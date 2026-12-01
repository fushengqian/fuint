package com.fuint.repository.mapper;

import com.fuint.repository.model.MtGoodsSku;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 商品SKU表 Mapper 接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface MtGoodsSkuMapper extends BaseMapper<MtGoodsSku> {

    List<MtGoodsSku> getBySkuNo(@Param("skuNo") String skuNo);
    /**
     * 原子扣减库存（stock >= num 才扣减，返回受影响行数，0 表示库存不足，防止并发超卖）
     */
    @Update("UPDATE mt_goods_sku SET stock = stock - #{num} WHERE ID = #{goodsId} AND stock >= #{num}")
    int reduceStock(@Param("goodsId") Integer goodsId, @Param("num") Double num);

    /**
     * 原子回补库存
     */
    @Update("UPDATE mt_goods_sku SET stock = stock + #{num} WHERE ID = #{goodsId}")
    int restoreStock(@Param("goodsId") Integer goodsId, @Param("num") Double num);

}
