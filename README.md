# SimWeb

**Modular Lightweight Server** — 一个基于 Jetty 的模块化、轻量化 Java Web 服务器框架。

核心引擎自动扫描 `plugins/` 目录，为每个插件启动独立的 Jetty 服务器实例。插件与核心完全解耦，即插即用，每个插件可拥有独立端口、独立 Servlet/Filter 和专属配置文件。

---

## Features

- **插件化架构** — 核心只做加载与管理，业务逻辑全部由插件实现
- **每插件独立 Jetty** — 每个插件独占一个 Jetty 实例、独立端口，完全隔离
- **交互式控制台** — 启动后进入 CMD 风格控制面板，通过指令管理插件
- **热加载** — 运行时动态加载/卸载/重载插件，无需重启
- **前端一体** — 插件可同时提供 REST API + 静态资源服务
- **YAML 配置** — 核心配置 `simweb.yml` + 插件配置 `config.yml`，统一使用 YAML
- **轻量无侵入** — 仅依赖 Jetty + SnakeYAML，核心体积极小

---

## Quick Start

### 环境要求

- JDK 17+
- Maven 3.6+

### 构建

```bash
git clone <repo-url>
cd SimWeb
mvn package
```

### 运行

```bash
java -jar target/SimWeb-1.0-SNAPSHOT.jar
```

启动后进入控制台界面：

```
  ╔═══════════════════════════════════╗
  ║     SimWeb v1.0.0 (Build 20260513)      ║
  ║     Modular Lightweight Server    ║
  ╚═══════════════════════════════════╝

SimWeb> 
```

---

## 控制台命令

| 命令 | 说明 |
|------|------|
| `help`, `?` | 显示帮助信息 |
| `plugins`, `list` | 列出所有已加载的插件 |
| `load <name>` | 从 `plugins/<name>/` 加载并启用插件 |
| `unload <name>` | 卸载指定插件 |
| `reload <name>` | 重新加载指定插件 |
| `info` | 查看系统信息（版本、运行时间、内存等） |
| `cls`, `clear` | 清屏 |
| `shutdown`, `exit` | 优雅关闭服务器 |

---

## 插件开发指南

### 项目结构

一个插件就是一个独立的 Maven 项目，部署到 `plugins/<插件名>/` 目录下：

```
plugins/<your-plugin>/
├── plugin.yml          # 插件描述文件（必需）
├── config.yml          # 插件专属配置文件（可选）
├── your-plugin.jar     # 打包后的插件 JAR
└── web/                # 静态资源目录（可选）
```

### plugin.yml 格式

```yaml
name: my-plugin          # 插件名称
version: 1.0.0          # 版本号
main: com.example.MyPlugin  # 主类全限定名（必需实现 SimPlugin 接口）
port: 8082              # 独立端口号
description: "My first plugin"  # 描述
```

### 添加 Maven 依赖

```xml
<dependency>
    <groupId>cn.dawnstring</groupId>
    <artifactId>SimWeb</artifactId>
    <version>1.0-SNAPSHOT</version>
    <scope>provided</scope>
</dependency>
```

### 实现 SimPlugin 接口

```java
package com.example;

import cn.dawnstring.simweb.api.PluginContext;
import cn.dawnstring.simweb.api.SimPlugin;

public class MyPlugin implements SimPlugin
{
    @Override
    public void onLoad(PluginContext context)
    {
        context.log("Loading...");
    }

    @Override
    public void onEnable(PluginContext context)
    {
        // 注册 REST API
        context.addServlet("/api/*", new MyServlet());

        // 注册过滤器
        context.addFilter("/*", new MyFilter());

        // 注册静态资源
        context.addStaticResourcePath("/*", context.getDataFolder() + "/web");

        // 读取插件配置
        String appName = (String) context.getConfig().get("appName");

        context.log("Enabled!");
    }

    @Override
    public void onDisable(PluginContext context)
    {
        context.log("Disabled");
    }
}
```

### PluginContext API

| 方法 | 说明 |
|------|------|
| `getPluginName()` | 获取插件名称 |
| `getDataFolder()` | 获取插件数据目录（即 `plugins/<name>/`） |
| `getConfig()` | 获取 `config.yml` 配置内容 |
| `addServlet(pathSpec, servlet)` | 注册 Servlet |
| `addFilter(pathSpec, filter)` | 注册 Filter |
| `addStaticResourcePath(pathSpec, resourceBase)` | 注册静态资源路径 |
| `log(message)` | 记录 INFO 日志 |
| `log(message, throwable)` | 记录 ERROR 日志 |

---

## 项目结构

```
SimWeb/
├── pom.xml                        # 核心依赖: Jetty + SnakeYAML
├── simweb.yml                     # 核心配置文件（自动生成）
├── README.md                      # 本文件
│
├── src/main/java/cn/dawnstring/simweb/
│   ├── Application.java           # 入口 main()
│   ├── SimWeb.java                # 核心编排（启动/关闭/控制台）
│   │
│   ├── api/                       # SPI 公开接口
│   │   ├── SimPlugin.java         #   插件接口
│   │   └── PluginContext.java     #   插件上下文
│   │
│   ├── config/Config.java         # YAML 核心配置
│   ├── logger/Log.java            # 日志系统
│   ├── console/ConsoleHandler.java# 交互式控制台
│   │
│   ├── plugin/                    # 插件管理系统
│   │   ├── PluginMeta.java        #   元数据模型
│   │   ├── PluginLoader.java      #   插件加载器
│   │   ├── PluginContextImpl.java #   上下文实现
│   │   └── PluginManager.java     #   生命周期管理器
│   │
│   └── server/PluginJettyServer.java # 每插件 Jetty 封装
│
├── plugins/                       # 插件部署目录（运行时）
│   └── demo/                      # 示例插件
│       ├── plugin.yml
│       ├── config.yml
│       └── web/index.html
│
└── demo-plugin/                   # 示例插件项目源码
    └── src/main/java/.../demo/
        ├── DemoPlugin.java
        ├── HelloServlet.java
        └── InfoServlet.java
```

---

## 构建可执行 JAR

当前使用 `maven-jar-plugin` 打包，如需包含依赖（fat JAR），可添加 `maven-shade-plugin`：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-shade-plugin</artifactId>
    <version>3.6.0</version>
    <executions>
        <execution>
            <phase>package</phase>
            <goals><goal>shade</goal></goals>
        </execution>
    </executions>
</plugin>
```

---

## License

MIT
