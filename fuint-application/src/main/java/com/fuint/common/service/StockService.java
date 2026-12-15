package com.fuint.common.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fuint.common.dto.goods.StockGoodsDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.param.StockPage;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.MtStock;
import com.fuint.repository.model.MtStockItem;
import java.util.List;
import java.util.Map;

/**
 * 库存业务接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface StockService extends IService<MtStock> {

    /**
     * 分页查询列表
     *
     * @param stockPage
     * @return
     */
    PaginationResponse<MtStock> queryStockListByPagination(StockPage stockPage);

    /**
     * 新增库存管理记录
     *
     * @param mtStock
     * @param goodsList
     * @throws BusinessCheckException
     * @return
     */
    ResponseObject addStock(MtStock mtStock, List<StockGoodsDto> goodsList) throws BusinessCheckException;

    /**
     * 删除库存管理记录
     *
     * @param id
     * @param accountInfo
     * @throws BusinessCheckException
     * @return
     * */
    void delete(Integer id, AccountInfo accountInfo) throws BusinessCheckException;

    /**
     * 根据ID获取信息
     *
     * @param  id ID
     * @return
     */
    MtStock queryStockById(Long id);

    /**
     * 根据条件搜索详情
     *
     * @param  params
     * @return
     * */
    List<MtStockItem> queryItemByParams(Map<String, Object> params);

    /**
     * 生成出入库记录
     *
     * @param merchantId 商户ID
     * @param storeId 店铺ID
     * @param goodsId 商品ID
     * @param skuId 商品SKU ID
     * @param type 类型，increase:入库，reduce:出库
     * @param num 数量
     * @param description 说明
     * @return
     * */
    Boolean addStockRecord(Integer merchantId, Integer storeId, Integer goodsId, Integer skuId, String type, Double num, String description);

    /**
     * 提交扫码入库申请（只生成单据，不调整库存）
     *
     * @param stock 入库单主信息
     * @param goodsList 入库商品列表
     * @param accountInfo 操作人信息
     * @return
     */
    MtStock submitStockIn(MtStock stock, List<StockGoodsDto> goodsList, AccountInfo accountInfo) throws BusinessCheckException;

    /**
     * 审核入库单（通过时调整库存）
     *
     * @param id 入库单ID
     * @param status 审核结果，A通过/N拒绝
     * @param remark 审核备注
     * @param auditor 审核人
     * @return
     */
    Boolean auditStockIn(Integer id, String status, String remark, String auditor) throws BusinessCheckException;

    /**
     * 分页查询扫码入库单列表
     *
     * @param stockPage 查询参数
     * @return
     */
    PaginationResponse<MtStock> queryStockInList(StockPage stockPage);

    /**
     * 根据条码查询商品（精确匹配商品编码或SKU编码）
     *
     * @param merchantId 商户ID
     * @param code 条码
     * @return
     */
    Map<String, Object> findGoodsByCode(Integer merchantId, String code) throws BusinessCheckException;
}
