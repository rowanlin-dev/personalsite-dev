# PersonalSite · 蜂潮网络科技工作室的技术博客与作品集

基于 **SSM + Vue 3** 的前后端分离个人站点，集技术博客、项目作品展示与后台管理于一体；适合想参考「Java 后端 + Vue 前端 + 腾讯云 COS 图床」完整落地方案的开发者。

> 🔗 **在线示例**：[www.minipluto.cn](https://www.minipluto.cn/) — 本项目的生产站点，可直接体验前台博客、作品集与标签图谱。

<details>
<summary>🖼️ 线上站点截图（点击展开：首页 / 技术栈图谱 / 后台管理）</summary>

**首页**

![首页 Hero](screenshots/01-homepage-hero.png)

**技术栈图谱**（悬停节点联动高亮，内核填充=熟练度、外环厚度=使用频率）

![技术栈图谱](screenshots/02-tech-stack-map.png)

**后台管理**（仪表盘 / 文章管理 / 项目管理 / 技能管理；账号名、统计数据、文章与项目标题、技能熟练度等敏感信息已用不透明色块完全覆盖）

![后台仪表盘](screenshots/03-admin-dashboard.png)

![后台文章管理](screenshots/04-admin-articles.png)

![后台项目管理](screenshots/05-admin-projects.png)

![后台技能管理](screenshots/06-admin-skills.png)

</details>

> **关键词**：Java · Spring · SpringMVC · MyBatis · Vue 3 · Element Plus · Pinia · MySQL 8 · 腾讯云 COS · Markdown · 个人博客 · 作品集 · 全栈开发 · 前后端分离

---

## 项目简介

本项目最初为 Java Web 课程设计，后持续迭代为可生产的个人站点，采用前后端分离架构：

- **后端**：Spring 6 + SpringMVC 6 + MyBatis 3.5 + Druid + MySQL 8
- **前端**：Vue 3 + Element Plus + Pinia + Vue Router + Axios
- **文件存储**：腾讯云 COS
- **运行环境**：JDK 17 + Tomcat 10.1.x

核心功能包括：文章管理、项目作品展示、技术栈管理、网站配置、管理员登录认证、Markdown 富文本编辑、图片云存储、分页查询与排序、访客反馈收集等。

---

## 近期主要更新

- **后台反馈管理体验优化（v2.1.1）**：左侧菜单「反馈管理」显示待处理数量角标，标记已处理 / 删除后实时更新；列表操作列三按钮单行化、删除改描边样式，长项目名截断避免行高不齐。
- **访客反馈表单（v2.1.0）**：展示站新增统一反馈页，可提交问题 / 功能建议 / 疑问；数据落自建 MySQL `feedback` 表，后台「反馈管理」支持筛选、查看详情、标记已处理与导出 CSV。三层防刷（会话冷却 + IP/页面冷却 + IP 滑动窗口）+ 蜜罐字段，匿名可提交。后台菜单带待处理数量角标（处理完即时更新）。
- **发布流水线优化（v1.0.0）**：前端发布新增 `--fast` 提升（生产机 coscli 并行 sync，322 对象约 15min → 约 4.5s），密钥一键注入，发布四步收敛为一条命令。
- **匿名点赞 + 三层防刷**：无需登录即可点赞；会话去重 + IP/文章 10min 冷却 + IP 全局 1min 30 次限流。
- **文章目录窗交互升级**：桌面端目录固定左侧可展开/收起，移动端浮动目录图标 + 抽屉。
- **素材库收录（Q4）**：新建文章保存后自动把 draft- 前缀图片迁移到正式前缀；同桶 COS 链接可一键收录进素材库。
- **统一标签体系**：技能、文章标签、项目技术栈统一由 `tag` 表管理，支持父标签、别名、技术栈标识、图谱展示标识。
- **技术栈图谱交互升级**：悬停节点时关联节点与连线联动高亮，其余节点与连线自动变暗。
- **后台仪表盘**：展示文章/项目/技能/标签总数、累计阅读量、累计点赞数。
- **前台微信二维码**：在首页联系入口悬停展示后台配置的微信二维码。
- **敏感配置脱敏**：数据库、COS 等配置集中放到 `.env`，避免提交到 Git。
- **首页头像配置**：后台网站配置支持上传头像并控制是否展示。

## 版本

- 当前版本：**v2.1.1**（脱敏重建公开版；完整变更记录见仓库 Release 页）。

## 文档说明

> 详细设计文档、API 文档、生产部署 Runbook、阶段规划、功能记录等内部资料**不随本仓库公开**。如有需要，请联系作者获取。

## 反馈与建议

发现问题或有功能建议，欢迎通过以下任一方式：

- **提交 Issue**：[新建 Issue](https://github.com/rowanlin-dev/personalsite-dev/issues/new/choose)，按模板填写（Bug 报告 / 功能建议）。
- **在线反馈表单**：访问线上站点的反馈页（无需登录、无需 GitHub 账号），适合不方便开 Issue 的访客。

反馈记录统一收在后台「反馈管理」中，会定期查看。

---

## 快速开始

### 1. 初始化数据库

```bash
mysql -u root -p < schema.sql
```

默认管理员账号：`admin` / `<DEFAULT_ADMIN_PASSWORD>`（见 `.env.example` 占位，首次登录强制改密）

> 注：旧版迁移脚本 `migrate_v1_to_v2.sql` 已删除，新环境直接执行 `schema.sql` 即可。

### 2. 配置环境变量（.env）

项目使用 `.env` 集中管理数据库、COS 等敏感配置。

1. 复制模板文件：

```bash
cp .env.example .env
```

2. 编辑 `.env`，填入真实值：

```properties
# 腾讯云 COS 配置
COS_SECRET_ID=your-secret-id
COS_SECRET_KEY=your-secret-key
COS_BUCKET=your-bucket-name
COS_REGION=your-region
COS_DOMAIN=your-cos-domain
COS_PUBLIC_PREFIX=public/
COS_PRIVATE_PREFIX=private/

# 数据库配置
JDBC_USERNAME=your-db-username
JDBC_PASSWORD=your-db-password
```

3. `.env` 已被 `.gitignore` 忽略，不会提交到 Git；部署时只需在运行目录提供 `.env` 即可。

> 说明：`jdbc.properties` 与 `cos.properties` 中已改为占位符，实际值由 `.env` 在运行时覆盖。

### 3. 用 IDEA 2025 启动后端

#### 方式一：打开根目录（推荐）

1. 打开 IDEA 2025 → `File` → `Open`，选择项目根目录 `PersonalSite`。
2. 等待 Maven 自动识别多模块项目（右下角提示 `Import Changes` 时点击导入）。
3. 配置 JDK：
   - `File` → `Project Structure` → `Project` → SD K 选择 `JDK 17`。
4. 配置 Tomcat 10：
   - 右上角 `Add Configuration...` → `+` → `Tomcat Server` → `Local`。
   - `Application server` 选择本地 `apache-tomcat-10.1.x` 目录。
   - JRE 选择 17。
   - `Deployment` → `+` → `Artifact` → 选择 `personal-site-backend:war exploded`。
   - `Application context` 建议填 `/`，方便前端代理调用 `/api`。
5. **关键：配置 `.env` 路径**
   - 在 Tomcat 运行配置的 `VM options` 中添加：
     ```
     -DAPP_ENV_PATH=<项目根目录>/.env
     ```
     请根据实际路径修改。
   - 或者在 `Server` 标签页将 `Working directory` 设置为项目根目录（包含 `.env` 的目录）。
6. 点击运行按钮，启动 Tomcat，后端地址为 `http://localhost:8080`。

#### 方式二：只导入后端模块

如果只想运行后端，也可以直接打开 `File` → `Open`，选择 `personal-site-backend` 目录。此时 artifact 同样是 `personal-site-backend:war exploded`，部署方式与上面一致。

> **注意**：因为后端读取的是 `file:${APP_ENV_PATH:./.env}`，若 Tomcat 启动目录不是项目根目录，必须配置 `VM options` 中的 `-DAPP_ENV_PATH`，否则启动时会报 `Could not load properties`（找不到 `.env`）。

### 4. 打包后端（可选）

```bash
cd personal-site-backend
mvn clean package
```

将生成的 `target/PersonalSite.war` 部署到 Tomcat 10 的 `webapps/` 目录。

部署时同样需要确保 `.env` 可被加载：
- 将 `.env` 放到 Tomcat 启动目录（通常为 `bin` 目录）；或
- 在 `setenv.bat` / `setenv.sh` 中设置 `APP_ENV_PATH`；或
- 直接设置系统环境变量（如 `COS_SECRET_ID`、`JDBC_USERNAME` 等）。

### 5. 启动前端

```bash
cd personal-site-frontend
npm install
npm run dev
```

前台：`http://localhost:5173`
后台：`http://localhost:5173/admin/login`

---

## 生产发布（前端）

> 本节所述发布脚本与生产配置（主机、密钥、桶名）属运维资产，**不随本仓库公开**。
> 下面是流程概要，供理解架构参考；自行部署时按此思路用任意上传工具实现即可。

前端生产托管在腾讯云 COS + CDN，发布走「版本化前缀 + 并行提升」：

```text
1. 构建：cd personal-site-frontend && npm run build        → 产出 dist/
2. 上传：把 dist/ 同步到 COS 的 /releases/<时间戳>/ 前缀（版本化，可回滚）
3. 提升：把 /releases/<时间戳>/ 并行 sync 到桶根          → 对外生效
4. 刷新：CDN 刷新首页与两个域名的入口
```

- 版本化前缀的价值：发布不覆盖旧版，出问题只需把上一个 release 重新提升即可回滚。
- 提升用 coscli 并行 sync（数百对象数秒完成），比 coscmd 逐对象 copy 快两个数量级。
- 密钥不落盘：从生产机 `.env` 读取后以环境变量注入当前进程，用完即弃。


---

## 项目结构

```
PersonalSite/
├── personal-site-backend/       ← SSM 后端
│   ├── src/main/java/com/ims/   ← Controller / Service / Mapper / Entity
│   ├── src/main/resources/      ← Spring / MyBatis / JDBC 配置
│   │   └── sql/                 ← 增量迁移脚本（已有库升级用）
│   └── pom.xml
├── personal-site-frontend/      ← Vue 3 前端
│   ├── src/
│   │   ├── api/                 ← 接口封装
│   │   ├── views/               ← 页面
│   │   ├── router/              ← 路由
│   │   └── store/               ← Pinia 状态
│   └── package.json
├── docs/                        ← 文档（本地私有，不随仓库公开）
├── schema.sql                   ← 数据库初始化脚本
├── .env                         ← 本地敏感配置（不提交）
├── .env.example                 ← .env 模板
└── README.md
```
