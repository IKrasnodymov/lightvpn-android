# LightVPN for Android

The Android side of [LightVPN](https://github.com/IKrasnodymov/lightvpn): an always-on VPN on the
[mihomo](https://github.com/MetaCubeX/mihomo) core. It is a fork of
[Clash Meta for Android](https://github.com/MetaCubeX/ClashMetaForAndroid) (GPL-3.0), whose original README is in
[README.upstream.md](README.upstream.md).

What it adds to Clash Meta for Android:

- **Setup from the Mac by QR code.** On the Mac, LightVPN's menu → **Set up Android (QR code)…** shows a code. Scan it
  with the phone's camera: LightVPN opens with the profile (the same providers, country ladder, exclusions and split
  routing as the Mac), tap Save. The first profile becomes the active one. The link is `lightvpn://install-config?url=…`
  and works only on the local network while the Mac's window is open.
- **Sticky primary.** As the Mac's guard does: unless you pick a server group yourself, the traffic stays on the
  primary provider's first rung. It moves to the backups (`Auto`) only after 3 failed checks in a row (about 45 s),
  and comes back after 3 good ones. A single refused connection does not throw you into another country. Checks run
  every 15 s while the screen is on, through the core itself (`Clash.urlTest`).
- **Apps outside the VPN.** A card on the main screen opens the list of installed apps. A ticked app goes around
  the VPN entirely, as if there were no VPN: Android itself routes it (`addDisallowedApplication`). The menu's
  **Add Russian apps** ticks the installed banks, government services, marketplaces, taxis and carriers from
  [HomeApps.kt](app/src/main/java/com/github/kr328/clash/HomeApps.kt). Saving the list reconnects the VPN for a second.
- Its own name, icon and package (`com.lightvpn.android`), so it installs next to Clash Meta for Android.

Android's own kill switch: Settings → Network → VPN → LightVPN → **Always-on VPN** and **Block connections without
VPN**.

## Build

Needs the Android SDK with NDK 29.0.14206865 and CMake, Go, and a JDK 21 (Android Studio's own works).

```sh
git submodule update --init --depth 1
cat > local.properties <<EOF
sdk.dir=$HOME/Library/Android/sdk
custom.application.id=com.lightvpn.android
remove.suffix=true
EOF
# signing.properties: keystore.path, keystore.password, key.alias, key.password (keep the keystore out of the repo)
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew app:assembleMetaRelease
```

The APK lands in `app/build/outputs/apk/meta/release/`. The build is arm64 only (every current phone). Use the
release build: the debug one compiles the core with sing's `debug` tag, which panics on a leaked buffer instead of
releasing it.

Install it with `adb install`, or open the APK on the phone (allow installing from that source once). Updates must be
signed with the same key.

## License

GPL-3.0, as Clash Meta for Android. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
