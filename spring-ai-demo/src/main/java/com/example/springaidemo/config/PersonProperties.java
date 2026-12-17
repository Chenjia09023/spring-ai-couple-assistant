package com.example.springaidemo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 个性化配置：助手的名字和关系称谓从 application.yaml / 环境变量读取，
 * 不再写死在提示词里。见 README 的 APP_PERSON_NAME / APP_PERSON_RELATION。
 */
@ConfigurationProperties(prefix = "app.person")
public record PersonProperties(String name, String relation) {

    public String name() {
        return (name == null || name.isBlank()) ? "小助手" : name;
    }

    public String relation() {
        return (relation == null || relation.isBlank()) ? "朋友" : relation;
    }
}
