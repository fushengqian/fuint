package com.fuint.module.merchantApi.controller;

import com.fuint.common.dto.goods.StockGoodsDto;
import com.fuint.common.dto.member.UserInfo;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.StatusEnum;
import com.fuint.common.param.StockPage;
import com.fuint.common.service.*;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.mapper.MtGoodsSkuMapper;
import com.fuint.repository.model.*;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 商户端-扫码入库controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="商户端-扫码入库相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/merchantApi/stockIn")
public class MerchantStockInController extends BaseController {

    private StockService stockService;

    private GoodsService goodsService;

    private MemberService memberService;

    private StaffService staffService;

    private SettingService settingService;

    private MtGoodsSkuMapper mtGoodsSkuMapper;

    /**
     * 根据条码查询商品
     */
    @Operation(summary="根据条码查询商品")
    @RequestMapping(value = "/goods", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject goods(@RequestParam("code") String code) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();
        Map<String, Object> goods = stockService.findGoodsByCode(staffInfo.getMerchantId(), code);
        Map<String, Object> result = new HashMap<>();
        result.put("goods", goods);
        result.put("imagePath", settingService.getUploadBasePath());
        return getSuccessResult(result);
    }

    /**
     * 提交入库申请（待审核，不调整库存）
     */
    @Operation(summary="提交入库申请")
    @RequestMapping(value = "/submit", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject submit(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();

        String description = param.get("description") == null ? "" : param.get("description").toString();
        List<Map<String, Object>> goodsListParam = param.get("goodsList") == null ? new ArrayList<>()
                : (List<Map<String, Object>>) param.get("goodsList");
        if (goodsListParam.isEmpty()) {
            return getFailureResult(201, "入库商品列表不能为空");
        }

        List<StockGoodsDto> goodsList = new ArrayList<>();
        for (Map<String, Object> item : goodsListParam) {
            StockGoodsDto dto = new StockGoodsDto();
            Object goodsIdObj = item.get("goodsId");
            Object numObj = item.get("num");
            if (goodsIdObj == null || numObj == null) {
                continue;
            }
            dto.setId(Integer.parseInt(goodsIdObj.toString()));
            dto.setNum(Double.parseDouble(numObj.toString()));
            Object skuIdObj = item.get("skuId");
            if (skuIdObj != null && StringUtil.isNotEmpty(skuIdObj.toString())) {
                dto.setSkuId(Integer.parseInt(skuIdObj.toString()));
            }
            Object barcodeObj = item.get("barcode");
            if (barcodeObj != null) {
                dto.setDescription(barcodeObj.toString());
            }
            goodsList.add(dto);
        }
        if (goodsList.isEmpty()) {
            return getFailureResult(201, "入库商品列表不能为空");
        }

        MtStock stock = new MtStock();
        stock.setMerchantId(staffInfo.getMerchantId());
        stock.setStoreId(staffInfo.getStoreId() == null ? 0 : staffInfo.getStoreId());
        stock.setDescription(description);

        MtStock result = stockService.submitStockIn(stock, goodsList, buildAccountInfo(staffInfo));
        return getSuccessResult(result);
    }

    /**
     * 获取我的入库单列表
     */
    @Operation(summary="获取我的入库单列表")
    @RequestMapping(value = "/list", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject list(@RequestBody StockPage param) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();
        param.setMerchantId(staffInfo.getMerchantId());
        if (staffInfo.getStoreId() != null && staffInfo.getStoreId() > 0) {
            param.setStoreId(staffInfo.getStoreId());
        }
        PaginationResponse<MtStock> paginationResponse = stockService.queryStockInList(param);
        Map<String, Object> result = new HashMap<>();
        result.put("paginationResponse", paginationResponse);
        return getSuccessResult(result);
    }

    /**
     * 入库单详情（含商品明细）
     */
    @Operation(summary="入库单详情")
    @RequestMapping(value = "/detail", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject detail(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();
        String idStr = param.get("id") == null ? "" : param.get("id").toString();
        if (StringUtil.isEmpty(idStr)) {
            return getFailureResult(201, "入库单ID不能为空");
        }
        Integer id = Integer.parseInt(idStr);
        MtStock stock = stockService.queryStockById(id.longValue());
        if (stock == null || !staffInfo.getMerchantId().equals(stock.getMerchantId())) {
            return getFailureResult(201, "入库单不存在或无权查看");
        }

        Map<String, Object> itemParams = new HashMap<>();
        itemParams.put("STOCK_ID", id);
        itemParams.put("STATUS", StatusEnum.ENABLED.getKey());
        List<MtStockItem> items = stockService.queryItemByParams(itemParams);
        List<Map<String, Object>> itemList = new ArrayList<>();
        if (items != null) {
            for (MtStockItem item : items) {
                Map<String, Object> itemMap = new HashMap<>();
                itemMap.put("id", item.getId());
                itemMap.put("goodsId", item.getGoodsId());
                itemMap.put("skuId", item.getSkuId());
                itemMap.put("num", item.getNum());
                itemMap.put("description", item.getDescription());
                MtGoods goodsInfo = goodsService.queryGoodsById(item.getGoodsId());
                if (goodsInfo != null) {
                    itemMap.put("goodsName", goodsInfo.getName());
                    itemMap.put("goodsNo", goodsInfo.getGoodsNo());
                    itemMap.put("logo", goodsInfo.getLogo());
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
        result.put("imagePath", settingService.getUploadBasePath());
        return getSuccessResult(result);
    }

    /**
     * 获取当前员工信息
     */
    private MtStaff getStaffInfo() throws BusinessCheckException {
        UserInfo userInfo = TokenUtil.getUserInfo();
        MtUser mtUser = memberService.queryMemberById(userInfo.getId());
        MtStaff staffInfo = staffService.queryStaffByMobile(mtUser.getMobile());
        if (staffInfo == null) {
            throw new BusinessCheckException("您不是商户员工，没有操作权限");
        }
        return staffInfo;
    }

    /**
     * 构造操作人信息
     */
    private AccountInfo buildAccountInfo(MtStaff staffInfo) {
        AccountInfo accountInfo = new AccountInfo();
        accountInfo.setAccountName(staffInfo.getRealName());
        accountInfo.setMerchantId(staffInfo.getMerchantId());
        accountInfo.setStoreId(staffInfo.getStoreId());
        return accountInfo;
    }
}
