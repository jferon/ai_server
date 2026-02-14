package org.ruoyi.system.service;

import org.ruoyi.core.page.PageQuery;
import org.ruoyi.core.page.TableDataInfo;
import org.ruoyi.system.domain.SysUser;
import org.ruoyi.system.domain.bo.SysUserBo;
import org.ruoyi.system.domain.vo.SysUserVo;
import org.ruoyi.system.domain.vo.SysUserWithRightsVo;
import org.ruoyi.system.domain.vo.UserRightsStatisticsVo;

import java.util.List;

/**
 * 用户 业务层
 *
 * @author Lion Li
 */
public interface ISysUserService {


    TableDataInfo<SysUserVo> selectPageUserList(SysUserBo user, PageQuery pageQuery);

    /**
     * 根据条件分页查询用户列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    List<SysUserVo> selectUserList(SysUserBo user);

    /**
     * 根据条件分页查询已分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    TableDataInfo<SysUserVo> selectAllocatedList(SysUserBo user, PageQuery pageQuery);

    /**
     * 根据条件分页查询未分配用户角色列表
     *
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    TableDataInfo<SysUserVo> selectUnallocatedList(SysUserBo user, PageQuery pageQuery);

    /**
     * 通过用户名查询用户
     *
     * @param userName 用户名
     * @return 用户对象信息
     */
    SysUserVo selectUserByUserName(String userName);

    /**
     * 通过OpenId查询用户
     *
     * @Date 2023/5/18
     * @param openId
     * @return SysUserVo
     **/
    SysUserVo selectUserByOpenId(String openId);

    /**
     * 通过手机号查询用户
     *
     * @param phonenumber 手机号
     * @return 用户对象信息
     */
    SysUserVo selectUserByPhonenumber(String phonenumber);

    /**
     * 通过用户ID查询用户
     *
     * @param userId 用户ID
     * @return 用户对象信息
     */
    SysUserVo selectUserById(Long userId);

    /**
     * 根据用户ID查询用户所属角色组
     *
     * @param userName 用户名
     * @return 结果
     */
    String selectUserRoleGroup(String userName);

    /**
     * 根据用户ID查询用户所属岗位组
     *
     * @param userName 用户名
     * @return 结果
     */
    String selectUserPostGroup(String userName);

    /**
     * 校验用户名称是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    boolean checkUserNameUnique(SysUserBo user);

    /**
     * 校验手机号码是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    boolean checkPhoneUnique(SysUserBo user);

    /**
     * 校验email是否唯一
     *
     * @param user 用户信息
     * @return 结果
     */
    boolean checkEmailUnique(SysUserBo user);

    /**
     * 校验用户是否允许操作
     *
     * @param userId 用户ID
     */
    void checkUserAllowed(Long userId);

    /**
     * 校验用户是否有数据权限
     *
     * @param userId 用户id
     */
    void checkUserDataScope(Long userId);

    /**
     * 新增用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    int insertUser(SysUserBo user);

    /**
     * 注册用户信息
     *
     * @Date 2023/5/18
     * @param user
     * @param tenantId
     * @return SysUser
     **/
    SysUser registerUser(SysUserBo user, String tenantId);

    /**
     * 修改用户信息
     *
     * @param user 用户信息
     * @return 结果
     */
    int updateUser(SysUserBo user);

    /**
     * 小程序 - 修改用户信息
     *
     * @param user 用户信息
     *
     */
    SysUserVo updateXcxUser(SysUserBo user);

    /**
     * 用户授权角色
     *
     * @param userId  用户ID
     * @param roleIds 角色组
     */
    void insertUserAuth(Long userId, Long[] roleIds);

    /**
     * 修改用户状态
     *
     * @param userId 用户ID
     * @param status 帐号状态
     * @return 结果
     */
    int updateUserStatus(Long userId, String status);

    /**
     * 修改用户基本信息
     *
     * @param user 用户信息
     * @return 结果
     */
    int updateUserProfile(SysUserBo user);

    /**
     * 修改用户头像
     *
     * @param userId 用户ID
     * @param avatar 头像地址
     * @return 结果
     */
    boolean updateUserAvatar(Long userId, String avatar);

    boolean updateUserName(Long userId, String nickName);

    /**
     * 重置用户密码
     *
     * @param userId   用户ID
     * @param password 密码
     * @return 结果
     */

    int resetUserPwd(Long userId, String password);



    /**
     * 通过用户ID删除用户
     *
     * @param userId 用户ID
     * @return 结果
     */
    int deleteUserById(Long userId);

    /**
     * 批量删除用户信息
     *
     * @param userIds 需要删除的用户ID
     * @return 结果
     */
    int deleteUserByIds(Long[] userIds);

    /**
     * 查询用户注册IP（仅返回 register_ip 字段）
     *
     * @param userId 用户ID
     * @return registerIp
     */
    String selectRegisterIpByUserId(Long userId);

    /**
     * 若 register_ip 为空，则回填 register_ip 及省市区信息
     *
     * @param userId 用户ID
     * @param registerIp 注册IP
     * @param province 省
     * @param city 市
     * @param district 区/县
     * @return true-更新成功(发生更新) false-未更新(已存在或条件不满足)
     */
    boolean fillRegisterIpLocationIfAbsent(Long userId, String registerIp, String province, String city, String district);

    /**
     * 分页查询用户及其权益信息
     *
     * @param pageQuery 分页参数
     * @param phonenumber 手机号（可选）
     * @param userName 账户名称（可选）
     * @return 用户及权益信息分页列表
     */
    TableDataInfo<SysUserWithRightsVo> selectPageUserListWithRights(PageQuery pageQuery, String phonenumber, String userName);

    /**
     * 查询用户及权益统计信息
     * 包括：用户总数、所有用户图片权益总数（total_img_count总和）、对话权益总数（total_chat_count总和）
     *
     * @return 统计结果
     */
    UserRightsStatisticsVo selectUserRightsStatistics();

    /**
     * 为用户添加权益（图片和对话次数）
     *
     * @param userId        用户ID
     * @param addImageCount 添加的图片次数
     * @param addChatCount  添加的对话次数
     * @return 是否操作成功
     */
    boolean addUserRights(Long userId, Integer addImageCount, Integer addChatCount);

    /**
     * 绑定/换绑用户手机号
     *
     * @param userId      用户ID
     * @param phonenumber 手机号
     * @return 是否操作成功
     */
    boolean bindUserPhone(Long userId, String phonenumber);

    /**
     * 根据用户ID列表查询用户列表
     *
     * @param userIdList 用户ID列表
     * @return 用户列表
     */
    List<SysUserVo> selectUserListByIdList(List<Long> userIdList);
}
