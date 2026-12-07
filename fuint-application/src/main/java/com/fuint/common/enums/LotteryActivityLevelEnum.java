package com.fuint.common.enums;

/**
 * 抽奖活动级别枚举
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public enum LotteryActivityLevelEnum {
    MERCHANT("M", "商户级"),
    STORE("S", "店铺级");

    private String key;

    private String value;

    LotteryActivityLevelEnum(String key, String value) {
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
        final LotteryActivityLevelEnum[] values = LotteryActivityLevelEnum.values();
        for (LotteryActivityLevelEnum value : values) {
            if (key != null && key.equals(value.getKey())) {
                return value.getValue();
            }
        }
        return null;
    }
}
