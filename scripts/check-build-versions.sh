#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WRAPPER_FILE="${ROOT_DIR}/gradle/wrapper/gradle-wrapper.properties"
LIBS_TOML_FILE="${ROOT_DIR}/gradle/libs.versions.toml"
WORKFLOW_FILE="${ROOT_DIR}/.github/workflows/android-ci.yml"
APP_GRADLE_FILE="${ROOT_DIR}/app/build.gradle.kts"

fail=0

echo "=== T.A.R.M.S. Build & CI Version Diagnostic ==="

for f in "$WRAPPER_FILE" "$LIBS_TOML_FILE" "$WORKFLOW_FILE" "$APP_GRADLE_FILE"; do
  if [[ ! -f "$f" ]]; then
    echo "[ERROR] Missing required file: $f"
    exit 1
  fi
done

wrapper_gradle="$(grep -E '^distributionUrl=' "$WRAPPER_FILE" | sed -E 's/.*gradle-([0-9]+\.[0-9]+(\.[0-9]+)?)-.*/\1/' || true)"
ci_gradle="$(grep -E "^\s*EXPECTED_GRADLE_VERSION:" "$WORKFLOW_FILE" | sed -E "s/.*'([^']+)'.*/\1/" || true)"
ci_setup_gradle_mode="$(grep -E "^\s*gradle-version:" "$WORKFLOW_FILE" | awk '{print $2}' | tr -d "'" || true)"

agp_version="$(grep -E '^agp\s*=' "$LIBS_TOML_FILE" | sed -E 's/.*"([^"]+)".*/\1/' || true)"
kotlin_version="$(grep -E '^kotlin\s*=' "$LIBS_TOML_FILE" | sed -E 's/.*"([^"]+)".*/\1/' || true)"
ci_java_version="$(grep -E "^\s*java-version:" "$WORKFLOW_FILE" | head -n1 | sed -E "s/.*'([^']+)'.*/\1/" || true)"
ci_expected_java="$(grep -E "^\s*EXPECTED_JAVA_MAJOR:" "$WORKFLOW_FILE" | sed -E "s/.*'([^']+)'.*/\1/" || true)"
app_java_source="$(grep -E 'sourceCompatibility\s*=\s*JavaVersion\.VERSION_' "$APP_GRADLE_FILE" | sed -E 's/.*VERSION_([0-9]+).*/\1/' || true)"
app_java_target="$(grep -E 'targetCompatibility\s*=\s*JavaVersion\.VERSION_' "$APP_GRADLE_FILE" | sed -E 's/.*VERSION_([0-9]+).*/\1/' || true)"
ci_passes_java_home="$(grep -c 'Dorg\.gradle\.java\.home=' "$WORKFLOW_FILE" || true)"

echo "Local Gradle Wrapper : ${wrapper_gradle:-UNKNOWN}"
echo "CI Expected Gradle   : ${ci_gradle:-UNSET} (setup-gradle mode: ${ci_setup_gradle_mode:-default})"
echo "AGP Version (TOML)   : ${agp_version:-UNKNOWN}"
echo "Kotlin Version (TOML): ${kotlin_version:-UNKNOWN}"
echo "CI JDK Version       : ${ci_java_version:-UNSET} (EXPECTED_JAVA_MAJOR=${ci_expected_java:-UNSET})"
echo "App Java Compatibility: source=${app_java_source:-UNKNOWN}, target=${app_java_target:-UNKNOWN}"
echo "CI -Dorg.gradle.java.home invocations: ${ci_passes_java_home}"

if [[ -z "$wrapper_gradle" || -z "$ci_gradle" || "$wrapper_gradle" != "$ci_gradle" ]]; then
  echo "[MISMATCH] Gradle Wrapper ($wrapper_gradle) != CI EXPECTED_GRADLE_VERSION ($ci_gradle)"
  fail=1
else
  echo "[OK] Gradle Wrapper matches CI expected Gradle version ($wrapper_gradle)"
fi

if [[ "$ci_setup_gradle_mode" != "wrapper" ]]; then
  echo "[WARN] setup-gradle gradle-version is '$ci_setup_gradle_mode' (expected 'wrapper')"
  fail=1
else
  echo "[OK] CI setup-gradle uses 'wrapper'"
fi

if [[ -z "$ci_java_version" || "$ci_java_version" != "$ci_expected_java" ]]; then
  echo "[MISMATCH] CI java-version ($ci_java_version) != EXPECTED_JAVA_MAJOR ($ci_expected_java)"
  fail=1
else
  echo "[OK] CI JDK version matches EXPECTED_JAVA_MAJOR ($ci_java_version)"
fi

if [[ -n "$agp_version" ]]; then
  agp_major="${agp_version%%.*}"
  if [[ "$agp_major" =~ ^[0-9]+$ && "$ci_java_version" =~ ^[0-9]+$ ]] && (( agp_major >= 9 )) && (( ci_java_version < 17 )); then
    echo "[MISMATCH] AGP $agp_version requires JDK 17+, CI uses JDK $ci_java_version"
    fail=1
  elif [[ ! "$ci_java_version" =~ ^[0-9]+$ ]]; then
    echo "[WARN] CI JDK version '$ci_java_version' is not a numeric major version"
    fail=1
  else
    echo "[OK] AGP $agp_version compatible with CI JDK $ci_java_version and Gradle $wrapper_gradle"
  fi
fi

if command -v gradle >/dev/null 2>&1; then
  local_gradle_bin="$(gradle --version 2>/dev/null | awk '/^Gradle /{print $2; exit}' || true)"
  echo "System gradle CLI    : ${local_gradle_bin:-UNKNOWN}"
  if [[ -n "$local_gradle_bin" && "$local_gradle_bin" != "$wrapper_gradle" ]]; then
    echo "[INFO] System gradle CLI ($local_gradle_bin) != Wrapper ($wrapper_gradle); builds use ./gradlew ($wrapper_gradle)"
  else
    echo "[OK] System gradle CLI matches Wrapper ($wrapper_gradle)"
  fi
fi

if [[ "$ci_passes_java_home" -lt 4 ]]; then
  echo "[WARN] Expected explicit -Dorg.gradle.java.home across all CI Gradle steps (found $ci_passes_java_home)"
  fail=1
else
  echo "[OK] CI explicitly pins JAVA_HOME for Gradle verification and build tasks"
fi

if [[ "$fail" -ne 0 ]]; then
  echo "Diagnostic FAILED: version or environment mismatches detected."
  exit 1
fi

echo "Diagnostic PASSED: local Gradle Wrapper, AGP, Java, and CI workflow are aligned."
