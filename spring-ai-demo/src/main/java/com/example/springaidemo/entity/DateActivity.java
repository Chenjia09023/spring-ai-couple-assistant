package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 约会项目，对应 t_date_activity 表（数据自行维护） */
@Data
@TableName("t_date_activity")
public class DateActivity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String category;
    private String duration;
    private Integer indoor;
    private String description;
    private LocalDateTime createdAt;
}
