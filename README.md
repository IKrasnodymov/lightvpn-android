# LightVPN for Android

The Android side of [LightVPN](https://github.com/IKrasnodymov/lightvpn): an always-on VPN on the
[mihomo](https://github.com/MetaCubeX/mihomo) core. It is a fork of
[Clash Meta for Android](https://github.com/MetaCubeX/ClashMetaForAndroid) (GPL-3.0), whose original README is in
[README.upstream.md](README.upstream.md).

## Home screen in 2.11.39

The service indicator reports whether the VPN service is running. Check the selected node and its latency separately. Tap **Block traffic without VPN** to review Android system protection. App inclusion and exclusion modes keep separate lists.

Use **Site rules** for LightVPN profiles in rule mode. Enter one domain per line. `example.com` goes direct and exposes your real IP. `*.example.com` includes the domain and its subdomains. `vpn:secure.example.com` forces VPN for this domain and its subdomains before country rules. Apps excluded by Android bypass the VPN entirely, so site rules cannot affect them.

The app checks GitHub Releases daily. **Check for updates** starts a manual check.

## Other features

- **Setup from the Mac by QR code.** On the Mac, LightVPN's menu → **Connect Android…** shows a code. Scan it
  with the phone's camera: LightVPN opens with the profile (the same providers, country ladder, exclusions and split
  routing as the Mac), tap Save. The first profile becomes the active one. The link is `lightvpn://install-config?url=…`
  and works only on the local network while the Mac's window is open.
- **Russian sites and IPs.** The main screen follows the imported LightVPN profile by default.
  Choose **Direct** to route Russian sites and IP ranges from an older LightVPN profile through
  your normal connection. Those sites will see your real IP. The app applies the change in rule mode
  and reloads a running profile without changing the saved subscription. It matches .ru, .su and .рф
  plus MetaCubeX's category-ru and geoip/ru lists, refreshed every six hours. Choose **Disable Russian
  bypass rules** to remove these rules while keeping explicit exceptions and app exclusions.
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

For an installed NDK 27, add `-Plightvpn.ndkVersion=27.0.12077973` to the Gradle command.

The APK lands in `app/build/outputs/apk/meta/release/`. The build is arm64 only (every current phone). Use the
release build: the debug one compiles the core with sing's `debug` tag, which panics on a leaked buffer instead of
releasing it.

Install it with `adb install`, or open the APK on the phone (allow installing from that source once). Updates must be
signed with the same key.

## License

GPL-3.0, as Clash Meta for Android. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
