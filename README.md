# DeskTalkie Droid

A SIP softphone for Android built with Kotlin and Jetpack Compose, powered by
the [liblinphone](https://www.linphone.org/en/liblinphone-voip-sdk/) SDK.

DeskTalkie Droid registers to your own SIP server (PBX) and makes voice calls
over UDP or TCP. It is a conventional softphone — no proprietary or
push-to-talk logic.

## Features

- SIP account registration over UDP or TCP
- Two-way voice calling
- In-call controls: mute, speaker, hold, keypad (DTMF), and hang up
- Foreground service keeps calls active when the app is in the background
- Password stored encrypted at rest
- Audio codecs constrained to G.711 (PCMU/PCMA) plus DTMF for maximum PBX
  compatibility

## Requirements

- Android 7.0 (API 24) or later
- A SIP server / PBX reachable from the device (e.g. a LAN PBX)
- Microphone permission (required for calls)

## Tech stack

- Kotlin + Jetpack Compose (Material 3)
- Android Navigation Compose
- [linphone-sdk-android](https://linphone.org) `5.5.49` (no-video variant)

## Configuration

Open the app's settings screen and enter your SIP account details:

| Field | Description |
| --- | --- |
| Server host | SIP server / PBX address (e.g. `192.168.1.100`) |
| Server port | SIP server port (default `5060`) |
| Local port | Local SIP port (default `5060`) |
| Transport | `UDP` or `TCP` |
| Username | Extension / SIP username (e.g. `1001`) |
| Password | SIP password (stored encrypted) |
| Display name | Shown during calls (default `DeskTalkie`) |

## Building

1. Clone this repository.
2. Open it in Android Studio (JDK 17 recommended).
3. Let Gradle sync and download dependencies (the liblinphone SDK is pulled
   automatically from Maven).
4. Set your SIP account in the app settings and run.

## Permissions

The app requests access to the microphone, network, Bluetooth (for audio
routing), notifications, and a foreground service of type `microphone` so
calls can continue in the background.

## License

DeskTalkie Droid is licensed under the **GNU AGPLv3** — see
[LICENSE](LICENSE). The liblinphone SDK it links to is also distributed under
AGPLv3. See [NOTICE](NOTICE) for third-party attributions.

## Disclaimer

This software is provided "as is" without warranty of any kind. It is a
general-purpose softphone and is **not** a replacement for emergency calling
services (e.g. 911/112). See [EULA.txt](EULA.txt) for the full end-user terms.

## Contact

Report issues or questions via
[GitHub Issues](https://github.com/sonny-supilanas/DeskTalkie-Droid/issues).