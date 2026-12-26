# Contributing to Flip Launcher

Thanks for hacking on Flip Launcher. This guide gets you from a fresh clone to
a built APK, and covers the few project-specific conventions.

## Prerequisites

You need two things on your machine. Everything else (notably the JDK) is
already whatever's running Gradle for you — see below.

### 1. Android SDK

The build needs `platforms;android-36` and `build-tools;36.0.0` (AGP 9.3's
defaults). If you use Android Studio, install those via the SDK Manager and
you're done. For a headless / command-line setup on macOS:

```bash
brew install --cask android-commandlinetools
# Point sdkmanager at a sdk root and install the required components:
sdkmanager --sdk_root="$HOME/Library/Android/sdk" \
  "platform-tools" "platforms;android-36" "build-tools;36.0.0"
sdkmanager --sdk_root="$HOME/Library/Android/sdk" --licenses
```

Then tell the build where the SDK is, using **either**:

- a `local.properties` file in the repo root (gitignored):
  ```
  sdk.dir=/Users/you/Library/Android/sdk
  ```
- or an `ANDROID_HOME` environment variable pointing at the same path.

### 2. adb (for installing / debugging on a device)

`adb` should be on your `PATH`. It comes with the SDK's `platform-tools`, or on
macOS: `brew install --cask android-platform-tools`.

### What you do NOT need

- **A specific JDK.** Compilation just runs on whichever JDK is already
  launching Gradle for you — Android Studio's own bundled JBR when building
  from the IDE, or whatever `JAVA_HOME`/`PATH` points at on the command
  line. Any version 17 through 26 works; do not set `JAVA_HOME` or prefix
  Gradle commands with it unless you're troubleshooting something else. The
  build still always produces Java 17-level bytecode
  (`android.compileOptions` in `app/build.gradle.kts`) no matter which of
  those JDKs compiles it, and never reaches out to the network for a JDK.

## Building & installing

```bash
# Debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleDebug

# Install onto a connected device / emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Set Flip Launcher as the default Home app (Options -> Set as Default Launcher),
and grant Notification Access from Home Screen Settings -> Phone & Permissions for the Notices screen and
Home notification badges.

## Publishing a release

Installed copies update themselves from this repo's GitHub Releases
(`data/UpdateChecker.kt`). Home checks
`https://api.github.com/repos/SimFone/flip-launcher/releases/latest` about
once a week and asks the user whether to install a newer version. Home Screen Settings ->
Check for Updates does the same check on demand. The `Release` workflow
(`.github/workflows/release.yml`) builds, signs and publishes when a version tag
is pushed.

### One-time: create the release signing key

```bash
keytool -genkeypair -v -keystore ~/flip-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias flip
```

Then create `keystore.properties` at the repo root. It's gitignored, so never
commit it:

```properties
storeFile=/absolute/path/to/flip-release.jks
storePassword=...
keyAlias=flip
keyPassword=...
```

**Back up the `.jks` file and its passwords.** Android installs an update only if
it's signed with the same key as the installed app. If you lose the key, every
user has to uninstall and reinstall. For the same reason, a phone running a
debug build (signed with the debug key) has to uninstall it once and install a
release APK before in-app updates work on it.

### One-time: give GitHub the signing key

Repo Settings -> Secrets and variables -> Actions -> New repository secret. Use
the key that signed the current release; the workflow stops before publishing if
it differs. (The key changed after v1.1.0: phones on v1.1.0 or older must uninstall
the launcher once before installing a newer release.)

- `FLIP_KEYSTORE_BASE64`: the `.jks` file as base64. In Windows PowerShell:
  `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\flip-release.jks")) | Set-Clipboard`
- `FLIP_KEYSTORE_PASSWORD`, `FLIP_KEY_ALIAS`, `FLIP_KEY_PASSWORD`

`keystore.properties` above is only for signing a release build on your own machine.

### Each release

Push a tag higher than the last one, `vMAJOR.MINOR.PATCH`:

```bash
git tag v1.2.0
git push origin v1.2.0
```

or use GitHub -> Actions -> Release -> Run workflow. The version comes from the
tag. It publishes `v1.2.0` for all phones, which installed launchers offer as an
update, and the pre-release `v1.2.0-cadence`.

The repo has to stay public: the app reads releases without logging in.

### The Kyocera Cadence build

The Cadence (S2720) refuses any package outside `com.android.cts.*` (tested on
build 1.503VZ, Android 7.1.1), so it needs its own APK from the same code:

```bash
./gradlew :app:assembleRelease -PlauncherPackage=com.android.cts.flipos.launcher
```

The workflow publishes it as its own **pre-release** (`v1.2.0-cadence`). Never add it
to the normal release: installed launchers update from the first `.apk` in `releases/latest`,
so a second APK there could reach the wrong phones. From v1.2.2 the Cadence build updates
itself from the newest `-cadence` pre-release, so every release needs one; v1.2.1 has to be
updated over USB once.

## Project layout

Sources live under `app/src/main/java/com/flipos/launcher/`:

- `activities/` — every screen Activity plus the shared `BaseListActivity`.
- `ui/` — RecyclerView adapters and custom views.
- `data/` — prefs, repositories, and the built-in icon/wallpaper registries.
- `service/` — the notification listener.
- `util/` — small extensions.

Dependency and plugin versions are centralized in
[`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Adding a built-in icon or wallpaper

Bundled assets live in `app/src/main/res/drawable-nodpi/` (the single source of
truth — there are no staging folders).

1. Drop the PNG (icon) or JPG (wallpaper) into
   `app/src/main/res/drawable-nodpi/`.
2. Register the filename (without extension) in the matching list:
   - icons: `BuiltInIcons.NAMES` in `data/BuiltInIcons.kt`
   - wallpapers: `BuiltInWallpapers.NAMES` in `data/BuiltInWallpapers.kt`

Step 2 is required — resources are looked up by name at runtime and are not
auto-discovered.
