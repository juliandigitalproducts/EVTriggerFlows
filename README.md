# EV Trigger Flows

<img width="120" alt="EVTF-Logo" src="docs/evtf-logo.png" />

**Your phone and watch as a fast remote and automation hub for your vehicle.**
One tap — or one automation — triggers exactly the action you want: from a home‑screen widget, a
shortcut, a Samsung routine, an NFC tag or your Wear OS watch.

For everyone who wants to control their car quickly and automate it, **without a Tesla account in
EV Trigger Flows, without the Fleet API and without any cloud connection**.

> **Not affiliated with Tesla, Inc.** "Tesla" is a trademark of Tesla, Inc.
> Use at your own risk. See [Legal](#legal).
>
> **Commercial use requires prior written permission** from the author — see [Legal](#legal).

## Screenshots

**Neon — dark mode**

<img width="1832" alt="EV Trigger Flows neon design in dark mode: favourites, vehicle with multi-tiles, seat heating and charging tiles, full-screen car, design settings" src="docs/screenshots/evtf-dark.png" />

**Neon — light mode**

<img width="1832" alt="EV Trigger Flows neon design in light mode: favourites, vehicle with multi-tiles, seat heating and charging tiles, full-screen car, design settings" src="docs/screenshots/evtf-light.png" />

**Material — dark mode**

<img width="1832" alt="EV Trigger Flows Material design in dark mode: favourites, painted car, multi-tiles, full-screen car with animation, settings" src="docs/screenshots/evtf-material-dark.png" />

**Material — light mode**

<img width="1832" alt="EV Trigger Flows Material design in light mode: favourites, painted car, multi-tiles, full-screen car with animation, settings" src="docs/screenshots/evtf-material-light.png" />

**Tablet — car on the left, tiles on the right**

<img width="1832" alt="EV Trigger Flows on a tablet in landscape: the car on the left, the multi-tiles on the right, dark and light" src="docs/screenshots/evtf-tablet.png" />

**Wear OS**

<img width="1832" alt="EV Trigger Flows on Wear OS: tile grid on round and square watches, action list" src="docs/screenshots/evtf-wear.png" />

## What it does

### Two feature sets, one app

- **Basic features — routing & app links:** open the Tesla app (or try to jump to Charging, Climate,
  Controls, Location), navigate *Home*, *Work* or any address with Google Maps, Waze or the system
  handler, share a destination. Section deep links are not officially supported by Tesla — if none
  works, the app simply opens on its main screen.
- **BLE features — direct control over Bluetooth:** talks directly to the car over Bluetooth Low Energy
  using Tesla's publicly documented vehicle‑command protocol, verified byte‑for‑byte against Tesla's
  published test vectors. Lock/unlock, doors, trunk/frunk, windows, climate, seat heaters and
  ventilated seats, charging, media and volume, sentry, honk, flash, wake, remote drive.
  **Off by default** — enable under *Settings → Behavior, status, Bluetooth & NFC → Direct BLE control*,
  then add your vehicle (VIN) and pair the phone once with your key card. The phone's key stays in the
  Android Keystore. Some functions are vehicle‑specific.

No cloud polling — which is also gentle on the car's battery.

### Live status

Battery, range, temperatures, lock state, charging (kW, time to full, limit, amps), seat heaters,
doors, windows, charge port, volume and current title — on the tiles, the status widget and the watch.
While charging, the values keep counting between two reads. Choose when to read: **Battery saver**
(only when you pull down), **Smart** or a fixed **Interval**. **Automatic reads never wake the car.**

### Demo mode

*Settings → Demo mode* shows a made‑up, connected Model Y so you can try everything without a car.
Nothing is sent over Bluetooth.

### Design, tabs & tiles

- Two designs, each light and dark: **Neon** (glowing lines, neon car) and **Material** (calm
  Material 3 surfaces and a painted car close to the real one).
- Tabs **Favorites**, **Vehicle**, **Settings**. Every tile can be moved, removed or added to the
  favourites (long‑press for edit mode).
- **Multi‑tiles** group related actions (seats, climate, charging, doors …) and show the car's state;
  sliders send one command when you let go. 2–6 tiles per row or Auto; tablets show the car on the left.

### Vehicle view

Your car inside a **battery ring** with the charge‑limit tick and a charging animation. Six body styles
(Model 3, Model Y, Model S, Model X, Cybertruck, Roadster), a colour per vehicle, a slowly turning **3D car**
(or a calm 2D side view) with a full‑screen view — turn, pinch to zoom and tap glowing spots to run
actions. Every action plays its own animation.

### Unlock when walking up

Optionally unlocks the car once when you walk up to it with the phone, based on the car's Bluetooth
signal and a distance you set (about 2–20 m). With the phone locked, it asks with a notification first,
unless you allow it while locked.

### Security first

EV Trigger Flows can open your car, so every request is checked by one policy before it runs. Every
action has its **own token**, so a shortcut, widget, routine or NFC tag can only run the action it was
made for. Critical actions (unlock, trunk, frunk, charge port, vent windows, sentry off) ask for
confirmation unless you explicitly allow them; apps without a token can never run them. There is no
web‑link entry point, and automations only run while EV Trigger Flows is **active**.

### Automation

- **Samsung Routines (recommended):** routines start EV Trigger Flows's app shortcuts (icon menu plus
  extra routine actions) and are trusted. Non‑critical actions run even with the phone locked;
  critical ones ask via notification.
- **Home‑screen shortcuts, app‑icon menu** (up to 4 actions) and **widgets** (status, actions,
  find my car — neon or Material, light or dark).
- **Tasker:** via broadcasts or Tasker's *App shortcut* action with an EV Trigger Flows shortcut.
  Integration details (actions, extras, status broadcast) are in [docs/BUILD.md](docs/BUILD.md).

### Wear OS

A separate watch app: big tiles on the first screen, a status card, all other actions as a list,
complications for any watch face and a tile for the carousel. By default it relays to the phone;
with **direct control** the watch talks to the car itself over BLE with its own key. Critical actions
need a second tap and never run from a locked watch. Configure everything from the phone.

### NFC

- **NFC tags (tap‑to‑run):** write an action to a tag or sticker; tags carry their own token, can all be
  invalidated at once, and critical actions from a tag always ask first.
- **Tesla key card emulation:** the phone itself acts as a key card at the center‑console reader,
  using the same hardware‑backed key as the BLE phone key. It only answers while the phone is
  **unlocked**.

### Requirements

| | Phone | Watch |
|---|---|---|
| OS | Android 12+ | Wear OS 3+ (Galaxy Watch 4 and newer) |
| CPU | arm64‑v8a or armeabi‑v7a (32‑bit) — one APK each | arm64‑v8a or armeabi‑v7a (32‑bit, e.g. Galaxy Watch 4–6) — one APK each |
| Needs the phone? | — | Relays to the phone by default, or **direct control** over BLE once the watch is paired |

The language follows the system (English & German).

### Known limitations

- **Vehicle‑specific functions** (single doors, power liftgate, bioweapon defence …) only work on cars that
  have them.
- The **boombox** (fart and locate sound) is not part of Tesla's Bluetooth protocol (only the cloud API
  offers it), so EV Trigger Flows can't trigger it.
- **Samsung Routines** only lists EV Trigger Flows's published app shortcuts (icon menu + routine actions);
  whether the extra routine actions appear depends on the One UI version.
- Delays (`delay_ms`) are approximate: Android may postpone background work by a few minutes.
- Tesla‑app section deep links are best‑effort and may just open the app on its main screen.

## Downloads

- **[Releases → latest](https://git.juliandigitalproducts.de/jdaniels/EVTriggerFlows/releases/latest)**:
  📱 `EVTriggerFlows-Phone-arm64-v8a-X.Y.Z.apk` (64‑bit ARM, almost every current phone) or
  `EVTriggerFlows-Phone-armeabi-v7a-X.Y.Z.apk` (32‑bit ARM), and ⌚ `EVTriggerFlows-Wear-arm64-v8a-X.Y.Z.apk` (64‑bit
  watches) or `EVTriggerFlows-Wear-armeabi-v7a-X.Y.Z.apk` (32‑bit watches, e.g. Galaxy Watch 4–6).
  `SHA256SUMS.txt` lists the checksums, `SHA256SUMS.txt.minisig` signs them (verify with
  `minisign -Vm SHA256SUMS.txt -p minisign.pub` and `sha256sum -c --ignore-missing SHA256SUMS.txt`; public key in this
  repository and at https://juliandigitalproducts.de/open/public/minisign.pub).
  Always take the APKs from the latest release; all releases are listed under
  [Releases](https://git.juliandigitalproducts.de/jdaniels/EVTriggerFlows/releases).
- **Google Play:** EV Trigger Flows is coming to Google Play (phone and Wear OS):
  https://play.google.com/store/apps/details?id=de.juliandigitalproducts.evtriggerflows — currently in
  internal testing, see below.

All release builds are signed with the same release key, so new versions install as an update over the old one.
Signierschlüssel liegen in der internen Schlüsselablage (Einrichtungsassistent, nur Administratoren); die
Android-Release-Schlüssel stammen vom Neustart am 12.11.2026 (Deskflow: seit 1.1.0 unverändert) und bleiben gleich;
der minisign-Schlüssel ist seit 30.11.2026 neu.
Source code: [git.juliandigitalproducts.de/jdaniels/EVTriggerFlows](https://git.juliandigitalproducts.de/jdaniels/EVTriggerFlows)

Building, tests, CI and signing are described in [docs/BUILD.md](docs/BUILD.md).

## Als Tester mitmachen (Google Play, interner Test)

1. Schick eine E-Mail an [juliandigitalproducts+beta@gmail.com](mailto:juliandigitalproducts+beta@gmail.com) mit der Adresse deines Google-Kontos, das du im Play Store nutzt. Julian trägt dich in die Testerliste ein.
2. Wenn du eingetragen bist, öffne mit genau diesem Google-Konto den Teilnahme-Link und tippe auf „Tester werden“:
   - Handy: https://play.google.com/apps/internaltest/4700908852362636296
   - Uhr (Wear OS, optional): https://play.google.com/apps/internaltest/4699692142762427331
3. Installiere die App über den Link auf der Teilnahmeseite oder über https://play.google.com/store/apps/details?id=de.juliandigitalproducts.evtriggerflows. Im Play Store muss dasselbe Konto aktiv sein. Bis die App auftaucht, können ein paar Minuten vergehen.
4. Die Uhr-App installierst du über den Play Store auf der Uhr oder über „Auf Uhr installieren“ auf dem Handy.

Hinweis: Solange Google die App noch nicht geprüft hat, erscheint sie im Play Store unter dem vorläufigen Namen „de.juliandigitalproducts.evtriggerflows (unreviewed)“, ohne Icon und mit fast leerer Store-Seite. Das ist normal.

### Join as a tester (English)

Email [juliandigitalproducts+beta@gmail.com](mailto:juliandigitalproducts+beta@gmail.com) with the
Google account you use in the Play Store. Once you're added, open the opt‑in link with that account
and tap "Become a tester" —
[phone](https://play.google.com/apps/internaltest/4700908852362636296),
[watch (optional)](https://play.google.com/apps/internaltest/4699692142762427331) — then install from
the [store page](https://play.google.com/store/apps/details?id=de.juliandigitalproducts.evtriggerflows).
Until Google has reviewed the app, it shows up as "de.juliandigitalproducts.evtriggerflows (unreviewed)"
without an icon. That's expected.

## Support the project

EV Trigger Flows is free for personal use. If it saves you a few taps every day, you can support the development.
A donation is purely voluntary and unlocks nothing: EV Trigger Flows stays free with all features, without ads or in‑app purchases.

<a href="https://www.paypal.com/donate/?hosted_button_id=YHEH2ZKAV4E9Y"><img alt="Donate with PayPal" src="https://img.shields.io/badge/Donate-PayPal-00457C?style=for-the-badge&logo=paypal&logoColor=white" /></a>

<a href="https://www.paypal.com/donate/?hosted_button_id=YHEH2ZKAV4E9Y"><img width="160" alt="QR code: donate with PayPal" src="docs/donate-paypal-qr.png" /></a>

## Contact

- Beta & feedback: [juliandigitalproducts+beta@gmail.com](mailto:juliandigitalproducts+beta@gmail.com)
- Author & commercial licensing: [juliandigitalproducts.de](https://juliandigitalproducts.de/)

## License / Lizenz

EV Trigger Flows is licensed under the **[PolyForm Noncommercial License 1.0.0](https://polyformproject.org/licenses/noncommercial/1.0.0)** —
see [LICENSE](LICENSE). The source code is publicly viewable.

- You may use, modify and share EV Trigger Flows for any **noncommercial purpose** as defined in the
  license (personal use, hobby projects, research, education, charitable and public organizations).
- **Commercial use is not covered by the license.** It requires a separate written license from
  Julian Digital Products ([juliandigitalproducts.de](https://juliandigitalproducts.de/)).
- Anyone who passes on a copy must include the license terms (or their URL) and the
  `Required Notice:` line from [LICENSE](LICENSE).

Versionen bis einschließlich v1.0.6: eigene Source-Available-Non-Commercial-Lizenz. Ab der nächsten Version: PolyForm Noncommercial 1.0.0.
(Versions up to and including v1.0.6: own source-available non-commercial license. From the next version on: PolyForm Noncommercial 1.0.0.)

EV Trigger Flows steht unter der PolyForm Noncommercial License 1.0.0 (siehe [LICENSE](LICENSE)). Der Quellcode ist öffentlich einsehbar.
Nicht kommerzielle Nutzung, Änderung und Weitergabe sind erlaubt; kommerzielle Nutzung erfordert eine gesonderte schriftliche Lizenz von Julian Digital Products.

## Trademarks / Marken

This license does not grant any rights to use the names "EV Trigger Flows" and "Julian Digital Products", or the logos, icons and other brand features of this Program. Modified versions must be distributed under a different name and with different icons and must not suggest that they originate from or are endorsed by the original author. Modified versions must be marked in reasonable ways as different from the original version. Images and graphics in this repository are works of Julian Digital Products and, unless stated otherwise, are not licensed for use outside this Program.

Deutsch (zur Information, maßgeblich ist der englische Text): Die Lizenz gewährt keine Rechte an den Namen „EV Trigger Flows“ und „Julian Digital Products“ oder an Logos, Icons und anderen Markenmerkmalen dieses Programms. Geänderte Versionen müssen unter einem anderen Namen und mit anderen Icons verbreitet werden und dürfen nicht den Eindruck erwecken, vom ursprünglichen Autor zu stammen oder von ihm unterstützt zu werden. Geänderte Versionen müssen in angemessener Weise als vom Original abweichend gekennzeichnet sein. Bilder und Grafiken in diesem Repository sind Werke von Julian Digital Products und, soweit nicht anders angegeben, nicht zur Verwendung außerhalb dieses Programms lizenziert.

## Legal

- See [NOTICE](NOTICE) for third‑party attributions (Tesla vehicle‑command protocol, Apache‑2.0).
- See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for every dependency, its version and license,
  including the proprietary Google Play services library, plus the note that Google Maps, Waze and
  the Tesla app are only opened via an Android intent and that the images and graphics are the
  author's own works.
- EV Trigger Flows is **not affiliated with, endorsed by, or sponsored by Tesla, Inc.** "Tesla", "Model 3",
  "Model Y", "Model S", "Model X", "Cybertruck" and related marks are trademarks of Tesla, Inc., used only to
  describe interoperability. Bluetooth® is a registered trademark of Bluetooth SIG, Inc.
- EV Trigger Flows stores your data **only on your device** and needs no account or internet of its own for its
  core features. See the [privacy policy](docs/privacy-policy.md). You are responsible for complying with local laws when automating your vehicle.
