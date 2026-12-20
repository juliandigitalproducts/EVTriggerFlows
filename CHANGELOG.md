# Changelog

## 0.1.11

### English

- Watch tile previews adapt to the screen shape. Leaving a watch face confirmation closes it.
- On Android 12, the app now checks your notification settings without asking for a permission introduced in Android 13.
- Volume and navigation icons now follow the reading direction on your phone and watch.
- In watch settings, screen readers now tell you whether Start opens pairing or NFC key card setup.
- Open the public source code from About or the license notices.
- The privacy link in About now opens the EV Trigger Flows policy, including the section on vehicle data.
- When creating a shortcut, you can see which app gets access. Each shortcut runs just the chosen action. You can revoke it under Automation → Apps with access.
- Identical actions scheduled by other apps are combined. Up to 20 actions can wait at a time.

### Deutsch

- Die Kachelvorschau passt sich der Displayform an. Wenn du eine Bestätigung vom Zifferblatt aus öffnest und verlässt, schließt sie sich.
- Unter Android 12 prüft die App deine Benachrichtigungseinstellungen, ohne die erst ab Android 13 verfügbare Berechtigung vorauszusetzen.
- Symbole für Lautstärke und Navigation folgen auf Smartphone und Uhr jetzt der Leserichtung.
- In den Uhreinstellungen liest der Screenreader jetzt vor, ob „Starten“ die Kopplung oder die Einrichtung der NFC-Schlüsselkarte öffnet.
- Du kannst den öffentlichen Quellcode über die App-Informationen oder die Lizenzhinweise öffnen.
- Der Datenschutzlink unter „Über“ öffnet jetzt die Erklärung von EV Trigger Flows mit dem Abschnitt zu Fahrzeugdaten.
- Beim Erstellen einer Verknüpfung siehst du, welche App Zugriff erhält. Jede Verknüpfung gilt nur für die gewählte Aktion und lässt sich unter „Automation → Apps mit Zugriff“ einzeln widerrufen.
- Identische Aktionen, die andere Apps für später planen, werden zusammengefasst. Bis zu 20 Aktionen können gleichzeitig warten.

## 0.1.10

### English

- Google Play: EV Trigger Flows is coming to the Play Store as a one-time purchase for phone and watch together. The
  APK from evtriggerflows.de stays free.
- Google Play: in the Play version, "Unlock on approach" only reacts while the app is open. The APK can still do it in
  the background.
- Watch: long names now fit into the tiles of the grid, and the preview in the tile picker shows the real tile.

### Deutsch

Du kannst die App im Play Store einmalig kaufen. Die Hinweise zur APK erklären, wie die Annäherung im Hintergrund funktioniert. Die Ansicht auf der Uhr passt sich besser an kleine Displays an.

## 0.1.9

### English

- Watch: the tile now shows the app icon, and the tile picker shows a real preview of the tile (German and English).

### Deutsch

Die Kachelauswahl auf deiner Uhr zeigt das App-Symbol und eine Vorschau der Kachel auf Deutsch oder Englisch.

## 0.1.8

### English

Older versions were removed for compatibility reasons. Please reinstall this version if the old one cannot be updated.

EV Trigger Flows turns your phone and your Wear OS watch into a fast remote control and automation hub for your Tesla:
one tap, a widget, a routine or an NFC tag, and the car does what you want. No Tesla account in the app, no Fleet API
and no cloud. EV Trigger Flows is not affiliated with Tesla, Inc.

#### Downloads: which file do I need?

- **Phone:** `EVTriggerFlows-Phone-arm64-v8a-0.1.8.apk` for almost all current phones (64-bit).
  `EVTriggerFlows-Phone-armeabi-v7a-0.1.8.apk` only for older devices with a 32-bit system.
- **Watch (Wear OS):** `EVTriggerFlows-Wear-arm64-v8a-0.1.8.apk` for watches with a 64-bit system,
  `EVTriggerFlows-Wear-armeabi-v7a-0.1.8.apk` for watches with a 32-bit system (e.g. Galaxy Watch 4 to 6).
  If one file does not install, take the other one.
- Always install the same version on phone and watch.

#### Direct control over Bluetooth

- EV Trigger Flows talks to the car directly over Bluetooth Low Energy, using Tesla's publicly documented vehicle
  command protocol. No servers, no constant polling over the internet.
- Lock and unlock, open driver and passenger door, open and close the trunk, frunk, vent or close the windows, open and
  close the charge port.
- Climate on/off, driver and passenger temperature, defrost, keep climate on, Dog Mode, Camp Mode, Bioweapon Defense
  Mode, cabin overheat protection (also fan only), steering wheel heating.
- Seat heating for every seat, front seat ventilation, automatic seats.
- Start and stop charging, set the charge limit and charging current.
- Media (play/pause, next and previous track), volume, Sentry Mode, horn, flash lights, wake up, keyless driving.
- Bluetooth control is off at first. Turn it on under Settings → Behavior, Status, Bluetooth & NFC, add the car with its
  VIN and pair the phone once with your key card. The phone's key stays in the Android Keystore.
- Some functions only exist on certain cars.

#### App shortcuts and navigation (also without Bluetooth)

- Open the Tesla app, where possible directly at charging, climate, controls or location.
- Navigate home, to work or to any address with Google Maps, Waze or your default app; share a destination.
- Store home and work addresses globally or per car.

#### Live status

- Battery, range, inside and outside temperature, locks, doors, windows, charge port, seat heating, volume and the
  current track.
- While charging: power in kW, time to full, charge limit and charging current; values keep counting between two reads.
- You decide when the car is read: battery saver (pull to refresh only), smart or a fixed interval. Automatic reads
  never wake the car.

#### Design, tiles and car view

- Two designs, each light and dark: Neon and Material.
- Tabs for Favorites, Car and Settings. Every tile can be moved, removed or added to the favorites (long press for edit
  mode).
- Multi tiles group related actions (seats, climate, charging, doors …) and show the state of the car; sliders only send
  when you let go. 2 to 6 tiles per row or automatic.
- Your car inside a battery ring with a charge limit marker and charging animation, as a rotatable 3D car or a calm 2D
  side view, with fullscreen, zoom and glowing points to tap. Every action has its own animation.
- Bodies for Model 3, Model Y, Model S, Model X, Cybertruck and Roadster, with a color per car.
- Tablet layout: the car on the left, the tiles on the right.

#### Several cars, find my car and approach

- Add several cars and switch between them.
- Find my car: a compass to the last known parking spot (position at the last Bluetooth contact or saved by hand), or
  show it in a map app.
- Unlock on approach (optional): unlock once when you walk up to the car with your phone, with an adjustable distance of
  about 2 to 20 m. If the phone is locked, EV Trigger Flows asks first with a notification.

#### Automation

- Samsung Modes and Routines (recommended): routines start the app shortcuts of EV Trigger Flows.
- Home screen shortcuts, app icon menu with up to 4 actions.
- Widgets: status, up to 8 actions and find my car, each in Neon or Material, light or dark.
- Tasker and other apps through broadcasts, optionally with a delay; if you want, EV Trigger Flows sends a status
  broadcast after every read (off by default).
- Switch EV Trigger Flows active or passive, also from a routine: automations only run while it is active.

#### NFC

- Write NFC tags: tap the tag and the chosen action runs. Every tag has its own token, all tags can be invalidated at
  once, and critical actions from a tag always ask first.
- Phone as an NFC key card at the car's card reader (where the phone supports card emulation), with guided setup. It
  only answers while the phone is unlocked.

#### Wear OS

- A watch app of its own: large tiles on the first screen, a status card, all other actions as a list, complications for
  any watch face and a tile for the carousel.
- By default it works through the phone; with "Pair watch" the watch gets its own key and controls the car directly over
  Bluetooth, even without the phone (Wear OS 4 or newer).
- Watch as an NFC key card, set up from the phone.
- Critical actions need a second tap on the watch and never run while the watch is locked.
- Everything is set up on the phone and synced to the watch automatically.

#### Security

- Every request is checked by one central rule before it runs. Every action has its own token, so a shortcut, a widget,
  a routine or an NFC tag can only trigger the action it was made for.
- Critical actions (unlock, trunk, frunk, charge port, vent windows, Sentry Mode off) ask first unless you explicitly
  allow them; apps without a token can never trigger them.
- Optional biometric lock: fingerprint or face before critical actions.

#### Try it out, setup and help

- Demo mode: a made-up, connected Model Y to try the app without a car. Nothing is sent.
- Guide and setup: for every topic the steps and the buttons that take you there, with live status.
- Back up your settings: export and import for moving to another phone (car keys are not in the file and are paired
  once more on the new phone).
- Share or copy a bug report (the VIN is shortened, keys and tokens are not included).
- German and English, following the system language. Open source licenses and privacy policy are in the app.

#### New in this version

- Phone and watch now each come as a 64-bit (arm64-v8a) and a 32-bit (armeabi-v7a) file. Until now the phone only had a
  64-bit file.
- New version numbers starting at 0.1.8 (before: 1.0.x). Installed versions can normally be updated directly with this
  version; otherwise uninstall the old app and install this one.

### Deutsch

Starte Aktionen über Bluetooth, NFC oder deine Uhr. Viele Abläufe funktionieren auch ohne Internet. In den Einstellungen kannst du den Zugriff auf dein Fahrzeug steuern.
