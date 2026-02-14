package org.ruoyi.chat.enums;

import org.ruoyi.common.core.utils.StringUtils;

/**
 * AI 图片生成场景类型
 */
public enum AiSceneType {

    /**
     * 商品 Banner
     */
    PRODUCT_BANNER("PRODUCT_BANNER", "商品Banner", "100"),

    /**
     * 营销海报
     */
    MARKETING_POSTER("MARKETING_POSTER", "营销海报", "99"),

    /**
     * 商品详情页
     */
    PRODUCT_DETAIL_PAGE("PRODUCT_DETAIL_PAGE", "商品详情页", "98"),

    /**
     * 照片漫画图
     */
    PHOTO_COMIC("PHOTO_COMIC", "照片漫画图", "97"),

    /**
     * 广告制作
     */
    ADVERTISEMENT("ADVERTISEMENT", "广告制作", "96"),

    /**
     * 一键穿搭
     */
    ONE_CLICK_OUTFIT("ONE_CLICK_OUTFIT", "一键穿搭", "95"),

    /**
     * 商品视频
     */
    PRODUCT_VIDEO("PRODUCT_VIDEO", "商品视频", "94"),

    /**
     * 简历分析
     */
    RESUME_ANALYSIS("RESUME_ANALYSIS", "简历分析", "93"),

    /**
     * 提示词优化
     */
    PROMPT_OPTIMIZE("PROMPT_OPTIMIZE", "提示词优化", "92"),

    /**
     * AI-LOGO设计
     */
    AI_LOGO_DESIGN("AI_LOGO_DESIGN", "AI-LOGO设计", "91"),

    /**
     * AI产品包装设计
     */
    AI_PRODUCT_PACKAGE_DESIGN("AI_PRODUCT_PACKAGE_DESIGN", "AI产品包装设计", "90"),

    /**
     * AI一键抠图
     */
    PHOTO_CUTOUT("PHOTO_CUTOUT", "AI一键抠图", "89"),

    /**
     * 爆款文案智能体对话
     */
    VIRAL_COPYWRITING_AGENT("VIRAL_COPYWRITING_AGENT", "爆款文案智能体", "1"),

    /**
     * 活动策划智能体对话
     */
    EVENT_PLANNING_AGENT("EVENT_PLANNING_AGENT", "活动策划智能体", "2"),

    /**
     * 商业策划智能体对话
     */
    BUSINESS_PLANNING_AGENT("BUSINESS_PLANNING_AGENT", "商业策划智能体", "3"),

    /**
     * 人才绩效智能体对话
     */
    TALENT_PERFORMANCE_AGENT("TALENT_PERFORMANCE_AGENT", "人才绩效智能体", "4"),

    /**
     * 销冠话术智能体对话
     */
    TOP_SALES_SCRIPT_AGENT("TOP_SALES_SCRIPT_AGENT", "销冠话术智能体", "5"),

    /**
     * 电商运营智能体对话
     */
    E_COMMERCE_OPERATIONS_AGENT("E_COMMERCE_OPERATIONS_AGENT", "电商运营智能体", "6"),

    /**
     * 电商客服智能体对话
     */
    E_COMMERCE_CUSTOMER_SERVICE_AGENT("E_COMMERCE_CUSTOMER_SERVICE_AGENT", "电商客服智能体", "7"),

    /**
     * 人才简历分析报告对话
     */
    RESUME_ANALYSIS_REPORT_AGENT("RESUME_ANALYSIS_REPORT_AGENT", "人才简历分析报告", "8"),

    /**
     * 解析图片
     */
    ANALYSE_IMAGE("ANALYSE_IMAGE", "解析图片", "9"),

    /**
     * 商业变现解决方案智能体
     */
    COMMERCIAL_MONETIZATION_SOLUTION_AGENT("COMMERCIAL_MONETIZATION_SOLUTION_AGENT", "商业变现解决方案智能体", "117"),

    /**
     * 女装提示词
     */
    WOMEN_NOTICE_KEYWORD("WOMEN_NOTICE_KEYWORD", "女装提示词", "134"),

    /**
     * 美妆提示词
     */
    BEAUTY_PROMPT_WORDS("BEAUTY_PROMPT_WORDS", "美妆提示词", "136"),

    /**
     * 玉石提示词
     */
    JADE_PROMPT_WORDS("JADE_PROMPT_WORDS", "玉石提示词", "137"),

    /**
     * 箱包提示词
     */
    BAGS_PROMPT_WORDS("BAGS_PROMPT_WORDS", "箱包提示词", "138"),

    /**
     * 鞋类提示词
     */
    SHOES_PROMPT_WORDS("SHOES_PROMPT_WORDS", "鞋类提示词", "139"),

    /**
     * 食品提示词
     */
    FOODS_PROMPT_WORDS("FOODS_PROMPT_WORDS", "食品提示词", "140"),

    /**
     * 酒水提示词
     */
    BEER_PROMPT_WORDS("BEER_PROMPT_WORDS", "酒水提示词", "141"),

    /**
     * 洗护提示词
     */
    WASH_PROMPT_WORDS("WASH_PROMPT_WORDS", "洗护提示词", "142"),

    /**
     * 运动提示词
     */
    SPORTS_PROMPT_WORDS("SPORTS_PROMPT_WORDS", "运动提示词", "143"),

    /**
     * 饰品提示词
     */
    DECORATION_PROMPT_WORDS("DECORATION_PROMPT_WORDS", "饰品提示词", "144"),

    /**
     * 家电提示词
     */
    HOME_APPLIANCE_PROMPT_WORDS("HOME_APPLIANCE_PROMPT_WORDS", "家电提示词", "145"),

    /**
     * 家居提示词
     */
    FURNITURE_PROMPT_WORDS("FURNITURE_PROMPT_WORDS", "家居提示词", "146"),

    /**
     * 数码提示词
     */
    DIGITAL_PROMPT_WORDS("DIGITAL_PROMPT_WORDS", "数码提示词", "147"),

    /**
     * 手表提示词
     */
    WATCH_PROMPT_WORDS("WATCH_PROMPT_WORDS", "手表提示词", "148"),

    /**
     * 玩具提示词
     */
    TOYS_PROMPT_WORDS("TOYS_PROMPT_WORDS", "玩具提示词", "149"),

    /**
     * 男装提示词
     */
    MEN_NOTICE_KEYWORD("MEN_NOTICE_KEYWORD", "男装提示词", "150"),

    /**
     * 内衣提示词
     */
    INNER_CLOTHES_PROMPT_KEYWORD("INNER_CLOTHES_PROMPT_KEYWORD", "内衣提示词", "151"),

    /**
     * 母婴提示词
     */
    MOTHER_BABY_PROMPT_KEYWORD("MOTHER_BABY_PROMPT_KEYWORD", "母婴提示词", "152"),

    /**
     * 保健提示词
     */
    HEALTH_PROMPT_KEYWORD("HEALTH_PROMPT_KEYWORD", "保健提示词", "153"),

    /**
     * 宠物提示词
     */
    PETS_PROMPT_KEYWORD("PETS_PROMPT_KEYWORD", "宠物提示词", "154"),

    /**
     * 朋友圈强成交
     */
    WECHAT_MOMENTS_PROMPT_KEYWORD("WECHAT_MOMENTS_PROMPT_KEYWORD", "朋友圈强成交", "155"),

    /**
     * 朋友圈营销海报提示词
     */
    WECHAT_MOMENTS_SALES_PROMPT_KEYWORD("WECHAT_MOMENTS_SALES_PROMPT_KEYWORD", "朋友圈营销海报提示词", "156"),

    /**
     * 全域获客智能体
     */
    GLOBAL_GET_CUSTOMER_AGENT("GLOBAL_GET_CUSTOMER_AGENT", "全域获客智能体", "157"),

    /**
     * 定价海报
     */
    PRICE_REPORT("PRICE_REPORT", "定价海报", "158"),

    /**
     * 活动海报
     */
    ACTIVITY_REPORT("ACTIVITY_REPORT", "活动海报", "159"),

    /**
     * 卖点海报
     */
    SALES_POINT_REPORT("SALES_POINT_REPORT", "卖点海报", "160"),

    /**
     * 节日海报
     */
    FESTIVAL_REPORT("FESTIVAL_REPORT", "节日海报", "161"),

    /**
     * 律师案件分析报告
     */
    LAYER_ANALYSIS_REPORT("LAYER_ANALYSIS_REPORT", "律师案件分析报告", "162"),

    /**
     * 薪酬智能体
     */
    SALARY_AGENT("SALARY_AGENT", "薪酬智能体", "164"),

    /**
     * Banana各平台商品首图
     */
    BANANA_PRODUCT_FIRST_PICTURE("BANANA_PRODUCT_FIRST_PICTURE", "Banana各平台商品首图", "168"),

    /**
     * 产品包装详情页提示词
     */
    PRODUCT_PACKAGE_PROMPT_KEYWORD("PRODUCT_PACKAGE_PROMPT_KEYWORD", "产品包装详情页提示词", "169"),

    /**
     * JD岗位职责智能体
     */
    JD_JOB_RESPONSIBILITIES_AGENT("JD_JOB_RESPONSIBILITIES_AGENT", "JD岗位职责智能体", "170"),

    /**
     * 新对话
     */
    NEW_CHAT_TALK("NEW_CHAT_TALK", "新对话", "");

    private final String code;
    private final String name;
    private final String value;

    AiSceneType(String code, String name, String value) {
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
    public static AiSceneType fromCode(String code) {
        for (AiSceneType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的 AiSceneType: " + code);
    }

    /**
     * 根据 value 获取 code
     *
     * @param value 枚举值
     * @return 对应的 code，获取不到返回 null
     */
    public static String getCodeByValue(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        for (AiSceneType type : values()) {
            if (type.value.equals(value)) {
                return type.code;
            }
        }
        return null;
    }
}
