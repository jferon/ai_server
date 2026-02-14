package org.ruoyi.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.hutool.captcha.AbstractCaptcha;
import cn.hutool.captcha.generator.CodeGenerator;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.common.core.constant.Constants;
import org.ruoyi.common.core.constant.GlobalConstants;
import org.ruoyi.common.core.domain.R;
import org.ruoyi.common.core.service.ConfigService;
import org.ruoyi.common.core.utils.SpringUtils;
import org.ruoyi.common.core.utils.StringUtils;
import org.ruoyi.common.core.utils.reflect.ReflectUtils;
import org.ruoyi.common.mail.utils.MailUtils;
import org.ruoyi.common.ratelimiter.annotation.RateLimiter;
import org.ruoyi.common.ratelimiter.enums.LimitType;
import org.ruoyi.common.redis.utils.RedisUtils;
import org.ruoyi.common.sms.config.properties.SmsProperties;
import org.ruoyi.common.sms.core.SmsTemplate;
import org.ruoyi.common.sms.entity.SmsResult;
import org.ruoyi.common.web.config.properties.CaptchaProperties;
import org.ruoyi.common.web.enums.CaptchaType;
import org.ruoyi.system.domain.request.EmailRequest;
import org.ruoyi.system.domain.vo.CaptchaVo;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 验证码操作处理
 *
 * @author Lion Li
 */
@SaIgnore
@Slf4j
@Validated
@RequiredArgsConstructor
@RestController
public class CaptchaController {

    private final CaptchaProperties captchaProperties;
    private final SmsProperties smsProperties;
    private final ConfigService configService;

    /** 短信发送次数 redis key 前缀 */
    private static final String SMS_SEND_CNT_KEY = GlobalConstants.GLOBAL_REDIS_KEY + "sms_send_cnt:";
    /** 同一手机号每小时最大发送次数 */
    private static final int SMS_HOUR_LIMIT = 5;
    /** 同一手机号每天最大发送次数 */
    private static final int SMS_DAY_LIMIT = 10;

    /**
     * 短信验证码
     *
     * @param phonenumber 用户手机号
     */
    @RateLimiter(key = "#phonenumber", time = 60, count = 1, limitType = LimitType.DEFAULT, message = "短信验证码获取过于频繁，请60秒后再试")
    @GetMapping("/resource/sms/code")
    public R<Void> smsCode(@NotBlank(message = "{user.phonenumber.not.blank}") String phonenumber) {
        if (!smsProperties.getEnabled()) {
            return R.fail("当前系统没有开启短信功能！");
        }
        String key = GlobalConstants.CAPTCHA_CODE_KEY + phonenumber;
        // 判断验证码是否已发送且未过期（60秒内不允许重复发送）
        if (RedisUtils.hasKey(key)) {
            long ttl = RedisUtils.getTimeToLive(key);
            long elapsed = Constants.CAPTCHA_EXPIRATION * 60 * 1000 - ttl;
            if (elapsed < 60 * 1000) {
                return R.fail("验证码已发送，请" + (60 - elapsed / 1000) + "秒后再试");
            }
        }
        // 小时级流控：同一手机号1小时内最多发送5次
        String hourKey = SMS_SEND_CNT_KEY + "hour:" + phonenumber;
        long hourCount = RedisUtils.getAtomicValue(hourKey);
        if (hourCount >= SMS_HOUR_LIMIT) {
            return R.fail("短信发送过于频繁，1小时内最多发送" + SMS_HOUR_LIMIT + "次，请稍后再试");
        }
        // 天级流控：同一手机号1天内最多发送10次
        String dayKey = SMS_SEND_CNT_KEY + "day:" + phonenumber;
        long dayCount = RedisUtils.getAtomicValue(dayKey);
        if (dayCount >= SMS_DAY_LIMIT) {
            return R.fail("短信发送已达当日上限（" + SMS_DAY_LIMIT + "次），请明天再试");
        }
        String code = RandomUtil.randomNumbers(6);
        RedisUtils.setCacheObject(key, code, Duration.ofMinutes(Constants.CAPTCHA_EXPIRATION));
        // 验证码模板id
        String templateId = "SMS_500985400";
        Map<String, String> map = new HashMap<>(1);
        map.put("code", code);
        SmsTemplate smsTemplate = SpringUtils.getBean(SmsTemplate.class);
        SmsResult result = smsTemplate.send(phonenumber, templateId, map);
        if (!result.isSuccess()) {
            log.error("验证码短信发送异常 => {}", result);
            return R.fail(result.getMessage());
        }
        // 发送成功后递增计数器
        long newHourCount = RedisUtils.incrAtomicValue(hourKey);
        if (newHourCount == 1) {
            // 首次设置过期时间：1小时
            RedisUtils.expire(hourKey, Duration.ofHours(1));
        }
        long newDayCount = RedisUtils.incrAtomicValue(dayKey);
        if (newDayCount == 1) {
            // 首次设置过期时间：24小时
            RedisUtils.expire(dayKey, Duration.ofHours(24));
        }
        return R.ok();
    }

    /**
     * 邮箱验证码
     *
     * @param emailRequest 用户邮箱
     */
    @PostMapping("/resource/email/code")
    public R<Void> emailCode(@RequestBody @Valid EmailRequest emailRequest) {
        String key = GlobalConstants.CAPTCHA_CODE_KEY + emailRequest.getUsername();
        String code = RandomUtil.randomNumbers(4);
        RedisUtils.setCacheObject(key, code, Duration.ofMinutes(Constants.CAPTCHA_EXPIRATION));
        // 自定义邮箱模板
        String model = configService.getConfigValue("mail", "mailModel");
        String mailTitle = configService.getConfigValue("mail", "mailTitle");
        String replacedModel = model.replace("{code}", code);
        try {
            MailUtils.sendHtml(emailRequest.getUsername(), mailTitle, replacedModel);
        } catch (Exception e) {
            log.error("邮箱验证码发送异常 => {}", e.getMessage());
            return R.fail(e.getMessage());
        }
        return R.ok();
    }

    /**
     * 生成验证码
     */
    @GetMapping("/auth/code")
    public R<CaptchaVo> getCode() {
        CaptchaVo captchaVo = new CaptchaVo();
        boolean captchaEnabled = captchaProperties.getEnable();
        if (!captchaEnabled) {
            captchaVo.setCaptchaEnabled(false);
            return R.ok(captchaVo);
        }
        // 保存验证码信息
        String uuid = IdUtil.simpleUUID();
        String verifyKey = GlobalConstants.CAPTCHA_CODE_KEY + uuid;
        // 生成验证码
        CaptchaType captchaType = captchaProperties.getType();
        boolean isMath = CaptchaType.MATH == captchaType;
        Integer length = isMath ? captchaProperties.getNumberLength() : captchaProperties.getCharLength();
        CodeGenerator codeGenerator = ReflectUtils.newInstance(captchaType.getClazz(), length);
        AbstractCaptcha captcha = SpringUtils.getBean(captchaProperties.getCategory().getClazz());
        captcha.setGenerator(codeGenerator);
        captcha.createCode();
        String code = captcha.getCode();
        if (isMath) {
            ExpressionParser parser = new SpelExpressionParser();
            Expression exp = parser.parseExpression(StringUtils.remove(code, "="));
            code = exp.getValue(String.class);
        }
        RedisUtils.setCacheObject(verifyKey, code, Duration.ofMinutes(Constants.CAPTCHA_EXPIRATION));
        captchaVo.setUuid(uuid);
        captchaVo.setImg(captcha.getImageBase64());
        return R.ok(captchaVo);
    }

}
