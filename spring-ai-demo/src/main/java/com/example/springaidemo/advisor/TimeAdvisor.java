package com.example.springaidemo.advisor;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * 环境时间注入 Advisor。
 *
 * <p>大模型内部没有时钟，不会知道"现在几点"。要让它在回答里正确使用时间，
 * 只能在请求发出前，把当前时间作为环境信息写进 Prompt 的 system 消息里——
 * 模型会把 system 消息当成必须遵守的环境事实。</p>
 *
 * <p>为什么实现 {@link BaseAdvisor} 而不是 CallAdvisor：该类同时提供同步 call 和
 * 流式 stream 两条链路的 before/after 钩子，且用默认实现把它们桥接起来，
 * 因此本项目的 {@code /ai/chat} 流式接口同样会生效。</p>
 *
 * <p>为什么不用 {@code prompt.augmentSystemMessage(String)} 直接追加：
 * 该重载是"替换"语义（内部调用 {@code SystemMessage.mutate().text(...)}），
 * 直接用会冲掉 defaultSystem 里的人设。这里先读出已有 system 文本，
 * 拼上时间后再整体写回，从而保留人设。</p>
 */
public class TimeAdvisor implements BaseAdvisor {

    /** 中文应用固定用东八区，避免模型部署在 UTC 机器上时报出错误的时间。 */
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
        String existingSystem = request.prompt().getSystemMessage() == null
                ? ""
                : request.prompt().getSystemMessage().getText();

        LocalDateTime now = LocalDateTime.now(ZONE);
        String weekday = now.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.CHINESE);
        String timeInfo = String.format(
                "%n%n【环境信息】当前日期时间:%s(%s,%s,北京时间 UTC+8)。"
                        + "回答与时间相关的问题(如现在几点、今天几号、早上还是晚上)时,以此为准。",
                now.format(DATE_TIME_FORMATTER), weekday, ZONE.getId());

        String mergedSystem = existingSystem + timeInfo;

        return request.mutate()
                .prompt(request.prompt().augmentSystemMessage(mergedSystem))
                .build();
    }

    @Override
    public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
        // 时间只需在请求侧注入，响应无需处理，原样放行。
        return response;
    }

    @Override
    public String getName() {
        return "TimeAdvisor";
    }

    @Override
    public int getOrder() {
        // ChatMemoryAdvisor 的 order 是 -2147483448（接近最小值，最先执行），
        // 它会在 before 里把 system 消息挪到最前。让 TimeAdvisor 排在其后，
        // 只增强 system 文本、不碰历史消息的顺序，两者互不干扰。
        // 注意不能用 LOWEST_PRECEDENCE + N：那会整数溢出成更小的负数，反而排到 memory 之前。
        return 0;
    }
}
