package com.fuint.module.backendApi.controller.goods;

import com.fuint.common.dto.common.ParamDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.param.StockPage;
import com.fuint.common.service.StockService;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.mapper.MtGoodsMapper;
import com.fuint.repository.mapper.MtGoodsSkuMapper;
import com.fuint.repository.model.MtGoods;
import com.fuint.repository.model.MtGoodsSku;
import com.fuint.repository.model.MtStock;
import com.fuint.repository.model.MtStockItem;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 后台-入库审核controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="后台-入库审核相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/backendApi/stockIn")
public class BackendStockInController extends BaseController {

    private StockService stockService;

    private MtGoodsMapper mtGoodsMapper;

    private MtGoodsSkuMapper mtGoodsSkuMapper;

    /**
     * 入库单列表
     */
    @Operation(summary="入库单列表")
    @RequestMapping(value = "/list", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('stock:index')")
    public ResponseObject list(StockPage stockPage) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        stockPage.setMerchantId(accountInfo.getMerchantId());
        PaginationResponse<MtStock> paginationResponse = stockService.queryStockInList(stockPage);
        Map<String, Object> result = new HashMap<>();
        result.put("paginationResponse", paginationResponse);
        result.put("statusList", buildStatusList());
        return getSuccessResult(result);
    }

    /**
     * 入库单详情
     */
    @Operation(summary="入库单详情")
    @RequestMapping(value = "/info/{id}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('stock:index')")
    public ResponseObject info(@PathVariable("id") Integer id) throws BusinessCheckException {
        MtStock stock = stockService.queryStockById(id.longValue());
        if (stock == null) {
            return getFailureResult(201, "入库单不存在");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("STOCK_ID", id);
        List<MtStockItem> items = stockService.queryItemByParams(params);
        List<Map<String, Object>> itemList = new ArrayList<>();
        if (items != null) {
            for (MtStockItem item : items) {
                Map<String, Object> itemMap = new HashMap<>();
                itemMap.put("id", item.getId());
                itemMap.put("goodsId", item.getGoodsId());
                itemMap.put("skuId", item.getSkuId());
                itemMap.put("num", item.getNum());
                itemMap.put("description", item.getDescription());
                MtGoods goods = mtGoodsMapper.selectById(item.getGoodsId());
                if (goods != null) {
                    itemMap.put("goodsName", goods.getName());
                    itemMap.put("goodsNo", goods.getGoodsNo());
                    itemMap.put("logo", goods.getLogo());
                }
                if (item.getSkuId() != null && item.getSkuId() > 0) {
                    MtGoodsSku sku = mtGoodsSkuMapper.selectById(item.getSkuId());
                    if (sku != null) {
                        itemMap.put("skuNo", sku.getSkuNo());
                    }
                }
                itemList.add(itemMap);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("stock", stock);
        result.put("itemList", itemList);
        return getSuccessResult(result);
    }

    /**
     * 审核入库单
     */
    @Operation(summary="审核入库单")
    @RequestMapping(value = "/audit", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('stock:index')")
    public ResponseObject audit(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        String idStr = param.get("id") == null ? "" : param.get("id").toString();
        String status = param.get("status") == null ? "" : param.get("status").toString();
        String remark = param.get("remark") == null ? "" : param.get("remark").toString();
        if (StringUtil.isEmpty(idStr)) {
            return getFailureResult(201, "入库单ID不能为空");
        }
        if (!"A".equals(status) && !"N".equals(status)) {
            return getFailureResult(201, "审核状态不正确");
        }
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        stockService.auditStockIn(Integer.parseInt(idStr), status, remark, accountInfo.getAccountName());
        return getSuccessResult(true);
    }

    /**
     * 状态字典（复用通用枚举语义：U待审核 / A通过 / N拒绝）
     */
    private List<ParamDto> buildStatusList() {
        List<ParamDto> statusList = new ArrayList<>();
        statusList.add(new ParamDto("U", "待审核", "待审核"));
        statusList.add(new ParamDto("A", "已通过", "已通过"));
        statusList.add(new ParamDto("N", "已拒绝", "已拒绝"));
        return statusList;
    }
}
