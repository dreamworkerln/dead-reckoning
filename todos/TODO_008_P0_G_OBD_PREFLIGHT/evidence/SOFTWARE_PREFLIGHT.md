# Software-only preflight — 2026-12-28

Scope: TODO_008 AC-02. Local uncommitted source fingerprint below; concurrent unrelated A work excluded. HEAD `cea668f3025755a045967dbe5176aa358ac0820f`. No physical Bluetooth scan/connect/pair/ECU, installs, remote CI or publication.

## Evidence

- `/usr/bin/python3 tools/obd-probe/obd_probe.py preflight`: software availability, Python 3.10, PySerial 3.5, Bleak 3.0.2, BlueZ 5.64 tools, RFCOMM socket API. Not D-Bus/controller/adapter reachability.
- `/usr/bin/python3 tools/obd-probe/obd_probe.py self-test`: 33 tests passed (2.324 s on final run). Fake scenarios and mock RFCOMM/BLE, virtual local PTY using PySerial. A temporary root guard regression (empty sandbox /tmp/.git marker) was corrected; final run PASS.
- Fake benchmark, one second per stage: 2/5/10 Hz, respectively 2/5/10 valid samples, no skipped slots, all stages completed. Synthetic scheduler smoke only, not a radio or ECU performance measurement.
- Actual independent local subprocess JSONL smoke (fake transport): hello, open, elm-test, ecu-test, poll 5 Hz for 0.4 s, close, shutdown; monotonic request ids, terminal statuses; 2 scheduled/sent/valid, 0 skipped, 0 km/h synthetic, exit 0 and summary.json present.
- AC-02 / PROBE_FIXTURE PASS. AC-01/03–05 NOT_RUN. Git project checks separate; Full CI for this tool not claimed.

All fake raw logs outside Git. Test outputs and fingerprints are software evidence only. No calibrated rate, speed accuracy, physical protocol or adapter authenticity assertion.

## Scoped SHA-256

```text
d8ba187a739c8b04beddbf6c8b7244677ed28a7ea9d03449f9ecb3c4ca8e31e5  tools/obd-probe/AGENT_API.md
aa284bde1481ce5e10e11cf0b8d16a1e7c19260ba845432de2fa50fb04b834d1  tools/obd-probe/README.md
7e73c28ce0a0e3735150b3ef29a271ac14f6ad37433b0b86ab185a8ac6197d2e  tools/obd-probe/agent_api.py
247472ac88e2a46751f9a5ea5fb6a93bd9a90e005a2fee144663051757f3108e  tools/obd-probe/discovery.py
aa26aa07aa6635b687340a87591437e49b8e1ebabde9d1845c2bd964f0f9136f  tools/obd-probe/elm327.py
b665908c7197dbbc10ce27b64a0c1e100cb864c4405177d4781b340e2b6a8657  tools/obd-probe/obd_probe.py
860ae4fe84e7bc411679a8c476cd9608f429155d6de6329a01527605f30d7de2  tools/obd-probe/probe.py
3620a6a3b7cb69f395aca4f15a05bbee42d34027d7639622a08d0f3ca988955b  tools/obd-probe/recording.py
5afe5ef979532e1b4b46ea53cb8e767e4764a48498ed2553003ea8e9e1d3d603  tools/obd-probe/tests/test_probe.py
7765b3b683255319ef6e16ae7c30015ce462bdc2ab0b08e506b3e6a736671006  tools/obd-probe/tests/test_transports.py
1d672db5c0e2bd855a68e401050d0064e6435e3d0b06d6548695cac2a66040f6  tools/obd-probe/transports/__init__.py
c77f95af20464251c34ccd793a1a02a05b18c76c488da0cf08ac6759894c40ef  tools/obd-probe/transports/ble.py
ae3fba34c2e6847dea7c1342e1165afb596be1a522758e9ae36ba6af0ff02e02  tools/obd-probe/transports/fake.py
030ba1ae7b4fce8b147f28833471d13633996a4e95526e7b74d1168ee36c91a4  tools/obd-probe/transports/rfcomm.py
abd301f58f32230df7f5a11eb39bf105f257fa3e934a25abb37f31a177ec21c8  tools/obd-probe/transports/serial_port.py
```
