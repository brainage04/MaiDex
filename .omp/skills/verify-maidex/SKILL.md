---
name: verify-maidex
description: Verify MaiDex Android navigation to Dan courses, theme settings and offline catalog information.
---

## Doctor

Use Bash in a clean checkout. Check `nomad-heavy --status` and `heavy-hosts` for thomas-server. Run `ssh thomas-server 'test -w /dev/kvm && test -f /nix/store/2m33gqvrrsdv2m44x89wfds99ki9r3ib-androidsdk/libexec/android-sdk/system-images/android-35/google_apis/x86_64/system.img'`. Stop on failure. Keep the emulator lock throughout the run. Use only a fresh mirror with no signing files or previous `build-proof`.

## Launch

Submit this block as a background Bash job with `timeout: 0`. The lock serializes runs with RewardCardsOffline. If garbage collection removes the SDK, update the skill and gate together.

```bash
set -eo pipefail
sdk=/nix/store/fav8mg3wyc475y075c8yk4ksw0xd3yr9-androidsdk/libexec/android-sdk
emulator_sdk=/nix/store/2m33gqvrrsdv2m44x89wfds99ki9r3ib-androidsdk/libexec/android-sdk
mkdir -p "$HOME/agent-work/MaiDex/verify"
proof=$(mktemp -d -p "$HOME/agent-work/MaiDex/verify" android.XXXXXXXX)
test ! -e build-proof
setsid --fork --wait nomad-heavy --host thomas-server --host-reason "API 35 emulator with KVM" --mem 8G --env EMULATOR_SDK="$emulator_sdk" --env ANDROID_HOME="$sdk" --env ANDROID_SDK_ROOT="$sdk" \
  --lock /tmp/rco-emulator.lock --checkout "$PWD" --fetch build-proof -- \
  .omp/skills/verify-maidex/drive.sh |& tee "$proof/run.log"
mv build-proof "$proof/frames"
```

Require `emulator-5584 booted`, a successful install and `Activity: io.github.brainage04.maidex/.MainActivity`.

## Drive

The helper enables airplane mode before opening MaiDex. It taps controls by their current UI Automator labels and uses Android Back between pages. Read `skill://verify-maidex/features/README.md` for the actions and expected results.

## Evidence

Require `Verified catalog, Dan courses, theme settings and About`. Compare the action log with each matching XML and PNG. Open each PNG in `$proof/frames`. Reject blank frames and unrelated screens. After a surprise, repeat Doctor before relaunching.

## Cleanup

The helper stops its private ADB server and emulator, then deletes the AVD. Nomad removes the mirror. On failure move any fetched `build-proof` into `$proof` before retrying. Keep the log and frames together.
