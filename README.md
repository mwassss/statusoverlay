# Status Overlay

A native Android app that displays a draggable status pill over other apps with live cellular signal bars, Wi-Fi or 4G, and a battery gauge. The battery percentage appears inside the outline; while charging, its colored fill animates and a single lightning bolt appears.

The app requires **Draw over other apps** and **Phone** permissions to display the overlay and read live cellular signal strength. It also requests notification permission on Android 13 and newer because the overlay runs as a foreground service.

## Package

`com.ios.statusoverlay`

## Build

Open this directory in Android Studio, then run the `app` configuration. An Android SDK with API 35 and JDK 17 or newer is required.
