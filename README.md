# Kevin TV Home (custom Android TV launcher)

Dark glass dashboard: sidebar, search, weather, clock, Recently / News / Music cards, Your Apps row, All Apps.

## Build the APK (no Android Studio needed)
1. Create a free GitHub repo, upload everything in this folder (keep the `.github` folder).
2. Open the repo's **Actions** tab, wait for "Build APK" to go green (about 3-5 min).
3. Open the run, download the **KevinTVHome-apk** artifact, unzip to get `app-debug.apk`.

(Or open the folder in Android Studio and run Build > Build APK.)

## Install on the TV (PowerShell, in platform-tools)
    .\adb.exe connect 192.168.0.27:5555
    .\adb.exe -s 192.168.0.27:5555 install -r app-debug.apk

## Make it the Home screen
    .\adb.exe -s 192.168.0.27:5555 shell cmd package set-home-activity com.kevin.tvhome/.MainActivity

## Undo (back to the stock Home)
    .\adb.exe -s 192.168.0.27:5555 shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity

## Music card
Select the Music card once and enable "TV Home now playing" under Notification access.

## Customise
Edit `Config.kt` (name, city, coordinates, news feed, app list).
