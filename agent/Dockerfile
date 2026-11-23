FROM golang:1.27.3 AS build

WORKDIR /src
COPY go.mod go.sum ./
COPY vendor/ ./vendor/
COPY *.go ./
RUN CGO_ENABLED=0 go build -mod=vendor -trimpath -o /out/nginxlens-agent .

FROM scratch
COPY --from=build /etc/ssl/certs/ca-certificates.crt /etc/ssl/certs/ca-certificates.crt
COPY --from=build /out/nginxlens-agent /nginxlens-agent
WORKDIR /app
# 部署时通过 docker run -e 或配置文件提供实际值，请勿将真实凭据写入镜像。
ENV NGINXLENS_URL="" \
    NGINXLENS_AGENT_ID="" \
    NGINXLENS_AGENT_TOKEN="" \
    NGINXLENS_DATA_DIR="/app/data"
USER 65532:65532
ENTRYPOINT ["/nginxlens-agent"]
