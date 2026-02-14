package org.ruoyi.system.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.common.core.constant.CacheNames;
import org.ruoyi.common.core.constant.UserConstants;
import org.ruoyi.common.core.exception.ServiceException;
import org.ruoyi.common.core.service.UserService;
import org.ruoyi.common.core.utils.MapstructUtils;
import org.ruoyi.common.core.utils.StreamUtils;
import org.ruoyi.common.core.utils.StringUtils;
import org.ruoyi.common.satoken.utils.LoginHelper;
import org.ruoyi.core.page.PageQuery;
import org.ruoyi.core.page.TableDataInfo;
import org.ruoyi.helper.DataBaseHelper;
import org.ruoyi.system.domain.*;
import org.ruoyi.system.domain.bo.SysUserBo;
import org.ruoyi.system.domain.vo.SysPostVo;
import org.ruoyi.system.domain.vo.SysRoleVo;
import org.ruoyi.system.domain.vo.SysUserVo;
import org.ruoyi.system.domain.vo.SysUserWithRightsVo;
import org.ruoyi.system.domain.vo.UserRightsStatisticsVo;
import org.ruoyi.system.mapper.*;
import org.ruoyi.system.service.ISysUserService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 用户 业务层处理
 *
 * @author Lion Li
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SysUserServiceImpl implements ISysUserService, UserService {

    private final SysUserMapper baseMapper;
    private final SysDeptMapper deptMapper;
    private final SysRoleMapper roleMapper;
    private final SysPostMapper postMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserPostMapper userPostMapper;
    private final TenantUserAiRightsMapper tenantUserAiRightsMapper;
    private final TenantUserAiRightsRecordMapper tenantUserAiRightsRecordMapper;
    private final TenantUserIdentifierMapper tenantUserIdentifierMapper;

    private static final Map<String, Object> BASE_VIP_PACKAGE = Map.of(
            "imageCount", 100,
            "videoCount", 5,
            "chatCount", 999999
    );

    private static final Map<String, Map<String, Object>> AI_VIP_PACKAGE_MAP = Map.of(
            "baseVip", BASE_VIP_PACKAGE
    );

    private static final String BASE_VIP = "baseVip";


    @Override
    public TableDataInfo<SysUserVo> selectPageUserList(SysUserBo user, PageQuery pageQuery) {
        Page<SysUserVo> page = baseMapper.selectPageUserList(pageQuery.build(), this.buildQueryWrapper(user));
        return TableDataInfo.build(page);
    }

    /**
     * 根据条件分页查询用户列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    public List<SysUserVo> selectUserList(SysUserBo user) {
        return baseMapper.selectUserList(this.buildQueryWrapper(user));
    }

    private Wrapper<SysUser> buildQueryWrapper(SysUserBo user) {
        Map<String, Object> params = user.getParams();
        QueryWrapper<SysUser> wrapper = Wrappers.query();
        wrapper.eq("u.del_flag", UserConstants.USER_NORMAL)
                .eq(ObjectUtil.isNotNull(user.getUserId()), "u.user_id", user.getUserId())
                .eq(ObjectUtil.isNotNull(user.getUserGrade()), "u.user_grade", user.getUserGrade())
                .like(StringUtils.isNotBlank(user.getUserName()), "u.user_name", user.getUserName())
                .eq(StringUtils.isNotBlank(user.getStatus()), "u.status", user.getStatus())
                .like(StringUtils.isNotBlank(user.getPhonenumber()), "u.phonenumber", user.getPhonenumber())
                .between(params.get("beginTime") != null && params.get("endTime") != null,
                        "u.create_time", params.get("beginTime"), params.get("endTime"))
                .and(ObjectUtil.isNotNull(user.getDeptId()), w -> {
                    List<SysDept> deptList = deptMapper.selectList(new LambdaQueryWrapper<SysDept>()
                            .select(SysDept::getDeptId)
                            .apply(DataBaseHelper.findInSet(user.getDeptId(), "ancestors")));
                    List<Long> ids = StreamUtils.toList(deptList, SysDept::getDeptId);
                    ids.add(user.getDeptId());
                    w.in("u.dept_id", ids);
                });
        return wrapper;
    }

    /**
     * 根据条件分页查询已分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    public TableDataInfo<SysUserVo> selectAllocatedList(SysUserBo user, PageQuery pageQuery) {
        QueryWrapper<SysUser> wrapper = Wrappers.query();
        wrapper.eq("u.del_flag", UserConstants.USER_NORMAL)
                .eq(ObjectUtil.isNotNull(user.getRoleId()), "r.role_id", user.getRoleId())
                .like(StringUtils.isNotBlank(user.getUserName()), "u.user_name", user.getUserName())
                .eq(StringUtils.isNotBlank(user.getStatus()), "u.status", user.getStatus())
                .like(StringUtils.isNotBlank(user.getPhonenumber()), "u.phonenumber", user.getPhonenumber());
        Page<SysUserVo> page = baseMapper.selectAllocatedList(pageQuery.build(), wrapper);
        return TableDataInfo.build(page);
    }

    /**
     * 根据条件分页查询未分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    @Override
    public TableDataInfo<SysUserVo> selectUnallocatedList(SysUserBo user, PageQuery pageQuery) {
        List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(user.getRoleId());
        QueryWrapper<SysUser> wrapper = Wrappers.query();
        wrapper.eq("u.del_flag", UserConstants.USER_NORMAL)
                .and(w -> w.ne("r.role_id", user.getRoleId()).or().isNull("r.role_id"))
                .notIn(CollUtil.isNotEmpty(userIds), "u.user_id", userIds)
                .like(StringUtils.isNotBlank(user.getUserName()), "u.user_name", user.getUserName())
                .like(StringUtils.isNotBlank(user.getPhonenumber()), "u.phonenumber", user.getPhonenumber());
        Page<SysUserVo> page = baseMapper.selectUnallocatedList(pageQuery.build(), wrapper);
        return TableDataInfo.build(page);
    }

    /**
     * 通过用户名查询用户
     *
     * @param userName 用户名
     * @return 用户对象信息
     */
    @Override
    public SysUserVo selectUserByUserName(String userName) {
        return baseMapper.selectUserByUserName(userName);
    }

    /**
     * 通过OpenId查询用户
     *
     * @param openId 用户名
     * @return 用户对象信息
     */
    @Override
    public SysUserVo selectUserByOpenId(String openId) {
        return baseMapper.selectUserByOpenId(openId);
    }


    /**
     * 通过手机号查询用户
     *
     * @param phonenumber 手机号
     * @return 用户对象信息
     */
    @Override
    public SysUserVo selectUserByPhonenumber(String phonenumber) {
        return baseMapper.selectUserByPhonenumber(phonenumber);
    }

    /**
     * 通过用户ID查询用户
     *
     * @param userId 用户ID
     * @return 用户对象信息
     */
    @Override
    public SysUserVo selectUserById(Long userId) {
        return baseMapper.selectUserById(userId);
    }

    /**
     * 查询用户所属角色组
     *
     * @param userName 用户名
     * @return 结果
     */
    @Override
    public String selectUserRoleGroup(String userName) {
        List<SysRoleVo> list = roleMapper.selectRolesByUserName(userName);
        if (CollUtil.isEmpty(list)) {
            return StringUtils.EMPTY;
        }
        return StreamUtils.join(list, SysRoleVo::getRoleName);
    }

    /**
     * 查询用户所属岗位组
     *
     * @param userName 用户名
     * @return 结果
     */
    @Override
    public String selectUserPostGroup(String userName) {
        List<SysPostVo> list = postMapper.selectPostsByUserName(userName);
        if (CollUtil.isEmpty(list)) {
            return StringUtils.EMPTY;
        }
        return StreamUtils.join(list, SysPostVo::getPostName);
    }

    /**
     * 校验用户名称是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public boolean checkUserNameUnique(SysUserBo user) {
        boolean exist = baseMapper.exists(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserName, user.getUserName())
                .ne(ObjectUtil.isNotNull(user.getUserId()), SysUser::getUserId, user.getUserId()));
        return !exist;
    }

    /**
     * 校验手机号码是否唯一
     *
     * @param user 用户信息
     */
    @Override
    public boolean checkPhoneUnique(SysUserBo user) {
        boolean exist = baseMapper.exists(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhonenumber, user.getPhonenumber())
                .ne(ObjectUtil.isNotNull(user.getUserId()), SysUser::getUserId, user.getUserId()));
        return !exist;
    }

    /**
     * 校验email是否唯一
     *
     * @param user 用户信息
     */
    @Override
    public boolean checkEmailUnique(SysUserBo user) {
        boolean exist = baseMapper.exists(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, user.getEmail())
                .ne(ObjectUtil.isNotNull(user.getUserId()), SysUser::getUserId, user.getUserId()));
        return !exist;
    }

    /**
     * 校验用户是否允许操作
     *
     * @param userId 用户ID
     */
    @Override
    public void checkUserAllowed(Long userId) {
        if (ObjectUtil.isNotNull(userId) && LoginHelper.isSuperAdmin(userId)) {
            throw new ServiceException("不允许操作超级管理员用户");
        }
    }

    /**
     * 校验用户是否有数据权限
     *
     * @param userId 用户id
     */
    @Override
    public void checkUserDataScope(Long userId) {
        if (ObjectUtil.isNull(userId)) {
            return;
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        if (ObjectUtil.isNull(baseMapper.selectUserById(userId))) {
            throw new ServiceException("没有权限访问用户数据！");
        }
    }

    /**
     * 新增保存用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertUser(SysUserBo user) {
        SysUser sysUser = MapstructUtils.convert(user, SysUser.class);
        // 新增用户信息
        int rows = baseMapper.insert(sysUser);
        user.setUserId(sysUser.getUserId());
        // 新增用户岗位关联
        insertUserPost(user, false);
        // 新增用户与角色管理
        insertUserRole(user, false);
        // 生成分享链接
        insertShareLink(user);
        if((user.getChatCount()== null || user.getChatCount() == 0) && (user.getImageCount() == null || user.getImageCount() == 0)){
            // 权益创建，但是记录不存表，因为数据都是0
            user.setImageCount(0);
            user.setChatCount(0);
            user.setVideoCount(0);
            insertUserRights(user, sysUser);
            return rows;
        }
        // 新增用户权益
        insertUserRights(user, sysUser);
        // 添加权益记录
        insertUserRightsRecord(user, sysUser);
        return rows;
    }

    private void insertShareLink(SysUserBo user) {
        String identifier = tenantUserIdentifierMapper.selectIdentifierByUserId(user.getUserId());
        if(StringUtils.isBlank(identifier)){
            // 添加数据
            TenantUserIdentifier tenantUserIdentifier = new TenantUserIdentifier();
            tenantUserIdentifier.setUserId(user.getUserId());
            tenantUserIdentifier.setIdentifier(IdUtil.fastSimpleUUID());
            tenantUserIdentifier.setType(1);
            tenantUserIdentifier.setCreateTime(new Date());
            tenantUserIdentifierMapper.insert(tenantUserIdentifier);
        }
    }

    private void insertUserRightsRecord(SysUserBo user, SysUser sysUser) {
        TenantUserAiRightsRecord tenantUserAiRightsRecord = new TenantUserAiRightsRecord();
        tenantUserAiRightsRecord.setUserId(sysUser.getUserId());
        tenantUserAiRightsRecord.setCreateTime(new Date());
        // 账号权益下发
        tenantUserAiRightsRecord.setType(1);
        tenantUserAiRightsRecord.setAddChatCount(user.getChatCount());
        tenantUserAiRightsRecord.setAddImageCount(user.getImageCount());
        tenantUserAiRightsRecord.setAddVideoCount(user.getVideoCount() == null ? 0 : user.getVideoCount());
        tenantUserAiRightsRecordMapper.insert(tenantUserAiRightsRecord);
    }

    private void insertUserRights(SysUserBo user, SysUser sysUser) {
        TenantUserAiRights tenantUserAiRights = new TenantUserAiRights();
        tenantUserAiRights.setUserId(sysUser.getUserId());
        tenantUserAiRights.setChatRights(user.getChatCount());
        tenantUserAiRights.setImgRights(user.getImageCount());
        tenantUserAiRights.setVideoRights(user.getVideoCount() == null ? 0 : user.getVideoCount());
        tenantUserAiRights.setTotalChatCount(user.getChatCount());
        tenantUserAiRights.setTotalImgCount(user.getImageCount());
        tenantUserAiRights.setTotalVideoCount(user.getVideoCount() == null ? 0 : user.getVideoCount());
        tenantUserAiRights.setAlreadyUseChatCount(0);
        tenantUserAiRights.setAlreadyUseImgCount(0);
        tenantUserAiRights.setAlreadyUseVideoCount(0);
        tenantUserAiRights.setCreateTime(new Date());
        tenantUserAiRights.setUpdateTime(new Date());
        // 用户权益
        tenantUserAiRightsMapper.insert(tenantUserAiRights);
    }

    /**
     * 注册用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public SysUser registerUser(SysUserBo user, String tenantId) {
        user.setCreateBy(user.getUserId());
        user.setUpdateBy(user.getUserId());
        SysUser sysUser = MapstructUtils.convert(user, SysUser.class);
        if (sysUser != null) {
            sysUser.setTenantId(tenantId);
        }
        baseMapper.insert(sysUser);
        return sysUser;
    }

    /**
     * 修改保存用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateUser(SysUserBo user) {
        // 新增用户与角色管理
        insertUserRole(user, true);
        // 新增用户与岗位管理
        insertUserPost(user, true);
        // 更新知识库角色信息
        SysUser sysUser = MapstructUtils.convert(user, SysUser.class);
        // 防止错误更新后导致的数据误删除
        int flag = baseMapper.updateById(sysUser);
        if (flag < 1) {
            throw new ServiceException("修改用户" + user.getUserName() + "信息失败");
        }
        return flag;
    }

    /**
     * 小程序 - 修改用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public SysUserVo updateXcxUser(SysUserBo user) {
        baseMapper.updateXcxUser(user);
        return baseMapper.selectUserByOpenId(user.getOpenId());
    }

    /**
     * 用户授权角色
     *
     * @param userId  用户ID
     * @param roleIds 角色组
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void insertUserAuth(Long userId, Long[] roleIds) {
        insertUserRole(userId, roleIds, true);
    }

    /**
     * 修改用户状态
     *
     * @param userId 用户ID
     * @param status 帐号状态
     * @return 结果
     */
    @Override
    public int updateUserStatus(Long userId, String status) {
        return baseMapper.update(null,
                new LambdaUpdateWrapper<SysUser>()
                        .set(SysUser::getStatus, status)
                        .eq(SysUser::getUserId, userId));
    }

    /**
     * 修改用户基本信息
     *
     * @param user 用户信息
     * @return 结果
     */
    @Override
    public int updateUserProfile(SysUserBo user) {
        return baseMapper.update(null,
                new LambdaUpdateWrapper<SysUser>()
                        .set(ObjectUtil.isNotNull(user.getNickName()), SysUser::getNickName, user.getNickName())
                        .set(SysUser::getPhonenumber, user.getPhonenumber())
                        .set(SysUser::getEmail, user.getEmail())
                        .set(SysUser::getSex, user.getSex())
                        .eq(SysUser::getUserId, user.getUserId()));
    }

    /**
     * 修改用户头像
     *
     * @param userId 用户ID
     * @param avatar 头像地址
     * @return 结果
     */
    @Override
    public boolean updateUserAvatar(Long userId, String avatar) {
        return baseMapper.update(null,
                new LambdaUpdateWrapper<SysUser>()
                        .set(SysUser::getAvatar, avatar)
                        .eq(SysUser::getUserId, userId)) > 0;
    }

    @Override
    public boolean updateUserName(Long userId, String nickName) {
        return baseMapper.update(null,
                new LambdaUpdateWrapper<SysUser>()
                        .set(SysUser::getNickName, nickName)
                        .eq(SysUser::getUserId, userId)) > 0;
    }

    /**
     * 重置用户密码
     *
     * @param userId   用户ID
     * @param password 密码
     * @return 结果
     */
    @Override
    public int resetUserPwd(Long userId, String password) {
        return baseMapper.update(null,
                new LambdaUpdateWrapper<SysUser>()
                        .set(SysUser::getPassword, password)
                        .eq(SysUser::getUserId, userId));
    }


    /**
     * 新增用户角色信息
     *
     * @param user  用户对象
     * @param clear 清除已存在的关联数据
     */
    private void insertUserRole(SysUserBo user, boolean clear) {
        this.insertUserRole(user.getUserId(), user.getRoleIds(), clear);
    }

    /**
     * 新增用户岗位信息
     *
     * @param user  用户对象
     * @param clear 清除已存在的关联数据
     */
    private void insertUserPost(SysUserBo user, boolean clear) {
        Long[] posts = user.getPostIds();
        // 修复：用户原本绑定了岗位,若想要取消所有的岗位,没有进行逻辑实现
        // 原因：当用户取消所有岗位的时候, 传入的posts是空的,所以不进行操作
        // 解决：先进行清空,后再进行处理逻辑
        if (clear) {
            // 删除用户与岗位关联
            userPostMapper.delete(new LambdaQueryWrapper<SysUserPost>().eq(SysUserPost::getUserId, user.getUserId()));
        }
        if (ArrayUtil.isNotEmpty(posts)) {
            // 新增用户与岗位管理
            List<SysUserPost> list = StreamUtils.toList(List.of(posts), postId -> {
                SysUserPost up = new SysUserPost();
                up.setUserId(user.getUserId());
                up.setPostId(postId);
                return up;
            });
            userPostMapper.insertBatch(list);
        }
    }

    /**
     * 新增用户角色信息
     *
     * @param userId  用户ID
     * @param roleIds 角色组
     * @param clear   清除已存在的关联数据
     */
    private void insertUserRole(Long userId, Long[] roleIds, boolean clear) {
        // 修复：用户原本绑定了角色,若想要取消所有的角色,没有进行逻辑实现
        // 原因：当用户取消所有角色的时候, 传入的roleIds是空的,所以不进行操作
        // 解决：先进行清空,后再进行处理逻辑
        if (clear) {
            // 删除用户与角色关联
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        }
        if (ArrayUtil.isNotEmpty(roleIds)) {
            // 判断是否具有此角色的操作权限
            List<SysRoleVo> roles = roleMapper.selectRoleList(new LambdaQueryWrapper<>());
            if (CollUtil.isEmpty(roles)) {
                throw new ServiceException("没有权限访问角色的数据");
            }
            List<Long> roleList = StreamUtils.toList(roles, SysRoleVo::getRoleId);
            if (!LoginHelper.isSuperAdmin(userId)) {
                roleList.remove(UserConstants.SUPER_ADMIN_ID);
            }
            List<Long> canDoRoleList = StreamUtils.filter(List.of(roleIds), roleList::contains);
            if (CollUtil.isEmpty(canDoRoleList)) {
                throw new ServiceException("没有权限访问角色的数据");
            }
            // 新增用户与角色管理
            List<SysUserRole> list = StreamUtils.toList(canDoRoleList, roleId -> {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                return ur;
            });
            userRoleMapper.insertBatch(list);
        }
    }

    /**
     * 通过用户ID删除用户
     *
     * @param userId 用户ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteUserById(Long userId) {
        // 删除用户与角色关联
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        // 删除用户与岗位表
        userPostMapper.delete(new LambdaQueryWrapper<SysUserPost>().eq(SysUserPost::getUserId, userId));
        // 防止更新失败导致的数据删除
        int flag = baseMapper.deleteById(userId);
        if (flag < 1) {
            throw new ServiceException("删除用户失败!");
        }
        return flag;
    }

    /**
     * 批量删除用户信息
     *
     * @param userIds 需要删除的用户ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteUserByIds(Long[] userIds) {
        for (Long userId : userIds) {
            checkUserAllowed(userId);
            checkUserDataScope(userId);
        }
        List<Long> ids = List.of(userIds);
        // 删除用户与角色关联
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, ids));
        // 删除用户与岗位表
        userPostMapper.delete(new LambdaQueryWrapper<SysUserPost>().in(SysUserPost::getUserId, ids));
        // 防止更新失败导致的数据删除
        int flag = baseMapper.deleteBatchIds(ids);
        if (flag < 1) {
            throw new ServiceException("删除用户失败!");
        }
        return flag;
    }

    @Cacheable(cacheNames = CacheNames.SYS_USER_NAME, key = "#userId")
    @Override
    public String selectUserNameById(Long userId) {
        SysUser sysUser = baseMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getUserName).eq(SysUser::getUserId, userId));
        return ObjectUtil.isNull(sysUser) ? null : sysUser.getUserName();
    }

    @Override
    public String selectUserByName(String userName) {
        SysUser sysUser = baseMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserName, userName));
        return ObjectUtil.isNull(sysUser) ? null : sysUser.getUserBalance().toString();
    }

    @Override
    public String selectRegisterIpByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser sysUser = baseMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getRegisterIp)
                .eq(SysUser::getUserId, userId)
                .last("limit 1"));
        return ObjectUtil.isNull(sysUser) ? null : sysUser.getRegisterIp();
    }

    @Override
    public boolean fillRegisterIpLocationIfAbsent(Long userId, String registerIp, String province, String city, String district) {
        if (userId == null || StringUtils.isBlank(registerIp)) {
            return false;
        }
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .set(SysUser::getRegisterIp, registerIp)
                .set(StringUtils.isNotBlank(province), SysUser::getProvince, province)
                .set(StringUtils.isNotBlank(city), SysUser::getCity, city)
                .set(StringUtils.isNotBlank(district), SysUser::getDistrict, district)
                .eq(SysUser::getUserId, userId)
                .and(w -> w.isNull(SysUser::getRegisterIp).or().eq(SysUser::getRegisterIp, "")));
        return updated > 0;
    }

    /**
     * 分页查询用户及其权益信息
     *
     * @param pageQuery 分页参数
     * @param phonenumber 手机号（可选）
     * @param userName 账户名称（可选）
     * @return 用户及权益信息分页列表
     */
    @Override
    public TableDataInfo<SysUserWithRightsVo> selectPageUserListWithRights(PageQuery pageQuery, String phonenumber, String userName) {
        Page<SysUserWithRightsVo> page = baseMapper.selectPageUserListWithRights(pageQuery.build(), phonenumber, userName);
        return TableDataInfo.build(page);
    }

    /**
     * 查询用户及权益统计信息
     * 包括：用户总数、所有用户图片权益总数（total_img_count总和）、对话权益总数（total_chat_count总和）
     *
     * @return 统计结果
     */
    @Override
    public UserRightsStatisticsVo selectUserRightsStatistics() {
        UserRightsStatisticsVo statisticsVo = new UserRightsStatisticsVo();

        // 查询用户总数
        Long userCount = baseMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getDelFlag, UserConstants.USER_NORMAL));
        statisticsVo.setTotalUserCount(userCount);

        // 查询所有用户权益中 total_img_count 和 total_chat_count 的总和
        QueryWrapper<TenantUserAiRights> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("IFNULL(SUM(total_img_count), 0) as totalImgCountSum",
                "IFNULL(SUM(total_chat_count), 0) as totalChatCountSum");
        java.util.Map<String, Object> resultMap = tenantUserAiRightsMapper.selectMaps(queryWrapper).stream().findFirst().orElse(null);

        if (resultMap != null) {
            Object imgCountSum = resultMap.get("totalImgCountSum");
            Object chatCountSum = resultMap.get("totalChatCountSum");
            statisticsVo.setTotalImgCountSum(imgCountSum != null ? ((Number) imgCountSum).longValue() : 0L);
            statisticsVo.setTotalChatCountSum(chatCountSum != null ? ((Number) chatCountSum).longValue() : 0L);
        } else {
            statisticsVo.setTotalImgCountSum(0L);
            statisticsVo.setTotalChatCountSum(0L);
        }

        return statisticsVo;
    }

    /**
     * 为用户添加权益（图片和对话次数）
     *
     * @param userId        用户ID
     * @param addImageCount 添加的图片次数
     * @param addChatCount  添加的对话次数
     * @return 是否操作成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addUserRights(Long userId, Integer addImageCount, Integer addChatCount) {
        // 1. 更新 tenant_user_ai_rights 表
        TenantUserAiRights existingRights = tenantUserAiRightsMapper.selectOne(
                new LambdaQueryWrapper<TenantUserAiRights>().eq(TenantUserAiRights::getUserId, userId));
        if (existingRights == null) {
            throw new ServiceException("用户权益记录不存在，用户ID: " + userId);
        }

        // 更新图片权益和对话权益
        LambdaUpdateWrapper<TenantUserAiRights> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(TenantUserAiRights::getUserId, userId)
                .set(TenantUserAiRights::getImgRights, existingRights.getImgRights() + (addImageCount != null ? addImageCount : 0))
                .set(TenantUserAiRights::getTotalImgCount, existingRights.getTotalImgCount() + (addImageCount != null ? addImageCount : 0))
                .set(TenantUserAiRights::getChatRights, existingRights.getChatRights() + (addChatCount != null ? addChatCount : 0))
                .set(TenantUserAiRights::getTotalChatCount, existingRights.getTotalChatCount() + (addChatCount != null ? addChatCount : 0))
                .set(TenantUserAiRights::getUpdateTime, new Date());
        tenantUserAiRightsMapper.update(null, updateWrapper);

        // 2. 在 tenant_user_ai_rights_record 表添加两条记录
        Date now = new Date();
        
        // 2.1 添加图片权益记录（type=3 权益充值）
        if (addImageCount != null && addImageCount > 0) {
            TenantUserAiRightsRecord imageRecord = new TenantUserAiRightsRecord();
            imageRecord.setUserId(userId);
            imageRecord.setType(3);
            imageRecord.setAddImageCount(addImageCount);
            imageRecord.setCreateTime(now);
            tenantUserAiRightsRecordMapper.insert(imageRecord);
        }

        // 2.2 添加对话权益记录（type=3 权益充值）
        if (addChatCount != null && addChatCount > 0) {
            TenantUserAiRightsRecord chatRecord = new TenantUserAiRightsRecord();
            chatRecord.setUserId(userId);
            chatRecord.setType(3);
            chatRecord.setAddChatCount(addChatCount);
            chatRecord.setCreateTime(now);
            tenantUserAiRightsRecordMapper.insert(chatRecord);
        }

        return true;
    }

    /**
     * 绑定/换绑用户手机号
     *
     * @param userId      用户ID
     * @param phonenumber 手机号
     * @return 是否操作成功
     */
    @Override
    public boolean bindUserPhone(Long userId, String phonenumber) {
        if (userId == null || StringUtils.isBlank(phonenumber)) {
            return false;
        }
        int updated = baseMapper.update(null,
                new LambdaUpdateWrapper<SysUser>()
                        .set(SysUser::getPhonenumber, phonenumber)
                        .eq(SysUser::getUserId, userId));
        return updated > 0;
    }

    @Override
    public List<SysUserVo> selectUserListByIdList(List<Long> userIdList) {
        if (CollUtil.isEmpty(userIdList)) {
            return Collections.emptyList();
        }
        return baseMapper.selectUserListByIdList(userIdList);
    }
}
