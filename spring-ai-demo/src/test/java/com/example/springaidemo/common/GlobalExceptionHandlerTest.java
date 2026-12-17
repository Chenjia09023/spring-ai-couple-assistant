package com.example.springaidemo.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 纯单元测试：不启动 Spring 容器，不需要数据库 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void successResultCarriesData() {
        Result<String> result = Result.ok("hello");
        assertEquals(0, result.code());
        assertEquals("hello", result.data());
    }

    @Test
    void businessExceptionBecomesResultWithItsCode() {
        ResponseEntity<Result<Void>> response =
                handler.handleBusiness(new BusinessException("文件为空"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().code());
        assertEquals("文件为空", response.getBody().message());
        assertNull(response.getBody().data());
    }

    @Test
    void statusExceptionKeepsStatusAndMessage() {
        ResponseEntity<Result<Void>> response = handler.handleStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在: 5"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().code());
        assertEquals("会话不存在: 5", response.getBody().message());
    }

    @Test
    void unknownExceptionDoesNotLeakDetails() {
        ResponseEntity<Result<Void>> response =
                handler.handleUnknown(new IllegalStateException("some internal db detail"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(500, response.getBody().code());
        assertEquals("服务暂时不可用，请稍后重试", response.getBody().message());
    }
}
