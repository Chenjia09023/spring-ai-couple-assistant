package com.example.springaidemo.dto;

import java.util.List;

/**
 * 模型输出的结构化剪辑方案。用 record 而不是 Map：
 * 前端能直接渲染"保留哪几段"，FFmpeg 渲染时也不用手写正则去猜时间。
 *
 * <pre>
 * {
 *   "summary": "保留开头和情绪高点",
 *   "clips": [ { "start": 0.0, "end": 5.2, "reason": "开场引入" } ]
 * }
 * </pre>
 */
public record VideoEditPlan(String summary, List<Clip> clips) {

    /** start / end 单位为秒，reason 是模型给出的保留理由。 */
    public record Clip(double start, double end, String reason) {
    }
}
