package com.example.springaidemo.service;

import com.example.springaidemo.common.AiErrorText;
import com.example.springaidemo.common.BusinessException;
import com.example.springaidemo.config.VideoProperties;
import com.example.springaidemo.constants.VideoConstants;
import com.example.springaidemo.dto.VideoCapability;
import com.example.springaidemo.dto.VideoEditPlan;
import com.example.springaidemo.dto.VideoInfo;
import com.example.springaidemo.dto.VideoRenderStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.content.Media;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * AI 视频剪辑的服务层，职责分三段：
 * <ol>
 *   <li>抽帧：用 FFmpeg 把视频按间隔转成 JPEG —— 百炼 compatible-mode 只吃 image_url，不直接吃视频文件。</li>
 *   <li>理解：把帧作为多模态消息送给 qwen-vl 系列模型，流式返回点评并落盘结构化剪辑方案。</li>
 *   <li>剪辑：模型只负责"决定剪哪几段"，真正切开并拼接的是 FFmpeg。</li>
 * </ol>
 *
 * <p>这里刻意不复用现有的 chatClient：那条链路挂着全局人设和 ChatMemory，
 * 把十几帧图片塞进记忆会让之后每一轮都重复传图，又贵又慢。</p>
 */
@Service
@Slf4j
public class VideoEditService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".mp4", ".mov", ".m4v", ".webm");

    /** 只保留三段状态，单机够用；进程重启后任务记录清空，但已生成的成片文件仍在磁盘上。 */
    private final Map<String, RenderJob> jobs = new ConcurrentHashMap<>();

    private final ChatClient multimodalChatClient;
    private final VideoProperties props;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public VideoEditService(@Qualifier("multimodalChatClient") ChatClient multimodalChatClient,
                            VideoProperties props) {
        this.multimodalChatClient = multimodalChatClient;
        this.props = props;
    }

    // ------------------------------------------------------------------ 能力探测

    /** 前端进页面时调一次：FFmpeg 没装就提前禁用渲染按钮，别等用户点了才报错。 */
    public VideoCapability capability() {
        return new VideoCapability(
                ffmpegAvailable(), props.visionModel(), props.maxFileSizeMb(),
                props.frameIntervalSec(), props.maxFrames());
    }

    public boolean ffmpegAvailable() {
        try {
            Process p = new ProcessBuilder(props.ffmpegPath(), "-version")
                    .redirectErrorStream(true).start();
            consume(p);
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ 上传

    /** 上传视频并保存到 uploads/video/{videoId}/source.mp4，同时写一份 meta.json。 */
    public VideoInfo upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的视频");
        }
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank()) {
            original = "video.mp4";
        }
        String lower = original.toLowerCase(Locale.ROOT);
        String ext = ALLOWED_EXTENSIONS.stream().filter(lower::endsWith).findFirst()
                .orElseThrow(() -> new BusinessException("只支持 mp4 / mov / m4v / webm 格式"));
        long maxBytes = props.maxFileSizeMb() * 1024L * 1024L;
        if (file.getSize() > maxBytes) {
            throw new BusinessException("视频超过 " + props.maxFileSizeMb() + "MB 上限，请先压缩或截取片段");
        }

        String videoId = UUID.randomUUID().toString().replace("-", "");
        Path dir = videoDir(videoId);
        try {
            Files.createDirectories(dir);
            Path dest = dir.resolve("source.mp4");
            file.transferTo(dest.toFile());
            double duration = probeDuration(dest);
            VideoMeta meta = new VideoMeta(videoId, sanitize(original), file.getSize(), duration);
            Files.writeString(dir.resolve("meta.json"), objectMapper.writeValueAsString(meta));
            log.info("[视频剪辑] 上传完成 videoId={} size={} duration={} ext={}",
                    videoId, file.getSize(), duration, ext);
            return new VideoInfo(videoId, meta.filename(), meta.size(), meta.duration());
        } catch (IOException e) {
            throw new BusinessException("保存视频失败：" + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ 抽帧 + 理解

    /**
     * 流式分析。返回的 Flux 每段是"从头到当前的累计文字"，和现有聊天接口一致，
     * 前端的打字机逻辑可以原样复用。流结束后会把解析出的剪辑方案写到 plan.json。
     */
    public Flux<String> analyze(String videoId, String request) {
        String id = safeVideoId(videoId);
        VideoMeta meta = readMeta(id);
        List<Media> medias = frameMedias(id);
        String prompt = VideoConstants.userPrompt(
                request, medias.size(), props.frameIntervalSec(), meta.duration());

        StringBuffer collected = new StringBuffer();
        return multimodalChatClient.prompt()
                // 请求级覆盖模型：不改 application.yaml 的全局 chat.model，
                // 现有的聊天/游戏/约会/资料问答四个应用完全不受影响。
                // 注意：options() 收的是 Builder，不是 build() 出来的 ChatOptions。
                .options(OpenAiChatOptions.builder()
                        .model(props.visionModel())
                        .temperature(0.3)
                        // 关掉思考模式：qwen3.7-plus 是混合思考模型，默认思考链很长，
                        // 多模态 + 7 张图经常让流式读取超过客户端超时（InterruptedIOException: timeout）。
                        // 本场景只需"看画面选片段"，无需深度推理；关掉后实测 2 秒返回。
                        // enable_thinking 是百炼扩展字段，非 OpenAI 标准，走 extraBody 透传。
                        .extraBody(Map.of("enable_thinking", false)))
                .messages(UserMessage.builder()
                        .text(prompt)
                        .media(medias)
                        .build())
                .stream()
                .content()
                .doOnNext(collected::append)
                .doOnComplete(() -> saveAnalysis(id, collected.toString(), meta.duration()))
                .onErrorResume(e -> Flux.just(AiErrorText.of(e)));
    }

    /** 读取最近一次分析得到的剪辑方案。 */
    public VideoEditPlan plan(String videoId) {
        String id = safeVideoId(videoId);
        Path path = videoDir(id).resolve("plan.json");
        if (!Files.exists(path)) {
            throw new BusinessException("还没有剪辑方案，请先分析视频");
        }
        try {
            return objectMapper.readValue(Files.readString(path), VideoEditPlan.class);
        } catch (Exception e) {
            throw new BusinessException("剪辑方案格式异常，请重新分析：" + e.getMessage());
        }
    }

    /** 取某一帧给前端做缩略图，让用户确认模型"看到"的是什么。 */
    public Resource frame(String videoId, int index) {
        String id = safeVideoId(videoId);
        List<Path> frames = listFrames(id);
        if (frames.isEmpty()) {
            extractFrames(id);
            frames = listFrames(id);
        }
        if (index < 0 || index >= frames.size()) {
            throw new BusinessException(404, "帧序号超出范围");
        }
        return new FileSystemResource(frames.get(index));
    }

    /** kind = source 取原片，kind = result 取成片。 */
    public Resource video(String videoId, String kind) {
        String id = safeVideoId(videoId);
        Path target = "result".equalsIgnoreCase(kind)
                ? videoDir(id).resolve("result.mp4")
                : videoDir(id).resolve("source.mp4");
        if (!Files.isRegularFile(target)) {
            throw new BusinessException(404, "视频文件不存在");
        }
        return new FileSystemResource(target);
    }

    // ------------------------------------------------------------------ 剪辑渲染

    /** 发起异步渲染，立刻返回任务号；前端用 render/status 轮询进度。 */
    public VideoRenderStatus render(String videoId) {
        String id = safeVideoId(videoId);
        VideoEditPlan raw = plan(id);
        VideoEditPlan normalized = normalize(raw, readMeta(id).duration());

        String taskId = UUID.randomUUID().toString().replace("-", "");
        RenderJob job = new RenderJob(id, normalized);
        jobs.put(taskId, job);
        CompletableFuture.runAsync(() -> doRender(taskId, job));
        return job.snapshot(taskId);
    }

    public VideoRenderStatus renderStatus(String taskId) {
        RenderJob job = jobs.get(taskId);
        if (job == null) {
            throw new BusinessException(404, "渲染任务不存在或已过期");
        }
        return job.snapshot(taskId);
    }

    private void doRender(String taskId, RenderJob job) {
        job.state = "RUNNING";
        job.message = "准备剪辑片段";
        Path dir = videoDir(job.videoId);
        Path source = dir.resolve("source.mp4");
        Path work = dir.resolve("work-" + taskId.substring(0, 8));

        try {
            Files.createDirectories(work);
            if (!ffmpegAvailable()) {
                throw new BusinessException("未检测到 FFmpeg，请先安装并重启后端");
            }

            List<VideoEditPlan.Clip> clips = job.plan.clips();
            List<String> concatLines = new ArrayList<>();
            for (int i = 0; i < clips.size(); i++) {
                VideoEditPlan.Clip clip = clips.get(i);
                Path segment = work.resolve("seg" + i + ".mp4");
                ProcessResult r = run(List.of(
                        props.ffmpegPath(), "-y", "-loglevel", "error",
                        "-i", source.toString(),
                        // -ss/-to 放在 -i 之后：按解码后的精确时间截取，而不是跳到最近关键帧。
                        "-ss", fmt(clip.start()), "-to", fmt(clip.end()),
                        "-map", "0:v:0", "-map", "0:a?",   // 0:a? = 没有音轨也不报错
                        "-c:v", "libx264", "-preset", "veryfast", "-crf", "23",
                        "-c:a", "aac", "-pix_fmt", "yuv420p",
                        segment.toString()), work);
                if (r.code() != 0) {
                    throw new BusinessException("第 " + (i + 1) + " 段剪辑失败：" + tail(r.output()));
                }
                // concat demuxer 用相对文件名，绕开 Windows 反斜杠和盘符问题。
                concatLines.add("file '" + segment.getFileName() + "'");
                job.progress = (i + 1) * 80 / clips.size();
                job.message = "已剪辑 " + (i + 1) + "/" + clips.size() + " 段";
            }

            Files.writeString(work.resolve("list.txt"), String.join("\n", concatLines));
            Path result = dir.resolve("result.mp4");
            ProcessResult r = run(List.of(
                    props.ffmpegPath(), "-y", "-loglevel", "error",
                    "-f", "concat", "-safe", "0", "-i", "list.txt",
                    "-c", "copy", "-movflags", "+faststart",
                    result.toString()), work);
            if (r.code() != 0) {
                throw new BusinessException("拼接成片失败：" + tail(r.output()));
            }

            job.result = result;
            job.progress = 100;
            job.state = "DONE";
            job.message = "剪辑完成";
            log.info("[视频剪辑] 渲染完成 taskId={} videoId={}", taskId, job.videoId);
        } catch (Exception e) {
            job.state = "FAILED";
            job.message = e.getMessage() == null ? "渲染失败" : e.getMessage();
            log.error("[视频剪辑] 渲染失败 taskId={} videoId={}", taskId, job.videoId, e);
        }
    }

    // ------------------------------------------------------------------ 内部工具

    /** 把模型给的时间段夹到视频时长内、排序、限段数。模型偶尔会算出负数或超长区间。 */
    private VideoEditPlan normalize(VideoEditPlan plan, double duration) {
        if (plan == null || plan.clips() == null || plan.clips().isEmpty()) {
            throw new BusinessException("剪辑方案里没有可用片段");
        }
        List<VideoEditPlan.Clip> clips = plan.clips().stream()
                .filter(c -> c != null && c.end() > c.start() && c.start() >= 0)
                .map(c -> new VideoEditPlan.Clip(
                        c.start(),
                        duration > 0 ? Math.min(c.end(), duration) : c.end(),
                        c.reason()))
                .filter(c -> c.end() > c.start())
                .sorted(Comparator.comparingDouble(VideoEditPlan.Clip::start))
                .limit(8)
                .toList();
        if (clips.isEmpty()) {
            throw new BusinessException("剪辑方案里的时间段不合法，请重新分析");
        }
        return new VideoEditPlan(plan.summary(), clips);
    }

    /** 从模型的流式文字里抠出 ```json 代码块，并落盘。解析失败不阻断展示，原始文本仍然保留。 */
    private void saveAnalysis(String videoId, String text, double duration) {
        Path dir = videoDir(videoId);
        try {
            Files.writeString(dir.resolve("analysis.txt"), text);
            String json = extractJsonBlock(text);
            if (json == null) {
                log.warn("[视频剪辑] 模型未返回 JSON 代码块 videoId={}", videoId);
                return;
            }
            VideoEditPlan plan = normalize(parsePlanLoose(json), duration);
            Files.writeString(dir.resolve("plan.json"), objectMapper.writeValueAsString(plan));
        } catch (Exception e) {
            log.warn("[视频剪辑] 保存剪辑方案失败 videoId={}: {}", videoId, e.getMessage());
        }
    }

    /** 找准 ```json ... ``` 的边界，避免用非贪婪正则在嵌套对象处提前截断。 */
    private String extractJsonBlock(String text) {
        if (text == null) return null;
        String lower = text.toLowerCase(Locale.ROOT);
        int start = lower.indexOf("```json");
        if (start < 0) start = lower.indexOf("```");
        if (start < 0) return null;
        int contentStart = text.indexOf('\n', start);
        if (contentStart < 0) return null;
        int end = text.indexOf("```", contentStart + 1);
        if (end < 0) return null;
        String block = text.substring(contentStart + 1, end).trim();
        return block.startsWith("{") && block.endsWith("}") ? block : null;
    }

    /**
     * 宽容解析模型返回的 JSON。大模型输出格式极其不稳定，实测同一指令三次给出三种结构：
     * ① {"clips":[{"start":0,"end":5,"reason":"..."}]}
     * ② {"clip_segments":[{"start_time":"00:00","end_time":"00:05","reason":"..."}]}
     * ③ {"clip_start_time":"00:06","clip_end_time":"00:09","reason":"..."}  ← 顶层就是单个片段
     *
     * 所以不能用固定字段名 readValue，也不穷举字段名（永远追不上模型创造力），
     * 而是按"语义"识别：遍历 JSON 树，字段名含 start/开始 语义的当起点，含 end/结束 的当终点。
     */
    private VideoEditPlan parsePlanLoose(String json) {
        JsonNode root = objectMapper.readTree(json);
        String summary = firstText(root, "summary", "idea", "thinking");

        List<VideoEditPlan.Clip> clips = new ArrayList<>();
        // 情况③：顶层本身就是单个片段（有开始、结束时间字段）
        collectClip(root, clips);
        if (!clips.isEmpty()) {
            return new VideoEditPlan(summary, clips);
        }

        // 情况①②：片段在某个数组字段里。递归遍历所有数组，收集其中每个对象片段。
        collectClipsFromArrays(root, clips);
        return new VideoEditPlan(summary, clips);
    }

    /** 递归遍历 JsonNode，找到所有数组，尝试把数组里的每个对象解析成片段。 */
    private void collectClipsFromArrays(JsonNode node, List<VideoEditPlan.Clip> clips) {
        if (node == null) return;
        if (node.isArray()) {
            for (JsonNode item : node) {
                collectClip(item, clips);
            }
            return;
        }
        if (node.isObject()) {
            for (var entry : node.properties()) {
                collectClipsFromArrays(entry.getValue(), clips);
            }
        }
    }

    /**
     * 把一个 JSON 对象当作候选片段解析：从字段名里找开始/结束时间。
     * 命名只要含 start / 开始 / from 就算起点，含 end / 结束 / to 就算终点。
     */
    private void collectClip(JsonNode node, List<VideoEditPlan.Clip> clips) {
        if (node == null || !node.isObject()) return;
        JsonNode startNode = null;
        JsonNode endNode = null;
        for (var entry : node.properties()) {
            String key = entry.getKey().toLowerCase(Locale.ROOT);
            JsonNode value = entry.getValue();
            if (value.isObject() || value.isArray()) continue;
            if (startNode == null && (key.contains("start") || key.contains("begin") || key.contains("from") || key.contains("开始"))) {
                startNode = value;
            } else if (endNode == null && (key.contains("end") || key.contains("to") || key.contains("结束"))) {
                endNode = value;
            }
        }
        if (startNode == null || endNode == null) return;
        double start = parseTime(startNode);
        double end = parseTime(endNode);
        String reason = firstText(node, "reason", "desc", "description", "why", "理由", "说明");
        if (start >= 0 && end > start) {
            clips.add(new VideoEditPlan.Clip(start, end, reason));
        }
    }

    /** 从 JsonNode 里取第一个存在的文本字段。 */
    private String firstText(JsonNode node, String... keys) {
        JsonNode n = firstNode(node, keys);
        return n == null || n.isNull() ? null : n.asText();
    }

    /** 从 JsonNode 里取第一个存在的字段。 */
    private JsonNode firstNode(JsonNode node, String... keys) {
        if (node == null) return null;
        for (String key : keys) {
            JsonNode v = node.get(key);
            if (v != null && !v.isNull()) return v;
        }
        return null;
    }

    /**
     * 把时间解析成秒。接受：数字 5.2 / "5.2" / "5.2秒" / "00:05"（MM:SS）/ "00:01:05"（HH:MM:SS）。
     */
    private double parseTime(JsonNode node) {
        if (node == null || node.isNull()) return -1;
        if (node.isNumber()) return node.asDouble();
        String s = node.asText().trim().replace("秒", "").replace("s", "").trim();
        if (s.isEmpty()) return -1;
        // HH:MM:SS 或 MM:SS
        if (s.contains(":")) {
            String[] parts = s.split(":");
            try {
                double total = 0;
                for (String part : parts) {
                    total = total * 60 + Double.parseDouble(part.trim());
                }
                return total;
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private List<Media> frameMedias(String videoId) {
        List<Path> frames = listFrames(videoId);
        if (frames.isEmpty()) {
            extractFrames(videoId);
            frames = listFrames(videoId);
        }
        if (frames.isEmpty()) {
            throw new BusinessException("抽帧失败，请确认已安装 FFmpeg 且视频可正常播放");
        }
        return frames.stream()
                .map(p -> Media.builder()
                        .mimeType(MimeTypeUtils.IMAGE_JPEG)
                        .data(new FileSystemResource(p))
                        .build())
                .toList();
    }

    private void extractFrames(String videoId) {
        Path dir = videoDir(videoId).resolve("frames");
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new BusinessException("创建抽帧目录失败：" + e.getMessage());
        }
        ProcessResult r = run(List.of(
                props.ffmpegPath(), "-y", "-loglevel", "error",
                "-i", videoDir(videoId).resolve("source.mp4").toString(),
                "-vf", "fps=1/" + props.frameIntervalSec(),
                "-frames:v", String.valueOf(props.maxFrames()),
                "-q:v", "4",
                dir.resolve("f_%03d.jpg").toString()), null);
        if (r.code() != 0) {
            throw new BusinessException("抽帧失败：" + tail(r.output()));
        }
    }

    private List<Path> listFrames(String videoId) {
        Path dir = videoDir(videoId).resolve("frames");
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jpg"))
                    .sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** 用 ffprobe 读时长；读不到就返回 0，前端拿到的duration可能是0但剪辑流程仍能走。 */
    private double probeDuration(Path source) {
        try {
            Process p = new ProcessBuilder(
                    props.ffprobePath(), "-v", "error",
                    "-show_entries", "format=duration",
                    "-of", "default=noprint_wrappers=1:nokey=1",
                    source.toString()).redirectErrorStream(true).start();
            String output = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (p.waitFor() == 0 && !output.isBlank()) {
                return Double.parseDouble(output.lines().findFirst().orElse("0"));
            }
        } catch (Exception e) {
            log.debug("[视频剪辑] 读取视频时长失败，按 0 处理: {}", e.getMessage());
        }
        return 0;
    }

    private VideoMeta readMeta(String videoId) {
        Path path = videoDir(videoId).resolve("meta.json");
        if (!Files.isRegularFile(path)) {
            throw new BusinessException(404, "视频不存在，请重新上传");
        }
        try {
            return objectMapper.readValue(Files.readString(path), VideoMeta.class);
        } catch (Exception e) {
            throw new BusinessException("读取视频信息失败");
        }
    }

    private ProcessResult run(List<String> command, Path workDir) {
        try {
            ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
            if (workDir != null) builder.directory(workDir.toFile());
            Process process = builder.start();
            String output = consume(process);
            return new ProcessResult(process.waitFor(), output);
        } catch (IOException e) {
            throw new BusinessException("无法执行 FFmpeg：" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("任务被中断");
        }
    }

    private String consume(Process process) throws IOException {
        try (InputStream in = process.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private Path videoDir(String videoId) {
        return Paths.get(props.uploadDir(), videoId).toAbsolutePath().normalize();
    }

    /** ID 来自前端但会拼进路径，必须收紧，避免路径穿越。 */
    private String safeVideoId(String videoId) {
        if (videoId == null || !videoId.matches("[A-Za-z0-9_-]{8,64}")) {
            throw new BusinessException("视频 ID 不合法");
        }
        return videoId;
    }

    private String sanitize(String name) {
        String base = Paths.get(name).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._\u4e00-\u9fa5-]", "_");
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    /** 错误日志只留最后几行，避免把 FFmpeg 几十行 banner 全甩给前端。 */
    private static String tail(String output) {
        if (output == null || output.isBlank()) return "未知错误";
        String[] lines = output.trim().split("\\R");
        int from = Math.max(0, lines.length - 3);
        return String.join(" | ", List.of(lines).subList(from, lines.length));
    }

    private record VideoMeta(String videoId, String filename, long size, double duration) {
    }

    private record ProcessResult(int code, String output) {
    }

    /** 单个异步渲染任务的状态容器。字段用 volatile，供轮询线程读取。 */
    private static final class RenderJob {
        final String videoId;
        final VideoEditPlan plan;
        volatile String state = "PENDING";
        volatile int progress = 0;
        volatile String message = "排队中";
        volatile Path result;

        RenderJob(String videoId, VideoEditPlan plan) {
            this.videoId = videoId;
            this.plan = plan;
        }

        VideoRenderStatus snapshot(String taskId) {
            return new VideoRenderStatus(taskId, state, progress, message, result != null);
        }
    }
}
