# 监控与告警运行手册

## 启动监控栈

```sh
docker compose -f docker-compose.yml \
  -f monitoring/docker-compose.monitoring.yml \
  --profile monitoring up -d
```

- Prometheus：`http://127.0.0.1:9090`
- Alertmanager：`http://127.0.0.1:9093`

端口只监听服务器本机。远程查看通过 SSH 本地端口转发：

```sh
ssh -L 9090:127.0.0.1:9090 -L 9093:127.0.0.1:9093 user@server
```

## 指标来源

- Spring Boot Actuator：`/actuator/prometheus`
- HTTP QPS、错误率、P95：`http_server_requests_seconds_*`
- 号源缓存异常：`hospital_source_cache_negative_total`
- JVM、连接池、进程指标由 Micrometer 自动采集

Nginx 对公网访问 `/actuator/prometheus` 返回 403；Prometheus 通过容器网络直连后端。

## 已配置告警

| 告警 | 条件 |
|---|---|
| HospitalBackendDown | 后端指标抓取失败持续 1 分钟 |
| HospitalHttp5xxRateHigh | 5xx 比例超过 5% 持续 5 分钟 |
| HospitalAppointmentP95High | 预约提交 P95 超过 300ms 持续 5 分钟 |
| HospitalRateLimitTriggered | 429 响应持续超过 1 次/秒 |
| HospitalSourceCacheNegative | 5 分钟内出现号源缓存负数计数 |

Alertmanager 默认接收器仅保留告警，不发送外部通知；生产环境在 `monitoring/alertmanager.yml` 中补充邮件或 Webhook 接收器。
