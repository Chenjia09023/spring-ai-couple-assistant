package com.example.springaidemo.dto;

/** 上传成功后返回给前端的视频元信息。 */
public record VideoInfo(
        String videoId,
        String filename,
        long size,
        double duration
) {
}
