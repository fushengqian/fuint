package com.fuint.common.enums;

/**
 * 抽奖用户范围枚举
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public enum LotteryScopeEnum {
    ALL("A", "全部会员"),
    GRADE("G", "指定会员等级"),
    NEW("N", "仅新注册会员");

    private String key;

    private String value;

    LotteryScopeEnum(String key, String value) {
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
        final LotteryScopeEnum[] values = LotteryScopeEnum.values();
        for (LotteryScopeEnum value : values) {
            if (key.equals(value.getKey())) {
                return value.getValue();
            }
        }
        return null;
    }
}
