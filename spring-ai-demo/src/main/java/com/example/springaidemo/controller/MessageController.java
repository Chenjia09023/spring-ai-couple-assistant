package com.example.springaidemo.controller;

import com.example.springaidemo.common.Result;
import com.example.springaidemo.dto.CreateMessageRequest;
import com.example.springaidemo.entity.ChatMessage;
import com.example.springaidemo.enums.SessionType;
import com.example.springaidemo.service.MessageService;
import com.example.springaidemo.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 会话消息增删改查接口，路径统一以 /api/messages 开头。
 * 返回值统一包成 Result；异常由 GlobalExceptionHandler 兜底。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService service;

    /** 新增消息 */
    @PostMapping
    public ResponseEntity<Result<MessageVO>> create(@RequestBody CreateMessageRequest request) {
        ChatMessage created = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.ok(new MessageVO(created)));
    }

    /** 按会话查历史消息 */
    @GetMapping
    public Result<List<MessageVO>> list(
            @RequestParam Long sessionId,
            @RequestParam(required = false) SessionType type) {

        List<MessageVO> result = new ArrayList<>();
        for (ChatMessage message : service.list(sessionId, type)) {
            result.add(new MessageVO(message));
        }
        return Result.ok(result);
    }

    /** 消息详情 */
    @GetMapping("/{id}")
    public Result<MessageVO> get(@PathVariable long id) {
        return Result.ok(new MessageVO(service.get(id)));
    }

    /** 删除单条消息 */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** 清空某会话的全部消息 */
    @DeleteMapping("/session/{sessionId}")
    public ResponseEntity<Void> deleteBySession(@PathVariable long sessionId) {
        service.deleteBySession(sessionId);
        return ResponseEntity.noContent().build();
    }
}
