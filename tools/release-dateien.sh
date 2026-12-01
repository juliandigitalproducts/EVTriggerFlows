#!/usr/bin/env bash
# Collects and checks the release files after `assembleRelease` (APK splits) and, optionally, after
# `-PevtfPlay bundleRelease` (App Bundles). Used by the release workflow and for local test builds.
#
# Usage: tools/release-dateien.sh <version X.Y.Z> <dist dir> [<play dir>]
#   <dist dir>  gets the public APKs, named as in release-plattformen.txt; it must then hold exactly those files.
#   <play dir>  (optional) gets EVTriggerFlows-{Phone,Wear}-PlayStore-<ver>.aab (never part of a public release).
# Env: EVTF_SIGNIERT=1 -> every file must carry a valid signature (apksigner / jarsigner); otherwise unsigned
#      builds are accepted (branch test builds).
# Checks: file names, versionName, versionCode scheme (docs/BUILD.md: base*10+1 armeabi-v7a, +2 arm64-v8a, +3 bundle,
# watch on base 1,000,000+base), ABIs inside each APK. Exit code != 0 on any mismatch.
set -euo pipefail
cd "$(dirname "$0")/.."

ver="${1:?version X.Y.Z}"; dist="${2:?dist dir}"; play="${3:-}"
[[ "${ver}" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Version '${ver}' is not X.Y.Z" >&2; exit 1; }
name=$(sed -n 's/^versionName=//p' version.properties)
base=$(sed -n 's/^versionCode=//p' version.properties)
[ "${name}" = "${ver}" ] || { echo "version.properties says ${name}, expected ${ver}" >&2; exit 1; }
[[ "${base}" =~ ^[0-9]+$ ]] && [ "${base}" -lt 1000000 ] || { echo "versionCode base '${base}' invalid" >&2; exit 1; }
wear_base=$(( 1000000 + base ))

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-${HOME}/Library/Android/sdk}}"
bt=$(ls -d "${sdk}"/build-tools/* 2>/dev/null | sort -V | tail -1)
[ -x "${bt}/aapt2" ] || { echo "aapt2 not found under ${sdk}/build-tools" >&2; exit 1; }

fail=0
err() { echo "FEHLER: $*" >&2; fail=1; file_ok=0; }

# Signed builds are called *-release.apk, unsigned ones *-release-unsigned.apk.
pick() {
  local signed="$1" unsigned="${1%.apk}-unsigned.apk"
  if [ -f "${signed}" ]; then echo "${signed}"
  elif [ -f "${unsigned}" ] && [ "${EVTF_SIGNIERT:-0}" != 1 ]; then echo "${unsigned}"
  else return 1; fi
}

check_apk() { # <file> <expected versionCode> <abi>
  local f="$1" code="$2" abi="$3" badging got_code got_name abis
  file_ok=1
  badging=$("${bt}/aapt2" dump badging "${f}")
  got_code=$(printf '%s\n' "${badging}" | sed -n "1s/.*versionCode='\([0-9]*\)'.*/\1/p")
  got_name=$(printf '%s\n' "${badging}" | sed -n "1s/.*versionName='\([^']*\)'.*/\1/p")
  abis=$(printf '%s\n' "${badging}" | sed -n "s/^native-code: //p" | tr -d "'")
  [ "${got_code}" = "${code}" ] || err "$(basename "${f}"): versionCode ${got_code}, expected ${code}"
  [ "${got_name}" = "${ver}" ] || err "$(basename "${f}"): versionName ${got_name}, expected ${ver}"
  [ "${abis}" = "${abi}" ] || err "$(basename "${f}"): native code '${abis}', expected only '${abi}'"
  if [ "${EVTF_SIGNIERT:-0}" = 1 ]; then
    "${bt}/apksigner" verify "${f}" >/dev/null || err "$(basename "${f}"): signature invalid"
  fi
  [ "${file_ok}" = 0 ] || echo "ok  $(basename "${f}")  versionCode ${got_code}  ${abis}"
}

rm -rf "${dist}"; mkdir -p "${dist}"
for mod in app:Phone:${base} wear:Wear:${wear_base}; do
  IFS=: read -r dir label b <<<"${mod}"
  for abi_digit in armeabi-v7a:1 arm64-v8a:2; do
    abi="${abi_digit%:*}"; digit="${abi_digit#*:}"
    src=$(pick "${dir}/build/outputs/apk/release/${dir}-${abi}-release.apk") \
      || { err "${dir}: no ${abi} release APK (EVTF_SIGNIERT=${EVTF_SIGNIERT:-0})"; continue; }
    out="${dist}/EVTriggerFlows-${label}-${abi}-${ver}.apk"
    cp "${src}" "${out}"
    check_apk "${out}" "$(( b * 10 + digit ))" "${abi}"
  done
done

# The public release must hold exactly the files of release-plattformen.txt (the publish gate checks it again).
want=$(grep -v -e '^#' -e '^[[:space:]]*$' -e '^[Pp][Rr][Ii][Vv][Aa][Tt]:' -e '^SHA256SUMS\.txt' release-plattformen.txt | sed "s/<ver>/${ver}/g" | sort)
have=$(ls "${dist}" | sort)
[ "${want}" = "${have}" ] || err "dist does not match release-plattformen.txt:$(diff <(echo "${want}") <(echo "${have}") || true)"

if [ -n "${play}" ]; then
  rm -rf "${play}"; mkdir -p "${play}"
  for mod in app:Phone:${base} wear:Wear:${wear_base}; do
    IFS=: read -r dir label b <<<"${mod}"
    src="${dir}/build/outputs/bundle/release/${dir}-release.aab"
    [ -f "${src}" ] || { err "${dir}: no App Bundle (${src})"; continue; }
    out="${play}/EVTriggerFlows-${label}-PlayStore-${ver}.aab"
    file_ok=1
    cp "${src}" "${out}"
    # aapt2 cannot open an .aab; it reads the base module's proto manifest + resources as a "proto APK".
    tmp=$(mktemp -d)
    unzip -q -j "${out}" base/manifest/AndroidManifest.xml base/resources.pb -d "${tmp}"
    (cd "${tmp}" && zip -q proto.apk AndroidManifest.xml resources.pb)
    badging=$("${bt}/aapt2" dump badging "${tmp}/proto.apk" 2>/dev/null)  # stderr: no resources.arsc (expected)
    rm -r "${tmp}"
    got_code=$(printf '%s\n' "${badging}" | sed -n "1s/.*versionCode='\([0-9]*\)'.*/\1/p")
    got_name=$(printf '%s\n' "${badging}" | sed -n "1s/.*versionName='\([^']*\)'.*/\1/p")
    want_code=$(( b * 10 + 3 ))
    [ "${got_code}" = "${want_code}" ] || err "$(basename "${out}"): versionCode '${got_code}', expected ${want_code}"
    [ "${got_name}" = "${ver}" ] || err "$(basename "${out}"): versionName ${got_name}, expected ${ver}"
    abis=$(unzip -Z1 "${out}" | sed -n 's#^base/lib/\([^/]*\)/.*#\1#p' | sort -u | tr '\n' ' ')
    [ "${abis}" = "arm64-v8a armeabi-v7a " ] || err "$(basename "${out}"): native code '${abis}', expected arm64-v8a armeabi-v7a"
    if [ "${EVTF_SIGNIERT:-0}" = 1 ]; then
      # jarsigner exits 0 for unsigned files too: require "jar verified."
      jarsigner -verify "${out}" 2>&1 | grep -q '^jar verified\.' || err "$(basename "${out}"): not signed or signature invalid"
    fi
    [ "${file_ok}" = 0 ] || echo "ok  $(basename "${out}")  versionCode ${got_code}  ${abis}"
  done
fi

[ "${fail}" = 0 ] || { echo "Release files: errors above." >&2; exit 1; }
echo "Release files ${ver}: all checks passed."
