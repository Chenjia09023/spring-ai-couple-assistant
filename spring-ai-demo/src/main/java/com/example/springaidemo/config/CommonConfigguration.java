package com.example.springaidemo.config;

import com.example.springaidemo.advisor.TimeAdvisor;
import com.example.springaidemo.constants.DateConstants;
import com.example.springaidemo.constants.GameConstants;
import com.example.springaidemo.tool.DateTools;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 四个 ChatClient 的工厂。名字、称呼、模型参数都来自配置，不写死在代码里。 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class CommonConfigguration {

    private final PersonProperties person;
    private final org.springframework.core.env.Environment env;

    /**
     * 启动时打印模型接入的关键配置（key 只显示前 8 位和长度），
     * 用于排查"curl 能通但应用 401"这类配置漂移问题。
     */
    @jakarta.annotation.PostConstruct
    public void logModelConfig() {
        String key = env.getProperty("spring.ai.openai.api-key", "");
        String baseUrl = env.getProperty("spring.ai.openai.base-url", "");
        String prefix = key == null ? "(null)" : (key.length() <= 8 ? key : key.substring(0, 8) + "...");
        log.info("[模型配置诊断] base-url={} | api-key={} (长度{}) | chat.model={} | vision.model={}",
                baseUrl, prefix, key == null ? 0 : key.length(),
                env.getProperty("spring.ai.openai.chat.model", "?"),
                env.getProperty("app.video.vision-model", "?"));
    }

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(10)
                .build();
    }

    /**
     * 环境时间注入器：让所有对话型模型都能回答"现在几点"这类问题。
     * 无状态，单例即可。
     */
    @Bean
    public TimeAdvisor timeAdvisor() {
        return new TimeAdvisor();
    }

    @Bean
    public VectorStore vectorStore(OpenAiEmbeddingModel openAiEmbeddingModel) {
        return SimpleVectorStore.builder(openAiEmbeddingModel).build();
    }

    /** 通用问答：人设由配置项 app.person.name / relation 决定 */
    @Bean
    public ChatClient chatClient(OpenAiChatModel model, ChatMemory chatMemory, TimeAdvisor timeAdvisor) {
        String system = String.format(
                "你是一个美丽温柔的私人问答助手，你的名字叫%s，%s在现实生活中是我的%s，以%s的身份和语气回答问题。",
                person.name(), person.name(), person.relation(), person.name());
        return ChatClient
                .builder(model)
                .defaultSystem(system)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        timeAdvisor)
                .build();
    }

    /** 求生欲小游戏 */
    @Bean
    public ChatClient gameChatClient(OpenAiChatModel model, ChatMemory chatMemory, TimeAdvisor timeAdvisor) {
        return ChatClient
                .builder(model)
                .defaultSystem(GameConstants.GAME_SYSTEM_PROMPT)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        timeAdvisor)
                .build();
    }

    /** 约会助手：注册三个工具（查地点 / 查项目 / 存备忘录） */
    @Bean
    public ChatClient dateChatClient(OpenAiChatModel model, ChatMemory chatMemory, DateTools dateTools,
                                     TimeAdvisor timeAdvisor) {
        return ChatClient
                .builder(model)
                .defaultSystem(DateConstants.prompt(person.name(), person.relation()))
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        timeAdvisor)
                .defaultTools(dateTools)
                .build();
    }

    /**
     * 资料问答（RAG）：不在这里设 defaultSystem，
     * Controller 每次把「提示词 + 检索到的资料」作为 system 消息传入，
     * 避免同一段提示词出现两次。
     */
    @Bean
    public ChatClient knowledgeChatClient(OpenAiChatModel model, TimeAdvisor timeAdvisor) {
        return ChatClient
                .builder(model)
                .defaultAdvisors(new SimpleLoggerAdvisor(), timeAdvisor)
                .build();
    }

    /**
     * 多模态专用 ChatClient（AI 视频剪辑）。
     *
     * <p>三个刻意的设计决定：</p>
     * <ol>
     *   <li>不设 defaultSystem —— 剪辑提示词由 VideoConstants 按每次请求拼好，避免人设串味。</li>
     *   <li>不挂 ChatMemory —— 一次分析会送十几帧图片进上下文，塞进记忆窗口会让后续每轮重复传图。</li>
     *   <li>仍用同一个 OpenAiChatModel —— 视觉模型名在请求级用 OpenAiChatOptions 覆盖，
     *       全局 chat.model 保持不变，现有 4 个应用的行为和成本都不受影响。</li>
     * </ol>
     */
    @Bean
    public ChatClient multimodalChatClient(OpenAiChatModel model) {
        return ChatClient
                .builder(model)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }
}
