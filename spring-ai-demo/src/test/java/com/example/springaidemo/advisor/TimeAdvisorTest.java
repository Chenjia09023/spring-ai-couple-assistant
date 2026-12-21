package com.example.springaidemo.advisor;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 纯单元测试：验证 TimeAdvisor 在保留人设的前提下注入环境时间，不依赖 Spring 容器。 */
class TimeAdvisorTest {

    private final TimeAdvisor advisor = new TimeAdvisor();

    @Test
    void beforeKeepsPersonaAndInjectsTime() {
        String persona = "你是一个美丽温柔的私人问答助手，名字叫小美。";
        Prompt prompt = new Prompt(List.<Message>of(
                new SystemMessage(persona),
                new UserMessage("现在几点了？")));
        ChatClientRequest request = ChatClientRequest.builder().prompt(prompt).build();

        String systemAfter = advisor.before(request, null)
                .prompt().getSystemMessage().getText();

        // 原人设必须原样保留（augmentSystemMessage(String) 是替换语义，最容易被写坏）
        assertTrue(systemAfter.contains(persona), "人设被时间信息覆盖了");
        // 时间信息必须注入
        assertTrue(systemAfter.contains("当前日期时间"), "没有注入环境时间");
        assertTrue(systemAfter.contains("北京时间"), "缺少时区说明");
    }

    @Test
    void beforeWorksWithoutSystemMessage() {
        // knowledgeChatClient 没有 defaultSystem，system 在请求级才拼；
        // 这里覆盖"完全没有 system 消息"的边界，确保不会抛异常。
        Prompt prompt = new Prompt(List.<Message>of(new UserMessage("现在几点？")));
        ChatClientRequest request = ChatClientRequest.builder().prompt(prompt).build();

        String systemAfter = advisor.before(request, null)
                .prompt().getSystemMessage().getText();

        assertNotNull(systemAfter);
        assertFalse(systemAfter.isBlank());
        assertTrue(systemAfter.contains("当前日期时间"));
    }
}
