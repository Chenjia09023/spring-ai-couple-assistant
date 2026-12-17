package com.example.springaidemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.dto.CreateMessageRequest;
import com.example.springaidemo.entity.ChatMessage;
import com.example.springaidemo.entity.ChatSession;
import com.example.springaidemo.enums.MessageRole;
import com.example.springaidemo.enums.SessionType;
import com.example.springaidemo.mapper.MessageMapper;
import com.example.springaidemo.mapper.SessionMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * 会话消息业务层：负责参数校验 + 调用 Mapper 读写数据库。
 *
 * 新手阅读提示：
 * 1. 一条消息属于某个会话（sessionId），并区分是谁发的（role：user / assistant）。
 * 2. 消息的业务类型（type）不接收前端传值，而是根据会话 id 自动查出来，
 *    这样就不会出现"会话是聊天、消息却标成文生图"的脏数据。
 */
@Service
public class MessageService {

    private final MessageMapper messageMapper;
    private final SessionMapper sessionMapper;

    public MessageService(MessageMapper messageMapper, SessionMapper sessionMapper) {
        this.messageMapper = messageMapper;
        this.sessionMapper = sessionMapper;
    }

    /** 新增一条消息，返回新增好的消息 */
    public ChatMessage create(CreateMessageRequest request) {
        if (request == null) {
            throw badRequest("请求体不能为空");
        }

        if (request.sessionId() == null) {
            throw badRequest("sessionId 不能为空");
        }
        SessionType type = resolveSessionType(request.sessionId());

        MessageRole role = MessageRole.from(request.role());
        if (role == null) {
            throw badRequest("role 只能是 user 或 assistant");
        }

        String content = request.content();
        if (content == null || content.isBlank()) {
            throw badRequest("content 不能为空");
        }

        ChatMessage message = new ChatMessage();
        message.setSessionId(request.sessionId());
        message.setType(type);
        message.setRole(role);
        message.setContent(content);
        messageMapper.insert(message);
        return message;
    }

    /** 按会话查历史消息；type 为空表示不限类型，按时间从早到晚排序 */
    public List<ChatMessage> list(Long sessionId, SessionType type) {
        if (sessionId == null) {
            throw badRequest("sessionId 不能为空");
        }

        LambdaQueryWrapper<ChatMessage> query = new LambdaQueryWrapper<>();
        query.eq(ChatMessage::getSessionId, sessionId);
        if (type != null) {
            query.eq(ChatMessage::getType, type);
        }
        query.orderByAsc(ChatMessage::getCreatedAt)
             .orderByAsc(ChatMessage::getId);
        return messageMapper.selectList(query);
    }

    /** 按 id 查一条消息，查不到报 404 */
    public ChatMessage get(long id) {
        ChatMessage message = messageMapper.selectById(id);
        if (message == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "消息不存在: " + id);
        }
        return message;
    }

    /** 删除单条消息 */
    public void delete(long id) {
        int affected = messageMapper.deleteById(id);
        if (affected == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "消息不存在: " + id);
        }
    }

    /** 清空某个会话的全部消息，返回删除的条数 */
    public int deleteBySession(long sessionId) {
        LambdaQueryWrapper<ChatMessage> query = new LambdaQueryWrapper<>();
        query.eq(ChatMessage::getSessionId, sessionId);
        return messageMapper.delete(query);
    }

    /**
     * 根据会话 id 查出它的业务类型。
     * 这一步顺便验证了会话是否真实存在——不存在就报 404。
     */
    private SessionType resolveSessionType(long sessionId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在: " + sessionId);
        }
        return session.getType();
    }

    /** 统一构造"参数错误"异常，Spring 会自动转成 HTTP 400 */
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
