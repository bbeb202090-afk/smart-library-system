# 前端构建 + Nginx 运行镜像
# 构建上下文为项目根目录，因此可以同时读取 frontend/ 与 deploy/nginx.conf

# ---------- 构建阶段 ----------
FROM node:22-alpine AS build
WORKDIR /src

# 提交 package-lock.json，npm ci 可复现依赖版本
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ ./
RUN npm run build

# ---------- 运行阶段 ----------
FROM nginx:stable-alpine

# 全量 Nginx 配置（含 events 与 http 段）覆盖默认配置
COPY deploy/nginx.conf /etc/nginx/nginx.conf
COPY --from=build /src/dist/ /usr/share/nginx/html/

# Nginx 访问日志与错误日志目录，容器启动后由命名卷接管持久化
RUN mkdir -p /var/log/library-nginx \
    && chown -R nginx:nginx /var/log/library-nginx

EXPOSE 80
