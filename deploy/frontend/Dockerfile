# DIST_DIR 必须已在本机 / CI 构建；不在镜像内安装 npm 依赖或自动构建。
ARG NGINX_IMAGE=nginx:1.28-alpine
FROM ${NGINX_IMAGE}
ARG DIST_DIR=frontend/dist-local
COPY deploy/frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY ${DIST_DIR}/ /srv/frontend/
# 用产物中的入口脚本识别实际基路径，兼容自定义 DIST_DIR。
RUN set -eu; \
    if grep -q 'src="/nginxlens/assets/' /srv/frontend/index.html; then \
      base=/nginxlens; mkdir -p /srv/www; ln -s /srv/frontend /srv/www/nginxlens; \
    else \
      base=""; ln -s /srv/frontend /srv/www; \
    fi; \
    sed -i "s|__UI_BASE__|${base}|g" /etc/nginx/conf.d/default.conf; \
    test -f "/srv/www${base}/index.html"
EXPOSE 8080
