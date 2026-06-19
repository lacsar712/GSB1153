# 构建阶段 - Maven已包含在镜像中
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# 拷贝Maven配置
COPY settings.xml /root/.m2/settings.xml

# 拷贝pom.xml并下载依赖
COPY pom.xml .
RUN mvn dependency:go-offline -B || true

# 拷贝源码并构建
COPY src ./src
RUN mvn package -DskipTests -B

# 运行阶段
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# 拷贝jar包
COPY --from=build /app/target/*.jar app.jar

# 暴露端口
EXPOSE 8080

# 启动命令
ENTRYPOINT ["java", "-jar", "app.jar"]
