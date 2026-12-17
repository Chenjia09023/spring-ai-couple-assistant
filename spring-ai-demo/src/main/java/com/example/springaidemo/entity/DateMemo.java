package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 约会备忘录，对应 t_date_memo 表（由工具写入最终敲定的约会信息） */
@Data
@TableName("t_date_memo")
public class DateMemo {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 来源会话 id */
    private String chatId;

    /** 最终选定的地点 */
    private String place;

    /** 最终选定的项目 */
    private String activity;

    /** 约定的时间 */
    private String appointmentTime;

    /** 其他备注 */
    private String notes;

    private LocalDateTime createdAt;
}
