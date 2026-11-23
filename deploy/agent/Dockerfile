# 独立发布入口，不依赖或修改 agent/ 下用户自己的 Dockerfile。
ARG GO_BUILD_IMAGE=golang:1.27.4-alpine
FROM ${GO_BUILD_IMAGE} AS build
WORKDIR /src
COPY agent/go.mod agent/go.sum ./
COPY agent/vendor/ ./vendor/
COPY agent/*.go ./
RUN CGO_ENABLED=0 go build -mod=vendor -trimpath -o /out/nginxlens-agent .

FROM scratch
COPY --from=build /etc/ssl/certs/ca-certificates.crt /etc/ssl/certs/ca-certificates.crt
COPY --from=build /out/nginxlens-agent /nginxlens-agent
WORKDIR /app
ENV NGINXLENS_DATA_DIR=/app/data
USER 65532:65532
ENTRYPOINT ["/nginxlens-agent"]
