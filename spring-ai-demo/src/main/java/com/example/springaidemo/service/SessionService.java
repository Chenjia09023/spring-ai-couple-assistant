package com.example.springaidemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.dto.CreateSessionRequest;
import com.example.springaidemo.dto.UpdateSessionRequest;
import com.example.springaidemo.entity.ChatSession;
import com.example.springaidemo.enums.SessionType;
import com.example.springaidemo.mapper.SessionMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * 会话业务层：负责参数校验 + 调用 Mapper 读写数据库。
 *
 * 新手阅读提示：
 * 1. 数据访问全部交给 SessionMapper，这里看不到一行 SQL——SQL 由 MyBatis-Plus 自动生成。
 * 2. LambdaQueryWrapper 用来拼查询条件，比如"type 等于某值""按更新时间倒序"。
 */
@Service
public class SessionService {

    private final SessionMapper sessionMapper;

    /* 显式构造器：Spring 创建 Service 时自动注入 SessionMapper */
    public SessionService(SessionMapper sessionMapper) {
        this.sessionMapper = sessionMapper;
    }

    /** 新建会话，返回新建好的会话（带数据库生成的主键 id） */
    public ChatSession create(CreateSessionRequest request) {
        if (request == null) {
            throw badRequest("请求体不能为空");
        }
        String title = validateTitle(request.title());
        SessionType type = request.type();
        if (type == null) {
            throw badRequest("type 不能为空");
        }

        ChatSession session = new ChatSession();
        session.setTitle(title);
        session.setType(type);
        sessionMapper.insert(session);

        return get(session.getId());
    }

    /** 查询会话列表；type 为空表示查全部，否则只查某一种业务类型 */
    public List<ChatSession> list(SessionType type) {
        LambdaQueryWrapper<ChatSession> query = new LambdaQueryWrapper<>();
        if (type != null) {
            query.eq(ChatSession::getType, type);
        }
        query.orderByDesc(ChatSession::getUpdatedAt);
        return sessionMapper.selectList(query);
    }

    /** 按 id 查一个会话，查不到就报 404 */
    public ChatSession get(long id) {
        ChatSession session = sessionMapper.selectById(id);
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在: " + id);
        }
        return session;
    }

    /** 修改会话的标题和业务类型，返回修改后的会话 */
    public ChatSession update(long id, UpdateSessionRequest request) {
        if (request == null) {
            throw badRequest("请求体不能为空");
        }
        String title = validateTitle(request.title());
        SessionType type = request.type();
        if (type == null) {
            throw badRequest("type 不能为空");
        }

        ChatSession session = new ChatSession();
        session.setId(id);
        session.setTitle(title);
        session.setType(type);
        int affected = sessionMapper.updateById(session);
        if (affected == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在: " + id);
        }
        return get(id);
    }

    /** 删除会话；affected 是受影响的行数，为 0 说明这个 id 不存在 */
    public void delete(long id) {
        int affected = sessionMapper.deleteById(id);
        if (affected == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在: " + id);
        }
    }

    /** 校验标题：不能为空，且不超过 200 字 */
    private String validateTitle(String title) {
        if (title == null || title.isBlank()) {
            throw badRequest("title 不能为空");
        }
        String trimmed = title.trim();
        if (trimmed.length() > 200) {
            throw badRequest("title 不能超过 200 个字符");
        }
        return trimmed;
    }

    /** 统一构造"参数错误"异常，Spring 会自动转成 HTTP 400 */
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
