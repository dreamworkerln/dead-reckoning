# P0-G: аппаратный OBD preflight на Linux

## Metadata

```json
{
  "id": "TODO_008",
  "title": "P0-G: аппаратный OBD preflight на Linux",
  "design": "ACCEPTED",
  "execution": "PARTIAL",
  "verification": "PARTIAL",
  "created": "2026-12-28",
  "updated": "2026-12-28",
  "architecture_coverage": {
    "impact": "NONE",
    "mechanisms": [
      {
        "id": "vehicle-odometry",
        "action": "REUSE"
      },
      {
        "id": "measurement-coordination",
        "action": "REUSE"
      }
    ],
    "result": "NOT_RUN",
    "assessment": "#architecture-coverage"
  },
  "milestone": "DR-1D/P0",
  "depends_on": [],
  "related_adrs": [
    {
      "id": "ADR-001",
      "relation": "AFFECTED_BY",
      "scope": "Research input source evidence, no production algorithm change."
    },
    {
      "id": "ADR-003",
      "relation": "AFFECTED_BY",
      "scope": "Standalone research only, no second production engine."
    }
  ],
  "validation_gates": [
    {
      "id": "TRANSPORT",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "PROBE_FIXTURE",
      "required": true,
      "result": "PASS",
      "evidence": "evidence/SOFTWARE_PREFLIGHT.md"
    },
    {
      "id": "STATIONARY_OBSERVATIONS",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "RECONNECT",
      "required": true,
      "result": "NOT_RUN"
    },
    {
      "id": "LIVE_PROFILE_EVIDENCE",
      "required": true,
      "result": "NOT_RUN"
    }
  ]
}
```

## Description

[G1 accepted](../../docs/architecture/systems/vehicle-odometry.md#последовательность-аппаратного-эксперимента-g1), [G2 proposed probe](../TODO_001_INITIAL_DESIGN/TODO.md#вопрос-g2-экспериментальная-программа-и-формат-измерений-proposal), [historical Car Scanner observations](../TODO_001_INITIAL_DESIGN/evidence/CAR_SCANNER_LOG_OBSERVATIONS.md). Standalone research, independent of A–F implementation. Owner approved preparing the bounded standalone Python probe before actual connection, both Classic RFCOMM/serial and BLE GATT using explicit endpoints, fake transport and JSONL agent control. Physical scans, pairing, connection and ECU runs remain gated by separate owner authority. Actual profile and stationary measurement recipe finalized after handshake. Historical Android success protocol 6, 010D, 7E8/7EB not actual Linux evidence. No arbitrary ECU commands, no VIN/DTC writes/clear, no raw personal data in Git, no background probing, no production duplication.

## Reuse / Deduplication

Current HEAD cea668f with local concurrent A work. Active TODO_001–007 no separate G research task, host/core/app smoke source only. G2 proposal and sanitized Car Scanner evidence reused; no duplicate production OBD engine, no external action. Check exact source and current scope before implementation.

## Scope

Accepted software preparation: isolated Linux Python OBD probe, explicit Classic RFCOMM/serial and BLE GATT endpoints, fake transport, offline test fixtures, bounded CLI and local JSONL control, private raw and compact reports. Physical acceptance criteria below are prospective; physical run, installation, production changes, publication and remote CI require separate authorization.

## Acceptance Criteria

- AC-01: TRANSPORT — owner-authorized actual Linux connection, confirmed transport/SPP service/channel if Classic, adapter response + distinct ECU response and confirmed protocol, support evidence. Actual adapter identity string not authenticity; no personal identifiers in compact report.
- AC-02: PROBE_FIXTURE — isolated bounded probe, one transaction/attempt, read-only allowlist, explicit cancellation/cleanup, JSONL raw and timestamps including arrival chunk data for H3, deterministic statistics, synthetic fragmented/timeout/orphan/multi-responder tests; no physical success implied.
- AC-03: STATIONARY_OBSERVATIONS — separately authorized parked vehicle benchmark 2/5/10 Hz candidates, 60s each with chosen repeats and stop condition; actual eligible speed values and supported PID, functional vs validated physical source only if approved, RTT/valid cadence/loss/skip distributions, actual limits and anomalies, sequential requests without optimization by default. No extrapolation of physical ECU freshness from host RTT.
- AC-04: RECONNECT — stationary controlled loss/restoration under authority, measure actual downtime and first valid sample, no unsafe action or forced test while driving, recover/stop bounded, preserve partial evidence.
- AC-05: LIVE_PROFILE_EVIDENCE — compact sanitized report plus actual private raw records provenance, select validated source/transport and empirical candidates for H rate/timeout/S/G/backoff and timestamp study; if blocked report explicit result without claiming success. No physical calibration accuracy claim without independent I reference.

## Plan

1. Prepare isolated Python probe now; implement RFCOMM/serial/BLE (explicit endpoint), fake and offline fixtures; no real Bluetooth interaction.
2. Owner confirms physical setup, authorizes actual scan/connection and exact stationary experiment scope. Validate transport, source and protocol before polling.
3. Authorized stationary experiments and report; park safely, no driver interaction. Road reference tests I separately. No forced completion on failed source.

## Architecture Coverage

Proposed NONE for isolated research; vehicle-odometry and measurement contract reused, no production changes; result NOT_RUN. Any proposed H profile/architecture change requires separately accepted normative update.

## Решение владельца / next action

2026-12-28: владелец ответил «да, приступай» на предложение заранее разработать самостоятельный OBD Probe с Classic RFCOMM/serial и BLE GATT, fake transport, offline tests и долгоживущим JSONL control. ACCEPTED for software scope, IN_PROGRESS, hardware NOT_RUN. Разрешены локальные разработка и тестирование fake, без installs, scan/pair/connect/ECU, remote CI/publish. Конкретный transport/endpoint и точный план физического эксперимента (участки, repeat/rates/thresholds) остаются отдельным принятием; AC-01/03–05 не считаются выполненными. Владелец G scope: ChatGPT; A/full CI: коллега.

## Progress

### Software checkpoint — 2026-12-28

`Probe README`, `Agent API`, [software evidence](evidence/SOFTWARE_PREFLIGHT.md).
AC-02 / PROBE_FIXTURE PASS locally: 33/33 offline test cases and independent subprocess JSONL smoke. AC-01/03–05, TRANSPORT, STATIONARY_OBSERVATIONS, RECONNECT (physical) and LIVE_PROFILE_EVIDENCE NOT_RUN. Software prepared; G remains execution PARTIAL / verification PARTIAL; neither production nor actual hardware profile validated. No production architecture implementation change. No physical activity or remote CI authorized/attempted. Next: owner-authorized stationary transport discovery/connection, then separate measurement decisions.
