# 提交到 GitHub 前的优化与注意事项

> 按当前仓库实际文件盘点。优先级：**P0 必须处理**，P1 建议，P2 锦上添花。

---

## P0 — 提交前一定要做

### 1. 先把隐私和密钥挡在门外（最重要）

| 位置 | 问题 | 处理 |
|---|---|---|
| `spring-ai-demo/uploads/vectorstore.json`（19KB） | 向量库快照，里面是你上传的 PDF 内容 | **不要提交**，加进 `.gitignore` |
| `spring-ai-demo/uploads/8/` 等会话目录 | 按 chatId 分的 PDF / 照片文件 | **不要提交** |
| `spring-ai-demo/个人资料.pdf`（示例名） | 个人资料文档，RAG 的原始素材 | 已从仓库忽略；README 里说明用户需自行上传 |
| `spring-ai-demoweb/src/image/jj.jpg` | 头像照片，可能是真实人物 | 同上：确认授权，或换成通用头像 |
| `application.yaml` 第 9 行 | `password: 12345678` 明文数据库密码 | 改成 `${DB_PASSWORD}`，提供 `.env.example`，README 写清怎么设 |
| `application.yaml` 第 16 行 | 阿里云百炼的 base-url | 不算密钥，但建议改成配置项，方便别人换自己的模型 |

> 顺手检查一遍：`tal` 类文件及 `target/classes/application.yaml` 里也有同样的密码副本（target 已被忽略，没问题）。
> 提交前用 `git status` 和 `git diff --cached` 逐项确认，别用 `git add .` 一把梭。

### 2. 补齐 `.gitignore`

现在的 `.gitignore` 分别在两个子项目里，**仓库根目录没有**。

根目录 `D:\spring-ai-demo\.gitignore` 建议加：

```gitignore
# IDE / 工具
.idea/
.workbuddy/
.vscode/
*.iml

# 构建产物
dist/
node_modules/
target/
*.log

# 本地环境与隐私数据
.env
.env.*
!**.env.example
spring-ai-demo/uploads/
```

前端 `.gitignore` 补上 `.idea/`（目前只有 `node_modules`、`dist`、`*.local`、`.DS_Store`）。

### 3. 写一份根目录 README

现在只有 `docs/` 里的讲解文档，**没有项目入口 README**。别人点进仓库第一眼需要知道：

- 这是什么（Spring AI + Vue 3 的情侣助手 demo，7 个应用）
- 技术栈（Boot 4.2 / Spring AI 2.x / MyBatis-Plus / MySQL 8 / Java 17 / Vue 3 / Vite）
- 跑起来的步骤：JDK 17 → MySQL 建库 → 依次执行 `sql/init_session.sql`、`init_message.sql`、`init_date.sql`、`init_life.sql` → 设 `OPENAI_API_KEY`、`DB_PASSWORD` → `mvn spring-boot:run` → `npm install && npm run dev`
- 截图 / GIF（首页 + 聊天页各一张，效果比文字强）
- 已知限制：**没有登录鉴权**、向量库是单机快照、模型按量计费

### 4. 加 LICENSE

没有 LICENSE 的文件默认"保留所有权利"，别人不敢用。个人项目推荐 MIT，根目录放 `LICENSE`，README 里标明。
如果头像 / PDF 是第三方素材，LICENSE 里要额外说明素材版权不归你。

### 5. 清理会让人困惑的配置

| 问题 | 位置 | 建议 |
|---|---|---|
| `spring-ai.version=2.1.0` 没用上，BOM 实际是 `2.0.3` | `pom.xml:31,98` | 统一成一个，或改成 `${spring-ai.version}` |
| Lombok 固定 `1.18.22`，JDK 21 下编译失败 | `pom.xml:85` | 去掉版本号交给父 POM 管理（我们构建时只能用 JDK 17） |
| 注释掉的 deepseek / ollama 依赖 | `pom.xml:45-53` | 要么删掉，要么在 README 里说"可扩展多模型" |
| `.gitattributes` 引用了 `mvnw`，但仓库里没有 mvnw 脚本 / jar | 后端根目录 | 用 `mvn -N wrapper:wrapper` 生成完整 wrapper，别人不用装 Maven |
| SQL 注释写 `CHAT/IMAGE/DOCUMENT/CODE`，实际枚举是 `CHAT/GAME/ACTIVITY/KNOWLEDGE` | `init_session.sql` 等 | 改注释 |

### 6. 初始化 Git 时核对一次

工作区目前还不是 git 仓库。建议：

```bash
git init
git status                 # 看有没有把 uploads / .idea / node_modules 加进来
git add README.md LICENSE docs src pom.xml sql package.json package-lock.json vite.config.js index.html .gitignore ...
git status --short         # 逐项确认后再 commit
```

---

## P1 — 建议加上

1. **GitHub Actions CI**：两个 job
   - 后端：`JAVA_HOME` 用 JDK 17，`mvn -B -DskipTests compile`（现有 `SpringAiDemoApplicationTests` 会连数据库，直接跑 `mvn test` 会失败，先在 CI 里跳过或改造它）
   - 前端：`npm ci && npm run build`
2. **把那个空的 `@SpringBootTest` 改掉**：现在它会尝试加载完整上下文（要 MySQL + API Key）。改成纯单元测试或加 `@Disabled`，否则别人 clone 后一跑测试就红。
3. **`.env.example`**：列出 `OPENAI_API_KEY`、`DB_PASSWORD`、可选的模型 base-url；README 引用它。
4. **Dependabot**：`.github/dependabot.yml`，每周检查 Maven 和 npm 依赖更新。
5. **Issue / PR 模板**：让别人知道怎么提 bug、怎么描述复现步骤。
6. **数据库初始化整理**：4 个 SQL 脚本分散在 `sql/`，建议加一个 `sql/init_all.sql` 按顺序引用，或上 Flyway（不过 Flyway 要改 pom，收益看你是否打算长期维护）。
7. **部署说明**：前端 dev 靠 Vite 代理转发 `/ai`、`/api`；线上要么把 `dist/` 交给 Nginx 反代后端，要么让 Spring 托管静态资源并配 CORS。README 里写清楚，否则别人部署后接口 404。

---

## P2 — 锦上添花

- **Docker Compose**：一条命令起 MySQL + 后端 + 前端（Nginx），彻底解决"环境装不起来"。
- **示例数据**：提供脱敏后的样例 PDF 和约会地点/项目种子数据，clone 下来就能演示 RAG 和工具调用，而不是空界面。
- **Swagger**：接上 P0-4 的计划，别人能直接在网页上试接口。
- **登录鉴权**：目前所有接口裸奔；如果部署到公网，至少加个简单 token，否则任何人都能删你的会话和照片。
- **README 截图**：首页、聊天流式、成就墙三张图，转化效果最好。
- **.codeql / secret scanning**：GitHub 仓库设置里打开，自动扫密钥泄露。

---

## 一句话总结

最该动手的三件事：**把 `uploads/` 和个人 PDF/照片移出仓库 + 数据库密码改成环境变量**、**补根目录 README 和 LICENSE**、**修掉 pom 的版本不一致与 JDK 21 编译问题**。
其余（CI、Docker、Swagger）都可以在项目跑通之后再慢慢加。

---

## 附：提交前自检清单

- [ ] `git status` 里没有 `node_modules/`、`dist/`、`target/`、`uploads/`、`.idea/`
- [ ] 全仓库搜不到明文密码、API Key
- [ ] 根目录有 README 和 LICENSE
- [ ] `.env.example` 里的变量名和 `application.yaml` 对得上
- [ ] 用 JDK 17 能 `mvn compile`，用 Node 能 `npm run build`
- [ ] 4 个 SQL 脚本能按顺序执行完
- [ ] README 的步骤自己照着走一遍能跑起来
