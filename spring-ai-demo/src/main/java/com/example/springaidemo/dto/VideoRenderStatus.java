package com.example.springaidemo.dto;

/** 异步渲染任务的进度快照。前端轮询 /ai/video/render/status 拿到它。 */
public record VideoRenderStatus(
        String taskId,
        String state,       // PENDING / RUNNING / DONE / FAILED
        int progress,       // 0-100
        String message,
        boolean hasResult
) {
}
