# SimWeb 项目介绍

## 概述

SimWeb 是一个**模块化、轻量化、高性能**的 Java Web 服务器框架。它采用 "Core + Plugin" 的架构模式——核心引擎负责插件发现与生命周期管理，每个插件运行在独立的 Jetty 服务器实例中，拥有自己的端口、Servlet 容器和配置体系。

这种设计使得插件之间彼此完全隔离，一个插件的崩溃不会影响其他插件；插件开发者只需关注业务逻辑，无需关心服务器底层细节。

---

## 设计哲学

### 模块化

SimWeb 将服务器拆解为两个层次：

- **Core（核心层）**：提供插件加载、生命周期管理、日志、配置等基础设施
- **Plugin（插件层）**：实现具体业务功能，如 REST API、静态页面、WebSocket 等

核心不包含任何业务逻辑，所有功能通过插件扩展。用户可根据需求开发插件，放入 `plugins/` 目录即可生效。

### 轻量化

- 核心仅依赖 Jetty（嵌入式 Servlet 容器）和 SnakeYAML（YAML 解析）两个库
- 无 Spring、无 Tomcat、无重量级框架
- 启动速度快，内存占用低
- 插件独立打包，核心体积不受插件影响

### 高性能

- 每个插件独享一个 Jetty 实例，避免请求相互干扰
- 基于 Jakarta Servlet 5.0+ 规范，可充分利用虚拟线程（Java 21+）
- NIO 非阻塞 I/O，线程开销小
- 静态资源零拷贝传输（DefaultServlet）

---

## 系统架构

```
┌──────────────────────────────────────────────────────────────┐
│                          Application                         │
│                         (main 入口)                           │
└──────────────────────────┬───────────────────────────────────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────────────┐
│                         SimWeb                               │
│                    (核心编排控制器)                             │
│                                                              │
│  ┌────────────┐  ┌────────────┐  ┌────────────────────────┐ │
│  │   Config   │  │    Log     │  │     ConsoleHandler     │ │
│  │  (simweb   │  │  (日志系统) │  │   (交互式控制台面板)    │ │
│  │   .yml)    │  │            │  │                        │ │
│  └────────────┘  └────────────┘  └────────────────────────┘ │
└──────────────────────────┬───────────────────────────────────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────────────┐
│                      PluginManager                           │
│                      (插件管理器)                              │
│                                                              │
│  ┌──────────────────────────────────────────────────────┐   │
│  │                    PluginLoader                       │   │
│  │  扫描 plugins/ 目录 → 解析 plugin.yml → 加载 JAR     │   │
│  └──────────────────────────────────────────────────────┘   │
└──────────────────────────┬───────────────────────────────────┘
                           │
              ┌────────────┼────────────┐
              ▼            ▼            ▼
┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐
│  PluginJetty     │ │  PluginJetty    │ │  PluginJetty    │
│  Server          │ │  Server         │ │  Server         │
│  (端口 8081)     │ │  (端口 8082)    │ │  (端口 8083)    │
│                  │ │                 │ │                 │
│  ┌───────────┐  │ │ ┌───────────┐  │ │ ┌───────────┐  │
│  │ Plugin A  │  │ │ │ Plugin B  │  │ │ │ Plugin C  │  │
│  │ Servlet   │  │ │ │ Servlet   │  │ │ │ Servlet   │  │
│  │ Filter    │  │ │ │ Filter    │  │ │ │ Filter    │  │
│  │ 静态资源   │  │ │ │ 静态资源  │  │ │ │ 静态资源  │  │
│  └───────────┘  │ │ └───────────┘  │ │ └───────────┘  │
└─────────────────┘ └─────────────────┘ └─────────────────┘
```

---

## 核心模块详解

### 1. 核心启动流程

```
Application.main()
  │
  ▼
new SimWeb()
  ├── Config  → 读取 simweb.yml / 生成默认配置
  ├── Log     → 初始化日志（控制台 + 文件，按天切割）
  └── PluginManager → 初始化插件加载器
  │
  ▼
simweb.start()
  ├── 初始化核心配置
  ├── pluginManager.loadAndEnableAll()
  │     ├── PluginLoader 扫描 plugins/ 下所有子目录
  │     ├── 解析每个目录中的 plugin.yml
  │     ├── 加载 JAR 并创建 URLClassLoader
  │     └── 对每个合法插件：
  │           ├── 实例化 SimPlugin
  │           ├── 创建 PluginContextImpl（注入 Server/配置/日志）
  │           ├── 调用 plugin.onLoad()
  │           ├── 调用 plugin.onEnable()（插件在此注册 Servlet/Filter）
  │           └── 启动独立 Jetty 服务器
  │
  ├── 注册 JVM ShutdownHook
  │
  └── console.start()  →  进入控制台循环（SimWeb>）
```

### 2. 插件管理系统

#### PluginLoader（插件加载器）

职责：扫描 `plugins/` 目录，解析描述文件，创建类加载器。

工作步骤：
1. 遍历 `plugins/` 下每个子目录
2. 读取 `plugin.yml`，校验必要字段（name、main、port）
3. 读取 `config.yml`（可选），解析为 Map
4. 收集目录下所有 `.jar` 文件
5. 创建 `URLClassLoader`，以核心类加载器为父加载器
6. 返回 `PluginUnit` 封装体

关键设计：每个插件拥有独立的 `URLClassLoader`，实现了 **类级别隔离** — 不同插件可以使用同一个第三方库的不同版本而不会冲突。

#### PluginManager（插件管理器）

职责：插件生命周期控制，支持运行时动态操作。

```
状态机:
  ┌──────────┐    loadPlugin()    ┌───────────┐
  │  未加载   │ ────────────────→ │  已加载    │
  └──────────┘                   │  + 运行中  │
       ▲                        └─────┬─────┘
       │  unloadPlugin()              │
       └──────────────────────────────┘
       
        reloadPlugin() = unloadPlugin() + loadPlugin()
```

对外提供的方法：

| 方法 | 说明 |
|------|------|
| `loadAndEnableAll()` | 加载并启用所有插件 |
| `loadPlugin(name)` | 按目录名动态加载单个插件 |
| `unloadPlugin(name)` | 卸载（先停止 Jetty，再调用 onDisable） |
| `reloadPlugin(name)` | 重新加载（卸载 + 加载） |
| `findPlugin(name)` | 按名称查找已加载的插件 |
| `getActivePlugins()` | 获取所有已加载插件的列表 |
| `disableAll()` | 逆序停止所有插件 |

#### PluginJettyServer（独立服务器封装）

每个插件对应一个 `PluginJettyServer` 实例，封装了 Jetty 的 `Server` + `ServletContextHandler`：

**启动时序：**
1. 创建 Jetty `Server` 对象
2. 绑定 `ServerConnector` 到插件指定的端口
3. 创建 `ServletContextHandler`（contextPath = "/"）
4. 遍历注册表，注册所有 Servlet / Filter / 静态资源
5. 调用 `server.start()` 启动

**资源隔离：** 不同插件的 Servlet、Filter、静态资源完全独立，互不可见。

### 3. 配置体系

#### 核心配置 `simweb.yml`

```yaml
logDir: logs          # 日志输出目录
pluginsDir: plugins   # 插件存放目录
```

首次运行自动生成，之后修改即时生效（仅需重读）。

#### 插件配置 `config.yml`

每个插件可在自己的目录下放置 `config.yml`，通过 `PluginContext.getConfig()` 获取。

#### 插件描述 `plugin.yml`

```yaml
name: demo            # 插件名称，用于 load/unload/reload 命令
version: 1.0.0        # 版本号
main: com.example.MyPlugin  # 主类（必须实现 SimPlugin）
port: 8081            # 独立端口号（必须）
description: "..."    # 描述（可选）
```

### 4. 日志系统

`Log` 类提供轻量级日志能力：

- 控制台输出（带时间戳和级别）
- 文件日志（按天切割，如 `logs/2026-05-13.log`）
- 级别：INFO / WARN / ERROR
- 异常堆栈追踪

### 5. 交互式控制台

`ConsoleHandler` 是一个运行在主线程中的命令循环：

- 显示 `SimWeb>` 提示符
- 使用 `Scanner(System.in)` 读取用户输入
- 解析命令并分发到 PluginManager
- 支持 `shutdown` / `exit` 优雅退出
- JVM ShutdownHook 保证 Ctrl+C 时也能安全关闭

---

## 插件生命周期详解

```
时间线:
                        插件目录被发现
                              │
                              ▼
                   ┌──────────────────────┐
                   │  1. 解析 plugin.yml   │
                   │  2. 加载 JAR 文件     │
                   │  3. 创建 ClassLoader  │
                   └──────────────────────┘
                              │
                              ▼
                   ┌──────────────────────┐
                   │  4. 实例化 SimPlugin  │
                   │  5. 创建 PluginContext│
                   │  6. 创建 JettyServer  │
                   └──────────────────────┘
                              │
                   ┌──────────▼──────────┐
                   │    onLoad(context)   │  ← 插件在此做初始化准备
                   └─────────────────────┘
                              │
                   ┌──────────▼──────────┐
                   │   onEnable(context)  │  ← 在此注册 Servlet/Filter
                   └─────────────────────┘
                              │
                   ┌──────────▼──────────┐
                   │   server.start()    │  ← Jetty 开始监听端口
                   │   端口开放，接受请求  │
                   └─────────────────────┘
                              │
                         ... 运行中 ...
                              │
                   ┌──────────▼──────────┐
                   │   server.stop()     │  ← 停止接受新请求
                   └─────────────────────┘
                              │
                   ┌──────────▼──────────┐
                   │  onDisable(context)  │  ← 释放资源
                   └─────────────────────┘
                              │
                   ┌──────────▼──────────┐
                   │    从列表移除        │
                   └─────────────────────┘
```

---

## 数据流示例

### 请求处理流程

假设有一个 Demo 插件运行在 8081 端口，注册了 `/api/hello` 接口：

```
Client (浏览器/curl)
    │
    │  GET http://localhost:8081/api/hello
    ▼
Jetty Server (端口 8081，仅属于 Demo 插件)
    │
    ├── 匹配 Servlet 映射
    │
    ├──→ /api/hello → HelloServlet.doGet()
    │       │
    │       ├── 设置 Content-Type: application/json
    │       ├── 构造 JSON 响应
    │       └── 写入 response body
    │
    └──→ 返回 HTTP 200 + JSON
         {"message":"Hello from SimWeb Demo Plugin!","status":"ok"}
```

### 静态资源请求

```
Client
    │
    │  GET http://localhost:8081/index.html
    ▼
Jetty Server (端口 8081)
    │
    └──→ DefaultServlet
            │
            └──→ 从资源目录读取 index.html
                 → 返回 HTTP 200 + HTML
```

---

## 技术栈

| 组件 | 选型 | 版本 | 说明 |
|------|------|------|------|
| Servlet 容器 | Jetty | 11.0.24 | 嵌入式，启动快，支持 Jakarta Servlet 5.0 |
| 配置解析 | SnakeYAML | 2.3 | YAML 1.1 解析器 |
| 构建工具 | Maven | 3.6+ | 标准构建 |
| 运行环境 | JDK | 17+ | 支持虚拟线程（JDK 21+） |
| Servlet API | Jakarta Servlet | 5.0 | javax.servlet → jakarta.servlet |

---

## 与同类方案的对比

| 特性 | SimWeb | Spring Boot | 纯 Jetty |
|------|--------|-------------|----------|
| 启动速度 | 极快（<1s） | 较慢（依赖注入扫描） | 快 |
| 内存占用 | 低（~30MB） | 高（~150MB+） | 低 |
| 插件隔离 | 每插件独立 ClassLoader + 独立 Jetty | 同一容器 | 需手动实现 |
| 热部署 | 运行时 load/unload/reload | DevTools 有限支持 | 需自行实现 |
| 依赖数量 | 2 个 | 数十个 | 无额外 |
| 前端服务 | 插件自带静态资源 | 需额外配置 | 需手动编码 |

---

## 性能方向

- **虚拟线程**（Java 21+）：Jetty 支持虚拟线程，可大幅降低线程开销
- **零拷贝**：DefaultServlet 使用 `FileChannel.transferTo()` 零拷贝传输静态文件
- **异步 Servlet**：支持 `AsyncContext` 处理长连接，不阻塞线程池
- **按需加载**：插件仅在启用时初始化，不浪费资源

---

## 扩展建议

- **插件市场**：建立远程插件仓库，支持在线安装
- **指标收集**：为每个插件添加请求计数、延迟统计
- **自动端口分配**：当端口冲突时自动分配可用端口
- **插件依赖**：支持插件间的依赖声明与加载排序
- **安全沙箱**：对插件 ClassLoader 增加安全策略限制

---

*SimWeb — Modular, Lightweight, High-Performance.*
