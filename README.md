<div align="center">

<img src="docs/logo.png" alt="OpenMusic logo" width="200">

# OpenMusic

**Free, ad-free music for Android. Search, queue, play in the background.**

<a href="https://github.com/developerpanditji/openmusic/releases/latest/download/OpenMusic.apk"><img src="docs/download.svg" alt="Download OpenMusic.apk" width="320"></a>

<sub>Android 8.0+ · about 20 MB · updates install over the old version and keep your liked songs</sub>

<a href="https://github.com/developerpanditji/openmusic/releases/latest"><img src="https://img.shields.io/github/v/release/developerpanditji/openmusic?style=for-the-badge&labelColor=0d1117" alt="Latest release"></a>
<a href="https://github.com/developerpanditji/openmusic/releases"><img src="https://img.shields.io/github/downloads/developerpanditji/openmusic/total?style=for-the-badge&labelColor=0d1117" alt="Downloads"></a>
<a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge&labelColor=0d1117" alt="GPL-3.0"></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0d1117" alt="Android 8.0+">
<img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=0d1117" alt="Kotlin and Jetpack Compose">

</div>

---

## Features

| | |
|---|---|
| 🔎 **Search** | Songs from YouTube Music, "Load more", and your recent searches |
| ▶️ **Play** | Tap a song and the rest of the list becomes the queue |
| 🎚 **Queue** | Drag to reorder, play next, add to queue |
| 🌙 **Background play** | Notification and lock screen controls, keeps playing with the screen off |
| ⏲ **Sleep timer** | Stops the music after the time you pick, even if the app is closed |
| ❤️ **Liked songs and history** | Stored only on your phone, nothing is uploaded |
| 🏠 **Home** | Mood buttons, your most played songs and artists, recent plays, and a flowing row of mantras |
| 🎨 **Two looks** | Lilac (light) and Ember (dark), following your phone or chosen in Settings |
| 🔁 **Retry** | A clear message and a Retry button when a song can't load |
| 🚫 **No ads, no account, no tracking** | |

## Install

1. On your phone, tap the **Download** button above (or open the [Releases page](https://github.com/developerpanditji/openmusic/releases/latest)).
2. Open the downloaded `OpenMusic.apk`. Android will ask once to allow installing from your browser; allow it.
3. Open **OpenMusic** and search for a song.

> The repository is private, so the download only works while you are signed in to GitHub
> with an account that has been given access.

**Not affiliated with, endorsed by, or connected to YouTube or Google.** It plays songs using
[NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor) and is meant for personal
use and sharing with friends, not for an app store.

---

# For developers

## Build in Android Studio

1. Open Android Studio, choose **Open**, and pick this folder.
2. Wait for the Gradle sync to finish. Missing SDK parts are downloaded automatically.
3. In **Settings > Build, Execution, Deployment > Build Tools > Gradle**, set **Gradle JDK**
   to a Java 21 JDK (the one bundled with Android Studio works if it is version 21).
4. On your phone, turn on **Developer options > USB debugging** and plug it in.
5. Press the green **Run** button.

## Build from PowerShell

Point `JAVA_HOME` at a Java 21 JDK (adjust the path to yours):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```

```powershell
.\gradlew.bat assembleDebug
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`.

To install it on a connected phone:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

## Build on GitHub Actions

1. Create a GitHub repository (private is recommended, see below) and push **this folder**
   as the root of the repository.
2. Open the **Actions** tab. The **Build APK** workflow runs on every push, and you can
   also start it with **Run workflow**.
3. Open the finished run and download the **app-debug.apk** artifact (it arrives as a zip).

### Publishing a release (direct APK download)

Raise `versionCode` and `versionName` in `app/build.gradle.kts`, commit and push, then:

```powershell
git tag v1.1
git push origin v1.1
```

The workflow builds the app and creates a **Release** with `OpenMusic.apk` attached.
Find it under the repository's **Releases** page, tap `OpenMusic.apk` and install it.

## Sharing with friends and sending updates

Send them the APK. Their phone will ask to allow installing from that source.

Updates install over the old version, keeping liked songs, because every build is signed
with the same key in `keystore/debug.keystore`. Increase `versionCode` in
`app/build.gradle.kts` for each new release.

That key's password is public (`android`). Anyone who has the file could sign an APK that
installs over yours, so keep the repository private and only install APKs from people you
trust. Don't delete or replace the file, or updates will stop installing.

Because the app uses GPL-3.0 code, give your friends the source code too if they ask.

## When songs stop playing

YouTube changes often. Usually the fix is a newer NewPipe Extractor: change the version
in `app/build.gradle.kts` to the
[latest release](https://github.com/TeamNewPipe/NewPipeExtractor/releases) and rebuild.
If you still get "YouTube refused to send this song" (HTTP 403), compare
`extractor/StreamRequest.kt` with NewPipe's `YoutubeHttpDataSource.java`.

To read the app's error log from a connected phone:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" logcat -s OpenBeat:*
```

To test search and audio download against the real YouTube from your computer:

```powershell
$env:OPENBEAT_LIVE = "1"
```

```powershell
.\gradlew.bat testDebugUnitTest --rerun
```

## Build error: "Unable to establish loopback connection"

On some Windows PCs, Java can't create its local socket in the temp folder. Give it
another folder, then build again in the same PowerShell window:

```powershell
$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=C:\Users\Public"
```

If Android Studio shows the same error, add `JAVA_TOOL_OPTIONS` with that value under
Windows **Edit environment variables for your account**, then restart Android Studio.

## Code map

All code is in `app/src/main/java/com/openbeat/app/`.

| Folder / file | What it does |
|---|---|
| `OpenBeatApp.kt` | Starts NewPipe Extractor |
| `extractor/` | Search, finding audio URLs, and the request tweaks YouTube needs |
| `playback/` | The background player service |
| `data/` | The `Song` type and everything saved on the phone |
| `ui/` | The screens |
| `ui/theme/` | The Lilac and Ember colours and the font |

To rename the app, change `app_name` in `app/src/main/res/values/strings.xml`. Leave
`applicationId` alone once friends have installed it, or it counts as a different app.

## License

[GPL-3.0](LICENSE), as required by NewPipe Extractor.

The Manrope font is under the [SIL Open Font License](licenses/Manrope-OFL.txt).
