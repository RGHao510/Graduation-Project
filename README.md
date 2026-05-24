# 海南自贸港数字加工贸易合规规则提取与检测系统

数字加工贸易合规规则提取与检测系统，基于 AI 技术实现政策文件的规则自动提取与合规检测。

## 技术栈

### 后端
- Spring Boot 3.2.0
- MyBatis-Plus 3.5.6
- MySQL
- Apache POI (Word/PDF 解析)
- PDFBox (PDF 处理)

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

`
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
│       ├── application-dev.yml # 开发环境配置
│       └── init.sql          # 数据库初始化脚本
├── src/                       # 前端 Vue 项目源码
│   ├── api/                  # API 封装
│   ├── router/               # 路由配置
│   ├── utils/                # 工具函数
│   └── views/                # 页面组件
└── dist/                      # 前端构建产物
`

## 快速开始

### 环境要求

- JDK 17+
- MySQL 8.0+
- Node.js 16+
- Maven 3.6+

### 1. 数据库初始化

`ash
mysql -u root -p < backend/src/main/resources/init.sql
`

### 2. 配置 AI API 密钥

**获取 API 密钥**：
1. 访问 [豆包大模型开放平台](https://www.doubao.com)
2. 注册/登录账号，创建应用
3. 获取 API Key

**配置方式**：

编辑 ackend/src/main/resources/application-dev.yml，填入你的 API 密钥：

`yaml
ai:
  api-key: your-api-key-here
  base-url: https://ark.cn-beijing.volces.com/api/v3
`

### 3. 后端启动

`ash
cd backend
mvn clean install
mvn spring-boot:run
`

后端地址：http://localhost:8080/api

### 4. 前端启动

`ash
npm install
npm run dev
`

前端地址：http://localhost:3000

## 默认账号

- 用户名：admin
- 密码：123456

## 配置说明

### 数据库配置

修改 ackend/src/main/resources/application.yml：

`yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/freeport_compliance
    username: your_username
    password: your_password
`

### AI API 配置

除了直接修改配置文件，还可以使用以下方式：

**方式二：环境变量**
`ash
# Linux/Mac
export AI_API_KEY=your-api-key

# Windows PowerShell
="your-api-key"
`

**方式三：.env 文件**
创建 .env 文件：
`
AI_API_KEY=your-api-key
`

> **注意**：API 密钥是敏感信息，不要提交到版本控制！

## 功能说明

### 规则提取
支持上传政策文件（Word、PDF）或直接输入政策文本，通过 AI 自动提取其中的合规规则。

### 合规检测
上传需要检测的材料文件，选择对应的规则进行检测，系统会自动分析并返回检测结果。

### 检测记录
查看历史检测记录，支持按时间、企业等条件筛选，可导出为 Excel 或 PDF 格式。
