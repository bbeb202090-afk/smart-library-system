# Railway 单服务部署：前端构建产物打入后端静态资源，运行阶段只保留 Java 21 JRE。
# 本地 Docker Compose 仍使用 backend/Dockerfile + frontend/Dockerfile + deploy/nginx.conf，互不影响。

# ---------- 前端构建 ----------
FROM node:22-alpine AS frontend-build
WORKDIR /fe
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# ---------- 后端构建（同时把前端 dist 放入 static） ----------
FROM maven:3.9-eclipse-temurin-21 AS backend-build
WORKDIR /src
COPY backend/pom.xml .
RUN mvn -B -DskipTests dependency:go-offline
COPY backend/src src/
COPY --from=frontend-build /fe/dist/ src/main/resources/static/
RUN mvn -B -DskipTests package

# ---------- 运行 ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Asia/Shanghai
COPY --from=backend-build /src/target/library-app.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
