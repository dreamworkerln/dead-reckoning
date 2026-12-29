"""Validate resolved production graphs and Kover report totals."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

CORE = Path("navigation-core/src/main")
MARKER = "org/deadreckoning/core/BuildSmoke.kt"
ALLOWED = {
    "navigation-core": set(),
    "host-tools": {"navigation-core"},
    "app": {"navigation-core"},
}


def boundaries(rows):
    seen = set()
    edges = set()
    for row in rows:
        module, config, component = row.rstrip().split("\t")
        seen.add((module, config))
        if component.startswith("project :"):
            target = component.removeprefix("project :")
            if target != module and target not in ALLOWED[module]:
                raise ValueError(f"{module} -> {component}")
            if target != module:
                edges.add((module, config, target))
        group = component.split(":")[0]
        if module != "app" and (
            group.startswith(("android.", "androidx.", "com.android.", "com.google.android."))
            or group in {"android", "androidx", "com.android", "com.google.android", "org.robolectric"}
            or component.lower().endswith(".aar")
            or component.lower().startswith("artifact:aar:")
        ):
            raise ValueError(f"{module} -> {component}")
    for module in ALLOWED:
        for variant in (("debug", "release") if module == "app" else ("",)):
            for kind in ("compileClasspath", "runtimeClasspath"):
                name = variant + kind[0].upper() + kind[1:] if variant else kind
                for target in ALLOWED[module]:
                    if (module, name, target) not in edges:
                        raise ValueError(f"Missing edge {module}:{name} -> {target}")
                if (module, name) not in seen:
                    raise ValueError(f"Missing graph {module}:{name}")


def coverage(report, scaffold=False):
    for metric, minimum in (("LINE", 80), ("BRANCH", 70)):
        counter = report.find(f"./counter[@type='{metric}']")
        if counter is None:
            raise ValueError(f"Missing {metric}")
        covered, missed = int(counter.attrib["covered"]), int(counter.attrib["missed"])
        total = covered + missed
        print(f"{metric}: {covered}/{total}")
        if min(covered, missed) < 0:
            raise ValueError("Invalid counters")
        if not total and (scaffold or metric == "BRANCH"):
            print(f"{metric}: N/A (no measurable items)")
        elif not total or covered * 100 < minimum * total:
            raise ValueError(f"{metric} below {minimum}%")


if __name__ == "__main__":
    boundaries(Path("build/reports/modules.tsv").read_text().splitlines())
    marker = CORE / "kotlin" / MARKER
    scaffold = list(CORE.rglob("*.kt")) == [marker] and marker.read_text().strip() == (
        'package org.deadreckoning.core\n\n/** Temporary scaffold marker; not a navigation engine. */\n'
        'object BuildSmoke {\n    const val MESSAGE = "Dead Reckoning: infrastructure smoke"\n}'
    )
    coverage(ET.parse("navigation-core/build/reports/kover/report.xml").getroot(), scaffold)
