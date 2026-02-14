package org.ruoyi.chat.enums;

import org.ruoyi.common.core.utils.StringUtils;

/**
 * AI 提示词类型
 */
public enum AiPromptType {

    /** 女装 */
    WOMEN_DRESS("WOMEN_DRESS", "女装","1"),

    /** 美妆 */
    BEAUTY_MAKEUP("BEAUTY_MAKEUP", "美妆","2"),

    /** 玉石 */
    JADE_GEMSTONES("JADE_GEMSTONES", "玉石","3"),

    /** 箱包 */
    BAGS("BAGS", "箱包","4"),

    /** 鞋类 */
    SHOES("SHOES", "鞋类","5"),

    /** 食品 */
    FOOD("FOOD", "食品","6"),

    /** 酒水 */
    WINE_SPIRITS("WINE_SPIRITS", "酒水","7"),

    /** 洗护 */
    PERSONAL_CARE("PERSONAL_CARE", "洗护","8"),

    /** 运动 */
    SPORTS_OUTDOORS("SPORTS_OUTDOORS", "运动","9"),

    /** 饰品 */
    ACCESSORIES("ACCESSORIES", "饰品","10"),

    /** 家电 */
    HOME_APPLIANCES("HOME_APPLIANCES", "家电","11"),

    /** 家居 */
    HOME_LIVING("HOME_LIVING", "家居","12"),

    /** 数码 */
    ELECTRONICS("ELECTRONICS", "数码","13"),

    /** 玩具 */
    TOYS("TOYS", "玩具","14"),

    /** 手表 */
    WATCHES("WATCHES", "手表","15"),

    /** 男装 */
    MEN_CLOTHING("MEN_CLOTHING", "男装","16"),

    /** 内衣 */
    UNDERWEAR("UNDERWEAR", "内衣","17"),

    /** 母婴 */
    MOTHER_BABY("MOTHER_BABY", "母婴","18"),

    /** 保健 */
    HEALTH_SUPPLEMENTS("HEALTH_SUPPLEMENTS", "保健","19"),

    /** 宠物 */
    PET_SUPPLIES("PET_SUPPLIES", "宠物","20");



    private final String code;
    private final String name;
    private final String value ;

    AiPromptType(String code, String name, String value) {
        this.code = code;
        this.name = name;
        this.value = value;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }


    /**
     * 根据 code 获取枚举
     */
    public static AiPromptType fromCode(String code) {
        for (AiPromptType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的 AiSceneType: " + code);
    }

    /**
     * 根据 value 获取 code
     * @param value 枚举值
     * @return 对应的 code，获取不到返回 null
     */
    public static String getCodeByValue(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        for (AiPromptType type : values()) {
            if (type.value.equals(value)) {
                return type.code;
            }
        }
        return null;
    }
}
