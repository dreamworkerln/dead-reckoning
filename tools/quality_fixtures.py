"""Integration checks with real Gradle resolution and Kotlin analyzers."""
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from zipfile import ZipFile

from quality import boundaries

ROOT = Path.cwd()


def run(argv, cwd, expected=0):
    result = subprocess.run(argv, cwd=cwd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            text=True, timeout=180)
    if result.returncode != expected:
        raise RuntimeError(f"{argv[0]} returned {result.returncode}: {result.stdout[-1500:]}")
    return result.stdout


def graph_fixture(folder):
    (folder / "settings.gradle").write_text("include 'navigation-core', 'host-tools', 'app'\n")
    (folder / "build.gradle").write_text("""
subprojects {
    repositories { maven { url = rootProject.file('repo') } }
    if (name == 'navigation-core') { apply plugin: 'java-library' } else { configurations { compileClasspath; runtimeClasspath } }
}
project(':app') {
    ['debugCompileClasspath','releaseCompileClasspath','debugRuntimeClasspath','releaseRuntimeClasspath'].each {
        configurations.create(it)
        dependencies.add(it, project(':navigation-core'))
    }
}
project(':host-tools') {
    dependencies {
        compileClasspath project(':navigation-core')
        runtimeClasspath project(':navigation-core')
    }
}
project(':navigation-core') {
    dependencies {
        implementation 'com.google.android:android:4.1.1.4'
    }
}
apply from: 'module-graph.gradle.kts'
""")
    (folder / "module-graph.gradle.kts").write_bytes((ROOT / "tools/module-graph.gradle.kts").read_bytes())
    repo = folder / "repo/com/google/android/android/4.1.1.4"
    repo.mkdir(parents=True)
    with ZipFile(repo / "android-4.1.1.4.jar", "w") as jar:
        jar.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n")
    (repo / "android-4.1.1.4.pom").write_text(
        "<project><modelVersion>4.0.0</modelVersion><groupId>com.google.android</groupId>"
        "<artifactId>android</artifactId><version>4.1.1.4</version></project>")
    run([str(ROOT / "gradlew"), "--no-daemon", "--offline", "--max-workers=1", "moduleGraph"], folder)
    rows = (folder / "build/reports/modules.tsv").read_text().splitlines()
    try:
        boundaries(sorted(rows, key=lambda row: not row.startswith("navigation-core")))
    except ValueError as exc:
        if "navigation-core -> com.google.android:android:4.1.1.4" not in str(exc):
            raise
    else:
        raise AssertionError("Android dependency accepted")
    boundaries([row for row in rows if "com.google.android:android:" not in row])


def complexity_fixture(folder):
    source = folder / "probe/src/main/kotlin/Boundary.kt"
    source.parent.mkdir(parents=True)
    for n in (14, 15, 16):
        source.write_text("fun probe(x: Int): Int {\n    var result = x\n" +
                          "".join("    if (result > 0) result--\n" for _ in range(n-1)) +
                          "    return result\n}\n")
        report = folder / f"detekt-{n}.xml"
        output = run(["java", "-cp", os.environ["DETEKT_CP"], "io.gitlab.arturbosch.detekt.cli.Main",
             "--input", str(source), "--config", str(ROOT / "config/detekt.yml"),
             "--build-upon-default-config", "--report", f"checkstyle:{report}"],
            folder, 2 if n > 15 else 0)
        if ("CyclomaticComplexMethod" in output) != (n > 15):
            raise AssertionError(f"Detekt boundary {n}: {output}")
        run(["java", "-cp", os.environ["PARSER_CP"], str(ROOT / "tools/SourceMetrics.java"), "probe"],
            folder, 1 if n > 15 else 0)
        metrics = (folder / "build/reports/metrics.tsv").read_text()
        level = "ERROR" if n > 15 else "WARNING"
        if f"{level}\tcomplexity\t{n}\t" not in metrics:
            raise AssertionError(metrics)
        print(f"complexity {n}: {level}, both analyzers checked")


if __name__ == "__main__":
    with TemporaryDirectory() as temp:
        graph_fixture(Path(temp))
        complexity_fixture(Path(temp))
