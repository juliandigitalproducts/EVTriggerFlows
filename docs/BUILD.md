# Build, tests, CI & signing

Dieser Text wurde unverändert aus der bisherigen README übernommen, damit die Build-Informationen erhalten bleiben.

Pfade und Links in diesem übernommenen Text gelten vom Repository-Stamm aus, nicht von `docs/` aus.

## Build it yourself

Requires JDK 17 and the Android SDK.

```bash
git clone https://git.juliandigitalproducts.de/jdaniels/EVTriggerFlows.git
cd EVTriggerFlows
./gradlew :app:assembleRelease :wear:assembleRelease
```

Outputs: `app/build/outputs/apk/release/` and `wear/build/outputs/apk/release/`, one APK per ABI
(`*-arm64-v8a-release.apk`, `*-armeabi-v7a-release.apk`; no universal APK, no x86). The release workflow renames
them to `EVTriggerFlows-{Phone,Wear}-{arm64-v8a,armeabi-v7a}-X.Y.Z.apk`.

Google Play App Bundles (package `de.juliandigitalproducts.evtriggerflows`, no APK download links, arm64-v8a +
armeabi-v7a; the workflow names them `EVTriggerFlows-{Phone,Wear}-PlayStore-X.Y.Z.aab` and stores them only in the
private Forgejo repository `jdaniels/PlayStore-Builds`, never in a public release; every branch push also builds
them unsigned, checks that the Play manifest has no `ACCESS_BACKGROUND_LOCATION` and keeps them 7 days as the CI
artifact `playstore-aab-test`):

```bash
./gradlew -PevtfPlay :app:bundleRelease :wear:bundleRelease
```

`-PevtfAllAbis` builds one APK with every ABI (no splits) for x86_64 emulators.

### versionCode scheme

`version.properties` holds `versionName` and the **base** `versionCode`; every file adds one digit:

| File | versionCode | Base 9 (0.1.8) |
|---|---|---|
| Phone APK armeabi-v7a | base×10+1 | 91 |
| Phone APK arm64-v8a | base×10+2 | 92 |
| Phone App Bundle | base×10+3 | 93 |
| Watch APK armeabi-v7a | (1,000,000+base)×10+1 | 10000091 |
| Watch APK arm64-v8a | (1,000,000+base)×10+2 | 10000092 |
| Watch App Bundle | (1,000,000+base)×10+3 | 10000093 |

Phone and watch share the package name, so every code must be unique (Google Play); the watch base keeps them
apart as long as the base stays below 1,000,000. Each release raises the base by 1. 0.1.8 starts at base 9
(1.0.7 had versionCode 8 / watch 1000008), so installed versions update.

Store listing texts and graphics are in `fastlane/metadata/android/` (`tools/play-graphics.py` builds the
graphics from the emulator screenshots of `tools/ui-shots.sh` and `tools/wear-shots.sh`).

| Module | Purpose |
|---|---|
| `:core` | Shared models, action catalog + policy, Basic deep links, VIN helpers, BLE protocol/crypto (unit‑tested with Tesla's vectors: `./gradlew :core:testDebugUnitTest`) |
| `:app` | Phone app (Compose UI, shortcuts, widgets, automation, Wear bridge) |
| `:wear` | Wear OS app (Compose tile grid, tile, complications) |

## Tests

| What | Command | Needs |
|---|---|---|
| Unit tests (protocol, crypto, policy, texts) | `./gradlew :core:testDebugUnitTest :app:testDebugUnitTest` | JVM |
| Automation harness (every action × entry point × settings × vehicle × lock × car link; fake car and clock) | `tools/harness.sh` → summary in `core/build/reports/automation-harness/summary.txt` | JVM |
| E2E tests (onboarding, tabs, vehicles, demo car, permission flows, automation without a car, vehicle form, seat levels, greyed tiles, NFC-less device) | `./gradlew :app:connectedDebugAndroidTest` | device or emulator, API 33+ for the notification tests |

The E2E tests set the device's animation scales to 0 while they run (the 3D car and the battery ring stop at scale 0,
otherwise the UI never becomes idle). Run them on a fresh install: Gradle uninstalls the app afterwards, and the
permission tests skip themselves if the permission is already granted. On an x86_64 emulator add `-PevtfAllAbis`.

## Release signing

Release APKs are signed only with the real release key from four repository secrets. Without them
the CI build **fails** (and a local release build stays unsigned) — EV Trigger Flows never falls back to a debug
key, because an update signed with a known key could take over the paired vehicle key. With the same
key across builds, new versions install as an update over the old one. Set the secrets under
**Forgejo → repository Settings → Actions → Secrets** (used only by the signing step of `.forgejo/workflows/android.yml`):

| Secret | Value |
|---|---|
| `EVTF_KEYSTORE_BASE64` | your keystore (`.jks`) as base64: `base64 -w0 evtf-release.jks` |
| `EVTF_KEYSTORE_PASSWORD` | keystore password |
| `EVTF_KEY_ALIAS` | key alias |
| `EVTF_KEY_PASSWORD` | key password |

Create a keystore once — **outside** the repository folder (`*.jks` is ignored by git as a safety net):

```bash
keytool -genkey -v -keystore ../evtf-release.jks -keyalg RSA -keysize 2048 \
  -validity 10000 -alias evtriggerflows
```

Keep the `.jks` file and its passwords safe and **out of git** — losing them means you can't ship
signed updates that install over an existing install.

Before publishing, `.forgejo/github-publish/release-dateien.sh signieren` checks the completeness gate against
`release-plattformen.txt`, writes `SHA256SUMS.txt`, and signs it with minisign (`SHA256SUMS.txt.minisig`, public key
`minisign.pub`); without a valid signature there is no release. The Play Store AABs go only into the private repository
`jdaniels/PlayStore-Builds` via a non-blocking job (`playstore`).

Signierschlüssel liegen in der internen Schlüsselablage (Einrichtungsassistent, nur Administratoren); die
Android-Release-Schlüssel stammen vom Neustart am 12.11.2026 (Deskflow: seit 1.1.0 unverändert) und bleiben gleich;
der minisign-Schlüssel ist seit 30.11.2026 neu.

### Signing locally

Gradle reads the same values from the environment:

```bash
export EVTF_KEYSTORE_FILE=/absolute/path/to/evtf-release.jks
export EVTF_KEYSTORE_PASSWORD=…  EVTF_KEY_ALIAS=evtriggerflows  EVTF_KEY_PASSWORD=…
./gradlew :app:assembleRelease :wear:assembleRelease
```

Without these variables a local release build stays unsigned. `versionCode` comes from `version.properties`
for local and CI builds (scheme above); the CI release job raises `versionName` (patch) and the base
`versionCode` on every push to `main` and commits the file as `release X.Y.Z [skip ci]`.

---

## Integration: Tasker & broadcasts

Der folgende Abschnitt wurde ebenfalls unverändert aus der bisherigen README übernommen (dort unter *Automation*). Der Link „Security“ verweist auf den Abschnitt *Security first* im [README](../README.md).

### Tasker & broadcasts
Target package: `de.juliandigitalproducts.evtriggerflows` (the same for the APK from the Forgejo releases and for Google Play).
```
Action:  de.juliandigitalproducts.evtriggerflows.action.RUN
Extras:  action_id   = e.g. "climate_on" | "navigate_home" | "charge_limit"
         token       = the token of this action (Settings → Automation → choose action → Copy)
         value       = optional (address, charge limit 50–100, amps 1–48, temperature 15–28)
         vehicle_id  = optional
         delay_ms    = optional delay (up to 6 h, approximate)
```
Without `token`, a broadcast counts as an other app (see [Security](#security)). Instead of the
broadcast you can also use Tasker's *App shortcut* action with an **EV Trigger Flows shortcut**.

```
Action:  de.juliandigitalproducts.evtriggerflows.action.SET_ACTIVE      Extras: active = true | false, token = token of "EV Trigger Flows active" / "EV Trigger Flows passive"
```

**Status as a trigger** (opt‑in, Settings → Automation → *Send status broadcast*): after each status
poll EV Trigger Flows sends

```
Action:  de.juliandigitalproducts.evtriggerflows.action.STATUS
Extras:  battery_percent (int), range_km (int), charging (bool), locked (bool, omitted if unknown),
         climate_on (bool), inside_temp_c (float), outside_temp_c (float), vehicle_id (string)
```
Every app on the phone can read this broadcast, so it is off by default.

BLE commands run in a short foreground service (or a background job when Android doesn't allow the
service), so they also work while the phone is in your pocket.
