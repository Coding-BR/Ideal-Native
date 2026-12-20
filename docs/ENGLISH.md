# Ideal Native

[Português](../README.md) · [Download](https://github.com/Coding-BR/Ideal-Native/releases) · [Source](../native/src/main/java/com/adriano/traducaonativa)

Ideal Native is an experimental Android translation module for rooted phones running LSPosed. It replaces text in supported UI components while the selected app runs. It does not need screenshots, OCR, overlays or changes to the target APK. Its main test case is reading Coolapk in Brazilian Portuguese.

## Set up a profile

1. Use Android 11 or newer and a framework compatible with libxposed modern API 101. Testing used Android 16 with LSPosed API 102. Root and LSPosed must already be installed.
2. Download the APK and SHA256SUMS from the same release. Run `sha256sum -c SHA256SUMS` in that directory. A locally built APK with another signing certificate cannot update the public APK in place. Back up your dictionary before reinstalling.
3. Enable **Ideal Native** in LSPosed. Open the dashboard and choose **Add app or game**. Pick a source and target language. Save and approve the selected scope in LSPosed.
4. Wait for model downloads over Wi-Fi. Fully close and restart the target app. Each app has its own language pair. Automatic detection attempts to select one language per app. Set a specific source for short or mixed-language text.
5. Select Chinese → Portuguese for the Coolapk-specific adapter. Change the dashboard language independently under **Interface language**. The dashboard supports English, Portuguese and Spanish. Advanced settings are currently in Portuguese.
6. To stop translation, disable the profile, remove its scope in LSPosed and restart the app. If a target crashes, disable the module before opening it again.

Advanced dictionary files are UTF-8 text with one original=translation entry per line. Duplicate keys and blank entries are rejected. Import replaces the draft after confirmation. Save and restart the target to apply changes.

## How it works

Dashboard stores per-app preferences. LSPosed loads NativeModule into authorized processes. The module intercepts TextView updates, optionally observes view trees and tries to intercept Compose BasicText. Local rules handle known phrases and counters. Background workers send eligible text to a local Android content provider. The provider checks caller identity, uses a restricted SQLite cache for public Coolapk labels and invokes Google ML Kit. Results are applied to compatible views. See the [architecture diagram](ARQUITETURA.md).

Automatic translations can be wrong. Avoid sensitive apps. Local translation requires downloaded language models. The optional legacy online mode sends eligible text to an unofficial Google Translate endpoint. See [security and privacy](../SECURITY.md).

## Compatibility and testing

Coolapk 16.7.5 was tested on a REDMAGIC 11 Pro. Menus, post text, comments, navigation and app listings were sampled. Other apps and games are experimental. Custom renderers, images, video, complex spans and obfuscated Compose builds may retain original text. WebView support is restricted and unverified. Terms of use and security terms are excluded. There is no claim of full translation coverage.

## Build

Use JDK 17 and Android SDK platform 36 with Build Tools 35.0.0. Set ANDROID_HOME, run `./test-policy.sh` and then `./gradlew :native:assembleDebug :native:lintRelease`. The debug APK is in `native/build/outputs/apk/debug/`. The release task produces an unsigned APK for signing with your own key. See [contributing](../CONTRIBUTING.md) and [credits](../NOTICE.md). The project's source is licensed under [GPL v3](../LICENSE).
