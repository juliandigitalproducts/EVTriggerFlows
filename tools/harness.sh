#!/usr/bin/env bash
# Automation harness on the JVM: every action through every entry point (app, confirmation, shortcut/Tasker token,
# wrong token, NFC tag, other app, watch, proximity) × settings × vehicle situation × phone lock × car link state.
# Fake car link and clock, production policy/selection/encoder code. No device needed.
# Usage: tools/harness.sh [extra Gradle arguments]
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew :core:testDebugUnitTest --tests 'de.juliandigitalproducts.evtriggerflows.core.harness.*' "$@"
cat core/build/reports/automation-harness/summary.txt
