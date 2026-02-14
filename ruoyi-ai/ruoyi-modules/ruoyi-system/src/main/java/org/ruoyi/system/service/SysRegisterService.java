package org.ruoyi.system.service;

import cn.dev33.satoken.secure.BCrypt;
import cn.hutool.Hutool;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.common.core.constant.Constants;
import org.ruoyi.common.core.constant.GlobalConstants;
import org.ruoyi.common.core.domain.model.RegisterBody;
import org.ruoyi.common.core.exception.ServiceException;
import org.ruoyi.common.core.exception.base.BaseException;
import org.ruoyi.common.core.exception.user.CaptchaException;
import org.ruoyi.common.core.exception.user.CaptchaExpireException;
import org.ruoyi.common.core.exception.user.UserException;
import org.ruoyi.common.core.utils.MessageUtils;
import org.ruoyi.common.core.utils.ServletUtils;
import org.ruoyi.common.core.utils.SpringUtils;
import org.ruoyi.common.core.utils.StringUtils;
import org.ruoyi.common.log.event.LogininforEvent;
import org.ruoyi.common.redis.utils.RedisUtils;
import org.ruoyi.system.domain.*;
import org.ruoyi.system.domain.bo.SysUserBo;
import org.ruoyi.system.domain.vo.SysUserVo;
import org.ruoyi.system.mapper.SysUserRoleMapper;
import org.ruoyi.system.mapper.TenantUserAiRightsMapper;
import org.ruoyi.system.mapper.TenantUserAiRightsRecordMapper;
import org.ruoyi.system.mapper.TenantUserIdentifierMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.Date;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 注册校验方法
 *
 * @author Lion Li
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SysRegisterService {

    private final ISysUserService userService;

    private final SysUserRoleMapper userRoleMapper;

    private final TenantUserIdentifierService tenantUserIdentifierService;

    private final TenantUserAiRightsRecordMapper tenantUserAiRightsRecordMapper;

    private final TenantUserAiRightsMapper tenantUserAiRightsMapper;

    @Value("${ruoyi.register.ip138.enabled:false}")
    private boolean ip138Enabled;

    @Value("${ruoyi.register.ip138.base-url:https://api.ip138.com/ipdata/}")
    private String ip138BaseUrl;

    @Value("${ruoyi.register.ip138.token:}")
    private String ip138Token;

    @Value("${ruoyi.register.ip138.timeout-ms:2000}")
    private int ip138TimeoutMs;

    /**
     * 注册
     */
    public void register(RegisterBody registerBody) {
        String tenantId = Constants.TENANT_ID;
        if(StringUtils.isNotBlank(registerBody.getTenantId())){
            tenantId = registerBody.getTenantId();
        }
        String username = registerBody.getUsername();
        String password = registerBody.getPassword();

        // 检查验证码是否正确
        validateCaptcha(tenantId,username,registerBody.getCode(),registerBody.getPhoneNumber());
        SysUserBo sysUser = new SysUserBo();
        sysUser.setDomainName(registerBody.getDomainName());
        sysUser.setUserName(username);
        sysUser.setNickName(username);
        sysUser.setPassword(BCrypt.hashpw(password));
        sysUser.setPhonenumber(registerBody.getPhoneNumber());
        if (!userService.checkPhoneUnique(sysUser)) {
            throw new ServiceException("手机号码已存在，请更换手机号");
        }
        if (!userService.checkUserNameUnique(sysUser)) {
            throw new ServiceException("用户名已存在，请更其他用户名");
        }
        sysUser.setUserBalance(1.0);
        // IP 始终落库（即使归属地查询失败也不影响注册）
        String registerIp = StringUtils.defaultIfBlank(registerBody.getRegisterIp(), ServletUtils.getClientIP());
        sysUser.setRegisterIp(registerIp);
        // 归属地信息尽力获取，失败则跳过（不阻塞注册）
        // Map<String, String> ipDataMap = buildRegisterIpInfo(registerIp);
        // if (CollectionUtils.isNotEmpty(ipDataMap)) {
        //    sysUser.setProvince(ipDataMap.get("province"));
        //    sysUser.setCity(ipDataMap.get("city"));
        //    sysUser.setDistrict(ipDataMap.get("district"));
        //}

        SysUser user = userService.registerUser(sysUser, tenantId);
        if (user == null) {
            throw new UserException("用户注册失败!");
        }
        // 设置默认角色（仅本人数据权限）
        SysUserRole sysRole = new SysUserRole();
        sysRole.setUserId(user.getUserId());
        sysRole.setRoleId(4L);
        userRoleMapper.insert(sysRole);

        /**
         * 生成这个用户的推广邀请码
         */
        String identifier = tenantUserIdentifierService.selectIdentifierByUserId(user.getUserId());
        if(StringUtils.isBlank(identifier)){
            // 添加数据
            TenantUserIdentifier tenantUserIdentifier = new TenantUserIdentifier();
            tenantUserIdentifier.setUserId(user.getUserId());
            tenantUserIdentifier.setIdentifier(IdUtil.fastSimpleUUID());
            tenantUserIdentifier.setType(1);
            tenantUserIdentifier.setCreateTime(new Date());
            tenantUserIdentifier.setParentInviteCode(registerBody.getInviteCode());
            tenantUserIdentifierService.insertIdentifierInfo(tenantUserIdentifier);
        }

        /**
         * 权益信息,次数都是0，无需插入权益记录信息
         */
        insertUserRights(user.getUserId());

        recordLogininfor(tenantId, username, Constants.REGISTER, MessageUtils.message("user.register.success"));
    }

    private void insertUserRights(Long userId) {
        TenantUserAiRights tenantUserAiRights = new TenantUserAiRights();
        tenantUserAiRights.setUserId(userId);
        tenantUserAiRights.setChatRights(0);
        tenantUserAiRights.setImgRights(0);
        tenantUserAiRights.setVideoRights(0);
        tenantUserAiRights.setTotalChatCount(0);
        tenantUserAiRights.setTotalImgCount(0);
        tenantUserAiRights.setTotalVideoCount(0);
        tenantUserAiRights.setAlreadyUseChatCount(0);
        tenantUserAiRights.setAlreadyUseImgCount(0);
        tenantUserAiRights.setAlreadyUseVideoCount(0);
        tenantUserAiRights.setCreateTime(new Date());
        tenantUserAiRights.setUpdateTime(new Date());
        // 用户权益
        tenantUserAiRightsMapper.insert(tenantUserAiRights);
    }

    /**
     * 重置密码
     */
    public void resetPassWord(RegisterBody registerBody) {
        String username = registerBody.getUsername();
        String password = registerBody.getPassword();
        SysUserVo user = userService.selectUserByUserName(username);
        if(user == null){
            throw new UserException(String.format("用户【%s】,未注册!",username));
        }
        // 检查验证码是否正确
        validateEmail(username,registerBody.getCode());
        userService.resetUserPwd(user.getUserId(),BCrypt.hashpw(password));
    }

    /**
     * 校验邮箱验证码
     *
     * @param username 用户名
     */
    public void validateEmail(String username,String code) {
        String key = GlobalConstants.CAPTCHA_CODE_KEY + username;
         String captcha = RedisUtils.getCacheObject(key);
        if(code.equals(captcha)){
            RedisUtils.deleteObject(captcha);
        }else {
            throw new BaseException("验证码错误,请重试！");
        }
    }

    /**
     * 校验验证码
     *
     * @param username 用户名
     * @param code     验证码
     * @param phoneNumber  手机号
     */
    public void validateCaptcha(String tenantId, String username, String code, String phoneNumber) {
        String verifyKey = GlobalConstants.CAPTCHA_CODE_KEY + phoneNumber;
        String captcha = RedisUtils.getCacheObject(verifyKey);
        if (captcha == null) {
            recordLogininfor(tenantId, username, Constants.REGISTER, MessageUtils.message("user.jcaptcha.expire"));
            throw new CaptchaExpireException();
        }
        if (!code.equalsIgnoreCase(captcha)) {
            recordLogininfor(tenantId, username, Constants.REGISTER, MessageUtils.message("user.jcaptcha.error"));
            throw new CaptchaException();
        }

        // 验证通过，删除验证码缓存
        RedisUtils.deleteObject(verifyKey);
    }

    /**
     * 记录登录信息
     *
     * @param tenantId 租户ID
     * @param username 用户名
     * @param status   状态
     * @param message  消息内容
     * @return
     */
    private void recordLogininfor(String tenantId, String username, String status, String message) {
        LogininforEvent logininforEvent = new LogininforEvent();
        logininforEvent.setTenantId(tenantId);
        logininforEvent.setUsername(username);
        logininforEvent.setStatus(status);
        logininforEvent.setMessage(message);
        logininforEvent.setRequest(ServletUtils.getRequest());
        SpringUtils.context().publishEvent(logininforEvent);
    }

    /**
     * 登录成功后：若用户 register_ip 为空，则基于当前客户端IP调用 ip138，回填 register_ip/province/city/district。
     * 旁路逻辑，任何异常都会被吞掉，避免影响原登录接口。
     *
     * @param userId 用户ID
     * @param ip 客户端IP
     */
    @Async
    public void fillRegisterIpLocationIfAbsentOnLogin(Long userId, String ip) {
        try {
            if (userId == null || StringUtils.isBlank(ip)) {
                return;
            }
            String existRegisterIp = userService.selectRegisterIpByUserId(userId);
            if (StringUtils.isNotBlank(existRegisterIp)) {
                return;
            }
            Map<String, String> ipDataMap = buildRegisterIpInfo(ip);
            userService.fillRegisterIpLocationIfAbsent(
                    userId,
                    ip,
                    ipDataMap.get("province"),
                    ipDataMap.get("city"),
                    ipDataMap.get("district")
            );
        } catch (Exception e) {
            log.warn("fill register ip location on login failed, userId={}, ip={}", userId, ip, e);
        }
    }

    /**
     * 登录成功后：若用户未生成过推广邀请码(type=1)，则补生成一条。
     * 旁路逻辑，任何异常都会被吞掉，避免影响原登录接口。
     *
     * @param userId 用户ID
     */
   /* @Async
    public void ensurePromoteIdentifierIfAbsentOnLogin(Long userId) {
        try {
            if (userId == null) {
                return;
            }
            TenantUserIdentifier exist = tenantUserIdentifierMapper.selectOne(
                    new QueryWrapper<TenantUserIdentifier>()
                            .eq(TenantUserIdentifier.USER_ID, userId)
                            .eq(TenantUserIdentifier.TYPE, 1)
                            .last("limit 1")
            );
            if (exist != null && StringUtils.isNotBlank(exist.getIdentifier())) {
                return;
            }

            TenantUserIdentifier tenantUserIdentifier = new TenantUserIdentifier();
            tenantUserIdentifier.setUserId(userId);
            tenantUserIdentifier.setIdentifier(UUID.randomUUID().toString());
            tenantUserIdentifier.setType(1);
            tenantUserIdentifier.setCreateTime(new Date());

            if (exist != null && exist.getId() != null) {
                tenantUserIdentifier.setId(exist.getId());
                tenantUserIdentifierMapper.updateById(tenantUserIdentifier);
                return;
            }

            tenantUserIdentifierMapper.insert(tenantUserIdentifier);
        } catch (Exception e) {
            log.warn("ensure promote identifier on login failed, userId={}", userId, e);
        }
    }*/

    /**
     * 获取ip相关信息
     * @param ip
     * @return
     */
    private Map<String,String> buildRegisterIpInfo(String ip) {
        if (!ip138Enabled) {
            return Collections.emptyMap();
        }
        if (StringUtils.isBlank(ip) || StringUtils.isBlank(ip138Token)) {
            return Collections.emptyMap();
        }
        // 1. 拼接带参数的 URL
        String requestUrl = UriComponentsBuilder.fromHttpUrl(ip138BaseUrl)
                .queryParam("datatype", "json")
                .queryParam("token", ip138Token)
                .queryParam("ip", ip)
                .toUriString();

        log.error("buildRegisterIpInfo_log_request:"+requestUrl);
        try (HttpResponse response = HttpRequest.get(requestUrl).timeout(ip138TimeoutMs).execute()) {
            String body = response == null ? null : response.body();
            if (org.apache.commons.lang3.StringUtils.isBlank(body)) {
                return Collections.emptyMap();
            }

            // 兼容 JSONP：callback({...})
            String json = unwrapJsonp(body);
            JSONObject bodyJSONObject = JSON.parseObject(json);
            log.error("buildRegisterIpInfo_log_result:"+bodyJSONObject);
            String result = bodyJSONObject.containsKey("ret") ? bodyJSONObject.getString("ret") : "";
            if (!"ok".equalsIgnoreCase(result)) {
                log.warn("ip138 lookup failed, ip={}, ret={}, body={}", ip, result, body);
                return Collections.emptyMap();
            }

            JSONArray dataArray = bodyJSONObject.getJSONArray("data");
            if (dataArray == null || dataArray.size() < 4) {
                log.warn("ip138 lookup invalid data, ip={}, body={}", ip, body);
                return Collections.emptyMap();
            }

            Map<String, String> ipDataMap = new HashMap<>(4);
            ipDataMap.put("province", String.valueOf(dataArray.get(1)));
            ipDataMap.put("city", String.valueOf(dataArray.get(2)));
            ipDataMap.put("district", String.valueOf(dataArray.get(3)));
            return ipDataMap;
        } catch (Exception e) {
            log.warn("ip138 lookup exception, ip={}", ip, e);
            return Collections.emptyMap();
        }
    }

    private static String unwrapJsonp(String body) {
        String s = body.trim();
        int left = s.indexOf('(');
        int right = s.lastIndexOf(')');
        if (left > 0 && right > left) {
            String prefix = s.substring(0, left).trim();
            // 很多 JSONP 是 callback(...) / jQueryxxx(...)
            if (prefix.matches("[a-zA-Z_$][\\w$\\.]*")) {
                return s.substring(left + 1, right).trim();
            }
        }
        return s;
    }

}
