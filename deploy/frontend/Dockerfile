# DIST_DIR 必须已在本机 / CI 构建；不在镜像内安装 npm 依赖或自动构建。
ARG NGINX_IMAGE=nginx:1.28-alpine
FROM ${NGINX_IMAGE}
ARG DIST_DIR=frontend/dist-local
COPY deploy/frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY ${DIST_DIR}/ /usr/share/nginx/html/
RUN test -f /usr/share/nginx/html/index.html
EXPOSE 8080
