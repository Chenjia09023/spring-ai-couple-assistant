package com.example.springaidemo.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

/**
 * 全局异常处理：所有 Controller 抛出的异常都在这里收口，
 * 返回统一的 { code, message, data, timestamp } 结构。
 *
 * 注意：/ai/* 是流式文本接口，错误由 AiErrorText 转成文本，不经过这里。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：code 由抛出方决定 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException e) {
        return build(e.getCode(), e.getMessage());
    }

    /** Service 层抛的 404 / 400（如"会话不存在"） */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Result<Void>> handleStatus(ResponseStatusException e) {
        return build(e.getStatusCode().value(), e.getReason());
    }

    /** 请求体 JSON 错误、缺少参数、参数类型不对 */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<Result<Void>> handleBadRequest(Exception e) {
        return build(400, "请求参数有误：" + rootMessage(e));
    }

    /** 上传文件超限 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> handleUploadTooLarge(MaxUploadSizeExceededException e) {
        return build(413, "文件太大，请上传更小的文件");
    }

    /** 兜底：未知异常记日志，前端只看到友好提示 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnknown(Exception e) {
        log.error("未处理的异常", e);
        return build(500, "服务暂时不可用，请稍后重试");
    }

    private ResponseEntity<Result<Void>> build(int code, String message) {
        String text = (message == null || message.isBlank()) ? "请求失败" : message;
        return ResponseEntity.status(code).body(Result.fail(code, text));
    }

    /** 取最底层的异常信息，避免包装类的话看不出问题 */
    private String rootMessage(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? e.getClass().getSimpleName() : cause.getMessage();
    }
}
