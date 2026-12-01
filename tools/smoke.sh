#!/usr/bin/env bash
# Smoke test inside the emulator: install the release APK ($1), start each given activity and fail if
# the app process crashes. Writes a report to smoke-<name>.txt.
# Usage: tools/smoke.sh <apk> <name> <activity | broadcast:<args> | grant-overlay>...
# On an x86_64 emulator, build the APK with -PevtfAllAbis (otherwise there is one APK per ARM ABI, none for x86_64).
APK="$1"; NAME="$2"; shift 2
OUT="smoke-${NAME}.txt"
FAILED=0
{
  echo "APK: $APK"
  adb install -r "$APK" 2>&1
  for START in "$@"; do
    adb logcat -c
    case "$START" in
      grant-overlay)
        echo "== appops SYSTEM_ALERT_WINDOW allow"
        adb shell appops set de.juliandigitalproducts.evtriggerflows SYSTEM_ALERT_WINDOW allow
        continue ;;
      broadcast:*)
        echo "== background: am broadcast ${START#broadcast:}"
        adb shell input keyevent KEYCODE_HOME
        adb shell am broadcast ${START#broadcast:} 2>&1 | tail -1 ;;
      *)
        echo "== am start $START"
        adb shell am start -W $START 2>&1 | grep -E "Status|Error|Activity" ;;
    esac
    sleep 8
    echo "   foreground: $(adb shell dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity' | sed 's/^ *//')"
    CRASH=$(adb logcat -d -b crash 2>&1 | grep -v "beginning of crash")
    if [ -n "$CRASH" ]; then
      echo "!! CRASH"; echo "$CRASH"; FAILED=1
    else
      echo "ok (pid $(adb shell pidof de.juliandigitalproducts.evtriggerflows))"
    fi
    adb shell am force-stop de.juliandigitalproducts.evtriggerflows
  done
  echo "RESULT: $([ $FAILED = 0 ] && echo PASS || echo FAIL)"
} > "$OUT" 2>&1
cat "$OUT"
exit $FAILED
