# Phone TV Remote

Your phone as a remote for Android TV and Google TV. One tap opens an app, one tap searches by voice, and what you type on the phone appears on the TV as you type it.

The whole app is about 90 KB. No ads, no account, no tracking: it talks to your TV over your own Wi-Fi, and to GitHub only to look for a new version.

![The remote, live keyboard, shortcuts and TV setup](docs/screens.png)

**[Download the APK](https://github.com/HimanshuBijalwan/phone-tv-remote/releases/latest)** (Android 8.0 or newer)

## What it does

- **Dial:** swipe to move, tap for OK
- **Channel button:** a list of live channels with logos, by topic and with search. One tap opens the channel on the TV. It needs [JioTV Go](https://github.com/JioTV-Go/jiotv_go_app) on the TV, logged in with your own Jio number, and USB debugging. Paid channels appear once your Jio plan opens them. Tabs at the bottom sort them, the HD tab holds only channels measured at 720 lines or more, and what you open twice moves to Favourites. JioTV Go is a separate, unofficial app
- **HD player (optional):** `TV-Player.apk` from the release goes on the TV: `adb install TV-Player.apk`. The Channel button then plays the HD stream through the TV's own Widevine. Without it the TV's built-in player shows the lighter stream. In this player up and down change the channel, left goes back to the last one, OK opens the channel list with what is on now, and right shows the programme. This works from the TV's own remote too. It does not update itself: install the new APK over the old one.
- **App buttons:** JioTV Go, YouTube, Hotstar, Kodi, Play Store, plus a list of every app on your TV
- **Voice:** say a channel ("Aaj Tak lagao") to open it, or anything else to search YouTube on the TV, in Hindi or English
- **More than one phone:** pair each phone once; they can stay connected together
- **Live keyboard:** letters and backspace go to the TV as you type, and the phone keyboard opens when the TV asks for text
- **Shortcuts:** HDMI, Menu, Recent, Info, Subtitles, number pad, channel up/down
- **Sleep timer:** 30 minutes, 1 hour or 2 hours
- **Speed up:** closes background apps and shows how much memory was freed
- **Ad free:** one tap switches the TV to [AdGuard's public DNS](https://adguard-dns.io) and back. It reduces ads in many apps, but not on YouTube, and usually not in live sport. While it is on, the names of the sites the TV opens are looked up through AdGuard. Needs Android 9 or newer and USB debugging
- **Detox:** shows which promo, store demo and logging apps are still on, then turns them off after you agree. Nothing is uninstalled, and the same button turns everything back on. It does not remove ads inside YouTube or Hotstar. If [TV Detox](https://github.com/Ansub/tv-detox)'s plain home screen is installed on the TV (`adb install tvhome.apk`), Detox also switches to it, except on Google TV. Turning off system apps has some risk: a few TVs got stuck at the logo, so keep a computer with `adb` at hand the first time. New in 2.2 and not tried on a real TV yet. The app list comes from that project (MIT)
- **Updates inside the app:** it looks for a new version when you open it, at most once in 6 hours, and installs it after you agree
- The phone's volume keys control the TV, and a long press on the app icon opens YouTube, the channel list, Kodi or voice search

**Three languages:** English, हिंदी and Hinglish (Hindi in Roman letters). The app asks the first time you open it, and you can switch later under Shortcuts > Language. The typing panel stays in English. To add or fix a translation, edit [`web/words.json`](web/words.json).

## Which TVs work

| TV or box | Works? |
|---|---|
| TCL Android TV, Android 9 | **Tested** |
| Other Android TV and Google TV sets and boxes, for example models from Sony, TCL, Xiaomi, Hisense or Philips, Chromecast with Google TV, Nvidia Shield | Should work, not tested yet |
| Amazon Fire TV | No. It does not include Google's remote service |
| Samsung (Tizen), LG (webOS), Roku, Apple TV | No. They use different systems |

One brand can sell TVs with different systems, so check the model and not only the brand. **Quick check:** on the TV, open Settings > Apps > See all apps > Show system apps. If **Android TV Remote Service** is there with version 5 or newer, the remote should work.

Tried it on another TV? Please [open an issue](https://github.com/HimanshuBijalwan/phone-tv-remote/issues) with the model and what worked, and I will add it here.

## Set it up

1. Put the phone and the TV on the same Wi-Fi.
2. Install the APK and open it. The app looks for TVs by itself; choose yours, or type its IP address.
3. Type the 6 character code shown on the TV.

That is enough for the dial, volume, voice search and keyboard. App buttons and Settings are also tried this way when USB debugging is off. This is new and depends on the TV: some TVs disconnect the remote for a moment when an app opens.

**For the channel list, Ad free, Detox, the sleep timer, Speed up, restart, the list of all apps, and more reliable app buttons**, turn on USB debugging too:

1. On the TV, open Settings > Device Preferences > About and press OK on **Build** 7 times.
2. Go back, open **Developer options** and turn on **USB debugging**.
3. Press an app button on the phone, then choose **Always allow** on the TV.

This part needs the TV to accept debugging on network port 5555. Some newer TVs only offer Wireless debugging on another port, which is not supported yet.

> **Safety:** with USB debugging on, devices on your Wi-Fi can ask the TV for access. Use a Wi-Fi with a password, never allow a request you did not start, and turn debugging off if you stop using these buttons.

## If something does not work

| Problem | Try this |
|---|---|
| The app keeps saying "Looking for the TV" | Check that both are on the same Wi-Fi. A TV with two saved networks can switch by itself: forget the one you do not use |
| Your TV is not in the list | Turn the TV on, tap **Search again**, and try with mobile data off. Guest Wi-Fi often keeps devices apart, so use the main one |
| App buttons do nothing, or the remote disconnects when an app opens | Turn on USB debugging and choose Always allow on the TV |
| The phone keyboard does not open by itself | Some apps, such as YouTube, draw their own keyboard. Tap **Keyboard** in the app |
| The TV's own keyboard is hidden | Close the phone app. The TV hides its keyboard while a phone is connected |

## Ideas for next versions

- [ ] Choose and reorder your own app buttons
- [ ] More than one TV
- [ ] Wake a sleeping TV over the network
- [ ] Touchpad and mouse pointer mode
- [ ] Home screen widget and Quick Settings tile
- [ ] Send a link or video from the phone's Share menu to the TV
- [ ] See the TV screen on the phone
- [ ] Voice search inside other apps, not only YouTube
- [ ] Wireless debugging support for newer TVs

## How it works

- `src/in/tvremote/core`: the TV protocol in plain Java, with no libraries. TLS on port 6467 for pairing and 6466 for control. After pairing, the app remembers the TV's certificate and refuses any other.
- `src/in/tvremote/app`: the Android app around it.
- `web/`: the remote's design, bundled inside the app.

## Build it yourself

You need a JDK (11 or newer), Python 3 and the Android SDK (`build-tools` and one `platform`). There is no Gradle.

```bash
export ANDROID_HOME=/path/to/android/sdk
./test.sh     # checks the protocol code, no TV needed
./build.sh    # writes out/TV-Remote.apk
./tv-player/build.sh    # writes out/TV-Player.apk, the HD player for the TV
```

An APK you build is signed with your own key, so uninstall the released one before installing it.

## Credits

Made by **[Himanshu Bijalwan](https://github.com/HimanshuBijalwan)**. Code under the [MIT license](LICENSE).

- Protocol reference: [androidtvremote2](https://github.com/tronikos/androidtvremote2) (Apache 2.0)
- Icons: [Phosphor](https://phosphoricons.com) (MIT) and [Simple Icons](https://simpleicons.org) (CC0)
- Font: [Barlow](https://github.com/jpt/barlow) (SIL Open Font License 1.1)

YouTube, Google Play, Jio, JioTV, Hotstar, Kodi and the TV brands belong to their owners. This project is not connected to or endorsed by any of them.
