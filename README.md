# Android SafetyCore Placeholder

This repository exists for one simple reason: some Android users do not want **Android System SafetyCore** installed on their device, but Google distributes it as a system service on supported Android devices.

SafetyCore uses the package name `com.google.android.safetycore`. Google describes it as on-device infrastructure that apps can use to classify unwanted or sensitive content. Google Messages currently uses it for Sensitive Content Warnings, including detecting images that may contain nudity.

Google says SafetyCore does **not** independently scan your entire photo gallery and does not send classified images or classification results to Google. Classification runs when an app that supports SafetyCore specifically asks it to classify content. The reason for this placeholder is simply user choice: if you do not want the SafetyCore component installed or available on your phone at all, this gives Android an inert package in its place.

## What this APK is

The release APK is a deliberately empty placeholder for:

`com.google.android.safetycore`

It has:

- no executable app code
- no launcher activity
- no services
- no receivers
- no providers
- no requested permissions
- `android:hasCode="false"`

It does not try to imitate SafetyCore. It only occupies the same Android package name.

## Why the placeholder is hard to replace

The placeholder uses:

- package: `com.google.android.safetycore`
- versionCode: `2147483647`
- versionName: `2147483647-placeholder`
- a signing certificate that is different from Google's SafetyCore certificate

Android normally only accepts an in-place app update when the package name matches **and** the signing certificate is compatible with the certificate already installed. Because this placeholder is not Google-signed, a normal Google-signed SafetyCore APK cannot simply update over it. The extremely high version code also prevents ordinary lower-version updates from being treated as a newer version.

The signature mismatch is the main protection. The high version code is an additional barrier.

This is not a guarantee against a rooted device, an OEM/system update, or software with enough privilege to explicitly remove the placeholder first.

## Install guide

### 1. Remove the original SafetyCore

If your phone lets you uninstall it normally:

1. Open **Settings**.
2. Open **Apps**.
3. Enable **Show system apps** if your phone hides them.
4. Find **Android System SafetyCore**.
5. Uninstall it.

The original Google-signed package must be fully removed before Android will accept this differently signed placeholder.

### 2. If Android says the package still exists

If installing the placeholder gives an error such as **App not installed as package conflicts with an existing package** or `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the original SafetyCore package is still registered on the device.

With ADB connected, check for it:

#### Linux / macOS

```bash
adb shell pm list packages -u | grep safetycore
```

#### Windows

```bat
adb shell pm list packages -u | findstr safetycore
```

Then try a full uninstall:

```bash
adb uninstall com.google.android.safetycore
```

For this use case, avoid relying only on `pm uninstall --user 0`. That can remove an app only from the primary Android user while leaving the package registered elsewhere, which can still cause the signature-conflict error.

If SafetyCore is built into your device as a protected/system package and Android refuses to remove its package record completely, the placeholder may not be installable without stronger system access. Do not assume a successful `--user 0` removal means the Google-signed package is fully gone.

### 3. Download the placeholder

Open this repository's **Releases** page and download:

`SafetyCore-Placeholder-v2147483647.apk`

### 4. Install it

You can tap the APK on the phone and install it normally, or use ADB:

```bash
adb install SafetyCore-Placeholder-v2147483647.apk
```

Once installed, Android should have `com.google.android.safetycore` occupied by the inert placeholder instead of the original SafetyCore package.

## What you lose by doing this

Anything that depends on the real SafetyCore service may stop working. The main public example is **Sensitive Content Warnings in Google Messages**.

If you use those features, keep the real SafetyCore installed instead.

## Why people noticed SafetyCore in the first place

Google distributes SafetyCore as a Google system service for Android 9 and newer devices. That means it can appear through Google system-service updates rather than because the user went to the Play Store and deliberately installed it as a normal app. That rollout is the main reason some users were uncomfortable with it and wanted a way to keep it off their own devices.

The important distinction is that installing the classification infrastructure is not the same thing as continuously scanning every image on the phone. Google's documentation says SafetyCore is active when an integrating app specifically requests classification, and Google Messages says images are classified for its Sensitive Content Warnings feature when that feature is in use.

## Official references

- Google: Understanding Android System SafetyCore  
  https://support.google.com/product-documentation/answer/16001929
- Google Messages: Sensitive Content Warnings  
  https://support.google.com/messages/answer/15724426
- Android Developers: How app updates work  
  https://developer.android.com/google/play/app-updates
