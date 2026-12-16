package com.fuint.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fuint.common.dto.goods.StockGoodsDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.StatusEnum;
import com.fuint.common.enums.YesOrNoEnum;
import com.fuint.common.param.StockPage;
import com.fuint.common.service.StockService;
import com.fuint.framework.annoation.OperationServiceLog;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.mapper.MtGoodsMapper;
import com.fuint.repository.mapper.MtGoodsSkuMapper;
import com.fuint.repository.mapper.MtGoodsSpecMapper;
import com.fuint.repository.mapper.MtStockItemMapper;
import com.fuint.repository.mapper.MtStockMapper;
import com.fuint.repository.model.MtGoods;
import com.fuint.repository.model.MtGoodsSku;
import com.fuint.repository.model.MtGoodsSpec;
import com.fuint.repository.model.MtStock;
import com.fuint.repository.model.MtStockItem;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import org.apache.commons.lang.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 库存业务实现类
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Service
@AllArgsConstructor(onConstructor_= {@Lazy})
public class StockServiceImpl extends ServiceImpl<MtStockMapper, MtStock> implements StockService {

    private MtStockMapper mtStockMapper;

    private MtStockItemMapper mtStockItemMapper;

    private MtGoodsMapper mtGoodsMapper;

    private MtGoodsSkuMapper mtGoodsSkuMapper;

    private MtGoodsSpecMapper mtGoodsSpecMapper;

    /**
     * 分页查询库存管理记录列表
     *
     * @param stockPage
     * @return
     */
    @Override
    public PaginationResponse<MtStock> queryStockListByPagination(StockPage stockPage) {
        Page<MtStock> pageHelper = PageHelper.startPage(stockPage.getPage(), stockPage.getPageSize());
        LambdaQueryWrapper<MtStock> lambdaQueryWrapper = Wrappers.lambdaQuery();
        // 只展示审核通过的正式流水，待审核(U)/已拒绝(N)/删除(D)不进入库存管理列表
        lambdaQueryWrapper.eq(MtStock::getStatus, StatusEnum.ENABLED.getKey());

        String status = stockPage.getStatus();
        if (StringUtils.isNotBlank(status)) {
            lambdaQueryWrapper.eq(MtStock::getStatus, status);
        }
        String type = stockPage.getType();
        if (StringUtils.isNotBlank(type)) {
            lambdaQueryWrapper.eq(MtStock::getType, type);
        }
        Integer merchantId = stockPage.getMerchantId();
        if (merchantId != null) {
            lambdaQueryWrapper.eq(MtStock::getMerchantId, merchantId);
        }
        Integer storeId = stockPage.getStoreId();
        if (storeId != null) {
            lambdaQueryWrapper.eq(MtStock::getStoreId, storeId);
        }
        String description = stockPage.getDescription();
        if (StringUtils.isNotBlank(description)) {
            lambdaQueryWrapper.like(MtStock::getDescription, description);
        }

        lambdaQueryWrapper.orderByDesc(MtStock::getId);
        List<MtStock> dataList = mtStockMapper.selectList(lambdaQueryWrapper);

        PageRequest pageRequest = PageRequest.of(stockPage.getPage(), stockPage.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<MtStock> paginationResponse = new PaginationResponse(pageImpl, MtStock.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);

        return paginationResponse;
    }

    /**
     * 新增库存管理记录 (操作库存)
     *
     * @param  stockParam 库存参数
     * @param  goodsList 商品列表
     * @throws BusinessCheckException
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "新增库存管理记录")
    public ResponseObject addStock(MtStock stockParam, List<StockGoodsDto> goodsList) throws BusinessCheckException {
        MtStock mtStock = new MtStock();
        mtStock.setMerchantId(stockParam.getMerchantId());
        mtStock.setStoreId(stockParam.getStoreId());
        mtStock.setStatus(StatusEnum.ENABLED.getKey());
        mtStock.setType(stockParam.getType());
        Date createTime = new Date();
        mtStock.setCreateTime(createTime);
        mtStock.setUpdateTime(createTime);
        mtStock.setDescription(stockParam.getDescription());
        mtStock.setOperator(stockParam.getOperator());
        this.save(mtStock);

        Integer stockId = mtStock.getId();
        for (StockGoodsDto goods : goodsList) {
             MtStockItem mtStockItem = new MtStockItem();
             mtStockItem.setStockId(stockId);
             Integer goodsId = goods.getId();
             Integer skuId = goods.getSkuId();
             Double num = goods.getNum();
             mtStockItem.setGoodsId(goodsId);
             if (goods.getSkuId() != null) {
                 mtStockItem.setSkuId(skuId);
             }
             mtStockItem.setStatus(StatusEnum.ENABLED.getKey());
             mtStockItem.setNum(num);
             mtStockItem.setCreateTime(createTime);
             mtStockItem.setUpdateTime(createTime);
             mtStockItemMapper.insert(mtStockItem);
        }

        // 调整商品库存（与入库审核共用同一套逻辑）
        adjustStock(mtStock, goodsList);
        return new ResponseObject(200, "", mtStock);
    }

    /**
     * 调整商品库存（单规格/多规格）
     *
     * @param mtStock 出入库单据
     * @param goodsList 商品列表
     */
    private void adjustStock(MtStock mtStock, List<StockGoodsDto> goodsList) throws BusinessCheckException {
        for (StockGoodsDto goods : goodsList) {
            Integer goodsId = goods.getId();
            Integer skuId = goods.getSkuId();
            Double num = goods.getNum();
            if (goodsId == null || num == null) {
                continue;
            }
            MtGoods goodsInfo = mtGoodsMapper.selectById(goodsId);
            if (goodsInfo == null) {
                continue;
            }
            if (YesOrNoEnum.YES.getKey().equals(goodsInfo.getIsSingleSpec())) {
                // 单规格库存
                Double stock;
                if ("increase".equals(mtStock.getType())) {
                    stock = (goodsInfo.getStock() == null ? 0 : goodsInfo.getStock()) + num;
                } else {
                    stock = (goodsInfo.getStock() == null ? 0 : goodsInfo.getStock()) - num;
                }
                if (stock < 0) {
                    throw new BusinessCheckException("商品“" + goodsInfo.getName() + "”库存不足，提交失败");
                }
                goodsInfo.setStock(stock);
                mtGoodsMapper.updateById(goodsInfo);
            } else {
                // 多规格库存
                MtGoodsSku mtGoodsSku = mtGoodsSkuMapper.selectById(skuId);
                if (mtGoodsSku != null) {
                    Double stock;
                    if ("increase".equals(mtStock.getType())) {
                        stock = (mtGoodsSku.getStock() == null ? 0 : mtGoodsSku.getStock()) + num;
                    } else {
                        stock = (mtGoodsSku.getStock() == null ? 0 : mtGoodsSku.getStock()) - num;
                    }
                    if (stock < 0) {
                        throw new BusinessCheckException("商品sku编码“" + mtGoodsSku.getSkuNo() +"”库存不足，提交失败");
                    }
                    mtGoodsSku.setStock(stock);
                    mtGoodsSkuMapper.updateById(mtGoodsSku);
                }
            }
        }
    }

    /**
     * 删除库存管理记录
     *
     * @param  id ID
     * @param  accountInfo 操作人
     * @return
     */
    @Override
    @OperationServiceLog(description = "删除库存管理记录")
    public void delete(Integer id, AccountInfo accountInfo) throws BusinessCheckException {
        MtStock mtStock = mtStockMapper.selectById(id);
        if (mtStock == null) {
            throw new BusinessCheckException("库存管理记录不存在");
        }
        if (accountInfo.getMerchantId() > 0 && !mtStock.getMerchantId().equals(accountInfo.getMerchantId())) {
            throw new BusinessCheckException("不同商户，无权限操作");
        }
        mtStock.setStatus(StatusEnum.DISABLE.getKey());
        mtStock.setUpdateTime(new Date());
        mtStock.setOperator(accountInfo.getAccountName());
        this.updateById(mtStock);
    }

    /**
     * 根据ID获取库存管理记录
     *
     * @param  id ID
     * @return
     */
    @Override
    public MtStock queryStockById(Long id) {
        return mtStockMapper.selectById(id.intValue());
    }

    /**
     * 根据条件查询库存项
     *
     * @param params 查询条件
     * @return
     * */
    @Override
    public List<MtStockItem> queryItemByParams(Map<String, Object> params) {
        if (params == null) {
            params = new HashMap<>();
        }
        return mtStockItemMapper.selectByMap(params);
    }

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
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean addStockRecord(Integer merchantId, Integer storeId, Integer goodsId, Integer skuId, String type, Double num, String description) {
        MtStock mtStock = new MtStock();
        mtStock.setMerchantId(merchantId);
        mtStock.setStoreId(storeId);
        mtStock.setStatus(StatusEnum.ENABLED.getKey());
        mtStock.setType(type);
        Date createTime = new Date();
        mtStock.setCreateTime(createTime);
        mtStock.setUpdateTime(createTime);
        mtStock.setDescription(description);
        mtStockMapper.insert(mtStock);
        // 生成库存明细
        MtStockItem mtStockItem = new MtStockItem();
        mtStockItem.setStockId(mtStock.getId());
        mtStockItem.setGoodsId(goodsId);
        if (skuId != null) {
            mtStockItem.setSkuId(skuId);
        }
        mtStockItem.setStatus(StatusEnum.ENABLED.getKey());
        mtStockItem.setNum(num);
        mtStockItem.setDescription(description);
        mtStockItem.setCreateTime(createTime);
        mtStockItem.setUpdateTime(createTime);
        mtStockItemMapper.insert(mtStockItem);
        return true;
    }

    /**
     * 提交扫码入库申请（只生成单据，不调整库存）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public MtStock submitStockIn(MtStock stockParam, List<StockGoodsDto> goodsList, AccountInfo accountInfo) throws BusinessCheckException {
        if (goodsList == null || goodsList.isEmpty()) {
            throw new BusinessCheckException("入库商品不能为空");
        }
        Date now = new Date();
        MtStock mtStock = new MtStock();
        mtStock.setMerchantId(stockParam.getMerchantId());
        mtStock.setStoreId(stockParam.getStoreId());
        mtStock.setType("increase");
        mtStock.setStatus("U");
        mtStock.setSource("scan");
        mtStock.setInNo(generateInNo());
        mtStock.setDescription(stockParam.getDescription());
        mtStock.setOperator(accountInfo.getAccountName());
        mtStock.setCreateTime(now);
        mtStock.setUpdateTime(now);
        this.save(mtStock);

        for (StockGoodsDto goods : goodsList) {
            MtStockItem item = new MtStockItem();
            item.setStockId(mtStock.getId());
            item.setGoodsId(goods.getId());
            item.setSkuId(goods.getSkuId() == null ? 0 : goods.getSkuId());
            item.setNum(goods.getNum());
            item.setDescription(goods.getDescription());
            item.setStatus(StatusEnum.ENABLED.getKey());
            item.setOperator(accountInfo.getAccountName());
            item.setCreateTime(now);
            item.setUpdateTime(now);
            mtStockItemMapper.insert(item);
        }
        return mtStock;
    }

    /**
     * 生成入库单号：RK + yyyyMMddHHmmss + 4位随机数
     */
    private String generateInNo() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        return "RK" + sdf.format(new Date()) + String.format("%04d", new Random().nextInt(10000));
    }

    /**
     * 审核入库单（通过时调整库存）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean auditStockIn(Integer id, String status, String remark, String auditor) throws BusinessCheckException {
        MtStock mtStock = mtStockMapper.selectById(id);
        if (mtStock == null) {
            throw new BusinessCheckException("入库单不存在");
        }
        if (!"U".equals(mtStock.getStatus())) {
            throw new BusinessCheckException("该入库单已审核，不能重复操作");
        }
        if (!"A".equals(status) && !"N".equals(status)) {
            throw new BusinessCheckException("审核状态不正确");
        }

        Date now = new Date();
        mtStock.setStatus(status);
        mtStock.setAuditor(auditor);
        mtStock.setAuditRemark(remark);
        mtStock.setAuditTime(now);
        mtStock.setUpdateTime(now);
        // 乐观锁：仅当状态仍为待审核时才能更新，防止重复审核重复加库存
        LambdaUpdateWrapper<MtStock> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(MtStock::getId, id).eq(MtStock::getStatus, "U");
        boolean updated = this.update(mtStock, updateWrapper);
        if (!updated) {
            throw new BusinessCheckException("该入库单已被其他管理员审核");
        }

        if ("A".equals(status)) {
            Map<String, Object> params = new HashMap<>();
            params.put("STOCK_ID", id);
            params.put("STATUS", StatusEnum.ENABLED.getKey());
            List<MtStockItem> items = mtStockItemMapper.selectByMap(params);
            List<StockGoodsDto> goodsList = new ArrayList<>();
            if (items != null) {
                for (MtStockItem item : items) {
                    StockGoodsDto dto = new StockGoodsDto();
                    dto.setId(item.getGoodsId());
                    dto.setSkuId(item.getSkuId());
                    dto.setNum(item.getNum());
                    goodsList.add(dto);
                }
            }
            adjustStock(mtStock, goodsList);
        }
        return true;
    }

    /**
     * 分页查询扫码入库单列表
     */
    @Override
    public PaginationResponse<MtStock> queryStockInList(StockPage stockPage) {
        Page<MtStock> pageHelper = PageHelper.startPage(stockPage.getPage(), stockPage.getPageSize());
        LambdaQueryWrapper<MtStock> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(MtStock::getType, "increase");
        wrapper.eq(MtStock::getSource, "scan");
        if (StringUtils.isNotBlank(stockPage.getStatus())) {
            wrapper.eq(MtStock::getStatus, stockPage.getStatus());
        }
        if (stockPage.getMerchantId() != null) {
            wrapper.eq(MtStock::getMerchantId, stockPage.getMerchantId());
        }
        if (stockPage.getStoreId() != null) {
            wrapper.eq(MtStock::getStoreId, stockPage.getStoreId());
        }
        if (StringUtils.isNotBlank(stockPage.getDescription())) {
            wrapper.like(MtStock::getDescription, stockPage.getDescription());
        }
        wrapper.orderByDesc(MtStock::getId);
        List<MtStock> dataList = mtStockMapper.selectList(wrapper);
        PageRequest pageRequest = PageRequest.of(stockPage.getPage(), stockPage.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<MtStock> paginationResponse = new PaginationResponse(pageImpl, MtStock.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);
        return paginationResponse;
    }

    /**
     * 根据条码查询商品（精确匹配商品编码或SKU编码）
     */
    @Override
    public Map<String, Object> findGoodsByCode(Integer merchantId, String code) throws BusinessCheckException {
        if (StringUtils.isBlank(code)) {
            throw new BusinessCheckException("条码不能为空");
        }
        Map<String, Object> result = new HashMap<>();
        MtGoods goodsInfo = null;

        // 优先匹配 SKU 编码
        LambdaQueryWrapper<MtGoodsSku> skuWrapper = Wrappers.lambdaQuery();
        skuWrapper.eq(MtGoodsSku::getSkuNo, code);
        List<MtGoodsSku> skus = mtGoodsSkuMapper.selectList(skuWrapper);
        if (skus != null && !skus.isEmpty()) {
            MtGoodsSku sku = skus.get(0);
            goodsInfo = mtGoodsMapper.selectById(sku.getGoodsId());
            if (goodsInfo != null) {
                result.put("skuId", sku.getId());
                result.put("skuNo", sku.getSkuNo());
            }
        }

        // 再匹配商品编码
        if (goodsInfo == null) {
            LambdaQueryWrapper<MtGoods> goodsWrapper = Wrappers.lambdaQuery();
            goodsWrapper.eq(MtGoods::getGoodsNo, code);
            if (merchantId != null) {
                goodsWrapper.eq(MtGoods::getMerchantId, merchantId);
            }
            List<MtGoods> goodsList = mtGoodsMapper.selectList(goodsWrapper);
            if (goodsList != null && !goodsList.isEmpty()) {
                goodsInfo = goodsList.get(0);
            }
        }

        if (goodsInfo == null) {
            throw new BusinessCheckException("未找到条码对应的商品：" + code);
        }
        if (merchantId != null && goodsInfo.getMerchantId() != null && !merchantId.equals(goodsInfo.getMerchantId())) {
            throw new BusinessCheckException("该商品不属于当前商户");
        }

        result.put("goodsId", goodsInfo.getId());
        result.put("goodsName", goodsInfo.getName());
        result.put("goodsNo", goodsInfo.getGoodsNo());
        result.put("logo", goodsInfo.getLogo());
        result.put("isSingleSpec", goodsInfo.getIsSingleSpec());

        // 多规格商品返回全部规格供选择
        List<Map<String, Object>> skuList = new ArrayList<>();
        if (!YesOrNoEnum.YES.getKey().equals(goodsInfo.getIsSingleSpec())) {
            // 规格ID -> 名称（如 107 -> 尺码39）
            Map<Integer, String> specNameMap = new HashMap<>();
            LambdaQueryWrapper<MtGoodsSpec> specWrapper = Wrappers.lambdaQuery();
            specWrapper.eq(MtGoodsSpec::getGoodsId, goodsInfo.getId());
            List<MtGoodsSpec> specs = mtGoodsSpecMapper.selectList(specWrapper);
            if (specs != null) {
                for (MtGoodsSpec spec : specs) {
                    specNameMap.put(spec.getId(), spec.getName() + spec.getValue());
                }
            }

            LambdaQueryWrapper<MtGoodsSku> allSkuWrapper = Wrappers.lambdaQuery();
            allSkuWrapper.eq(MtGoodsSku::getGoodsId, goodsInfo.getId());
            List<MtGoodsSku> allSkus = mtGoodsSkuMapper.selectList(allSkuWrapper);
            if (allSkus != null) {
                for (MtGoodsSku sku : allSkus) {
                    Map<String, Object> skuMap = new HashMap<>();
                    skuMap.put("id", sku.getId());
                    skuMap.put("skuNo", sku.getSkuNo());
                    skuMap.put("specIds", sku.getSpecIds());
                    skuMap.put("stock", sku.getStock());
                    // 组合规格名，如“尺码39 / 颜色黑色”
                    StringBuilder specText = new StringBuilder();
                    if (StringUtils.isNotBlank(sku.getSpecIds())) {
                        String[] ids = sku.getSpecIds().split("-");
                        for (String id : ids) {
                            String name = specNameMap.get(Integer.parseInt(id));
                            if (StringUtils.isNotBlank(name)) {
                                if (specText.length() > 0) {
                                    specText.append(" / ");
                                }
                                specText.append(name);
                            }
                        }
                    }
                    skuMap.put("specText", specText.length() > 0 ? specText.toString() : sku.getSkuNo());
                    skuList.add(skuMap);
                }
            }
        }
        result.put("skuList", skuList);
        return result;
    }
}
