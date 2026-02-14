package org.ruoyi.chat.enums;

import lombok.Getter;

@Getter
public enum AgentType {
    VIRAL_CONTENT(1, "AI1", "专注于创作吸引眼球的营销文案"),
    CAMPAIGN_STRATEGY(2, "AI2", "制定和优化营销活动策略"),
    BUSINESS_PLANNING(3, "AI3", "提供商业计划和战略规划"),
    TALENT_MANAGEMENT(4, "AI4", "协助人力资源和团队管理"),
    SALES_CHAMPION(5, "AI5", "提供高转化率的销售话术"),
    COMMERCE_OPERATION(6, "AI6", "电商运营方案"),
    COMMERCE_CUSTOMER_SERVICE(7, "AI7", "电商销售话术"),
    BUSINESS_RECRUITMENT(8, "AI8", "提高企业招聘效率"),
    BUSINESS_COMMON_NEW_AGENT(100,"AI100","新建智能体通用信息");


    private final int code;
    private final String name;
    private final String description;

    AgentType(int code, String name, String description) {
        this.code = code;
        this.name = name;
        this.description = description;
    }


    /**
     * 根据code获取枚举
     */
    public static AgentType fromCode(int code) {
        for (AgentType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的智能体代码: " + code);
    }

    /**
     * 根据名称获取枚举
     */
    public static AgentType fromName(String name) {
        for (AgentType type : values()) {
            if (type.name.equals(name)) {
                return type;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return String.format("AgentType[code=%d, name=%s, description=%s]",
                code, name, description);
    }
}

