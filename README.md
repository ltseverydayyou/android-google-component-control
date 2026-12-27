# Vyperia Component Control

An independent Android utility for checking and managing three Google components, with optional inert placeholder APKs. It is not affiliated with Google and does not modify Google's APKs.

| Component | Package | Effect of removal |
| --- | --- | --- |
| [Android System SafetyCore](https://support.google.com/product-documentation/answer/16001929) | `com.google.android.safetycore` | Supported sensitive-content warnings may stop working. |
| [Android Developer Verifier](https://developer.android.com/developer-verification) | `com.google.android.verifier` | Developer identity/install verification may be affected. |
| [Android System Key Verifier](https://support.google.com/android/answer/15669061) | `com.google.android.contactkeys` | Contact encryption-key verification may stop working. |

## Downloads

- [Component Control APK](https://github.com/ltseverydayyou/android-google-component-control/releases/download/v1.0.0/Vyperia-Component-Control-1.0.0.apk)
- [SafetyCore placeholder](https://github.com/ltseverydayyou/android-google-component-control/releases/download/v1.0.0/safetycore-placeholder.apk)
- [Developer Verifier placeholder](https://github.com/ltseverydayyou/android-google-component-control/releases/download/v1.0.0/verifier-placeholder.apk)
- [Contact Keys placeholder](https://github.com/ltseverydayyou/android-google-component-control/releases/download/v1.0.0/contactkeys-placeholder.apk)

## Manager

The app shows whether each component is installed, disabled, removed for the current Android user, absent, or a verified Vyperia placeholder. Uninstall is the primary action; privileged mode attempts disable if Android refuses removal. Root and Shizuku are optional and require explicit authorization. Standard Android mode opens the platform's uninstall and app-settings screens.

Each change requires confirmation. Removed-for-user packages offer an explicit Disable for user action (root or Shizuku), which requests Android to retain the disabled state across ordinary reboots, and an Install placeholder action that uses the normal Android installer. A retained system package will normally reject the mismatched signature; this app does not override signature checks. Restore or re-enable a retained system package when needed; otherwise remove the placeholder and reinstall the original from the official store.

## Placeholder APKs

The three independent APKs have the original package IDs, version code **2147483647**, and an independent signing certificate. They contain no executable app code, activities, services, receivers, providers, launcher entries, or requested permissions. They do not monitor, transmit, classify, or verify anything.

Android requires a matching signing certificate for ordinary updates. A full uninstall is necessary before a differently signed APK can occupy a package name. System packages that remain on the device after per-user uninstall or disable cannot be replaced this way. The manager does not modify system partitions, disable Android's signature checks, or claim permanent protection from system updates. The maximum signed 32-bit version code is for sideloaded APKs, not the Google Play version-code limit.

## Build

Requires JDK 17 or newer, Android SDK 36, Android build tools, Gradle 8.14.3 and Android Gradle Plugin 8.13.2. Run `powershell -ExecutionPolicy Bypass -File build.ps1 -Online` (omit `-Online` to use cached dependencies). The build outputs signed standalone placeholders and the manager APK to `dist`. It generates and persists a local signing key outside the repository. Back up the key and password securely; the same certificate is needed for future manager updates.

The previous SafetyCore-only release is retained for existing users. Older placeholders signed by another key are not identified as verified Vyperia placeholders.

## Privacy and limitations

No network permission is requested by the manager or the placeholders. Explicit store links open your browser or store. The manager queries only the three named packages and does not run persistent services or automatically remove components. Review the security consequences before choosing any action.
