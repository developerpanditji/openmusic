# OpenMusic

<p align="center"><img src="docs/logo.png" alt="OpenMusic logo" width="320"></p>

A small, free, ad-free Android music player for personal use. It searches YouTube Music
and plays songs using [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor).

**OpenMusic is not affiliated with, endorsed by, or connected to YouTube or Google.**
It is meant to be shared as an APK with friends, not published to an app store.

## What it does

- Home with mood buttons, shortcuts to your most played songs and artists, and recent plays
- Search for songs, with "Load more" and your recent searches
- Tap a song to play it; the rest of the list becomes the queue
- Song menu: play next, add to queue, like, more by this artist
- Player with a queue you can reorder, a sleep timer and sharing
- Keeps playing in the background, with notification and lock screen controls
- Light (Lilac) and dark (Ember) looks that follow your phone, or pick one in Settings
- Liked songs and history, stored only on your phone
- Shows a message and a Retry button when a song can't be loaded

Needs Android 8.0 or newer.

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

The workflow builds the app and creates a **Release** with `OpenMusic-v1.1.apk` attached.
Find it under the repository's **Releases** page, tap the `.apk` and install it.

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
