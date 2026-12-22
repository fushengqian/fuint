package com.fuint.repository.mapper;

import com.fuint.repository.bean.GoodsTopBean;
import com.fuint.repository.model.MtOrderGoods;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 订单商品表 Mapper 接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface MtOrderGoodsMapper extends BaseMapper<MtOrderGoods> {

    /**
     * 商品单品销量报表（按商品聚合，仅统计有销量的商品，按销量倒序）
     */
    List<GoodsTopBean> getGoodsSalesReport(@Param("merchantId") Integer merchantId,
                                           @Param("storeIds") List<Integer> storeIds,
                                           @Param("startTime") Date startTime,
                                           @Param("endTime") Date endTime);
}
