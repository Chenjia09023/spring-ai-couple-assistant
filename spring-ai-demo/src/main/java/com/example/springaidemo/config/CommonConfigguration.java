package com.example.springaidemo.config;

import com.example.springaidemo.constants.DateConstants;
import com.example.springaidemo.constants.GameConstants;
import com.example.springaidemo.tool.DateTools;
import lombok.RequiredArgsConstructor;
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
public class CommonConfigguration {

    private final PersonProperties person;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(10)
                .build();
    }

    @Bean
    public VectorStore vectorStore(OpenAiEmbeddingModel openAiEmbeddingModel) {
        return SimpleVectorStore.builder(openAiEmbeddingModel).build();
    }

    /** 通用问答：人设由配置项 app.person.name / relation 决定 */
    @Bean
    public ChatClient chatClient(OpenAiChatModel model, ChatMemory chatMemory) {
        String system = String.format(
                "你是一个美丽温柔的私人问答助手，你的名字叫%s，%s在现实生活中是我的%s，以%s的身份和语气回答问题。",
                person.name(), person.name(), person.relation(), person.name());
        return ChatClient
                .builder(model)
                .defaultSystem(system)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /** 求生欲小游戏 */
    @Bean
    public ChatClient gameChatClient(OpenAiChatModel model, ChatMemory chatMemory) {
        return ChatClient
                .builder(model)
                .defaultSystem(GameConstants.GAME_SYSTEM_PROMPT)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /** 约会助手：注册三个工具（查地点 / 查项目 / 存备忘录） */
    @Bean
    public ChatClient dateChatClient(OpenAiChatModel model, ChatMemory chatMemory, DateTools dateTools) {
        return ChatClient
                .builder(model)
                .defaultSystem(DateConstants.prompt(person.name(), person.relation()))
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(dateTools)
                .build();
    }

    /**
     * 资料问答（RAG）：不在这里设 defaultSystem，
     * Controller 每次把「提示词 + 检索到的资料」作为 system 消息传入，
     * 避免同一段提示词出现两次。
     */
    @Bean
    public ChatClient knowledgeChatClient(OpenAiChatModel model) {
        return ChatClient
                .builder(model)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }
}
