# Android SafetyCore Placeholder

This repository contains a blank placeholder APK for Google's **Android System SafetyCore** package:

`com.google.android.safetycore`

## Links

- **Original Google SafetyCore on Google Play:** https://play.google.com/store/apps/details?id=com.google.android.safetycore
- **Download the placeholder APK:** https://github.com/ltseverydayyou/android-safetycore-placeholder/releases/download/safetycore-placeholder-v2147483647/SafetyCore-Placeholder-v2147483647.apk

## What is SafetyCore?

SafetyCore is a Google system service that is automatically delivered to supported Android devices. Google uses it as the on-device component behind features such as Sensitive Content Warnings in Google Messages.

It can process images that another supported app sends to SafetyCore for classification. That processing happens on the device. It does **not** mean SafetyCore is constantly scanning every photo in your gallery by itself.

Some people simply do not want this component installed on their phone, especially when it was added automatically. This placeholder is for those users.

## What does this placeholder do?

Nothing.

It uses the same package name as SafetyCore, but contains no useful app code, no launcher activity, no services, no receivers, no providers, and requests no permissions.

Its purpose is only to occupy the package name after the real SafetyCore package has been removed.

The placeholder uses:

- Package: `com.google.android.safetycore`
- Version code: `2147483647`
- A different signing certificate from Google's APK

Android normally requires an update to use the same signing certificate as the package already installed. Because this placeholder is signed differently, Google's SafetyCore APK cannot normally replace it as an in-place update.

The placeholder also uses the maximum normal Android version code, `2147483647`, so ordinary lower-version packages are not treated as newer versions.

## Installation

### 1. Remove the original SafetyCore

First check whether **Android System SafetyCore** is installed on your phone.

You can open its Google Play page here:

https://play.google.com/store/apps/details?id=com.google.android.safetycore

Uninstall it completely before installing the placeholder.

If your phone only lets you disable it, remove updates, or uninstall it for the current user, the original Google-signed package may still exist on the device. Android will then reject this placeholder because the signatures do not match.

If you use ADB and your device allows a full uninstall, the package name is:

```sh
adb uninstall com.google.android.safetycore
```

A full uninstall is required for a differently signed APK to take its place. Some devices may require root or other system-level access to fully remove the original package.

### 2. Install the placeholder

Download it here:

**[SafetyCore-Placeholder-v2147483647.apk](https://github.com/ltseverydayyou/android-safetycore-placeholder/releases/download/safetycore-placeholder-v2147483647/SafetyCore-Placeholder-v2147483647.apk)**

Then install the APK normally, or with ADB:

```sh
adb install SafetyCore-Placeholder-v2147483647.apk
```

### 3. Verify it

You can check the installed package with:

```sh
adb shell dumpsys package com.google.android.safetycore
```

The installed version code should show:

```text
2147483647
```

## Important

This is not a modified copy of Google's SafetyCore. It is an empty replacement package using the same Android package name.

Removing SafetyCore can disable features that depend on it, including supported sensitive-content detection features.

Android, Google Play, device manufacturers, system updates, rooted configurations, and custom ROMs can all behave differently. This placeholder is not a guarantee that SafetyCore can never return under every possible device configuration.
