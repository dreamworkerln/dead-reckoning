# P0-A PR #1 independent engineering review

## Metadata

```json
{
  "id": "REVIEW_001",
  "title": "P0-A PR #1 independent engineering review",
  "type": "CODE_REVIEW",
  "status": "COMPLETE",
  "verdict": "RED",
  "reviewer": "ChatGPT (independent of P0-A implementation)",
  "review_mode": "INDEPENDENT",
  "created": "2026-12-28",
  "updated": "2026-12-28",
  "target": {
    "repository": "dreamworkerln/dead-reckoning",
    "commit": "9a6072ec944665be9a9859779026ce215d941a42",
    "checkout": "CLEAN",
    "branch": "p0-a-build-ci"
  },
  "base": {
    "commit": "f4f1e9256ad8f14197ce2291f801669fd54b3756",
    "reason": "Actual GitHub PR #1 base; cea668f is intermediate local methodology baseline."
  },
  "related_todos": [
    "TODO_002"
  ]
}
```

## Scope

PR #1; P0-A build/CI/quality changes and their integration with committed methodology and accepted local TODO_002. Base f4f1e9256ad8f14197ce2291f801669fd54b3756; separate implementation baseline cea668f3025755a045967dbe5176aa358ac0820f. No production navigation, OBD or full methodology audit.

## Governing Contracts

Accepted P0-A AC-01–06; BUILD, TESTING, CODING_STANDARDS, P0_EXECUTION module boundary; WORKFLOW DoD, REVIEWER and EVIDENCE_POLICY


## Target and evidence identity

- [GitHub PR #1](https://github.com/dreamworkerln/dead-reckoning/pull/1): 4 commits, 76 files, 10983 insertions/1 deletion, original base f4f1e9256ad8f14197ce2291f801669fd54b3756, head 9a6072ec944665be9a9859779026ce215d941a42. Inspected Git delta and unchanged surrounding code; implementation delta cea668f3025755a045967dbe5176aa358ac0820f..head contains 34 files. Methodology starter precedes those 34; examined its interaction with P0-A rather than claiming an exhaustive generic framework audit.
- GitHub metadata checked directly: PR merged/closed, merge e16ad96d2b6aded73f0ab575a177d4b8c84de7d8 at 2026-12-28T18:40:24Z. GitHub compare head..master (observed master at that merge) returned zero changed files. Codex subsequently confirmed owner performed merge and instructed future work via Git, not PR. Review applies to already merged exact source; no rollback, new PR, source fix, or task closure undertaken.
- [Push Fast](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52358889025) and [PR Full](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52358897523) confirmed success via GitHub API using the head SHA. Full job 161945420525 log read independently: checkout synthetic PR merge aff93ade8571821c66aeaa93a37cd88511c29632; GitHub compare head..synthetic merge: zero changed files. Exact source equivalence established, not equality of commit IDs. Full log: 29 Markdown, 0 TODO, 6 Python tests, javac 17.0.21.1, android-36 rev 2, build-tools 35.0.0, platform-tools 37.0.3; sourceMetrics, detekt, moduleGraph, Kover, both APKs, lintDebug and full: PASS, artifact 18076123220 uploaded. No remote action mutation.
- Reviewed committed code via `git archive 9a6072e...` extracted to a new private /tmp directory, not the concurrent developer worktree. The accepted [TODO_002](../../todos/TODO_002_P0_A_BUILD_CI/TODO.md), [testing gates](../../docs/development/TESTING.md#p0-quality-gates), [BUILD](../../docs/development/BUILD.md), [coding standards](../../docs/development/CODING_STANDARDS.md) and [P0 execution](../../docs/architecture/contracts/P0_EXECUTION.md) are local governing material, distinct from the committed snapshot. See F001.
- Official [Gradle release checksums](https://gradle.org/release-checksums/) independently checked 2026-12-28: binary ZIP Gradle 8.13 SHA256 20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78, wrapper JAR 81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f. Both constants match tracked configuration; actual tracked JAR SHA256 matches. ZIP bytes not re-downloaded by reviewer. Dependency-verification XML SHA256 f9ae0c2eb928638910efdb2c643cf8c71e035a643987e352277c5932b9c4e3ae, verify-metadata=true, no blanket trusted-artifacts. 593 of 753 artifact entries matched copies in available local caches (160 unavailable there, 0 mismatches among found). This checks consistency, not independent upstream provenance for each artifact.

## Findings

### F001 — Published project lacks the accepted P0-A contracts and evidence

```json
{"id":"F001","severity":"HIGH","confidence":"VERIFIED","type":"CONTRACT_INCONSISTENCY","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** target `docs/development/BUILD.md`, `TESTING.md`, `AGENTS.md`, `TODO_INVENTORY.md`, missing committed TODO_002 and its compact evidence, missing project-specific normative cards/contracts. All are checked on exact source, not local dirty master.

**Governing Contract:** WORKFLOW Definition of Done; TODO_002 accepted scope/AC and project documentation policy: applicable accepted requirements/checks, exact evidence, versioned reproducibility and synchronization with actual implementation.

**Failure Scenario:** a fresh clone of the merged source can run CI but is presented with starter documentation saying no configured build or test profile and an empty TODO inventory; project-specific criteria that CI purports to enforce exist only in the working tree. A new collaborator/CI does not see those requirements; docs/tasks checks still pass.

**Impact:** CI success against an empty inventory does not validate accepted P0-A engineering artifacts; no self-contained source of truth for A or reliable task acceptance after loss of local working copy. Does not invalidate the successful APK compilation itself.

**Evidence:** target BUILD and TESTING end with the starter placeholders; `git ls-tree -r --name-only 9a6072e` lists no todos or P0 normative contracts. Independent archive checks returned 29 docs, 0 errors; 0 TODO records; same counts in remote Full log. Codex explicitly confirmed local-only working documents. There are accepted local docs and TODOs, not missing everywhere. Keeping G probe/private raw out of A is appropriate; no request to publish unrelated changes or private data automatically.

**Acceptance Criteria:** publish a coherent, explicitly selected project baseline with A's accepted scope/AC, actual build/test setup, dependency pins, limits, CI commands, boundary rules and compact evidence; correct placeholder statuses and inventory; preserve unrelated drafts/raw logs and avoid unintended scope expansion. On clean committed checkout docs/tasks/reviews checks cover the actual records, not an empty starter; record A acceptance after current gates audited on exact revision.

### F002 — Resolved graph gate accepts Android API dependency in pure JVM core

```json
{"id":"F002","severity":"HIGH","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** `tools/quality.py:15–31`; `build.gradle.kts:49–64`; `tools/tests/test_quality.py:11–19`; `tools/tests/graph.tsv`.

**Governing Contract:** P0_EXECUTION module boundaries, TODO_002 AC-02. Pure Kotlin/JVM core and host must not depend on Android; no app ↔ host dependencies. Required regression test on isolated dependency fixture.

**Failure Scenario:** production checker only denies external component names beginning with `android:`, `androidx.`, or `com.android.`. An Android API artifact such as `com.google.android:android:4.1.1.4`, in Gradle's group:name:version display format, passes the gate if present in core runtime/compile graph. Furthermore the graph fixture uses only component rows, and checker verifies presence of config pairs, not presence of expected core edges.

**Impact:** CI may silently pass a future forbidden platform dependency even though current actual build graph is correct. The four inter-module rejection tests are useful but do not cover the Android API condition or actual Gradle resolved-fixture path.

**Evidence:** isolated archived target, actual checker with original graph fixture plus rows:
```python
from quality import boundaries
rows = open("tools/tests/graph.tsv").read().splitlines()
boundaries(rows + ["navigation-core	runtimeClasspath	com.google.android:android:4.1.1.4"])
```
returns normally; `project :host-tools` and `androidx.core:core:1.0.0` control rows raise ValueError. Another fixture replacing each row component with its own module identity passes even though host/app no longer list core. These are checks of the actual validation function with controlled graph data, not a downloaded Android artifact or actual Gradle dependency-injection run. Current worktree report and build scripts show permitted dependencies only, so no claim of present production Android contamination.

**Acceptance Criteria:** reject platform artifacts/Android API access using appropriate resolved identity/artifact checks rather than only brittle display prefixes; define expected module edges separately from allowed edges if enforcing wiring, validate configurations conclusively (including relevant unresolved/file dependency cases), and demonstrate rejection by actual isolated Gradle forbidden dependency fixture and graph parser regression. Preserve valid pure-JVM graph and host-only build; not a carte blanche to ban all unrelated external libraries.

### F003 — Parity regression ignores server-only checks in preparation block

```json
{"id":"F003","severity":"MEDIUM","confidence":"VERIFIED","type":"VALIDATION_GAP","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** `tools/tests/test_ci_plan.py:15–25`; `.github/workflows/ci.yml:14–23`.

**Governing Contract:** TODO_002 AC-04: one canonical plan and executor; parity regression must detect server-only/local-only mandatory checks, changed check list/arguments or failure/skip policy.

**Failure Scenario:** parity test compares lines beginning `run:` plus a few text predicates; multiline run body is not checked. An extra CI invocation inserted inside SDK preparation can be an additional server-only mandatory check without failing the test.

**Impact:** current workflow does use canonical executor and independent Full log confirms actual commands. The regression gate cannot enforce that invariant under ordinary CI configuration changes.

**Evidence:** tested in archive copy only: inserted `./tools/ci.sh fast` as a new shell line in the existing multiline "Prepare JDK and SDK" body before the JAVA_HOME echo. All 6 unit tests still passed (exit 0). No mutated workflow was executed or uploaded; exact original restored. This specifically demonstrates a parity test false negative, not failure of current CI run.

**Acceptance Criteria:** robustly validate semantic CI structure and permitted preparation/reporting vs execution; test intentional server-only invocation in multiline preparation, local-only omission, argument/profile mismatch and failure/skip policy mutation. Fixtures must reject for the relevant parity reason. Keep a single executor; avoid duplicating a second CI plan.

### F004 — Detekt blocks a complexity value that the contract allows

```json
{"id":"F004","severity":"MEDIUM","confidence":"VERIFIED","type":"DEFECT","origin":"INTRODUCED","acceptance_blocking":true}
```

**Location:** `config/detekt.yml:1–12`, `tools/SourceMetrics.java:15–20,49–52,78`, `build.gradle.kts:detektSources`, `tools/ci.py:16–19`.

**Governing Contract:** TESTING: complexity WARNING >= 12; ERROR > 15. WARNING must not block, ERROR must block, threshold fixtures on below/equal/above; TODO_002 AC-03.

**Failure Scenario:** custom metrics uses `value > limit`, correctly. Detekt 1.23.8 rule CyclomaticComplexMethod with threshold=15 rejects 15 (inclusive). In canonical Fast and Full both checks are mandatory, so Detekt blocks a legitimate warning; custom SourceMetrics fixture alone cannot prove end-to-end behavior.

**Impact:** false failing shared CI for valid code at agreed boundary; pressures agent to change code or override agreed limits instead of enforcing policy.

**Evidence:** executed tracked SourceMetrics.java through OpenJDK 17 with its seven locked locally cached parser jars, and actual Detekt CLI 1.23.8, same tracked config and build-upon-default-config, using disk fixture:
```kotlin
fun example(flag: Boolean): Int {
    var result = 0
    // repeat the following statement 13, 14 or 15 times:
    if (flag) result++
    return result
}
```
Generated repetition count independently, not modified production code. Results:

| Complexity | SourceMetrics classification / exit | Detekt exit |
| --- | --- | --- |
| 14 | WARNING / 0 | 0 |
| 15 | WARNING / 0 | 2, sole issue CyclomaticComplexMethod (complexity: 15) |
| 16 | ERROR / 1 | 2, CyclomaticComplexMethod |

Independent source method LOC boundaries 39/40/50/51 gave OK/0, WARNING/0, WARNING/0, ERROR/1 respectively; that metric behaves correctly in custom tool. No separate proof that Detekt's other rules share exact agreed semantics.

**Acceptance Criteria:** align effective analyzers with approved thresholds and precise metric definitions without blanket disabling/weakening or unapproved rule changes. Real shared gate fixture at 14 and 15 must pass with warning and at 16 fail for complexity. Test equivalent interactions at all agreed boundaries using actual analyzers, not only helper logic. Record chosen threshold mapping and reviewer-visible evidence.

## Validation

| Scope | Independent result | Limit |
| --- | --- | --- |
| PR base/head, source equivalence, merge status | verified with GitHub API and local Git | merge already performed by owner |
| Server Fast/Full | PASS; Full job log read | no new remote CI started |
| Archive docs/tasks/reviews checks | PASS, 29 docs / 0 TODO / 0 REVIEW | structural only; F001 |
| Archive Python unittest | 6/6 PASS | parity false negative F003; graph false negative F002 |
| Actual SourceMetrics baseline | exit 0 | direct cached JVM classpath, not Gradle Full |
| Actual source LOC fixtures | 39,40,50,51 expected classifications | source metric, not all Detekt LOC semantics |
| Actual Detekt + SourceMetrics complexity fixtures | defect reproduced, 14/15/16 | F004 |
| Wrapper SHA and pins | verified against official checksums | distribution ZIP not independently downloaded |
| Dependency metadata vs cache | 593 match, 160 unavailable, 0 mismatches | does not authenticate each upstream source |
| Smoke JVM/Android, current resolved module graph | build scripts, sources, current reports, remote log examined | no device/emulator acceptance, no own Gradle Full re-run |

## Assessment

**RED — not accepted as complete P0-A**, notwithstanding successful clean server software build. Four established acceptance-blocking findings: missing committed applicable project documentation/record; bypass of pure-JVM graph restriction; parity regression blind spot; Detekt disagrees with agreed complexity equality boundary. These are not failures of navigation/OBD and do not imply that current APK fails to build. Existing correct elements: split modules, common local/server executor, exact Gradle pins, strict SHA256 verification and lock inputs, real static analysis, compile/lint/packaging, scaffolding coverage reported N/A rather than 100%. Good foundation to repair, not a reason to discard work.

AC-01 build evidence strong, wrapper verified; committed documentation/evidence synchronization incomplete (F001). AC-02 blocked F002. AC-03 blocked F004. AC-04 blocked F003. AC-05 author Local Full evidence reported and prior local log examined; independent Full not rerun; AC-06 server Full actually green, exact tree verified; acceptance of A nonetheless blocked. In particular no new verdict assigning PASS to TODO gates or closing A.

Recommended action: owner-authorized repair in normal Git flow (according to latest Codex report of owner's changed workflow), new revision + Local/Server Full as authorized, re-review findings including regression fixtures, then owner decides acceptance. Preserve separate G work, do not roll back merged master or merge/commit/push by review itself. Do not start B on assumption that A is closed; hardware G remains separately authorized and prioritized.

## Limitations

P0-A targeted code review including interaction with base methodology; not independent exhaustive review of 42 generic methodology files, unrelated dirty project designs, future navigation algorithms, security audit, ELM327 probe, production Bluetooth or Android device. Independent Gradle Full was not re-executed (existing sandbox IPC limitation; no need to change permissions for review). Server Full read directly; earlier local logs/cached artifacts and reports are partial secondary evidence, not a fresh local build. Not all upstream artifact provenance independently verified, exact runner image/patch Python/JDK and SDK command-line tooling pin policy remains worth documenting; no claim that mutable runner/SDK repositories are bit-reproducible. No external publication, no source changes, no CI/hardware execution. Temporary mutations confined to archived-copy fixtures.

## Finding Triage

```json
{"F001": {"disposition": "TRACKED", "todos": ["TODO_002"]}, "F002": {"disposition": "TRACKED", "todos": ["TODO_002"]}, "F003": {"disposition": "TRACKED", "todos": ["TODO_002"]}, "F004": {"disposition": "TRACKED", "todos": ["TODO_002"]}}
```
