#!/bin/sh
# Minimal Maven Wrapper launcher (downloads Maven 3.9.9 on first run if mvn is absent)
set -eu
BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
MVN_VERSION="3.9.9"
MVN_HOME="${HOME}/.m2/wrapper/dists/apache-maven-${MVN_VERSION}"
MVN_BIN="${MVN_HOME}/bin/mvn"

if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi

if [ ! -x "${MVN_BIN}" ]; then
  mkdir -p "${MVN_HOME}"
  ARCHIVE="${MVN_HOME}/maven.tar.gz"
  URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MVN_VERSION}/apache-maven-${MVN_VERSION}-bin.tar.gz"
  echo "Downloading Apache Maven ${MVN_VERSION}..."
  curl -fsSL "${URL}" -o "${ARCHIVE}"
  tar -xzf "${ARCHIVE}" -C "${MVN_HOME}" --strip-components=1
  rm -f "${ARCHIVE}"
fi

exec "${MVN_BIN}" "$@"
