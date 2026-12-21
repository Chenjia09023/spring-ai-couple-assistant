package com.example.springaidemo.dto;

/**
 * 后端能力探测结果。前端进页面时先问一次：
 * FFmpeg 没装就禁用"开始渲染"按钮并给出安装提示，而不是等到点下去才报错。
 */
public record VideoCapability(
        boolean ffmpegAvailable,
        String visionModel,
        int maxFileSizeMb,
        int frameIntervalSec,
        int maxFrames
) {
}
