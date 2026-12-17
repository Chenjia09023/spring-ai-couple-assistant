package com.example.springaidemo.vo;

/**
 * 登录成功返回：token 给前端存起来，用户名/昵称用于界面显示。
 */
public record LoginVO(String token, String username, String nickname) {
}
