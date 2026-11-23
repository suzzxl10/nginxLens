# 在具备 ZXL 依赖的环境中先构建 jar；此镜像阶段不访问 Maven 仓库。
ARG JAVA_RUNTIME_IMAGE=suzzxl.com:8443/library/eclipse-temurin:21-jre
FROM ${JAVA_RUNTIME_IMAGE}
ARG JAR_FILE=nginxlens-server/target/nginxlens-server-0.1.0-SNAPSHOT.jar
RUN mkdir -p /var/log/nginxlens /var/lib/nginxlens/files \
    && chown 10001:10001 /var/log/nginxlens /var/lib/nginxlens/files
WORKDIR /app
COPY --chmod=0444 ${JAR_FILE} /app/server.jar
USER 10001:10001
# 启动示例：docker run --env-file ./server.env -p 127.0.0.1:18080:18080 nginxlens-server:local
# server.env 必填：DB_URL、DB_USERNAME、DB_PASSWORD、REDIS_PASSWORD、MYBATIS_ENCRYPTOR_PASSWORD、PUBLIC_URL。
# 下列默认值可通过 --env-file 或 -e 覆盖，Spring 在启动时解析 YAML 占位符。
ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=18080 \
    LOG_FILE=/var/log/nginxlens/server.log \
    DB_POOL_INITIAL_SIZE=1 \
    DB_POOL_MIN_IDLE=1 \
    DB_POOL_MAX_ACTIVE=20 \
    DB_POOL_MAX_WAIT_MS=30000 \
    REDIS_HOST=redis \
    REDIS_PORT=6379 \
    REDIS_DATABASE=0 \
    REDIS_TIMEOUT=5s \
    WEBSOCKET_ENABLED=false
EXPOSE ${SERVER_PORT}
ENTRYPOINT ["java", "-jar", "/app/server.jar"]
