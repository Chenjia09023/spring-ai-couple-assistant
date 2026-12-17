package com.example.springaidemo.common;

import lombok.extern.slf4j.Slf4j;

/**
 * AI 流式接口的错误提示。
 *
 * /ai/* 返回的是 text/plain 裸文本流，一旦开始输出就没法再改 HTTP 状态码，
 * 所以这些接口用 onErrorResume 把异常换成一段友好文字发回前端；
 * 真正的异常细节只写进后端日志，不透给前端（防止泄露内部地址等信息）。
 */
@Slf4j
public final class AiErrorText {

    private AiErrorText() {
    }

    public static String of(Throwable e) {
        log.error("AI 流式调用失败", e);
        return "抱歉，模型服务暂时不可用，请稍后重试。";
    }
}
