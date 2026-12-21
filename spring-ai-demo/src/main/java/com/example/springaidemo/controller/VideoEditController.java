package com.example.springaidemo.controller;

import com.example.springaidemo.common.Result;
import com.example.springaidemo.dto.VideoCapability;
import com.example.springaidemo.dto.VideoEditPlan;
import com.example.springaidemo.dto.VideoInfo;
import com.example.springaidemo.dto.VideoRenderStatus;
import com.example.springaidemo.service.VideoEditService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

/**
 * AI 视频剪辑接口：/ai/video/*
 *
 * <p>流程：capability（能力探测） → upload → analyze（流式） → plan → render（异步） → render/status → preview。</p>
 * 所有接口都受全局 JWT 门禁保护，前端请带 Authorization 头。
 */
@RestController
@RequestMapping("/ai/video")
@RequiredArgsConstructor
public class VideoEditController {

    private final VideoEditService service;

    /** 进页面先问：FFmpeg 是否可用、视觉模型名、上传上限。 */
    @GetMapping("/capability")
    public Result<VideoCapability> capability() {
        return Result.ok(service.capability());
    }

    /** 上传视频：multipart/form-data，字段名 file。 */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<VideoInfo> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(service.upload(file));
    }

    /**
     * 抽帧 + 多模态分析，流式返回累计文字。
     * 抽帧是同步的（通常几百毫秒到几秒），模型输出才是流式的。
     */
    @PostMapping(value = "/analyze", produces = "text/plain;charset=UTF-8")
    public Flux<String> analyze(@RequestParam String videoId,
                                @RequestParam(required = false, defaultValue = "") String prompt) {
        return service.analyze(videoId, prompt);
    }

    /** 取最近一次分析得到的结构化剪辑方案。 */
    @GetMapping("/plan")
    public Result<VideoEditPlan> plan(@RequestParam String videoId) {
        return Result.ok(service.plan(videoId));
    }

    /** 发起异步渲染，立即返回任务号。 */
    @PostMapping("/render")
    public Result<VideoRenderStatus> render(@RequestParam String videoId) {
        return Result.ok(service.render(videoId));
    }

    /** 轮询渲染进度。DONE 且 hasResult=true 时前端去 /preview?kind=result 取成片。 */
    @GetMapping("/render/status")
    public Result<VideoRenderStatus> renderStatus(@RequestParam String taskId) {
        return Result.ok(service.renderStatus(taskId));
    }

    /** 预览/下载视频：kind=source 原片，kind=result 成片。 */
    @GetMapping("/preview")
    public ResponseEntity<Resource> preview(@RequestParam String videoId,
                                            @RequestParam(defaultValue = "source") String kind) {
        Resource resource = service.video(videoId, kind);
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("video/mp4"))
                .body(resource);
    }

    /** 抽出的帧缩略图（JPEG），用来让用户确认模型看到了什么。 */
    @GetMapping(value = "/frame", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<Resource> frame(@RequestParam String videoId, @RequestParam int index) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(service.frame(videoId, index));
    }
}
