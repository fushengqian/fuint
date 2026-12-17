package com.fuint.utils;

import org.apache.commons.lang.StringUtils;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public class PropertiesUtil {

    public static final ResourceBundle messageResource;

    static {
        ResourceBundle bundle = null;
        // 显式指定 locale 命中现有的 message_en_US.properties / message_zh_CN.properties，
        // 不依赖系统默认 locale（默认 locale 为 en 时找不到 message.properties 会抛 MissingResourceException）
        try {
            bundle = ResourceBundle.getBundle("international.message", Locale.US);
        } catch (Exception e) {
            try {
                bundle = ResourceBundle.getBundle("international.message", Locale.SIMPLIFIED_CHINESE);
            } catch (Exception ignore) {
            }
        }
        messageResource = bundle;
    }

    /**
     * 获取请求返回Code对应的Message
     * @param code
     * @param params
     * @return
     */
    public static String getResponseErrorMessageByCode(int code, String...params) {
        if (messageResource == null) {
            return "";
        }
        String pStr = messageResource.getString("response.error." + code);
        if (StringUtils.isEmpty(pStr) || pStr == null) {
           return "";
        }
        if (params == null || params.length == 0) {
            return pStr;
        }
        MessageFormat format = new MessageFormat(pStr, Locale.getDefault());
        return format.format(params);
    }

    /**
     * 根据Key值获取Value
     * @param key
     * @param params
     * @return
     */
    public static String getValueByKey(String key, String...params) {
        if (messageResource == null) {
            return "";
        }
        String pStr;
        try {
            pStr = messageResource.getString(key);
        } catch (Exception e) {
            return "";
        }
        if (StringUtils.isEmpty(pStr)) {
            return "";
        }
        if (params == null || params.length == 0) {
            return pStr;
        }
        MessageFormat format = new MessageFormat(pStr, Locale.getDefault());
        return format.format(params);
    }
}
