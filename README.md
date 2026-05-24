# 海南自贸港数字加工贸易合规规则提取与检测系统

Digital Processing Trade Compliance Rule Extraction and Detection System for Hainan Free Trade Port
数字加工贸易合规规则提取与检测系统，基于 AI 技术实现政策文件的规则自动提取与合规检测。

## 技术栈

### 后端
- Spring Boot 3.2.0
- MyBatis-Plus 3.5.6
- MySQL 8.0.33
- Apache POI (Word/PDF 解析)
- PDFBox (PDF 处理)
- 火山引擎豆包大模型 API（规则提取核心能力）

### 前端
- Vue 3
- Element Plus
- Vite
- ECharts
- Axios
- Vue Router

## 功能模块

- **用户管理**：系统用户的注册、登录、角色权限管理
- **企业管理**：用户与企业绑定关系管理
- **规则提取**：基于 AI 自动从政策文件中提取合规规则
- **合规检测**：上传材料并检测是否符合相关规则
- **检测记录**：查看历史检测记录及导出

## 项目结构

```
hainan2/
├── backend/                    # 后端 Spring Boot 项目
│   ├── src/main/java/com/hainan/freeport/
│   │   ├── config/           # 配置类
│   │   ├── controller/       # 控制器
│   │   ├── entity/           # 实体类
│   │   ├── mapper/           # MyBatis Mapper
│   │   ├── service/          # 服务层
│   │   └── util/             # 工具类
│   └── src/main/resources/
│       ├── application.yml    # 应用配置
│       └── init.sql          # 数据库初始化脚本
├── src/                       # 前端 Vue 项目源码
│   ├── api/                  # API 封装
│   ├── router/               # 路由配置
│   ├── utils/                # 工具函数
│   └── views/                # 页面组件
└── dist/                      # 前端构建产物
```

## 快速开始

### 环境要求

- JDK 17+
- MySQL 8.0+
- Node.js 16+
- Maven 3.6+

### 1. 数据库初始化

```bash
mysql -u root -p < backend/src/main/resources/init.sql
```

### 2. 后端启动

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

后端地址：http://localhost:8080/api

### 3. 前端启动

```bash
npm install
npm run dev
```

前端地址：http://localhost:3000

### 4. 生产环境构建

```bash
# 前端
npm run build

# 后端
cd backend
mvn package
java -jar target/freeport-compliance-1.0.0.jar
```

## 默认账号

- 用户名：admin
- 密码：123456

## 配置说明

### 后端配置

修改 `backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/freeport_compliance
    username: your_username
    password: your_password

ai:
  api-key: your-api-key
  base-url: https://ark.cn-beijing.volces.com/api/v3/chat/completions
```

### 前端配置

前端 API 代理配置在 `vite.config.js` 中，默认代理到 `http://localhost:8080/api`。

## 功能说明

### 规则提取
支持上传政策文件（Word、PDF）或直接输入政策文本，通过 AI 自动提取其中的合规规则。

### 合规检测
上传需要检测的材料文件，选择对应的规则进行检测，系统会自动分析并返回检测结果。

### 检测记录
查看历史检测记录，支持按时间、企业等条件筛选，可导出为 Excel 或 PDF 格式。
