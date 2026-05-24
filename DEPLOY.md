# 海南自贸港数字加工贸易合规规则提取与检测系统部署说明

## 系统架构
- 前端：Vue3 + Element Plus + Vite
- 后端：Spring Boot 3 + MyBatis-Plus + MySQL

## 部署步骤

### 1. 数据库初始化
1. 登录MySQL数据库
2. 执行 `backend/src/main/resources/init.sql` 脚本创建数据库和表结构
3. 验证数据库是否创建成功

### 2. 后端部署
1. 进入后端目录：`cd backend`
2. 安装依赖：`mvn clean install`
3. 打包项目：`mvn package`
4. 运行项目：`java -jar target/freeport-compliance-1.0.0.jar`

### 3. 前端部署
1. 进入前端目录：`cd ..`
2. 安装依赖：`npm install`
3. 开发环境运行：`npm run dev`
4. 生产环境构建：`npm run build`

## 环境变量配置

### 后端环境变量
- `AI_API_KEY`：AI API密钥，用于规则提取功能

### 前端配置
- 前端API代理配置在 `vite.config.js` 中，默认代理到 `http://localhost:8080/api`

## 访问地址
- 前端：`http://localhost:3000`
- 后端API：`http://localhost:8080/api`

## 默认账号
- 用户名：admin
- 密码：123456

## 项目结构

### 前端结构
- `src/api`：API封装
- `src/views`：页面组件
- `src/components`：公共组件
- `src/router`：路由配置

### 后端结构
- `com.hainan.freeport.controller`：控制器
- `com.hainan.freeport.service`：业务逻辑
- `com.hainan.freeport.mapper`：数据访问
- `com.hainan.freeport.entity`：实体类
- `com.hainan.freeport.util`：工具类

## 核心功能
1. 规则提取：从政策文件中提取合规规则
2. 合规检测：检测货物或企业是否符合合规规则
3. 规则管理：管理和维护合规规则
4. 检测记录：查看和管理检测记录
5. 个人中心：管理用户信息