#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
root=$PWD
version=8.13
dist_sha=20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78
jar_sha=81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
if [[ $# -eq 1 ]]; then
    cp -- "$1" "$tmp/gradle.zip"
elif [[ $# -eq 0 ]]; then
    curl --fail --location --retry 2 -o "$tmp/gradle.zip" "https://services.gradle.org/distributions/gradle-$version-bin.zip"
else
    echo "Usage: $0 [gradle-8.13-bin.zip]" >&2
    exit 2
fi
printf '%s  %s\n' "$dist_sha" "$tmp/gradle.zip" | sha256sum --check
unzip -q "$tmp/gradle.zip" -d "$tmp"
mkdir "$tmp/empty"
printf 'rootProject.name = "wrapper-bootstrap"\n' > "$tmp/empty/settings.gradle"
"$tmp/gradle-$version/bin/gradle" --no-daemon -p "$tmp/empty" wrapper \
    --gradle-version "$version" --distribution-type bin --gradle-distribution-sha256-sum "$dist_sha"
printf '%s  %s\n' "$jar_sha" "$tmp/empty/gradle/wrapper/gradle-wrapper.jar" | sha256sum --check
install -m 755 "$tmp/empty/gradlew" "$root/gradlew"
install -m 644 "$tmp/empty/gradlew.bat" "$root/gradlew.bat"
install -m 644 "$tmp/empty/gradle/wrapper/gradle-wrapper.jar" "$root/gradle/wrapper/gradle-wrapper.jar"
echo "Verified Gradle wrapper installed; review and run CI separately."
