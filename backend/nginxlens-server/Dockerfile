# 在具备 ZXL 依赖的环境中先构建 jar；此镜像阶段不访问 Maven 仓库。
ARG JAVA_RUNTIME_IMAGE=suzzxl.com:8443/library/eclipse-temurin:21-jre
FROM ${JAVA_RUNTIME_IMAGE}
ARG JAR_FILE=nginxlens-server/target/nginxlens-server-0.1.0-SNAPSHOT.jar
RUN mkdir -p /var/log/nginxlens /var/lib/nginxlens/files \
    && chown 10001:10001 /var/log/nginxlens /var/lib/nginxlens/files
WORKDIR /app
COPY --chmod=0444 ${JAR_FILE} /app/server.jar
USER 10001:10001
# Spring 在启动时解析 application-prod.yaml 中的环境变量占位符。
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 18080
ENTRYPOINT ["java", "-jar", "/app/server.jar"]
