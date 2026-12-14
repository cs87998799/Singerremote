# Singer Remote

Android phone-side remote controller project for Singer Android TV R4 (Android TV 14).

## Current starter features
- Jetpack Compose interface with Remote, Mouse, Keyboard and Apps sections.
- Network service discovery for Android TV Remote v2 (_androidtvremote2._tcp).
- TV endpoint selection.

## Important: current implementation status
This is an early starter scaffold, **not a working remote APK yet**. Secure Android TV Remote v2 pairing, TLS/protobuf messages, key transmission, keyboard input, touchpad pointer events, and installed-app browsing/launch are not implemented yet. The interface marks these actions as pending.

Mouse-pointer support may require a separate TV-side helper/accessibility component; it is not guaranteed by the standard Android TV Remote v2 protocol.

## Build
A GitHub Actions workflow builds a debug APK when code is pushed or manually triggered. Open the repository's **Actions** tab, select **Build Android APK**, and download the `SingerRemote-debug-apk` artifact after a successful run.

## Development plan
1. Verify TV discovery on the same Wi-Fi network.
2. Implement user-approved Android TV Remote v2 pairing and secure session.
3. Implement remote key events and connection lifecycle.
4. Implement text input.
5. Investigate safe, permission-based touchpad support.
6. Implement installed-app listing and launch where supported.

## Security
Pairing must be approved on the TV. Private keys should be stored using Android Keystore. Never commit pairing secrets, TV certificates, or ADB credentials.
