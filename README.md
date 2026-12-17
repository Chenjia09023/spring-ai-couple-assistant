# 情侣日常助手（Spring AI + Vue 3 示例项目）

一个把大模型包装成 Web 应用的全栈练习项目：通用问答、角色扮演小游戏、约会方案助手、资料问答（RAG），外加纪念日日历、时光相册和情侣成就墙。

> **隐私说明**：仓库里不包含真实姓名、照片和资料。助手名字、称呼、头像、数据库账号、模型地址全部通过配置项注入，见下方"配置项"章节。

---

## 功能一览

| 应用 | 说明 | 关键技术 |
|---|---|---|
| AI 聊天助手 | 以配置的人设进行流式对话 | ChatClient + ChatMemory + `Flux<String>` |
| 求生欲大考验 | 角色扮演小游戏，带评分和原谅值 | System Prompt + 文本解析 |
| 约会方案助手 | 查地点 / 查项目 / 生成备忘录 | Function Calling（`@Tool`） |
| 资料问答 | 上传 PDF，按会话隔离提问 | RAG：PDF 解析 + 向量检索 |
| 纪念日日历 | 月历标记、倒数日、每年重复 | CRUD + 前端日期计算 |
| 时光相册 | 上传照片、按日期浏览 | multipart 上传 + 文件存储 |
| 情侣成就墙 | 100 件小事打卡与进度 | 静态清单 + 打卡 CRUD |

## 技术栈

- **后端**：Spring Boot 4.2、Spring AI 2.x、MyBatis-Plus、MySQL 8、Java 17、Lombok
- **前端**：Vue 3（`<script setup>`）、Vite、vue-router
- **AI**：OpenAI 兼容接口（聊天模型 + 向量模型）、SimpleVectorStore + 本地快照

## 目录结构

```
.
├── spring-ai-demo/          # 后端
│   ├── sql/                 # 4 个建表脚本，按顺序执行
│   ├── src/main/java/...    # controller / service / mapper / entity / config / tool
│   ├── src/main/resources/application.yaml
│   └── uploads/             # 运行时生成（已忽略，不要提交）
├── spring-ai-demoweb/       # 前端
│   └── src/
│       ├── api/             # 网络请求（JSON + 流式文本）
│       ├── components/      # 可复用界面零件
│       ├── composables/     # 共享状态与聊天引擎
│       ├── config/app.js    # 名字 / 头像配置
│       └── views/           # 7 个应用页面
└── docs/                    # 讲解与规划文档
```

---

## 快速开始

### 1. 环境准备

- JDK **17**（推荐；当前 Lombok 版本在 JDK 21 下编译会失败）
- MySQL 8
- Node.js 18+
- 一个 OpenAI 兼容的模型服务（API Key）

### 2. 建库

在 MySQL 中按顺序执行后端 `sql/` 下的脚本：

```
sql/init_session.sql
sql/init_message.sql
sql/init_date.sql
sql/init_life.sql
```

脚本会创建数据库 `spring_ai_demo` 及全部数据表。

### 3. 配置后端

复制 `spring-ai-demo/.env.example` 里的变量名，在**系统环境变量或 IDE 运行配置**中设置：

| 变量 | 说明 |
|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 数据库连接 |
| `OPENAI_BASE_URL` / `OPENAI_API_KEY` | 模型服务地址与密钥 |
| `OPENAI_CHAT_MODEL` / `OPENAI_EMBEDDING_MODEL` | 聊天 / 向量模型名 |
| `APP_PERSON_NAME` / `APP_PERSON_RELATION` | 助手名字与称呼（用于 system prompt） |

> Java 不会自动读取 `.env` 文件，请在 IDE 的运行配置或系统环境变量里设置。

然后启动后端：

```bash
cd spring-ai-demo
mvn spring-boot:run
```

或在 IDEA 中直接运行 `com.example.springaidemo.SpringAiDemoApplication`。

### 4. 配置前端

```bash
cd spring-ai-demoweb
cp .env.example .env.local
npm install
```

按需修改 `.env.local`：

| 变量 | 说明 |
|---|---|
| `VITE_PERSON_NAME` | 界面上显示的助手名字 |
| `VITE_AVATAR_URL` | 头像地址；留空使用内置通用头像 |

> 想用自己的照片：把图片放到 `public/`，例如 `public/my-avatar.jpg`，设置 `VITE_AVATAR_URL=/my-avatar.jpg`。注意该文件不要提交到公开仓库。

### 5. 启动前端

```bash
npm run dev
```

打开 <http://localhost:5173>。开发环境下 `/ai`、`/api` 请求由 Vite 代理转发到 `http://localhost:8080`。



---

## 已知限制

- **没有登录鉴权**：接口是公开的，部署到公网前请先加鉴权，否则任何人都能增删会话和照片。
- **向量库是单机方案**：`SimpleVectorStore` + `uploads/vectorstore.json` 快照，多实例部署不共享；生产环境应换 Redis / PGVector。
