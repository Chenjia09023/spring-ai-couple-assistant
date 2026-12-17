package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 时光相册的一张照片，对应 t_memory_photo 表 */
@Data
@TableName("t_memory_photo")
public class MemoryPhoto {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 照片标题 */
    private String title;

    /** 照片日期 */
    private LocalDate photoDate;

    /** 磁盘上的文件名（不直接暴露给前端调用方，仅用于读取图片） */
    private String fileName;

    /** 图片 MIME 类型 */
    private String contentType;

    /** 前端直接用的图片地址：/api/photos/image/{id} */
    private String imageUrl;

    /** 备注 */
    private String note;

    private LocalDateTime createdAt;
}
