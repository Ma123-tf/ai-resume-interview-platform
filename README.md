# 面试帮 · AI 求职简历优化与模拟面试平台

一个基于大模型的求职辅助平台：上传简历后由 AI 完成解析、优化和岗位匹配，结合目标岗位进行多轮模拟面试并生成复盘报告，同时提供面试题库、岗位库、面试心得社区、会员与后台管理能力。

项目采用前后端分离架构，后端为 Spring Boot 3，前端为 Vue 3 + Vite，大模型使用 OpenAI 兼容接口。

## 界面预览

| 首页 | 模拟面试 | 面试心得社区 |
| --- | --- | --- |
| ![首页](docs/screenshots/home.png) | ![模拟面试](docs/screenshots/interview.png) | ![面试心得社区](docs/screenshots/community.png) |

## 功能特性

### 简历与岗位

- 上传 PDF / Word / TXT 简历，AI 解析为结构化信息
- 按目标岗位和附加要求优化简历，输出优化版内容与诊断建议
- 简历与岗位 JD 匹配打分，标注匹配优势和短板
- 简历版本记录、岗位收藏与投递管理
- 会员可导出 PDF（依赖中文字体配置）

### 模拟面试与面试辅助

- 自定义目标岗位、面试类型、难度和题量
- AI 面试官结合简历内容连续追问，支持流式输出
- 面试结束后生成维度评分、优势、不足与提升建议
- 真人面试辅助：实时语音识别 + 回答思路提示（可选，依赖阿里云 NLS）

### 题库、岗位库与社区

- 按行业、岗位、难度、题型检索面试题，查看参考答案和答题要点
- 岗位库支持检索、详情查看、收藏和投递
- 面试心得社区支持发帖、点赞、评论和话题筛选

### 会员、后台与安全

- 月度 / 半年 / 年度会员套餐与模拟支付，支持订单记录
- 后台管理：数据看板、用户、题库、岗位、公告、轮播图、反馈、订单
- JWT 双 Token（Access + Refresh）+ Redis 黑名单
- 登录失败锁定，接口级登录 / VIP / 管理员权限控制
- 阿里云 OSS 存储简历、头像和导出文件

## 技术栈

| 层 | 技术 |
| --- | --- |
| 前端 | Vue 3、Vite 5、Element Plus、Pinia、Vue Router 4、Axios |
| 后端 | Spring Boot 3.3.5、MyBatis-Plus 3.5.7、MySQL 8、Redis、JJWT、BCrypt |
| 文件与 AI | 阿里云 OSS SDK、PDFBox、Apache POI、阿里云 NLS、OpenAI 兼容接口 |
| 构建 | Maven 3.9+、npm |

## 架构概览

```mermaid
flowchart LR
    U[浏览器] --> F[Vue 3 + Vite]
    F -->|/api 代理| B[Spring Boot]
    B --> DB[(MySQL)]
    B --> R[(Redis)]
    B --> AI[大模型<br/>OpenAI 兼容接口]
    B --> OSS[阿里云 OSS]
    B --> ASR[阿里云 NLS<br/>可选]
```

## 目录结构

```text
.
├── back/                          # Spring Boot 后端
│   ├── pom.xml
│   ├── config/
│   │   └── application-dev.example.yml   # 本地敏感配置示例（不会提交真实配置）
│   └── src/main/
│       ├── java/com/ai/resume/
│       │   ├── controller/        # REST 接口
│       │   ├── service/           # 业务逻辑
│       │   ├── entity/ mapper/    # 数据实体与 Mapper
│       │   ├── ai/                # 大模型客户端
│       │   ├── oss/               # OSS 文件服务
│       │   ├── payment/           # 模拟支付
│       │   ├── security/          # JWT、拦截器、权限注解
│       │   └── config/ common/ util/
│       └── resources/
│           ├── application.yml        # 主配置，敏感项使用环境变量占位
│           └── application-dev.yml    # 数据源 / Redis 配置
├── front/                         # Vue 3 + Vite 前端
│   ├── package.json
│   ├── vite.config.js
│   └── src/
│       ├── api/ store/ router/ layout/ components/ views/
├── docs/
│   ├── screenshots/               # README 界面截图
│   ├── uml/                       # 用例图、架构图、ER 图等
│   └── 产品设计方案.txt
├── V3.0.sql                       # 建表 + 初始化数据
├── 接口文档.md
└── 登录认证设计方案.md
```

## 环境要求

- JDK 17+
- Maven 3.9+
- Node.js 18+ 与 npm
- MySQL 8.0+
- Redis 6.0+
- 可选：阿里云 OSS（上传、头像、导出功能需要）
- 可选：阿里云智能语音交互 NLS（真人面试辅助需要）

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/Ma123-tf/ai-resume-interview-platform.git
cd ai-resume-interview-platform
```

### 2. 初始化数据库

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS ai_resume_platform_v3 DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p ai_resume_platform_v3 < V3.0.sql
```

SQL 会创建 25 张表并写入默认管理员、会员套餐、题库和岗位等初始化数据。

### 3. 配置后端

项目只提交了配置模板，真实密钥不会被上传。有两种配置方式，任选一种。

**方式一：本地配置文件（推荐）**

```bash
# Windows PowerShell
Copy-Item back/config/application-dev.example.yml back/config/application-dev.yml
# macOS / Linux
cp back/config/application-dev.example.yml back/config/application-dev.yml
```

然后编辑 `back/config/application-dev.yml`，填写 MySQL 密码、大模型 API Key 和 OSS 凭证。Spring Boot 运行时会自动加载该文件，且 `back/config/` 已被 `.gitignore` 忽略。

**方式二：环境变量**

不创建本地配置文件，直接通过环境变量提供配置。至少需要设置以下变量：

| 变量 | 说明 |
| --- | --- |
| `DB_PASSWORD` | MySQL 密码 |
| `AI_API_KEY` | 大模型 API Key |
| `OSS_ACCESS_KEY_ID` | 阿里云 OSS AccessKey ID |
| `OSS_ACCESS_KEY_SECRET` | 阿里云 OSS AccessKey Secret |
| `OSS_BUCKET` | OSS Bucket 名称 |
| `OSS_BASE_URL` | OSS 访问域名 |
| `JWT_SECRET` | JWT 签名密钥，至少 32 个字符，生产环境务必替换 |

常用的可选配置：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/ai_resume_platform_v3?...` | MySQL 连接串 |
| `DB_USERNAME` | `root` | MySQL 用户名 |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Redis 地址 |
| `REDIS_PASSWORD` | 空 | Redis 密码 |
| `AI_BASE_URL` | `https://api.deepseek.com` | OpenAI 兼容接口地址 |
| `AI_MODEL` / `AI_FAST_MODEL` | `deepseek-flash` | 默认模型 / 结构化任务模型 |
| `OSS_ENDPOINT` | `oss-cn-beijing.aliyuncs.com` | OSS 区域节点 |
| `EXPORT_FONT_PATH` | `C:/Windows/Fonts/msyh.ttc` | PDF 导出使用的中文字体 |
| `SERVER_PORT` | `8080` | 后端端口 |
| `ASR_APP_KEY` / `ASR_ACCESS_KEY_ID` / `ASR_ACCESS_KEY_SECRET` | 空 | 真人面试辅助，未使用时无需配置 |

大模型需兼容 `/chat/completions` 接口，可以替换为 DeepSeek、通义千问、OpenAI 或其他兼容服务。OSS 使用最小权限的 RAM 用户即可，不要使用主账号 AccessKey。

### 4. 启动后端

```bash
cd back
mvn spring-boot:run
```

后端默认监听 `http://localhost:8080`。也可以先打包再运行：

```bash
mvn clean package -DskipTests
java -jar target/resume-platform-backend.jar
```

> `back/config/application-dev.yml` 基于当前工作目录加载，请在 `back/` 目录下启动，或通过 `--spring.config.additional-location` 指定配置位置。

### 5. 启动前端

```bash
cd front
npm install
npm run dev
```

前端默认监听 `http://localhost:5173`，Vite 已把 `/api` 代理到 `http://localhost:8080`。打开 `http://localhost:5173` 即可使用。

### 6. 登录后台

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `admin123` |

管理员登录后可在左下角进入「后台管理」。生产部署前必须修改默认密码，并替换 `JWT_SECRET`。

## 主要接口

统一响应结构为 `{ code, msg, data }`，`code = 200` 表示成功；分页结构为 `{ list, total, pages, pageNum, pageSize }`。

| 模块 | 路径 |
| --- | --- |
| 认证 | `POST /api/user/register`、`/login`、`/token/refresh`、`/logout` |
| 用户 | `GET/PUT /api/user/info`、`PUT /api/user/password` |
| 简历 | `POST /api/resume/upload`、`/optimize/{id}`、`/{id}/match`、`GET /api/resume/export/{id}` |
| 面试 | `POST /api/interview/session`、`/session/{id}/chat`、`/session/{id}/finish`、`GET /api/interview/session/{id}` |
| 题库 | `GET /api/question/category`、`/list`、`/hot`、`/{id}` |
| 岗位 | `GET /api/jd/list`、`/hot`、`/{id}` |
| 投递 / 收藏 | `/api/apply/*`、`/api/favorite/*` |
| 会员 | `/api/member/plan/list`、`/api/member/order/*` |
| 社区 | `/api/community/*` |
| 内容 / 反馈 | `/api/notice/list`、`/api/banner/list`、`/api/feedback/*` |
| 管理后台 | `/api/admin/*`（需管理员） |

完整字段和请求示例见 [接口文档.md](接口文档.md)，认证与权限设计见 [登录认证设计方案.md](登录认证设计方案.md)。

## 部署

### 后端

```bash
cd back
mvn clean package -DskipTests
java -jar target/resume-platform-backend.jar --spring.profiles.active=prod
```

生产环境建议通过环境变量注入密钥，并使用 systemd、容器等方式守护进程。

### 前端

```bash
cd front
npm run build
```

将 `front/dist/` 部署到 Nginx，并把 `/api/` 反向代理到后端。示例：

```nginx
server {
    listen 80;
    server_name your-domain.com;

    root /var/www/resume-platform/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```

## 注意事项

- 免费用户每日 1 次简历优化、2 次模拟面试，会员不限次数，额度由 `QuotaService` 控制。
- PDF 导出、部分高级功能需要 VIP。
- 中文字体：`EXPORT_FONT_PATH` 需指向系统可用中文字体，Linux 可改为 Noto CJK 字体路径。
- AI 解析、匹配、优化、复盘均要求模型输出 JSON；模型异常时接口返回 503「AI 服务繁忙」。
- 未配置 OSS 时，简历上传、头像上传和导出等功能会失败，但其他功能仍可启动。
- 支付目前为模拟模式（`PAYMENT_MODE=mock`），正式上线前需接入真实支付渠道。

## 安全说明

- 本仓库不包含数据库密码、大模型 API Key、OSS/NLS AccessKey、JWT 真实密钥或本地报告文件。
- `back/config/`、`back/target/`、`front/node_modules/`、`front/dist/`、`.tmp/` 和日志文件已被忽略。
- 不要把真实密钥提交到 Git。配置请使用环境变量或本地 `back/config/application-dev.yml`。
- 如果密钥曾经出现在公开仓库或聊天记录中，请立即在对应平台轮换。
