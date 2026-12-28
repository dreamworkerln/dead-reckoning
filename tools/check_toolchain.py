"""Check required local/server build inputs; no downloads."""
import hashlib
import os
from pathlib import Path
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
WRAPPER_SHA = "81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f"


def main():
    java_home = os.environ.get("JAVA_HOME")
    android_home = os.environ.get("ANDROID_HOME")
    if not java_home or not android_home:
        raise ValueError("JAVA_HOME and ANDROID_HOME must be configured")
    compiler = Path(java_home) / "bin/javac"
    version = subprocess.check_output([compiler, "-version"], text=True, stderr=subprocess.STDOUT)
    if not re.match(r"javac 17(?:\.|\s|$)", version):
        raise ValueError(f"Expected JDK 17, got {version.strip()}")
    print(version.strip())
    sdk = Path(android_home)
    for artifact in ("platforms/android-36/android.jar", "build-tools/35.0.0/aapt2",
                     "platform-tools/adb"):
        if not (sdk / artifact).is_file():
            raise ValueError(f"Missing SDK file: {sdk / artifact}")
    for directory in ("platforms/android-36", "build-tools/35.0.0", "platform-tools"):
        props = (sdk / directory / "source.properties").read_text()
        revision = next(line for line in props.splitlines() if line.startswith("Pkg.Revision="))
        print(f"{directory}: {revision}")
    jar = ROOT / "gradle/wrapper/gradle-wrapper.jar"
    if not jar.is_file() or not (ROOT / "gradlew").is_file():
        raise ValueError("Gradle Wrapper not bootstrapped; run tools/bootstrap-gradle.sh")
    if hashlib.sha256(jar.read_bytes()).hexdigest() != WRAPPER_SHA:
        raise ValueError("Gradle Wrapper JAR checksum mismatch")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, StopIteration, subprocess.CalledProcessError) as error:
        print(f"BLOCKED: {error}", file=sys.stderr)
        sys.exit(2)
