# k6 性能压测

## 测试目标

- NFR-01：预约提交，目标 `P95 <= 300ms`、失败率 `< 1%`
- NFR-02：号源查询，目标 `P95 <= 200ms`、失败率 `< 1%`

## 前置准备

预约提交压测需要准备一个有足够可用号源的排班，例如临时排班 `SCHEDULE_ID`；
号源查询压测需要指定 `DEPT_ID` 和 `WORK_DATE`。

在 Compose 网络中运行：

```powershell
docker run --rm --network hospital-registration_default `
  -v "${PWD}\perf\k6:/scripts" `
  -e BASE_URL=http://nginx `
  -e SCHEDULE_ID=临时排班ID `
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

脚本会为每个写请求生成独立的 `X-Request-Nonce`，满足 JWT 防重放要求。

## 实测结果

2026-12-14 实测（k6 v2.4.0，80 iterations/s，持续 20 秒）：

- NFR-01 预约提交：1601 次，业务成功率 100%，HTTP 失败率 0%，P95 `79.09ms`
- NFR-02 号源查询：排班列表 P95 `12.19ms`、号源余量 P95 `14.85ms`，业务成功率 100%，HTTP 失败率 0%

完整环境、P99、QPS 与复现说明见 [性能压测报告](../PERFORMANCE_REPORT.md)。
