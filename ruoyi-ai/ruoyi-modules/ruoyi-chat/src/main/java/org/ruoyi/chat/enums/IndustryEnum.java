package org.ruoyi.chat.enums;

/**
 * 行业类型枚举
 */
public enum IndustryEnum {

    JEWELRY(1, "jewelry", "珠宝"),
    CLOTHING(2, "clothing", "服装"),
    SHOES(3, "shoes", "鞋子"),
    FOOD(4, "food", "食品"),
    BAGS(5, "bags", "箱包"),
    COSMETICS(6, "cosmetics", "美妆");

    private final Integer code;
    private final String directory;
    private final String name;

    IndustryEnum(Integer code, String directory, String name) {
        this.code = code;
        this.directory = directory;
        this.name = name;
    }

    public Integer getCode() {
        return code;
    }

    public String getDirectory() {
        return directory;
    }

    public String getName() {
        return name;
    }

    /**
     * 根据code获取枚举
     */
    public static IndustryEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (IndustryEnum industry : values()) {
            if (industry.getCode().equals(code)) {
                return industry;
            }
        }
        return null;
    }
}
