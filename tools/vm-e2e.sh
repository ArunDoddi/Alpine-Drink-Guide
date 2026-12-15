#!/usr/bin/env bash
# End-to-end test of the Bar Guide app on real Android emulators: one tablet, one phone.
#
# Made for a Linux VM on Google Cloud (Debian/Ubuntu). The emulator needs KVM, so the VM
# must have nested virtualization enabled (see README "Testing on the Google Cloud VM").
#
#   git clone https://github.com/ArunDoddi/Alpine-Drink-Guide && cd Alpine-Drink-Guide
#   git checkout claude/nice-newton-a9dcj8
#   tools/vm-e2e.sh                      # installs everything on first run, then tests
#
# Optional, to also test admin add/delete against your Firebase project:
#   put the Alpine Bar Guide google-services.json at app/google-services.json, then
#   ADMIN_EMAIL=you@example.com ADMIN_PASSWORD='...' tools/vm-e2e.sh
#
# Results: e2e-results/<device>/ (JUnit XML + screenshots + logcat).
set -euo pipefail
cd "$(dirname "$0")/.."

export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
SDKM="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
AVDM="$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager"
ADB="$ANDROID_HOME/platform-tools/adb"
IMAGE="system-images;android-35;google_apis;x86_64"

step() { printf '\n\033[1;32m== %s\033[0m\n' "$*"; }

# ---------------------------------------------------------------- 1. machine checks
step "Checking the VM"
if [ ! -e /dev/kvm ]; then
  echo "No /dev/kvm: the Android emulator cannot run on this VM."
  echo "Stop the VM and enable nested virtualization, e.g.:"
  echo "  gcloud compute instances stop VM_NAME --zone ZONE"
  echo "  gcloud compute instances update VM_NAME --zone ZONE --enable-nested-virtualization"
  echo "  gcloud compute instances start VM_NAME --zone ZONE"
  echo "(Needs an Intel/AMD machine type such as n2-standard-4 or bigger; not E2 or Arm.)"
  exit 1
fi
if ! [ -r /dev/kvm ] || ! [ -w /dev/kvm ]; then
  sudo usermod -aG kvm "$USER" || true
  sudo chmod a+rw /dev/kvm
fi

# ---------------------------------------------------------------- 2. tools
# Gradle 8.14 runs on JDK 17 or 21 (not newer), whatever the system default java is.
find_jdk() { for d in /usr/lib/jvm/java-21-openjdk-* /usr/lib/jvm/java-17-openjdk-*; do
  [ -x "$d/bin/javac" ] && { echo "$d"; return; }; done; }
if [ -z "$(find_jdk)" ]; then
  step "Installing Java 21"
  sudo apt-get update -y
  sudo apt-get install -y openjdk-21-jdk-headless unzip curl || sudo apt-get install -y openjdk-17-jdk-headless unzip curl
fi
command -v unzip >/dev/null || sudo apt-get install -y unzip
export JAVA_HOME="$(find_jdk)"
export PATH="$JAVA_HOME/bin:$PATH"
echo "Using JDK at $JAVA_HOME"
if [ ! -x "$SDKM" ]; then
  step "Installing Android command-line tools"
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  curl -sSLo /tmp/clt.zip https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
  unzip -q -o /tmp/clt.zip -d "$ANDROID_HOME/cmdline-tools"
  rm -rf "$ANDROID_HOME/cmdline-tools/latest"
  mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
fi
step "Installing SDK, emulator and system image (first run only)"
yes | "$SDKM" --licenses >/dev/null || true
"$SDKM" --install "platform-tools" "emulator" "platforms;android-36" "build-tools;36.0.0" "$IMAGE" >/dev/null
echo "sdk.dir=$ANDROID_HOME" > local.properties

make_avd() { # name device
  "$AVDM" list avd -c | grep -qx "$1" || echo no | "$AVDM" create avd -n "$1" -k "$IMAGE" -d "$2" --force >/dev/null
}
make_avd bar_tablet pixel_tablet
make_avd bar_phone pixel_7

# ---------------------------------------------------------------- 3. build
step "Building app and tests"
./gradlew --no-daemon -q :app:assembleDebug :app:assembleDebugAndroidTest

# ---------------------------------------------------------------- 4. run on each device
run_on() { # avd label
  local avd="$1" label="$2" out="e2e-results/$2"
  rm -rf "$out"; mkdir -p "$out"
  step "Starting $label emulator"
  "$ANDROID_HOME/emulator/emulator" -avd "$avd" -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect \
    -no-snapshot -port 5560 >"$out/emulator.log" 2>&1 &
  local pid=$!
  export ANDROID_SERIAL=emulator-5560
  "$ADB" wait-for-device
  until [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 3; done
  "$ADB" shell settings put global window_animation_scale 0
  "$ADB" shell settings put global transition_animation_scale 0
  "$ADB" shell settings put global animator_duration_scale 0
  "$ADB" shell input keyevent 82 || true

  step "Installing on $label"
  "$ADB" install -r -t app/build/outputs/apk/debug/app-debug.apk >/dev/null
  "$ADB" install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk >/dev/null
  "$ADB" logcat -c

  step "Running end-to-end tests on $label"
  local extra=()
  [ -n "${ADMIN_EMAIL:-}" ] && extra+=(-e ADMIN_EMAIL "$ADMIN_EMAIL" -e ADMIN_PASSWORD "${ADMIN_PASSWORD:-}")
  set +e
  "$ADB" shell am instrument -w -r "${extra[@]}" \
    com.alpinelodge.drinkguide.test/androidx.test.runner.AndroidJUnitRunner | tee "$out/instrument.txt"
  set -e
  "$ADB" pull /sdcard/Android/data/com.alpinelodge.drinkguide/files/e2e "$out/screenshots" >/dev/null 2>&1 || true

  # Rotate the tablet to portrait (its natural orientation is landscape, so rotation 1) and screenshot.
  if [ "$label" = tablet ]; then
    "$ADB" shell monkey -p com.alpinelodge.drinkguide -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
    sleep 4; "$ADB" exec-out screencap -p >"$out/screenshots/tablet-landscape-launch.png"
    "$ADB" shell settings put system accelerometer_rotation 0
    "$ADB" shell settings put system user_rotation 1; sleep 3
    "$ADB" exec-out screencap -p >"$out/screenshots/tablet-portrait-launch.png"
  fi
  "$ADB" logcat -d >"$out/logcat.txt"
  "$ADB" emu kill >/dev/null 2>&1 || kill "$pid" || true
  wait "$pid" 2>/dev/null || true
  if grep -q "FAILURES!!!\|INSTRUMENTATION_FAILED\|Process crashed" "$out/instrument.txt"; then
    echo "FAILED on $label — see $out/"; return 1
  fi
  if grep -q "FATAL EXCEPTION" "$out/logcat.txt"; then
    echo "App crashed on $label — see $out/logcat.txt"; return 1
  fi
  echo "PASSED on $label"
}

status=0
run_on bar_tablet tablet || status=1
run_on bar_phone phone || status=1
step "Done. Results in e2e-results/"
exit $status
