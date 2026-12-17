package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 纪念日，对应 t_anniversary 表 */
@Data
@TableName("t_anniversary")
public class Anniversary {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 纪念日名称，如"在一起的日子" */
    private String title;

    /** 第一次发生的日期 */
    private LocalDate eventDate;

    /** 是否每年重复 */
    private Boolean repeatYearly;

    /** 备注 */
    private String note;

    private LocalDateTime createdAt;
}
