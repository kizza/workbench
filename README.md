# 🧰 Workbench

**One Android icon for a handful of web apps.** Workbench is a small Kotlin + Jetpack Compose / Material 3 shell around Android WebViews. No backend or account broker; a guarded layout workaround handles a known WebView viewport bug.

## ✨ What it does

- 🗂️ An XML-driven drawer with ordered sections and service avatars. A fresh launch starts with a blank chooser; after choosing a service, tap outside or drag to close the drawer.
- 🎨 A native header coloured from the selected avatar, with menu and refresh actions.
- 🖊️ Native text-selection handles use a Workbench navy accent; web pages keep control of their own caret and text styling.
- 🔁 A separate, warm WebView per visited service while the activity lives. Each keeps its own page and history; Android Back navigates within the selected page.
- 🔐 Normal WebView cookies and storage. Web sign-in redirects remain embedded; `tel:` and `mailto:` open their Android handlers.
- 🧭 An **open in browser** action hands the page you're reading to your default browser — an escape hatch for links that deserve a richer context.
- 🛟 Loading, error, and retry states. On this test phone a guarded viewport-height fallback compensates for CSS `100vh` resolving to zero, including page-level zoom and SilverBullet's clipped action menu.
- ⌨️ The WebView resizes above the keyboard using Android IME insets, so bottom inputs stay reachable.

The bundled services are **public examples**, not real accounts. Uploads/downloads and a service-management screen are not implemented yet. Every fresh launch starts at a blank service chooser; Android can reclaim the process, so WebViews do not survive a cold start.

For a short product and architecture brief to share with another agent, see [APP_OVERVIEW.md](APP_OVERVIEW.md).

## 🚀 Build and install

Install JDK 17, Android SDK platform 35 + build tools 35.0.0, and Android platform tools. On macOS, Android Studio can provide the SDK; Homebrew can provide `openjdk@17`, `android-commandlinetools`, and `android-platform-tools`. Enable USB debugging on an Android phone, connect it with a data cable, and approve the computer on the phone.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="/opt/homebrew/bin:$PATH"
adb devices -l                 # should say "device", not "unauthorized"
./gradlew installDebug         # builds and installs a debug-signed APK
./gradlew testDebugUnitTest   # Robolectric unit tests, no device needed
```

A GitHub Actions workflow (`.github/workflows/ci.yml`) runs the same build, lint, and unit tests on every push and pull request once the repository is on GitHub. CI machines have no debug overlay, so both variants build from the public example catalogue there.

Open **Workbench** from the launcher. Subsequent `installDebug` runs update the same app without clearing its data. The APK is at `app/build/outputs/apk/debug/app-debug.apk`; `./gradlew assembleRelease` checks the public default configuration but does not sign a release for distribution. The first test device was a Pixel 8 Pro on Android 17 (API 37).

## 🧩 Your own services, privately

The tracked `app/src/main/res/xml/services.xml` contains `example.com`-family URLs and generic icons. **Do not replace it with personal hosts in a public commit.** Instead, create a local debug resource overlay:

```sh
mkdir -p app/src/debug/res/xml
cp app/src/main/res/xml/services.xml app/src/debug/res/xml/services.xml
```

Edit the ignored `app/src/debug/res/xml/services.xml`. Services belong inside ordered `<section name="…">` groups; XML order is drawer order. Give each service a stable `id`, `name`, `url`, and `icon="@drawable/…"`; `color` and `desktopUserAgent="true"` are optional. Put personal PNG/JPEG avatars in the ignored `app/src/debug/res/drawable-nodpi/` directory, then rebuild. Android's debug resource overlay replaces the public catalogue without editing it.

The overlay and root `AGENTS.md` are Git-ignored. Check `git status` and `git diff --cached` before publishing. **Never include passwords, tokens, signing keys, or token-bearing URLs** in XML, screenshots, logs, or commits. HTTP is permitted for owner-configured services but is unencrypted; use HTTPS when possible. Embedded Google sign-in may be refused by Google's WebView policy.

## 🧪 Try it on a phone

1. On a fresh launch, the drawer cannot close until you choose a service. Switch away and back without reloading its retained page.
2. Try refresh, in-page Back, sign-in redirects, closing the drawer by scrim/drag, and a bad-network Retry.
3. Background/foreground and rotate: visited WebViews remain alive while the activity lives. Force-stop and relaunch: the service chooser returns and WebViews are rebuilt; they do not survive process death.

`adb logcat` is useful for WebView diagnostics. The next product slice is attachment uploads/downloads and measured memory behaviour, not a backend or remote configuration.

## 📜 License

[MIT](LICENSE) for the public repository, including the bundled Workbench launcher artwork. Private debug configuration and service avatars are not part of the repository.
