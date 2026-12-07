package com.fuint.common.enums;

/**
 * 抽奖奖品类型枚举
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public enum LotteryPrizeTypeEnum {
    POINT("P", "积分"),
    BALANCE("B", "余额"),
    COUPON("C", "卡券"),
    GOODS("G", "实物"),
    NONE("N", "谢谢参与");

    private String key;

    private String value;

    LotteryPrizeTypeEnum(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    /**
     * 根据key获取value
     */
    public static String getValue(String key) {
        final LotteryPrizeTypeEnum[] values = LotteryPrizeTypeEnum.values();
        for (LotteryPrizeTypeEnum value : values) {
            if (key.equals(value.getKey())) {
                return value.getValue();
            }
        }
        return null;
    }
}
