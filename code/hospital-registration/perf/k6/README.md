# k6 性能压测

## 测试目标

- NFR-01：预约提交，目标 `P95 <= 300ms`、失败率 `< 1%`
- NFR-02：号源查询，目标 `P95 <= 200ms`、失败率 `< 1%`

## 前置准备

预约提交压测支持指定单个排班 `SCHEDULE_ID`，或使用 `SCHEDULE_START_ID`、`SCHEDULE_COUNT` 轮询多个临时单号源排班，并在成功后自动取消释放号源；
号源查询压测需要指定 `DEPT_ID` 和 `WORK_DATE`。

在 Compose 网络中运行：

```powershell
docker run --rm --network hospital-registration_default `
  -v "${PWD}\perf\k6:/scripts" `
  -e BASE_URL=http://nginx `
  -e SCHEDULE_START_ID=临时排班起始ID `
  -e SCHEDULE_COUNT=1600 `
  -e RATE=80 -e DURATION=20s `
  grafana/k6 run /scripts/appointment-submit.js

docker run --rm --network hospital-registration_default `
  -v "${PWD}\perf\k6:/scripts" `
  -e BASE_URL=http://nginx `
  -e DEPT_ID=1 `
  -e WORK_DATE=测试日期 `
  -e RATE=80 -e DURATION=20s `
  grafana/k6 run /scripts/source-query.js
```

脚本会为每个写请求生成独立的 `X-Request-Nonce`，并为预约创建生成独立的 `Idempotency-Key`，满足 JWT 防重放与预约幂等要求。

## 实测结果

2026-12-15 实测（k6 v2.4.0，80 iterations/s，持续 20 秒）：

- NFR-01 预约提交：1601 次，业务成功率 100%，HTTP 失败率 0%，P95 `60.13ms`，P99 `110.78ms`
- NFR-02 号源查询：排班列表 P95 `6.12ms`、号源余量 P95 `6.55ms`，业务成功率 100%，HTTP 失败率 0%

完整环境、P99、QPS 与复现说明见 [性能压测报告](../PERFORMANCE_REPORT.md)。
