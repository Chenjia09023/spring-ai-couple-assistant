package com.example.springaidemo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * AI 视频剪辑的可调参数。视频比图片大得多，所有上限都从配置读，
 * 方便在不同机器/不同模型上调整，不必改代码。对应 app.video.* 配置项。
 */
@ConfigurationProperties(prefix = "app.video")
public record VideoProperties(
        String visionModel,
        String ffmpegPath,
        String ffprobePath,
        int maxFileSizeMb,
        int frameIntervalSec,
        int maxFrames,
        String uploadDir
) {
    public String visionModel() {
        return (visionModel == null || visionModel.isBlank()) ? "qwen-vl-max" : visionModel;
    }

    /**
     * FFmpeg 路径的自动探测，按优先级：
     * 1. 显式配置（环境变量 / yaml 里写的具体路径）—— 最优先，信任用户的指定
     * 2. 项目自带的 .tools/ffmpeg/ —— 本地开箱即用，不碰系统 PATH
     * 3. 默认名 "ffmpeg" —— 交给系统 PATH 解析（服务器装了系统 FFmpeg 时走这条）
     *
     * <p>业务逻辑里只调 ffmpegPath()，拿到的就是探测后的可用路径，无需关心它在哪。</p>
     */
    public String ffmpegPath() {
        return resolveBin(ffmpegPath, "ffmpeg", "ffmpeg.exe");
    }

    public String ffprobePath() {
        return resolveBin(ffprobePath, "ffprobe", "ffprobe.exe");
    }

    /** 判断是否为"未显式配置"的默认值。 */
    private boolean isDefault(String configured, String defaultName) {
        return configured == null || configured.isBlank()
                || defaultName.equalsIgnoreCase(configured);
    }

    private String resolveBin(String configured, String unixName, String windowsName) {
        if (!isDefault(configured, unixName)) {
            // 用户显式给了路径（绝对路径或自定义命令），直接用，不替他改主意
            return configured;
        }
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        String exeName = windows ? windowsName : unixName;
        // 从当前工作目录往上找两级 .tools/ffmpeg/，覆盖"模块目录启动"和"项目根目录启动"两种情况
        Path workDir = Paths.get("").toAbsolutePath();
        for (Path base : new Path[]{workDir, workDir.getParent(), workDir.getParent() == null ? null : workDir.getParent().getParent()}) {
            if (base == null) continue;
            Path bundled = base.resolve(".tools").resolve("ffmpeg").resolve(exeName);
            if (Files.isRegularFile(bundled) && Files.isExecutable(bundled)) {
                return bundled.toString();
            }
        }
        return unixName; // 都没找到，退回默认名，让系统 PATH 去解析
    }

    public int maxFileSizeMb() {
        return maxFileSizeMb <= 0 ? 200 : maxFileSizeMb;
    }

    /** 每隔几秒抽一帧。间隔越小模型看得越细，但 token 费用越高。 */
    public int frameIntervalSec() {
        return frameIntervalSec <= 0 ? 2 : frameIntervalSec;
    }

    /** 一次最多送多少帧给模型，防止长视频把上下文撑爆。 */
    public int maxFrames() {
        return maxFrames <= 0 ? 16 : maxFrames;
    }

    public String uploadDir() {
        return (uploadDir == null || uploadDir.isBlank()) ? "uploads/video" : uploadDir;
    }
}
