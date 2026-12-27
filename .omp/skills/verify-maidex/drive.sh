#!/usr/bin/env bash
set -euo pipefail
: "${NOMAD_ALLOC_ID:?Submit this check through nomad-heavy}"
: "${ANDROID_HOME:?Set ANDROID_HOME to the SDK in Launch}"
export ANDROID_ADB_SERVER_PORT=5039
unset ADB_SERVER_SOCKET ANDROID_SERIAL ANDROID_ADB_SERVER_ADDRESS
port=5584
serial=emulator-$port
image='system-images;android-35;google_apis;x86_64'
boot_seconds=600
memory_mb=2048
adb_bin=${EMULATOR_SDK:?Set EMULATOR_SDK to the API 35 emulator SDK}/platform-tools/adb
adb() { "$adb_bin" -s "$serial" "$@"; }
test -w /dev/kvm && test -f "$EMULATOR_SDK/system-images/android-35/google_apis/x86_64/system.img" || { echo 'Need KVM and API 35 Google APIs x86_64' >&2; exit 1; }
listeners=$(ss -H -ltn "sport = :$ANDROID_ADB_SERVER_PORT or sport = :$port or sport = :$((port+1))")
[[ -z $listeners ]] || { echo "Android ports busy: $listeners" >&2; exit 1; }
work=$(mktemp -d)
export ANDROID_AVD_HOME=$work/avd ANDROID_USER_HOME=$work/user
mkdir "$ANDROID_AVD_HOME" "$ANDROID_USER_HOME"
cleanup() {
    if [[ -n ${pid:-} ]]; then
        kill "$pid" 2>/dev/null || true
        wait "$pid" || true
    fi
    if [[ -n ${server:-} ]]; then "$adb_bin" kill-server || echo 'Could not stop private ADB server' >&2; fi
    rm -rf -- "$work"
}
trap cleanup EXIT
./gradlew --no-daemon :androidApp:assembleDebug
export ANDROID_HOME=$EMULATOR_SDK ANDROID_SDK_ROOT=$EMULATOR_SDK
"$adb_bin" start-server
server=1
printf 'no\n' | "$ANDROID_HOME"/cmdline-tools/*/bin/avdmanager create avd -n proof -k "$image" -d pixel_6
"$ANDROID_HOME/emulator/emulator" -avd proof -port "$port" -no-window -no-audio -no-boot-anim -no-snapshot -no-metrics -gpu swiftshader_indirect -accel on -memory "$memory_mb" -wipe-data >"$work/boot.log" 2>&1 &
pid=$!
timeout "$boot_seconds" "$adb_bin" -s "$serial" wait-for-device
deadline=$((SECONDS+boot_seconds))
until [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; do
    if (( SECONDS >= deadline )); then cat "$work/boot.log" >&2; exit 1; fi
    sleep 2
done
[[ $(adb shell getprop ro.kernel.qemu | tr -d '\r') == 1 ]] || { echo 'Expected emulator' >&2; exit 1; }
echo "$serial booted"
adb install -t androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb shell cmd connectivity airplane-mode enable
adb shell settings get global airplane_mode_on | tr -d '\r' | grep -Fx 1
adb shell am start -W -n io.github.brainage04.maidex/.MainActivity
mkdir build-proof
page_timeout_seconds=60
snapshot() {
    local end=$((SECONDS+page_timeout_seconds))
    while true; do
        adb shell rm -f /sdcard/view.xml
        adb shell uiautomator dump /sdcard/view.xml
        if adb exec-out cat /sdcard/view.xml > "build-proof/$1.xml" &&
            grep -Fq "${3:-text}=\"$2\"" "build-proof/$1.xml"; then break; fi
        if ((SECONDS >= end)); then echo "Timed out waiting for $2" >&2; exit 1; fi
    done
    adb exec-out screencap -p > "build-proof/$1.png"
}
require() { grep -F "text=\"$2\"" "build-proof/$1.xml" >/dev/null || { echo "Missing $2 in $1" >&2; exit 1; }; }
tap() {
    local attr=${3:-text}
    bounds=$(sed -n "s/.* $attr=\"$2\"[^>]* bounds=\"\([^\"]*\)\".*/\1/p" "build-proof/$1.xml")
    [[ $bounds =~ ^\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]$ ]] || { echo "No bounds for $2" >&2; exit 1; }
    echo "Tap $2"
    adb shell input tap "$(( (BASH_REMATCH[1]+BASH_REMATCH[3])/2 ))" "$(( (BASH_REMATCH[2]+BASH_REMATCH[4])/2 ))"
}
snapshot catalog Search
require catalog MaiDex
grep -Eq ' text="Lv[0-9]' build-proof/catalog.xml || { echo 'No chart rows' >&2; exit 1; }
open_page() {
    tap "$1" 'Open navigation menu' content-desc
    snapshot "$2-menu" 'Class Battle guides'
    tap "$2-menu" "$3"
    snapshot "$2" "$4" "${5:-text}"
    require "$2" "$3"
}
open_page catalog courses 'Dan courses' 'Open Dan course source' content-desc
adb shell input keyevent BACK
snapshot back 'Open navigation menu' content-desc
require back Search
open_page back settings Settings Theme
adb shell input keyevent BACK
snapshot returned 'Open navigation menu' content-desc
require returned Search
open_page returned about 'About MaiDex' Songs
require about 'Offline catalog'
for label in Songs Charts; do
    grep -oE ' text="[^"]+"' build-proof/about.xml | grep -B1 -Fx " text=\"$label\"" |
        grep -Eq '^ text="[1-9][0-9]*"$' || { echo "Missing positive $label count" >&2; exit 1; }
done
echo 'Verified catalog, Dan courses, theme settings and About'
