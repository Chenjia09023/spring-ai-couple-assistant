package com.example.springaidemo.controller;

import com.example.springaidemo.common.Result;
import com.example.springaidemo.dto.CreateSessionRequest;
import com.example.springaidemo.dto.UpdateSessionRequest;
import com.example.springaidemo.entity.ChatSession;
import com.example.springaidemo.enums.SessionType;
import com.example.springaidemo.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 会话增删改查接口，路径统一以 /api/sessions 开头。
 * 返回值统一包成 Result；异常由 GlobalExceptionHandler 兜底。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService service;

    /** 新建会话 */
    @PostMapping
    public ResponseEntity<Result<ChatSession>> create(@RequestBody CreateSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.ok(service.create(request)));
    }

    /** 会话列表 */
    @GetMapping
    public Result<List<ChatSession>> list(@RequestParam(required = false) SessionType type) {
        return Result.ok(service.list(type));
    }

    /** 会话详情 */
    @GetMapping("/{id}")
    public Result<ChatSession> get(@PathVariable long id) {
        return Result.ok(service.get(id));
    }

    /** 修改会话 */
    @PutMapping("/{id}")
    public Result<ChatSession> update(@PathVariable long id, @RequestBody UpdateSessionRequest request) {
        return Result.ok(service.update(id, request));
    }

    /** 删除会话（204 无响应体，不需要包装） */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
