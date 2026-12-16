#!/usr/bin/env sh
set -eu
VERSION=8.9
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/expense-wrapper/gradle-$VERSION"
EXEC="$BASE/gradle-$VERSION/bin/gradle"
if [ ! -x "$EXEC" ]; then
  mkdir -p "$BASE"
  ARCHIVE="$BASE/gradle-$VERSION-bin.zip"
  if [ ! -f "$ARCHIVE" ]; then
    command -v curl >/dev/null 2>&1 || { echo "curl is required to download Gradle $VERSION" >&2; exit 1; }
    PART="$ARCHIVE.part"
    curl -fL --retry 3 --connect-timeout 20 --max-time 600 "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$PART"
    mv "$PART" "$ARCHIVE"
  fi
  command -v unzip >/dev/null 2>&1 || { echo "unzip is required to unpack Gradle" >&2; exit 1; }
  unzip -q -o "$ARCHIVE" -d "$BASE"
fi
exec "$EXEC" "$@"
