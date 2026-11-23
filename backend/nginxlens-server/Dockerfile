# 在具备 ZXL 依赖的环境中先构建 jar；此镜像阶段不访问 Maven 仓库。
ARG JAVA_RUNTIME_IMAGE=suzzxl.com:8443/library/eclipse-temurin:21-jre
FROM ${JAVA_RUNTIME_IMAGE}
ARG JAR_FILE=nginxlens-server-0.1.0-SNAPSHOT.jar
ARG APP_USER=nginxlens
RUN if [ -f /etc/alpine-release ]; then \
        addgroup -S -g 10001 "${APP_USER}" && adduser -S -D -H -u 10001 -G "${APP_USER}" -s /bin/false "${APP_USER}"; \
    else \
        groupadd -g 10001 "${APP_USER}" && useradd -M -u 10001 -g "${APP_USER}" -s /bin/false "${APP_USER}"; \
    fi \
    && mkdir -p /var/log/nginxlens /var/lib/nginxlens/files \
    && chown "${APP_USER}:${APP_USER}" /var/log/nginxlens /var/lib/nginxlens/files
WORKDIR /app
COPY ${JAR_FILE} /app/server.jar
RUN chmod 0444 /app/server.jar
USER ${APP_USER}:${APP_USER}
# 启动时用 docker run --env-file .env 注入服务配置，变量见同目录 .env.example。
ENTRYPOINT ["java", "-jar", "/app/server.jar"]
