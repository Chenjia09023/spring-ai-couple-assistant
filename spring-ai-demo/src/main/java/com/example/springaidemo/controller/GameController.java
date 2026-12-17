package com.example.springaidemo.controller;

import com.example.springaidemo.common.AiErrorText;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class GameController {

    private final ChatClient gameChatClient;

    /**
     * 流式聊天
     */
    @RequestMapping(value = "/game", produces = "text/plain;charset=UTF-8")
    public Flux<String> chat(String prompt, String chatId) {
        return gameChatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content()
                .onErrorResume(e -> Flux.just(AiErrorText.of(e)));
    }
}
