package com.zzyl.nursing.domain;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.zzyl.common.annotation.Excel;
import com.zzyl.common.core.domain.BaseEntity;

/**
 * 护理计划对象 nursing_plan
 *
 * @author zyc
 * @date 2026-07-16
 */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @ApiModel("护理计划实体")
        public class NursingPlan extends BaseEntity
        {
        private static final long serialVersionUID = 1L;

                /** 编号 */
        @ApiModelProperty("编号")
        private Long id;

                /** 排序号 */
                @Excel(name = "排序号")
        @ApiModelProperty("排序号")
        private Integer sortNo;

                /** 名称 */
                @Excel(name = "名称")
        @ApiModelProperty("名称")
        private String planName;

                /** 状态 0启用 1禁用 */
                @Excel(name = "状态 0启用 1禁用")
        @ApiModelProperty("状态 0启用 1禁用")
        private Integer status;

                                                                                                                                                                                                                    }
