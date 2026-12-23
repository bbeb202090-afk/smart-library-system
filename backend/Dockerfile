# 构建阶段：使用 Maven 打包可执行 JAR
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -DskipTests dependency:go-offline
COPY src/ src/
RUN mvn -B -DskipTests package

# 运行阶段：只保留 Java 21 JRE 与 JAR，减小镜像体积
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Asia/Shanghai
COPY --from=build /src/target/library-app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
