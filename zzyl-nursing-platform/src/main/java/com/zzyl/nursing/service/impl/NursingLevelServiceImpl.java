package com.zzyl.nursing.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.exception.ServiceException;
import com.zzyl.nursing.domain.NursingLevel;
import com.zzyl.nursing.domain.NursingPlan;
import com.zzyl.nursing.mapper.NursingLevelMapper;
import com.zzyl.nursing.mapper.NursingPlanMapper;
import com.zzyl.nursing.service.INursingLevelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * 护理等级业务层处理
 *
 * @author zyc
 */
@Service
public class NursingLevelServiceImpl extends ServiceImpl<NursingLevelMapper, NursingLevel> implements INursingLevelService
{
    @Autowired
    private NursingLevelMapper nursingLevelMapper;

    @Autowired
    private NursingPlanMapper nursingPlanMapper;

    @Override
    public NursingLevel selectNursingLevelById(Long id)
    {
        return nursingLevelMapper.selectNursingLevelById(id);
    }

    @Override
    public List<NursingLevel> selectNursingLevelList(NursingLevel nursingLevel)
    {
        return nursingLevelMapper.selectNursingLevelList(nursingLevel);
    }

    @Override
    public List<NursingLevel> selectEnabledNursingLevels()
    {
        return list(new LambdaQueryWrapper<NursingLevel>()
                .eq(NursingLevel::getStatus, 0)
                .orderByAsc(NursingLevel::getId));
    }

    @Override
    public int insertNursingLevel(NursingLevel nursingLevel)
    {
        validateNursingLevel(nursingLevel, false);
        return save(nursingLevel) ? 1 : 0;
    }

    @Override
    public int updateNursingLevel(NursingLevel nursingLevel)
    {
        if (nursingLevel.getId() == null || getById(nursingLevel.getId()) == null)
        {
            throw new ServiceException("护理等级不存在");
        }

        boolean fullUpdate = nursingLevel.getName() != null || nursingLevel.getPlanId() != null
                || nursingLevel.getFee() != null || nursingLevel.getDescription() != null;
        if (fullUpdate)
        {
            validateNursingLevel(nursingLevel, true);
        }
        else if (!isValidStatus(nursingLevel.getStatus()))
        {
            throw new ServiceException("护理等级状态不正确");
        }
        return updateById(nursingLevel) ? 1 : 0;
    }

    @Override
    public int deleteNursingLevelByIds(Long[] ids)
    {
        return removeByIds(Arrays.asList(ids)) ? 1 : 0;
    }

    @Override
    public int deleteNursingLevelById(Long id)
    {
        return removeById(id) ? 1 : 0;
    }

    private void validateNursingLevel(NursingLevel nursingLevel, boolean updating)
    {
        String name = nursingLevel.getName() == null ? "" : nursingLevel.getName().trim();
        if (name.isEmpty() || name.length() > 10)
        {
            throw new ServiceException("等级名称不能为空且长度不能超过10个字符");
        }
        nursingLevel.setName(name);
        if (nursingLevel.getPlanId() == null)
        {
            throw new ServiceException("请选择护理计划");
        }
        if (nursingLevel.getFee() == null || nursingLevel.getFee().compareTo(BigDecimal.ZERO) < 0)
        {
            throw new ServiceException("护理费用不能小于0");
        }
        if (!isValidStatus(nursingLevel.getStatus()))
        {
            throw new ServiceException("护理等级状态不正确");
        }
        String description = nursingLevel.getDescription() == null ? "" : nursingLevel.getDescription().trim();
        if (description.isEmpty() || description.length() > 50)
        {
            throw new ServiceException("等级说明不能为空且长度不能超过50个字符");
        }
        nursingLevel.setDescription(description);

        Long planCount = nursingPlanMapper.selectCount(new LambdaQueryWrapper<NursingPlan>()
                .eq(NursingPlan::getId, nursingLevel.getPlanId())
                .eq(NursingPlan::getStatus, 0));
        if (planCount == null || planCount != 1)
        {
            throw new ServiceException("所选护理计划已禁用或不存在");
        }

        LambdaQueryWrapper<NursingLevel> nameQuery = new LambdaQueryWrapper<NursingLevel>()
                .eq(NursingLevel::getName, name);
        if (updating)
        {
            nameQuery.ne(NursingLevel::getId, nursingLevel.getId());
        }
        if (count(nameQuery) > 0)
        {
            throw new ServiceException("护理等级名称已存在");
        }
    }

    private boolean isValidStatus(Integer status)
    {
        return status != null && (status == 0 || status == 1);
    }
}
