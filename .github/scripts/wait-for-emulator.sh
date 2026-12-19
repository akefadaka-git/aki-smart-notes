#!/usr/bin/env bash
set -euo pipefail

echo "Waiting for a responsive API 30 emulator..."
ready=false
for attempt in $(seq 1 36); do
  device_state="$(adb devices | awk '$1 == "emulator-5554" { print $2 }')"
  sdk_level="$(timeout 15s adb -s emulator-5554 shell 'getprop ro.build.version.sdk' 2>/dev/null | tr -d '\r[:space:]' || true)"
  boot_completed="$(timeout 15s adb -s emulator-5554 shell 'getprop sys.boot_completed' 2>/dev/null | tr -d '\r[:space:]' || true)"
  echo "Emulator readiness attempt ${attempt}/36: state=${device_state:-unknown}, api=${sdk_level:-unavailable}, boot=${boot_completed:-unavailable}"
  if [[ "${device_state}" == "device" && "${sdk_level}" == "30" && "${boot_completed}" == "1" ]]; then
    ready=true
    break
  fi
  adb reconnect offline || true
  sleep 5
done

if [[ "${ready}" != "true" ]]; then
  echo "::error::Emulator did not become ADB-responsive on API 30."
  adb devices -l || true
  adb -s emulator-5554 get-state || true
  timeout 15s adb -s emulator-5554 shell 'getprop ro.build.version.sdk' || true
  timeout 15s adb -s emulator-5554 shell 'getprop sys.boot_completed' || true
  adb -s emulator-5554 logcat -d -t 200 || true
  exit 1
fi

echo "Verified emulator API level: ${sdk_level}"
adb devices -l
# Probe the device repeatedly to prove ADB remains responsive before instrumentation.
for probe in 1 2 3; do
  state="$(adb -s emulator-5554 get-state)"
  api="$(adb -s emulator-5554 shell 'getprop ro.build.version.sdk' | tr -d '\r[:space:]')"
  boot="$(adb -s emulator-5554 shell 'getprop sys.boot_completed' | tr -d '\r[:space:]')"
  echo "ADB stability probe ${probe}/3: state=${state}, api=${api}, boot=${boot}"
  [[ "${state}" == "device" && "${api}" == "30" && "${boot}" == "1" ]]
  sleep 3
done
