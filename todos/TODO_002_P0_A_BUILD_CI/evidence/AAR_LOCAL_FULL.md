# REVIEW_002/F001 · local Full

HEAD 7e7e30d0d8b8d1bbfd0661bb07c4592c0438f3a8, tree d4a1225a5fb98ef9beca10aefba56050f78e3246, base eed9719bf2414a3a84ded3d0f16b889c0f7bd9ad, dev_aar_boundary. Tracked tree clean. GRADLE_USER_HOME=$HOME/coding/kotlin/dead-reckoning/.gradle/user-home ./tools/ci.sh full exit 0. Local log /tmp/aar-full8.log SHA256 0aff2868ff84f4439677c606783334858e065dca8f502fd74310463527c0e783. No server run.

```text
Ran 7 tests in 0.098s
+ ./gradlew --no-daemon :navigation-core:test :host-tools:test :navigation-core:ktlintCheck :host-tools:ktlintCheck :app:ktlintCheck detektSources sourceMetrics moduleGraph qualityFixtures :navigation-core:koverXmlReport
> Task :moduleGraph
> Task :qualityFixtures
complexity 14: WARNING, both analyzers checked
complexity 15: WARNING, both analyzers checked
complexity 16: ERROR, both analyzers checked
BUILD SUCCESSFUL in 1m 8s
+ ./gradlew --no-daemon :navigation-core:build :host-tools:build :app:lintDebug :app:assembleDebug :app:assembleRelease :navigation-core:koverXmlReport :host-tools:koverXmlReport
> Task :app:assembleDebug
> Task :app:lintDebug
> Task :app:assembleRelease
BUILD SUCCESSFUL in 1m 5s
full: PASS
```
