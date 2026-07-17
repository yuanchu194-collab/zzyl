package com.zzyl.nursing.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.exception.ServiceException;
import com.zzyl.nursing.domain.NursingPlan;
import com.zzyl.nursing.domain.NursingProject;
import com.zzyl.nursing.domain.NursingProjectPlan;
import com.zzyl.nursing.dto.NursingPlanDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.BeanUtils;
import com.zzyl.nursing.mapper.NursingPlanMapper;
import com.zzyl.nursing.mapper.NursingProjectMapper;
import com.zzyl.nursing.mapper.NursingProjectPlanMapper;
import com.zzyl.nursing.service.INursingPlanService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 护理计划Service业务层处理
 *
 * @author zyc
 * @date 2026-07-16
 */
@Service
public class NursingPlanServiceImpl extends ServiceImpl<NursingPlanMapper, NursingPlan> implements INursingPlanService
{
    @Autowired
    private NursingPlanMapper nursingPlanMapper;

    @Autowired
    private NursingProjectPlanMapper nursingProjectPlanMapper;

    @Autowired
    private NursingProjectMapper nursingProjectMapper;

    /**
     * 查询护理计划
     *
     * @param id 护理计划主键
     * @return 护理计划
     */
    @Override
    public NursingPlan selectNursingPlanById(Long id)
    {
        return getById(id);
    }

    @Override
    public NursingPlanDto selectNursingPlanDetailById(Long id)
    {
        NursingPlan plan = getById(id);
        if (plan == null)
        {
            return null;
        }
        NursingPlanDto result = new NursingPlanDto();
        BeanUtils.copyProperties(plan, result);
        result.setProjectPlans(nursingProjectPlanMapper.selectList(new LambdaQueryWrapper<NursingProjectPlan>()
                .eq(NursingProjectPlan::getPlanId, id)
                .orderByAsc(NursingProjectPlan::getId)));
        return result;
    }

    /**
     * 查询护理计划列表
     *
     * @param nursingPlan 护理计划
     * @return 护理计划
     */
    @Override
    public List<NursingPlan> selectNursingPlanList(NursingPlan nursingPlan)
    {
        return nursingPlanMapper.selectNursingPlanList(nursingPlan);
    }

    /**
     * 新增护理计划
     *
     * @param nursingPlan 护理计划
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertNursingPlan(NursingPlanDto nursingPlan)
    {
        validatePlan(nursingPlan, null, true);
        NursingPlan plan = toPlan(nursingPlan);
        if (!save(plan))
        {
            return 0;
        }
        saveProjectPlans(plan.getId(), nursingPlan.getProjectPlans());
        return 1;
    }

    /**
     * 修改护理计划
     *
     * @param nursingPlan 护理计划
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateNursingPlan(NursingPlanDto nursingPlan)
    {
        if (nursingPlan.getId() == null || getById(nursingPlan.getId()) == null)
        {
            throw new ServiceException("护理计划不存在");
        }
        // 仅切换状态时不传 projectPlans，保留既有护理项目明细。
        boolean updateDetails = nursingPlan.getProjectPlans() != null;
        if (!updateDetails && (nursingPlan.getPlanName() == null || nursingPlan.getPlanName().trim().isEmpty()))
        {
            if (nursingPlan.getStatus() == null || (nursingPlan.getStatus() != 0 && nursingPlan.getStatus() != 1))
            {
                throw new ServiceException("护理计划状态不正确");
            }
            return updateById(toPlan(nursingPlan)) ? 1 : 0;
        }
        validatePlan(nursingPlan, nursingPlan.getId(), updateDetails);
        if (!updateById(toPlan(nursingPlan)))
        {
            return 0;
        }
        if (updateDetails)
        {
            nursingProjectPlanMapper.delete(new LambdaQueryWrapper<NursingProjectPlan>()
                    .eq(NursingProjectPlan::getPlanId, nursingPlan.getId()));
            saveProjectPlans(nursingPlan.getId(), nursingPlan.getProjectPlans());
        }
        return 1;
    }

    /**
     * 批量删除护理计划
     *
     * @param ids 需要删除的护理计划主键
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteNursingPlanByIds(Long[] ids)
    {
        if (ids == null || ids.length == 0)
        {
            return 0;
        }
        nursingProjectPlanMapper.delete(new LambdaQueryWrapper<NursingProjectPlan>()
                .in(NursingProjectPlan::getPlanId, Arrays.asList(ids)));
        return removeByIds(Arrays.asList(ids)) ? 1 : 0;
    }

    /**
     * 删除护理计划信息
     *
     * @param id 护理计划主键
     * @return 结果
     */
    @Override
    public int deleteNursingPlanById(Long id)
    {
        return deleteNursingPlanByIds(new Long[] { id });
    }

    private NursingPlan toPlan(NursingPlanDto source)
    {
        NursingPlan target = new NursingPlan();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    private void validatePlan(NursingPlanDto plan, Long excludeId, boolean requireProjectPlans)
    {
        if (plan.getPlanName() == null || plan.getPlanName().trim().isEmpty())
        {
            throw new ServiceException("护理计划名称不能为空");
        }
        Long sameNameCount = nursingPlanMapper.selectCount(new LambdaQueryWrapper<NursingPlan>()
                .eq(NursingPlan::getPlanName, plan.getPlanName().trim())
                .ne(excludeId != null, NursingPlan::getId, excludeId));
        if (sameNameCount != null && sameNameCount > 0)
        {
            throw new ServiceException("护理计划名称已存在");
        }
        if (plan.getSortNo() == null || plan.getSortNo() < 1)
        {
            throw new ServiceException("排序号必须大于 0");
        }
        if (plan.getStatus() == null || (plan.getStatus() != 0 && plan.getStatus() != 1))
        {
            throw new ServiceException("护理计划状态不正确");
        }
        if (requireProjectPlans)
        {
            validateProjectPlans(plan.getProjectPlans());
        }
    }

    private void validateProjectPlans(List<NursingProjectPlan> projectPlans)
    {
        if (projectPlans == null || projectPlans.isEmpty())
        {
            throw new ServiceException("请至少配置一个护理项目");
        }
        Set<Long> projectIds = new HashSet<>();
        for (NursingProjectPlan item : projectPlans)
        {
            if (item.getProjectId() == null || item.getExecuteTime() == null || item.getExecuteTime().trim().isEmpty()
                    || item.getExecuteCycle() == null || item.getExecuteFrequency() == null || item.getExecuteFrequency() < 1)
            {
                throw new ServiceException("请完整填写护理项目、执行时间、执行周期和执行频次");
            }
            if (!projectIds.add(item.getProjectId()))
            {
                throw new ServiceException("护理项目不能重复选择");
            }
        }
        Long projectCount = nursingProjectMapper.selectCount(new LambdaQueryWrapper<NursingProject>()
                .in(NursingProject::getId, projectIds)
                .eq(NursingProject::getStatus, 0));
        if (projectCount == null || projectCount != projectIds.size())
        {
            throw new ServiceException("所选护理项目已禁用或不存在");
        }
    }

    private void saveProjectPlans(Long planId, List<NursingProjectPlan> projectPlans)
    {
        for (NursingProjectPlan item : projectPlans)
        {
            item.setId(null);
            item.setPlanId(planId);
            nursingProjectPlanMapper.insert(item);
        }
    }
}
