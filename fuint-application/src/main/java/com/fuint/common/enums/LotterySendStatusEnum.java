package com.fuint.common.enums;

/**
 * 抽奖奖品发放状态枚举
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public enum LotterySendStatusEnum {
    WAIT("W", "待发放"),
    SUCCESS("S", "已发放"),
    FAIL("F", "发放失败");

    private String key;

    private String value;

    LotterySendStatusEnum(String key, String value) {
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
        final LotterySendStatusEnum[] values = LotterySendStatusEnum.values();
        for (LotterySendStatusEnum value : values) {
            if (key.equals(value.getKey())) {
                return value.getValue();
            }
        }
        return null;
    }
}
