# Portable CleanYourTV build

This branch is an experimental downstream build. The upstream launcher supports
Android 8.0 (API 26) and later. The downstream profile adds opt-in wallpaper
controls and an optional Android 7 build. It uses the regular launcher
application ID unless the build's existing `launcherApplicationId` property
selects a distinct one.

## Build from source

Use JDK 17 and Android SDK Platform 34 with Build Tools 34.0.0. From
`launcher/` run one of the following. On Windows, use `gradlew.bat`.

```sh
./gradlew -PportableTv=true -PpreviewOnly=true testReleaseUnitTest lintRelease assembleRelease
./gradlew -PlegacyNougat=true -PpreviewOnly=true testReleaseUnitTest lintRelease assembleRelease
```

The first command targets API 26 and newer. The second additionally supports
API 24 and 25 through core-library desugaring and guarded platform calls.
Both profiles are Java builds without native libraries. `previewOnly` keeps
the Leanback app entry and excludes the standard Home action from the Home
filter. Use a distinct application ID for a side-by-side preview when the
standard package is already installed. Only build without `previewOnly` after
verifying the remote and recovery path on the device.

## Use the portable options

- **Launcher settings → Personalization** shows solid colors, native gradients
  and a personal image. Import with Android's document picker or a readable
  local volume on versions where the legacy storage permission is available.
  The local browser requests read access only when selected. The user provides
  the image and keeps their original file.
- Images are copied privately as WebP within 1920 × 1080 without changing the
  aspect ratio. Preview and Home load different resolutions. A single 1080p
  ARGB8888 buffer costs up to 7.9 MiB before any renderer allocation.
- The dock uses a native alpha gradient, with immediate preview in settings.
- **Preferred store shortcut** lists launchable apps, with market-intent
  handlers first. Some factory stores have a regular activity only and remain
  selectable. The existing Home layout is the default. Explicitly selecting
  another store reuses the Google Play shortcut's position where it is
  present. All installed launchable stores remain eligible for the library.
- App artwork comes from the installed application. The launcher preserves
  suitable banners and only looks for excess matte around fallback icons.
- A TV / Coaxial row is offered when the CVTE native TV activity resolves.
  It uses the OEM intent and retains the factory source menu. HDMI still uses
  the existing framework inventory. The profile includes no panel-specific
  numerical source mappings.

## Verification and recovery

The code originates from tests on one Sankey CLED40SID3, Android 7.0, MediaTek
MT5863, 32-bit ARM and approximately 1 GB of RAM. The portable profile is a
separate build. See its review report for build results. D-pad navigation,
storage providers, configuration persistence and tuner behavior need testing
on each relevant firmware.

Follow [the general restore workflow](restore.md). Record the factory Home
component, keep the factory launcher enabled, and start with a side-by-side
preview. Avoid assuming that a CVTE input number transfers across boards.
