# 在具备 ZXL 依赖的环境中先构建 jar；此镜像阶段不访问 Maven 仓库。
ARG JAVA_RUNTIME_IMAGE=suzzxl.com:8443/library/eclipse-temurin:21-jre
FROM ${JAVA_RUNTIME_IMAGE}
ARG JAR_FILE=nginxlens-server/target/nginxlens-server-0.1.0-SNAPSHOT.jar
RUN mkdir -p /var/log/nginxlens /var/lib/nginxlens/files \
    && chown 10001:10001 /var/log/nginxlens /var/lib/nginxlens/files
WORKDIR /app
COPY --chmod=0444 ${JAR_FILE} /app/server.jar
USER 10001:10001
# 启动时用 docker run --env-file .env 注入服务配置，变量见同目录 .env.example。
ENTRYPOINT ["java", "-jar", "/app/server.jar"]
