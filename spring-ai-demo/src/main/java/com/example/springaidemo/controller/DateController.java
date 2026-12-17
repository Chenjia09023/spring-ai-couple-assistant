package com.example.springaidemo.controller;

import com.example.springaidemo.common.AiErrorText;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * 约会助手对话接口（流式）。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class DateController {

    private final ChatClient dateChatClient;

    /**
     * 流式对话
     */
    @RequestMapping(value = "/date", produces = "text/plain;charset=UTF-8")
    public Flux<String> chat(String prompt, String chatId) {
        return dateChatClient.prompt()
                .user(prompt)
                .toolContext(Map.of("chatId", chatId == null ? "" : chatId))
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content()
                .onErrorResume(e -> Flux.just(AiErrorText.of(e)));
    }
}
