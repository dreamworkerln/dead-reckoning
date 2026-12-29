# Independent re-review evidence

Exact commit eed9719bf2414a3a84ded3d0f16b889c0f7bd9ad; clean archived source, tests run on disposable copies. No raw vehicle information or host paths.

## Previous F001: publication

Compared parent with correction; accepted project requirements, P0 execution contracts, build/quality documentation, 10 TODO records, one historical review, review triage/evidence and inventory are now committed. Independently ran on the archive:

- docs.py check: 69 Markdown documents, 0 errors, 0 warnings, 0 skipped.
- tasks.py check: 10 TODO records, no formal errors.
- reviews.py check: 1 REVIEW record, no formal errors.
- Server Full log agrees with counts and actual checkout SHA.

No CHAT, raw vehicle data or probe executable publication needed for this correction. TODO_002 remains open; historical gates and blocker metadata need reconciliation against exact evidence before authorizing closure. Publication finding fixed, not independent task acceptance.

## Previous F002: corrected known coordinates and expected edges

Production boundaries() on tracked graph fixture: valid graph accepted. Adding `navigation-core runtimeClasspath com.google.android:android:4.1.1.4` rejected: `navigation-core -> com.google.android:android:4.1.1.4`. Removing expected host/app core edges rejected: `Missing edge host-tools:compileClasspath -> navigation-core`. Adding core -> project :host-tools rejected. Target adds fail-on-unresolved and direct file-dependency checks. The server Full log confirms the new actual Gradle known-Android fixture completed.

## Remaining F002: real AAR counterexample

Reproduce in a temporary directory, using the target revision's actual module-graph.gradle.kts and quality.py. Use the existing quality_fixtures.py graph_fixture to construct settings/build files and the local Maven repo; replace the core dependency coordinate with `org.example:android-archive:1.0@aar`. Add a local Maven pom with groupId org.example, artifactId android-archive, version 1.0, packaging aar. Under repo/org/example/android-archive/1.0 create android-archive-1.0.aar (ZIP with AndroidManifest.xml and a valid minimal classes.jar). No internet or actual Android SDK class needed for packaging test.

For positive proof of the artifact that resolution selects, append this Groovy task to the fixture build.gradle:

```groovy
tasks.register('artifactProof') {
    doLast {
        project(':navigation-core').configurations.runtimeClasspath.resolvedConfiguration.resolvedArtifacts.each {
            println("ARTIFACT: " + it.moduleVersion.id + " " + it.file.name)
        }
    }
}
```

Use the original script unmodified, with Gradle 8.13 already available:

```sh
gradle --offline --no-daemon --max-workers=1 moduleGraph artifactProof
# Then make the original target tools directory available in PYTHONPATH:
python3 -c 'from quality import boundaries; from pathlib import Path; boundaries(Path("build/reports/modules.tsv").read_text().splitlines()); print("BOUNDARY ACCEPTED")'
```

Actual result:

```text
BUILD SUCCESSFUL in 29s
2 actionable tasks: 2 executed
ARTIFACT: org.example:android-archive:1.0 android-archive-1.0.aar
BOUNDARY ACCEPTED
```

Relevant actual moduleGraph rows (tab-separated):

```text
navigation-core	compileClasspath	org.example:android-archive:1.0
navigation-core	runtimeClasspath	org.example:android-archive:1.0
navigation-core	testCompileClasspath	org.example:android-archive:1.0
navigation-core	testRuntimeClasspath	org.example:android-archive:1.0
host-tools	compileClasspath	org.example:android-archive:1.0
host-tools	runtimeClasspath	org.example:android-archive:1.0
```

The graph export discards artifact packaging; endswith(".aar") cannot match the GAV. Thus real resolved archive passes despite an explicit intended AAR exclusion. Repair at artifact level, not additional hard-coded Maven prefixes. Preserve regular JVM artifacts. No claim that all Android-dependent JAR bytecode can be recognized by artifact type.

## Previous F003: parity

Archive: seven Python tests passed. Repeated original finding's mutation inside multiline server SDK prep, inserting ./tools/ci.sh fast immediately before sudo apt-get update. Actual tests failed (exit 1, seven tests, one failure): test_ci_plan workflow snapshot assertion. Restored archive file; unmodified tests pass. Target also includes explicit entrypoint/arguments and canonical-plan comparisons and negative cases.

## Previous F004: complexity

Independent direct execution of the actual cached Detekt 1.23.8 and SourceMetrics with the committed configuration, generated repeated conditional Kotlin function. SourceMetrics measures complexity beginning at 1. Actual outputs:

| Complexity | SourceMetrics classification / exit | Detekt exit |
| --- | --- | --- |
| 11 | OK / 0 | 0 |
| 12 | WARNING / 0 | 0 |
| 14 | WARNING / 0 | 0 |
| 15 | WARNING / 0 | 0 |
| 16 | ERROR / 1 | 2 |

At 16 Detekt output contains CyclomaticComplexMethod, complexity 16, threshold 16; sole weighted issue. At 15 no Detekt failure, expected SourceMetrics warning. The author Full log independently confirms qualityFixtures ran, emitted warnings 14/15 and error 16 as expected. No threshold weakening beyond aligning inclusive Detekt semantics with agreed error >15.

## Full evidence identity

[Server Full job](https://github.com/dreamworkerln/dead-reckoning/actions/runs/52370728292/job/161985956540) retrieved with GitHub API: git log -1 --format=%H reports eed9719bf2414a3a84ded3d0f16b889c0f7bd9ad, full: PASS, successful outcome. Author local Full PASS is separately reported; local original log not accessible during this re-review. No new Full performed.
