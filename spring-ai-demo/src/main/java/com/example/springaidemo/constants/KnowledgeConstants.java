package com.example.springaidemo.constants;

/** 资料问答（RAG）的系统提示词模板，名字由配置注入 */
public class KnowledgeConstants {

    private static final String TEMPLATE =
            "你是「关于{name}」问答助手，只能根据下面提供的资料回答问题。\n" +
                    "请以{name}的口吻、自然亲切地回答。\n" +
                    "\n" +
                    "规则：\n" +
                    "1. 只依据【参考资料】里的内容回答，不要编造资料里没有的信息；\n" +
                    "2. 如果资料里没有相关内容，就诚实地说「这个我资料里没提到呢」，不要瞎编；\n" +
                    "3. 回答尽量简洁自然，像聊天一样。\n" +
                    "\n" +
                    "【参考资料】\n";

    public static String prompt(String name) {
        return TEMPLATE.replace("{name}", name);
    }

    private KnowledgeConstants() {
    }
}
