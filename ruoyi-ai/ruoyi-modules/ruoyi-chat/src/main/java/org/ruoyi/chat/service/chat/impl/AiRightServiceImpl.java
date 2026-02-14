package org.ruoyi.chat.service.chat.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.ruoyi.chat.service.chat.IAiRightService;
import org.ruoyi.common.core.exception.ServiceException;
import org.ruoyi.system.domain.TenantUserAiRights;
import org.ruoyi.system.domain.TenantUserAiRightsRecord;
import org.ruoyi.system.domain.bo.TenantUserAiRightsBo;
import org.ruoyi.system.domain.bo.TenantUserAiRightsRecordBo;
import org.ruoyi.system.domain.request.AdjustRightsRequest;
import org.ruoyi.system.domain.vo.TenantUserAiRightsRecordVo;
import org.ruoyi.system.domain.vo.TenantUserAiRightsVo;
import org.ruoyi.system.mapper.TenantUserAiRightsMapper;
import org.ruoyi.system.mapper.TenantUserAiRightsRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * AI 权益服务实现
 */
@Service
@RequiredArgsConstructor
public class AiRightServiceImpl implements IAiRightService {

    private final TenantUserAiRightsMapper tenantUserAiRightsMapper;
    private final TenantUserAiRightsRecordMapper tenantUserAiRightsRecordMapper;

    @Override
    public TenantUserAiRightsVo queryByUserId(TenantUserAiRightsBo bo) {
        if (bo == null || bo.getUserId() == null) {
            return null;
        }
        TenantUserAiRights rights = tenantUserAiRightsMapper.selectOne(
            new QueryWrapper<TenantUserAiRights>()
                .eq(TenantUserAiRights.USER_ID, bo.getUserId())
                .last("limit 1")
        );
        if (rights == null) {
            return null;
        }
        TenantUserAiRightsVo vo = new TenantUserAiRightsVo();
        vo.setId(rights.getId());
        vo.setUserId(rights.getUserId());
        vo.setImgRights(rights.getImgRights());
        vo.setVideoRights(rights.getVideoRights());
        vo.setChatRights(rights.getChatRights());
        vo.setCreateTime(rights.getCreateTime());
        vo.setUpdateTime(rights.getUpdateTime());
        vo.setAlreadyUseImgCount(rights.getAlreadyUseImgCount());
        vo.setAlreadyUseVideoCount(rights.getAlreadyUseVideoCount());
        vo.setAlreadyUseChatCount(rights.getAlreadyUseChatCount());
        vo.setChatTotalCount(rights.getTotalChatCount());
        vo.setImgTotalCount(rights.getTotalImgCount());
        vo.setVideoTotalCount(rights.getTotalVideoCount());
        return vo;
    }

    @Override
    public List<TenantUserAiRightsRecordVo> queryRecordListByUserId(TenantUserAiRightsRecordBo bo) {
        if (bo == null || bo.getUserId() == null) {
            return List.of();
        }
        var queryWrapper = Wrappers.<TenantUserAiRightsRecord>lambdaQuery()
            .eq(TenantUserAiRightsRecord::getUserId, bo.getUserId());

        // 添加remark条件（对应promptType参数）
        if (bo.getRemark() != null && !bo.getRemark().isEmpty()) {
            queryWrapper.eq(TenantUserAiRightsRecord::getRemark, bo.getRemark());
        }

        queryWrapper.orderByDesc(TenantUserAiRightsRecord::getCreateTime);

        List<TenantUserAiRightsRecord> records = tenantUserAiRightsRecordMapper.selectList(queryWrapper);
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        return records.stream().map(r -> {
            TenantUserAiRightsRecordVo vo = new TenantUserAiRightsRecordVo();
            vo.setId(r.getId());
            vo.setUserId(r.getUserId());
            vo.setDeductRightsType(r.getDeductRightsType());
            vo.setCreateTime(r.getCreateTime());
            vo.setType(r.getType());
            vo.setAddImageCount(r.getAddImageCount());
            vo.setAddChatCount(r.getAddChatCount());
            vo.setAddVideoCount(r.getAddVideoCount());
            vo.setDeductCount(r.getDeductCount());
            vo.setRemark(r.getRemark());
            return vo;
        }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void deductImageRights(Long userId, int count, String workType) {
        if (userId == null) {
            throw new ServiceException("userId不能为空");
        }
        if (count <= 0) {
            throw new ServiceException("扣减次数必须大于0");
        }

        // 原子扣减：img_rights -= count, already_use_img_count += count，且保证 img_rights >= count
        LambdaUpdateWrapper<TenantUserAiRights> uw = Wrappers.lambdaUpdate();
        uw.eq(TenantUserAiRights::getUserId, userId)
            .ge(TenantUserAiRights::getImgRights, count)
            .setSql("img_rights = img_rights - " + count)
            .setSql("already_use_img_count = IFNULL(already_use_img_count, 0) + " + count);

        int updated = tenantUserAiRightsMapper.update(null, uw);
        if (updated <= 0) {
            throw new ServiceException("图片权益不足");
        }

        // 记录本次扣减（type=2：权益使用扣减；deductRightsType=2：图片）
        TenantUserAiRightsRecord record = new TenantUserAiRightsRecord();
        record.setUserId(userId);
        record.setCreateTime(new Date());
        record.setDeductRightsType(3);
        record.setType(2);
        record.setDeductCount(count);
        record.setRemark(workType);
        tenantUserAiRightsRecordMapper.insert(record);
    }

    @Override
    public boolean hasSufficientChatRights(Long userId, int requiredCount) {
        if (userId == null) {
            return false;
        }
        TenantUserAiRights rights = tenantUserAiRightsMapper.selectOne(
            new QueryWrapper<TenantUserAiRights>()
                .eq(TenantUserAiRights.USER_ID, userId)
                .last("limit 1")
        );
        // 判断权益是否存在且足够
        return rights != null
            && rights.getChatRights() != null
            && rights.getChatRights() >= requiredCount;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void deductChatRights(Long userId, int count, String remark, String content) {
        if (userId == null) {
            throw new ServiceException("userId不能为空");
        }
        if (count <= 0) {
            throw new ServiceException("扣减次数必须大于0");
        }

        // 原子扣减：chat_rights -= count, already_use_chat_count += count，且保证 chat_rights >= count
        LambdaUpdateWrapper<TenantUserAiRights> uw = Wrappers.lambdaUpdate();
        uw.eq(TenantUserAiRights::getUserId, userId)
            .ge(TenantUserAiRights::getChatRights, count)
            .setSql("chat_rights = chat_rights - " + count)
            .setSql("already_use_chat_count = IFNULL(already_use_chat_count, 0) + " + count);

        int updated = tenantUserAiRightsMapper.update(null, uw);
        if (updated <= 0) {
            throw new ServiceException("对话权益不足");
        }

        // 记录本次扣减（type=2：权益使用扣减；deductRightsType=1：对话）
        TenantUserAiRightsRecord record = new TenantUserAiRightsRecord();
        record.setUserId(userId);
        record.setCreateTime(new Date());
        record.setDeductRightsType(1); // 1表示对话扣减类型
        record.setType(2); // 2表示权益使用扣减
        record.setDeductCount(count);
        record.setRemark(remark);
        record.setChatContent(content);
        tenantUserAiRightsRecordMapper.insert(record);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deductChatRightsFlexible(Long userId, int count, String remark, String content) {
        if (userId == null) {
            return 0;
        }
        if (count <= 0) {
            return 0;
        }

        // 先查询当前用户的对话权益剩余次数
        TenantUserAiRights rights = tenantUserAiRightsMapper.selectOne(
            new QueryWrapper<TenantUserAiRights>()
                .eq(TenantUserAiRights.USER_ID, userId)
                .last("limit 1")
        );

        if (rights == null || rights.getChatRights() == null || rights.getChatRights() <= 0) {
            // 没有权益记录或权益已耗尽，无需扣减
            return 0;
        }

        int currentRights = rights.getChatRights();
        // 计算实际扣减次数：如果剩余次数不足，则扣减全部剩余
        int actualDeduct = Math.min(count, currentRights);

        // 执行扣减
        LambdaUpdateWrapper<TenantUserAiRights> uw = Wrappers.lambdaUpdate();
        uw.eq(TenantUserAiRights::getUserId, userId)
            .setSql("chat_rights = chat_rights - " + actualDeduct)
            .setSql("already_use_chat_count = IFNULL(already_use_chat_count, 0) + " + actualDeduct);

        int updated = tenantUserAiRightsMapper.update(null, uw);
        if (updated <= 0) {
            return 0;
        }

        // 记录本次扣减（type=2：权益使用扣减；deductRightsType=1：对话扣减类型）
        TenantUserAiRightsRecord record = new TenantUserAiRightsRecord();
        record.setUserId(userId);
        record.setCreateTime(new Date());
        record.setDeductRightsType(1); // 1表示对话扣减类型
        record.setType(2); // 2表示权益使用扣减
        record.setDeductCount(actualDeduct);
        record.setRemark(remark);
        record.setChatContent(content);
        tenantUserAiRightsRecordMapper.insert(record);

        return actualDeduct;
    }

    @Override
    public List<TenantUserAiRightsRecordVo> queryRightsUsageRecord(TenantUserAiRightsRecordBo bo) {
        if (bo == null || bo.getUserId() == null) {
            return List.of();
        }

        var queryWrapper = Wrappers.<TenantUserAiRightsRecord>lambdaQuery()
            .eq(TenantUserAiRightsRecord::getUserId, bo.getUserId());

        // 添加type条件
        if (bo.getType() != null) {
            queryWrapper.eq(TenantUserAiRightsRecord::getType, bo.getType());
        }

        // 根据addCountType添加查询条件
        if (bo.getAddCountType() != null) {
            if (bo.getAddCountType() == 1) {
                // 查询add_chat_count不为空的数据
                queryWrapper.isNotNull(TenantUserAiRightsRecord::getAddChatCount);
            } else if (bo.getAddCountType() == 3) {
                // 查询add_image_count不为空的数据
                queryWrapper.isNotNull(TenantUserAiRightsRecord::getAddImageCount);
            }
        }

        queryWrapper.orderByDesc(TenantUserAiRightsRecord::getCreateTime);

        List<TenantUserAiRightsRecord> records = tenantUserAiRightsRecordMapper.selectList(queryWrapper);
        if (records == null || records.isEmpty()) {
            return List.of();
        }

        return records.stream().map(r -> {
            TenantUserAiRightsRecordVo vo = new TenantUserAiRightsRecordVo();
            vo.setId(r.getId());
            vo.setUserId(r.getUserId());
            vo.setDeductRightsType(r.getDeductRightsType());
            vo.setCreateTime(r.getCreateTime());
            vo.setType(r.getType());
            vo.setAddImageCount(r.getAddImageCount());
            vo.setAddChatCount(r.getAddChatCount());
            vo.setAddVideoCount(r.getAddVideoCount());
            vo.setDeductCount(r.getDeductCount());
            vo.setRemark(r.getRemark());
            return vo;
        }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void adjustRights(AdjustRightsRequest request) {
        if (StringUtils.isBlank(request.getUserId())) {
            throw new ServiceException("userId不能为空");
        }
        if (request.getType() == null || (request.getType() != 1 && request.getType() != 2)) {
            throw new ServiceException("type必须为1（添加）或2（减少）");
        }

        String userId = request.getUserId();
        Integer imgRightsCount = request.getImgRightsCount();
        Integer chatRightsCount = request.getChatRightsCount();
        Integer type = request.getType();

        // 检查用户权益记录是否存在
        TenantUserAiRights rights = tenantUserAiRightsMapper.selectOne(
            new QueryWrapper<TenantUserAiRights>()
                .eq(TenantUserAiRights.USER_ID, Long.valueOf(userId))
                .last("limit 1")
        );
        if (rights == null) {
            throw new ServiceException("用户权益记录不存在");
        }

        // 处理图片权益
        if (imgRightsCount != null && imgRightsCount > 0) {
            adjustSingleRight(Long.valueOf(userId), imgRightsCount, type, 3, "img_rights", "total_img_count");
        }

        // 处理对话权益
        if (chatRightsCount != null && chatRightsCount > 0) {
            adjustSingleRight(Long.valueOf(userId), chatRightsCount, type, 1, "chat_rights", "total_chat_count");
        }
    }


    /**
     * 调整单个权益（图片或对话）
     *
     * @param userId         用户ID
     * @param count          权益数量
     * @param type           操作类型（1：增加，2：减少）
     * @param deductType     扣减类型（用于记录日志）
     * @param rightField     权益字段名（如 img_rights）
     * @param totalField     总权益字段名（如 total_img_count）
     */
    private void adjustSingleRight(Long userId, Integer count, Integer type, Integer deductType,
                                   String rightField, String totalField) {
        LambdaUpdateWrapper<TenantUserAiRights> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(TenantUserAiRights::getUserId, userId);

        if (type == 1) {
            // 增加权益
            updateWrapper.setSql(rightField + " = IFNULL(" + rightField + ", 0) + " + count)
                    .setSql(totalField + " = IFNULL(" + totalField + ", 0) + " + count);

            // 插入权益充值记录
            insertRecord(userId, 3, null, count, deductType, null);
        } else {
            // 减少权益
            updateWrapper.setSql(rightField + " = GREATEST(IFNULL(" + rightField + ", 0) - " + count + ", 0)")
                    .setSql(totalField + " = GREATEST(IFNULL(" + totalField + ", 0) - " + count + ", 0)");

            // 插入权益减少记录
            insertRecord(userId, 4, count, null, deductType, null);
        }

        tenantUserAiRightsMapper.update(null, updateWrapper);
    }

    /**
     * 插入权益变更记录
     *
     * @param userId         用户ID
     * @param recordType     记录类型（3：充值，4：减少）
     * @param deductCount    扣减数量（减少时使用）
     * @param addCount       增加数量（充值时使用）
     * @param deductType     扣减类型（用于区分图片/对话）
     * @param remark         备注信息
     */
    private void insertRecord(Long userId, Integer recordType, Integer deductCount, Integer addCount,
                              Integer deductType, String remark) {
        TenantUserAiRightsRecord record = new TenantUserAiRightsRecord();
        record.setUserId(userId);
        record.setCreateTime(new Date());
        record.setType(recordType);
        record.setDeductRightsType(deductType);
        record.setDeductCount(deductCount);
        record.setAddImageCount(addCount != null && deductType == 3 ? addCount : null);
        record.setAddChatCount(addCount != null && deductType == 1 ? addCount : null);
        record.setRemark(remark);
        tenantUserAiRightsRecordMapper.insert(record);
    }
}

