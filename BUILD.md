# Build Guide — Avengers Notepad

## Prerequisites

- **JDK 17** (or JDK 21 with Java 17 target compatibility)
- **Android SDK** (`platforms;android-35`, `build-tools;35.0.0`)
- **Gradle 8.8** (included via `./gradlew`)

## Run Unit Tests

```bash
./gradlew testDebugUnitTest --no-daemon
```

## Build Debug APK

```bash
./gradlew assembleDebug --no-daemon
```

## Generate a Release Signing Keystore (One-Time)

Keep your keystore **outside** the git repository and back it up safely so future app updates use the same signing identity.

```bash
keytool -genkeypair -v \
  -keystore avengers-notepad-release.jks \
  -alias avengersnotepad \
  -keyalg RSA -keysize 2048 -validity 10000
```

## Build Signed Release APK Locally

Provide credentials via environment variables (or a gitignored `keystore.properties`):

```bash
export ANDROID_KEYSTORE_PATH="/path/to/avengers-notepad-release.jks"
export ANDROID_KEYSTORE_PASSWORD="YOUR_STORE_PASSWORD"
export ANDROID_KEY_ALIAS="avengersnotepad"
export ANDROID_KEY_PASSWORD="YOUR_KEY_PASSWORD"

./gradlew assembleRelease --no-daemon
```

Verify the generated APK:

```bash
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
$ANDROID_HOME/build-tools/35.0.0/aapt2 dump badging app/build/outputs/apk/release/app-release.apk | head -n 20
```

Copy to `src/Avengers-Notepad-release.apk`:

```bash
cp app/build/outputs/apk/release/app-release.apk src/Avengers-Notepad-release.apk
```

## GitHub Actions Automated Releases

Configure these encrypted **Repository Secrets** under **Settings → Secrets and variables → Actions**:

| Secret Name | Value |
|---|---|
| `KEYSTORE_BASE64` | Base64 encoding of your `.jks` keystore (`base64 -w 0 avengers-notepad-release.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias (e.g. `avengersnotepad`) |
| `KEY_PASSWORD` | Key password |

Then push a semantic version tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions will run unit tests, build the signed release APK, verify its signature and manifest, copy it to `src/Avengers-Notepad-release.apk`, and publish it as a Release Asset on GitHub Releases.
