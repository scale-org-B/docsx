# OnlyOffice 资源目录

本目录存放 **OnlyOffice Personal 9.3（WASM 版）** 的全部静态资源，用于项目中文档的浏览器端在线预览/比对。

> **重要**：本目录已纳入 git 版本控制（约 1.2GB，含字体/WASM 等二进制，不频繁更新）。
> **克隆本项目后即可直接使用，无需再从任何外部仓库拉取资源。**

---

## 一、克隆项目后要做什么

**答案：什么都不用做。** 资源已随仓库就绪，直接按项目根 README 启动后端即可。

### 1. 本地开发模式

```bash
# 项目根目录
cd backend
mvn spring-boot:run
```

后端启动后，OnlyOffice 资源由 Spring Boot 直接托管：

| 访问路径 | 实际目录 | 说明 |
|----------|----------|------|
| `http://localhost:8999/onlyoffice/**` | `onlyoffice/` | 原始资源 |
| `http://localhost:8999/onlyoffice-custom/**` | `onlyoffice-custom/` | 本项目定制补丁（覆盖同名原始资源） |

默认从 `file:../onlyoffice/` 读取（相对于后端工作目录 `backend/`，即指向本目录）。如需指向其他位置，设置环境变量：

```bash
export DOCSX_ONLYOFFICE_PATH=file:/absolute/path/to/onlyoffice/
```

> 配置项见 `backend/src/main/resources/application.yml` 的 `docsx.onlyoffice-path`，
> 映射逻辑见 `backend/src/main/java/com/docsx/config/WebConfig.java`。

### 2. Docker 部署模式

```bash
# 项目根目录
docker-compose up -d --build
```

`Dockerfile` 第 34 行 `COPY onlyoffice/ ./onlyoffice/` 会把本目录打进镜像，
容器内通过 `--docsx.onlyoffice-path=file:/app/onlyoffice/` 提供服务。
**同样无需任何额外准备动作。**

---

## 二、静态资源说明

### 目录结构

```
onlyoffice/
├── 9.3.0.133-<hash>/      # 编译产物（约 1.2GB，主体）
│   └── vendor/
│       ├── web-apps/      # 编辑器前端 JS（~650M）
│       ├── fonts/         # 字体文件（~327M，按索引命名，无扩展名）
│       └── sdkjs/         # 文档处理 SDK（~185M）
├── assets/                # 公共静态资源
├── blank/                 # 空白文档模板
├── docs/                  # OnlyOffice 自带文档
├── office.html            # 独立编辑器入口
├── onlyoffice.html        # 嵌入式预览入口
├── precompress.sh         # 预压缩脚本（仅 nginx 场景需要，见下）
├── LICENSE.txt
└── README.md              # 本文件
```

### 关于 precompress.sh（可选）

`precompress.sh` 会为大于 100KB 的 `.wasm/.js` 及字体文件生成 `.br`/`.gz` 压缩副本，
供 nginx 的 `brotli_static` / `gzip_static` 模块直接返回。

- **本项目默认架构是 Spring Boot 直接托管静态资源（无 nginx），因此通常无需运行此脚本。**
- 仅当你自行在项目前方加了 nginx 并启用 `brotli_static/gzip_static` 时，才需要：

  ```bash
  # 在本目录下执行（需要安装 brotli 与 gzip 命令行工具）
  bash onlyoffice/precompress.sh
  ```

- 生成的 `*.br` / `*.gz` 是派生产物，已在 `.gitignore` 中排除，不会进入仓库。

---

## 三、升级 OnlyOffice 版本

OnlyOffice 资源不频繁更新。如需升级到新版本，使用项目根的升级脚本：

```bash
# 项目根目录
bash scripts/update-onlyoffice.sh              # 升级到脚本内默认版本
bash scripts/update-onlyoffice.sh 9.3.0.140    # 升级到指定版本（tag）
```

脚本会从源仓库拉取指定版本覆盖本目录，完成后用 git 提交即可（旧版本由 git 历史保留，可随时 `git revert` 回滚）。

> 如需更换源仓库镜像，设置环境变量 `ONLYOFFICE_REPO` 后再运行脚本。

---

## 四、当前版本信息

- **版本**：9.3.0.133
- **目录标识**：`9.3.0.133-24e34b4f401d86dfb31def637358e2fa`
- **源**：[qiufengxiaozhu/OnlyofficePersonal](https://github.com/qiufengxiaozhu/OnlyofficePersonal)（tag `9.3.0.133`）
- **纳入仓库日期**：2026-08-12
- **目录大小**：约 1.2GB

---

## 五、定制化

如需对 OnlyOffice 做定制（注入 JS、改默认语言/主题、覆盖特定资源），
请把文件放到项目根的 `onlyoffice-custom/` 目录（已纳入 git），它会被映射到 `/onlyoffice-custom/**`，
与原始资源分离，便于维护。详见 `onlyoffice-custom/README.md`。
