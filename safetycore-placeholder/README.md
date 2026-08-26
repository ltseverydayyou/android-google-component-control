# SafetyCore Placeholder

A deliberately inert Android APK using package ID `com.google.android.safetycore`.

It contains no executable code, launcher activity, services, receivers, providers, or requested permissions. The manifest explicitly sets `android:hasCode="false"`.

## Version

- Package: `com.google.android.safetycore`
- versionCode: `2147483647`
- versionName: `2147483647-placeholder`

## Important signing limitation

Android requires APKs sharing a package name to use the same signing identity for in-place updates. This placeholder is not signed with Google's private signing key, so it cannot update/replace an already-installed Google-signed SafetyCore package. Likewise, a differently signed APK cannot update this placeholder in place.

The GitHub Actions workflow creates a signing key for the release build, signs the inert APK, verifies its package/version, and publishes it as a GitHub Release asset.
