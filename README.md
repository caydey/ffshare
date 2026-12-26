# <img src="fastlane/metadata/android/en-US/images/icon.png" height="32"> FFShare

[<img src="https://f-droid.org/badge/get-it-on.png"
      alt="Get it on F-Droid"
      height="80">](https://f-droid.org/app/com.caydey.ffshare)
[<img src="https://github.com/user-attachments/assets/713d71c5-3dec-4ec4-a3f2-8d28d025a9c6"
      alt='Get it on Obtainium'
      height="80">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.caydey.ffshare%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fcaydey%2Fffshare%22%2C%22author%22%3A%22caydey%22%2C%22name%22%3A%22FFShare%22%2C%22preferredApkIndex%22%3A1%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22filterReleaseNotesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22verifyLatestTag%5C%22%3Afalse%2C%5C%22dontSortReleasesList%5C%22%3Afalse%2C%5C%22useLatestAssetDateAsReleaseDate%5C%22%3Afalse%2C%5C%22releaseTitleAsVersion%5C%22%3Afalse%2C%5C%22trackOnly%5C%22%3Afalse%2C%5C%22versionExtractionRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22matchGroupToUse%5C%22%3A%5C%22%5C%22%2C%5C%22versionDetection%5C%22%3Atrue%2C%5C%22releaseDateAsVersion%5C%22%3Afalse%2C%5C%22useVersionCodeAsOSVersion%5C%22%3Afalse%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22invertAPKFilter%5C%22%3Afalse%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%2C%5C%22appName%5C%22%3A%5C%22%5C%22%2C%5C%22shizukuPretendToBeGooglePlay%5C%22%3Afalse%2C%5C%22allowInsecure%5C%22%3Afalse%2C%5C%22exemptFromBackgroundUpdates%5C%22%3Afalse%2C%5C%22skipUpdateNotifications%5C%22%3Afalse%2C%5C%22about%5C%22%3A%5C%22%5C%22%2C%5C%22refreshBeforeDownload%5C%22%3Afalse%7D%22%2C%22overrideSource%22%3A%22GitHub%22%7D)

[![GitHub release (latest by date)](https://img.shields.io/github/v/release/caydey/FFShare)](https://github.com/caydey/ffshare/releases/latest)
[![GitHub all releases](https://img.shields.io/github/downloads/caydey/ffshare/total)](https://github.com/caydey/ffshare/releases/latest)
[![GitHub license](https://img.shields.io/github/license/caydey/ffshare)](https://github.com/caydey/ffshare/blob/master/LICENSE)

An android app to compress image, video and audio files through ffmpeg before sharing them

## Images

<p align="left">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="270">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="270">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="270">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="270">
</p>

## Building

FFShare Plus uses the application ID `com.caydey.ffshare.plus`. After compression, select **Save locally** to choose a folder or **Share** to open the Android share sheet.

Use JDK 17, Android SDK platform 34 and build tools 36.0.0. Set ANDROID_HOME to your SDK directory. From the project root run

```sh
python3 prepare_ffmpeg.py
./gradlew assembleDebug
```

On Windows use `py prepare_ffmpeg.py` and `gradlew.bat assembleDebug`. The universal ARM APK is in `app/build/outputs/apk/debug/app-universal-debug.apk`.

The preparation script needs Git and Python 3. It pairs the [FFmpegKitNext v8.1.1 source](https://github.com/arthenica/ffmpeg-kit-next/tree/v8.1.1) with the ARM native libraries from the [official FFShare 2.0.0 release](https://github.com/caydey/ffshare/releases/tag/u2.0.0). It verifies the commit and APK checksum. Generated dependencies stay in the ignored app/libs directory. Skip preparation when using the bundled project ZIP with these files already present.

Alternatively, build the original AAR with `mkdir -p app/libs && ./build_ffmpegkit.sh` in the upstream Nix environment. Gradle prefers the AAR when present. Release signing uses the existing FFSHARE_RELEASE_* Gradle properties. Debug signing uses your local key. Android requires the same signing key for in-place updates.

## Used Libraries

- [FFmpegKitNext](https://github.com/arthenica/ffmpeg-kit-next)
- [Timber](https://github.com/JakeWharton/timber)
