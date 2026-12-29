# AAR boundary verification

Target 7e7e30d0d8b8d1bbfd0661bb07c4592c0438f3a8, clean committed archive. Baseline eed9719 previously demonstrated actual AAR bypass (REVIEW_002). Target delta retains external group and project edge restrictions; moduleGraph reads incoming artifacts for JVM configurations and emits artifact:type:filename rows. Checker rejects AAR type independently of filename and case-insensitive .aar extension. Python test covers both forms, alongside old forbidden GAVs.

## Independent execution

- docs.py check: 71 Markdown, 0 errors, 0 warnings, 0 skipped.
- tasks.py check: 10 TODO, no formal errors.
- reviews.py check: 2 REVIEW, no formal errors.
- python3 -m unittest discover -s tools/tests -q: 7/7 PASS.
- Actual target quality_fixtures.py graph_fixture executed with cached Gradle 8.13 (offline, max-workers=1; direct verified local distribution instead of wrapper bootstrap), temporary local Maven repository. No production source changes. The fixture checks known Android group, arbitrary-group AAR, direct core and transitive host, and normal portable JAR.
- Independently inspected actual runtimeClasspath rows and invoked production boundaries on each offending row, requiring the exact rejection rather than unrelated missing-edge failure.

Actual output:

```text
Candidate graph_fixture PASS
REAL AAR: navigation-core	runtimeClasspath	artifact:aar:android-archive-1.0.aar
REJECTED: navigation-core -> artifact:aar:android-archive-1.0.aar
REAL AAR: host-tools	runtimeClasspath	artifact:aar:android-archive-1.0.aar
REJECTED: host-tools -> artifact:aar:android-archive-1.0.aar
REAL valid JVM-only graph PASS
file exit 1 diagnostic ['> File dependency in navigation-core:compileClasspath']
unresolved exit 1 diagnostic ['> Unresolved dependency in app:debugCompileClasspath: org.example:missing:1.0']
All independent graph checks PASS
```

Real valid control: removed the two forbidden Android artifact declarations in the disposable fixture, kept portable JAR, reran moduleGraph; verified production boundaries on entire actual output and presence of portable-1.0.jar. This is stronger than filtering an invalid graph report. For each negative case, restored the valid fixture and added one dependency to core: files(rootProject.file(...)) on synthetic valid JAR, then absent Maven GAV org.example:missing:1.0. Ran moduleGraph offline and verified nonzero exit and correct failure cause. Missing module is observed while resolving the app graph because it transitively depends on core; fail closed as intended. No new permanent file/unresolved tests claimed in the candidate.

## Local Full evidence

Author's original local log is accessible and SHA256 matches compact evidence: 0aff2868ff84f4439677c606783334858e065dca8f502fd74310463527c0e783. Reviewed actual two Gradle phases, qualityFixtures and moduleGraph, compiler/lint/packaging, and final full: PASS. Author ties run to exact target/tree. Independent rerun was limited to the targeted checks above. No new server run; prior server Full on eed9719 is not transferable to 7e7e30d.
