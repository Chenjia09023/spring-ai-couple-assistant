package com.example.springaidemo.controller;

import com.example.springaidemo.common.AiErrorText;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/** AI 聊天接口（流式输出） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class ChatController {

    private final ChatClient chatClient;

    /**
     * 流式聊天：GET /ai/chat?prompt=问题&chatId=会话id
     */
    @RequestMapping(value = "/chat", produces = "text/plain;charset=UTF-8")
    public Flux<String> chat(String prompt, String chatId) {
        return chatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content()
                // 流式接口没法返回 JSON 错误体，出错时发一段友好文字（细节只进日志）
                .onErrorResume(e -> Flux.just(AiErrorText.of(e)));
    }
}
