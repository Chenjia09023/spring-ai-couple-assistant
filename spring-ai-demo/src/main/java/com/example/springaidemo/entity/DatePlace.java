package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 约会地点，对应 t_date_place 表（数据自行维护） */
@Data
@TableName("t_date_place")
public class DatePlace {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String city;
    private String address;
    private String category;
    private String atmosphere;
    private Integer avgCost;
    private String description;
    private LocalDateTime createdAt;
}
