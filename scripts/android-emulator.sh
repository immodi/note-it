#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
IMAGE="noteit-android-emulator:35"
AVD_VOLUME="noteit-avd"
CONTAINER="noteit-emulator"
AVD_NAME="noteit"
GRADLE_CACHE="${XDG_CACHE_HOME:-$HOME/.cache}/noteit/gradle"
ARTIFACTS="$ROOT/artifacts"
DEFAULT_GRADLE_DIST="$(find "$HOME/.gradle/wrapper/dists" -maxdepth 4 -type d -path '*/gradle-8.14.3-bin/*/gradle-8.14.3' 2>/dev/null | head -1)"
GRADLE_DIST="${GRADLE_DIST:-$DEFAULT_GRADLE_DIST}"

ensure_image() {
  if ! docker image inspect "$IMAGE" >/dev/null 2>&1; then
    echo "Building $IMAGE (one-time download, cached by Docker afterwards)…"
    docker build -f "$ROOT/docker/android-emulator.Dockerfile" -t "$IMAGE" "$ROOT"
  fi
}

ensure_volume() {
  docker volume inspect "$AVD_VOLUME" >/dev/null 2>&1 || docker volume create "$AVD_VOLUME" >/dev/null
}

ensure_avd() {
  ensure_image
  ensure_volume
  if ! docker run --rm -v "$AVD_VOLUME:/root/.android/avd" "$IMAGE" \
      test -d "/root/.android/avd/$AVD_NAME.avd"; then
    echo "Creating AVD $AVD_NAME…"
    docker run --rm -v "$AVD_VOLUME:/root/.android/avd" "$IMAGE" \
      bash -lc "echo no | /opt/android-sdk-linux/cmdline-tools/latest/bin/avdmanager create avd -n $AVD_NAME -k 'system-images;android-35;default;x86_64' -d pixel"
  fi
}

setup_reverse() {
  docker exec "$CONTAINER" adb reverse tcp:9099 tcp:9099 >/dev/null 2>&1 || true
  docker exec "$CONTAINER" adb reverse tcp:8088 tcp:8088 >/dev/null 2>&1 || true
}

clean_locks() {
  docker run --rm -v "$AVD_VOLUME:/root/.android/avd" "$IMAGE" \
    sh -c 'rm -rf /root/.android/avd/running; find /root/.android/avd -maxdepth 2 -name "*.lock" -delete' \
    >/dev/null 2>&1 || true
}

start() {
  ensure_avd
  mkdir -p "$GRADLE_CACHE" "$ARTIFACTS"
  docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
  clean_locks
  echo "Starting headless emulator…"
  docker run -d --name "$CONTAINER" \
    --device /dev/kvm \
    --network host \
    -v "$AVD_VOLUME:/root/.android/avd" \
    -v "$HOME/.android/debug.keystore:/root/.android/debug.keystore:ro" \
    -v "$GRADLE_CACHE:/root/.gradle" \
    -v "$ROOT/android:/workspace" \
    ${GRADLE_DIST:+-v "$GRADLE_DIST:/opt/gradle:ro"} \
    -w /workspace \
    "$IMAGE" \
    bash -lc "emulator -avd $AVD_NAME -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot -accel on" >/dev/null

  echo "Waiting for boot…"
  for _ in $(seq 1 120); do
    if docker exec "$CONTAINER" adb shell getprop sys.boot_completed 2>/dev/null | grep -q 1; then
      echo "Emulator ready."
      docker exec "$CONTAINER" adb devices
      setup_reverse
      return 0
    fi
    sleep 2
  done
  echo "Emulator did not finish booting. Logs:" >&2
  docker logs --tail 60 "$CONTAINER" >&2
  return 1
}

stop() {
  docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
  clean_locks
  echo "Stopped $CONTAINER."
}

install_apk() {
  local apk="${1:-$ROOT/android/app/build/outputs/apk/debug/app-debug.apk}"
  if [[ "$apk" != /* ]]; then
    apk="$ROOT/$apk"
  fi
  if [[ "$apk" == "$ROOT/android/"* ]]; then
    apk="/workspace/${apk#"$ROOT/android/"}"
  fi
  docker exec "$CONTAINER" adb install -r "$apk"
}

screenshot() {
  mkdir -p "$ARTIFACTS"
  local out="${1:-$ARTIFACTS/android.png}"
  docker exec "$CONTAINER" adb exec-out screencap -p > "$out"
  echo "$out"
}

test() {
  if [ -z "$GRADLE_DIST" ]; then
    echo "GRADLE_DIST not found. Set it to an extracted Gradle distribution." >&2
    exit 1
  fi
  setup_reverse
  docker exec -w /workspace "$CONTAINER" \
    /opt/gradle/bin/gradle connectedDebugAndroidTest --no-daemon --console=plain
}

case "${1:-start}" in
  image) ensure_image ;;
  avd) ensure_avd ;;
  start) start ;;
  stop) stop ;;
  install) install_apk "${2:-}" ;;
  screenshot) screenshot "${2:-}" ;;
  test) test ;;
  shell) docker exec -it "$CONTAINER" bash ;;
  *)
    echo "Usage: $0 {image|avd|start|stop|install [apk]|screenshot [file]|test|shell}" >&2
    exit 1
    ;;
esac
