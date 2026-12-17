package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** "情侣必做的100件小事"打卡记录，对应 t_achievement_checkin 表 */
@Data
@TableName("t_achievement_checkin")
public class AchievementCheckin {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 对应 100 件小事的编号，如 001 */
    private String achievementCode;

    /** 完成日期 */
    private LocalDate doneDate;

    /** 当时的记录 */
    private String note;

    private LocalDateTime createdAt;
}
