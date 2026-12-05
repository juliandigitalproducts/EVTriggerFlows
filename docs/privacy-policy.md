# Privacy policy: EV Trigger Flows

**Deutsche Fassung: [weiter unten](#datenschutzerklärung-ev-trigger-flows).**

Applies to the Android app **EV Trigger Flows** (package `de.juliandigitalproducts.evtriggerflows`, the same for
Google Play and the direct download) on phones, tablets and Wear OS watches.
Last updated: 20 November 2026.

## Short version

EV Trigger Flows collects **no** personal data. EV Trigger Flows has **no server, no account, no analytics, no advertising and no
tracking**. The merged release manifests of the phone app and the watch app do **not** include
`android.permission.INTERNET`, so the EV Trigger Flows process cannot open an internet connection. Everything EV Trigger Flows
stores stays on your device, and nothing is sent to the developer. Sync between your own phone and
watch uses the Wear OS Data Layer. **Google Play services is the technical channel** for that sync.
[Google's privacy policy](https://policies.google.com/privacy) applies to that channel.

## What EV Trigger Flows stores on your device

- **Settings and vehicles:** the name, VIN and body style you enter, your tiles, designs and automation settings.
- **Vehicle key:** a key pair for the car, created in the Android Keystore. The private key never leaves the
  device and cannot be exported.
- **Last vehicle status:** battery, range, temperatures, charging, lock state and so on, shown in the app,
  widgets and on the watch.
- **Last parking position (optional, "Find my car"):** the phone's position the last time it was connected
  to the car, so EV Trigger Flows can show the direction and distance to the car.
- **Short diagnostic logs** of the Bluetooth and NFC connection, used only for the bug report below.

This data is deleted when you uninstall EV Trigger Flows or clear its storage. EV Trigger Flows turns off Android's cloud backup
(`allowBackup=false`), so nothing goes into a backup either.

## Settings export

When you export settings, EV Trigger Flows writes a file only where you put it with the Android file dialog.
The file contains appearance, layout and the VIN **unencrypted**, and no vehicle keys or permissions.
EV Trigger Flows does not upload the file and does not send it anywhere. The merged release manifest does not
include `android.permission.INTERNET`, so the EV Trigger Flows process cannot open an internet connection to
transmit the file. On the phone, Google Play services adds `ACCESS_NETWORK_STATE` (whether a network
is connected). That permission is not permission to use the internet. Uninstalling EV Trigger Flows does not delete
a file you saved outside the app.

## Permissions and why EV Trigger Flows needs them

The names below are exactly the `uses-permission` entries in the merged release manifests
(`processReleaseMainManifest`) of the phone and watch apps (one package, `de.juliandigitalproducts.evtriggerflows`,
for Google Play and the direct download). Libraries add some entries
that EV Trigger Flows's own source manifests do not declare. Neither merged manifest contains
`android.permission.INTERNET`.

### Phone

| Permission | Purpose |
|---|---|
| `android.permission.POST_NOTIFICATIONS` | Results of commands, confirmations for critical actions, and the status notification of running services. |
| `android.permission.BLUETOOTH_SCAN` | Finding the car over Bluetooth Low Energy. Android only reports those scan results to apps with location access. |
| `android.permission.BLUETOOTH_CONNECT` | Connecting to the car over Bluetooth Low Energy (commands and status). |
| `android.permission.ACCESS_COARSE_LOCATION` | Required by Android together with Bluetooth scan. *Unlock when approaching* (if you switch it on) runs as a background service with a visible notification and only evaluates the car's Bluetooth signal strength, no position. While the app is in use the permission also serves *find my car* (the phone's position the last time it was at the car, stored on the device) and the optional direction animation. EV Trigger Flows stores no location history and never sends a location anywhere. |
| `android.permission.ACCESS_BACKGROUND_LOCATION` | Optional, only for *unlock when approaching*. Android reports the car's Bluetooth advertisement to an app in the background only if location is allowed "all the time". EV Trigger Flows asks for it only after you switch that feature on, and needs it to receive the car's Bluetooth signal while the feature runs (visible notification). While it is granted, the last parking position for *find my car* and the *find my car* widget can also be updated in the background (Android's last known position, stored only on the device). EV Trigger Flows keeps no location history and never sends a location anywhere. **The Google Play version does not request this permission;** there, unlock when approaching only works while the app is open. |
| `android.permission.ACCESS_FINE_LOCATION` | Same location purpose as the coarse permission, when a precise fix is needed for *find my car* and the direction animation. |
| `android.permission.FOREGROUND_SERVICE` | Allows the short command service and *unlock when approaching* to run as a foreground service. |
| `android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE` | Type of that foreground service: a connected device (the car). A notification is visible while it runs. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Restarts *unlock when approaching* after a reboot, if you turned it on. |
| `android.permission.NFC` | Running actions from NFC tags you wrote with EV Trigger Flows, and using the phone as a key card for the car (card emulation). |
| `android.permission.SYSTEM_ALERT_WINDOW` | Optional. Lets a watch tap or an automation open the vehicle maker's app or navigation on the phone while EV Trigger Flows is in the background. |
| `android.permission.USE_BIOMETRIC` | Optional confirmation before critical actions such as unlocking. Added by the AndroidX Biometric library. Android checks the fingerprint, face or screen lock; EV Trigger Flows only gets "confirmed" or "not confirmed". |
| `android.permission.USE_FINGERPRINT` | Legacy biometric permission. The AndroidX Biometric library still merges it. Same purpose as `USE_BIOMETRIC`. |
| `android.permission.WAKE_LOCK` | Merged from libraries (WorkManager and Google Play services) so short background work can keep the CPU awake. EV Trigger Flows does not use it to send data. |
| `android.permission.ACCESS_NETWORK_STATE` | Merged from Google Play services. It only reports whether a network is connected. It is not the internet permission, and EV Trigger Flows does not use it to transmit data. |
| `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Signature permission defined by the app for AndroidX. Only EV Trigger Flows itself can deliver certain internal broadcasts. `applicationId` is `de.juliandigitalproducts.evtriggerflows`. |

### Watch

| Permission | Purpose |
|---|---|
| `android.permission.NFC` | Using the watch as a key card for the car (card emulation). |
| `android.permission.BLUETOOTH_CONNECT` | Connecting to the car over Bluetooth Low Energy when the watch has its own key. |
| `android.permission.BLUETOOTH_SCAN` | Finding the car over Bluetooth Low Energy. |
| `android.permission.ACCESS_COARSE_LOCATION` | Android reports the car's Bluetooth advertisement only to apps with location access. |
| `android.permission.ACCESS_FINE_LOCATION` | Same location purpose as the coarse permission on the watch. |
| `android.permission.FOREGROUND_SERVICE` | Keeps the watch's connection test and key pairing running (started from the phone's watch-pairing assistant). |
| `android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE` | Type of that foreground work: a connected device (the car). |
| `android.permission.WAKE_LOCK` | Merged from libraries (WorkManager and Google Play services) so short background work can keep the CPU awake. |
| `android.permission.ACCESS_NETWORK_STATE` | Merged from libraries (WorkManager and Google Play services). It only reports whether a network is connected; it is not the internet permission. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Merged from WorkManager, which uses it to reschedule pending background work after a restart. EV Trigger Flows starts nothing of its own at startup on the watch. |
| `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Same signature permission as on the phone, with the watch's application id. |

The watch manifest does not include `INTERNET`, `POST_NOTIFICATIONS`, `ACCESS_BACKGROUND_LOCATION`,
display-over-other-apps or biometrics.

## Data shared with third parties

EV Trigger Flows has no third-party SDKs for analytics, ads or crash reporting, and it does not send data to the
developer.

- **Status broadcast to automation apps (optional, off by default):** if you turn on *Send status broadcast*,
  EV Trigger Flows sends the vehicle id, battery, range, charging, lock state, climate and temperatures after each
  status poll to Tasker, MacroDroid and Automate on your phone (only these apps). What those apps do with it is
  up to you and their privacy policies.
- **Wear OS Data Layer / Google Play services:** actions, settings and the last status are synced
  between your own phone and watch through Google Play services. Google is the technical channel.
  [Google's privacy policy](https://policies.google.com/privacy) applies to that channel.
  `com.google.android.gms:play-services-wearable` is proprietary (Android SDK / Google Play services
  terms), not open source.
- **Opening other apps:** if you use navigation, EV Trigger Flows hands the destination to the app you choose
  (e.g. Google Maps or Waze). If you open the vehicle maker's app, EV Trigger Flows only starts it. Nothing from
  Google Maps, Waze or the Tesla app is bundled.
- **Bug report (only when you tap it):** EV Trigger Flows shows the report, copies it to the clipboard and can
  share it with an app you choose. It contains the app and Android version, phone model, settings, a masked VIN
  and the connection logs; no location and no keys. Nothing is sent unless you send it yourself.
- **Links:** links to the website open in your browser.
  Their privacy policies apply there.

## Children

EV Trigger Flows is not directed at children.

## Changes

Changes to this policy are published in this file in the app's repository.

## Contact

juliandigitalproducts — [juliandigitalproducts+kontakt@gmail.com](mailto:juliandigitalproducts+kontakt@gmail.com)

Website: [evtriggerflows.de](https://evtriggerflows.de/)

EV Trigger Flows is an independent app and not affiliated with Tesla, Inc. "Tesla" is a trademark of Tesla, Inc.

---

# Datenschutzerklärung: EV Trigger Flows

Gilt für die Android-App **EV Trigger Flows** (Paket `de.juliandigitalproducts.evtriggerflows`, gleich für
Google Play und den Direkt-Download) auf Handys, Tablets und Wear-OS-Uhren.
Stand: 20. November 2026.

## Kurz gesagt

EV Trigger Flows erhebt **keine** personenbezogenen Daten. EV Trigger Flows hat **keinen Server, kein Konto, keine Analyse, keine
Werbung und kein Tracking**. Die zusammengeführten Release-Manifeste der Handy-App und der Uhr-App
enthalten **kein** `android.permission.INTERNET`, der EVTF-Prozess kann also keine Internetverbindung
öffnen. Alles, was EV Trigger Flows speichert, bleibt auf deinem Gerät. Nichts wird an den Entwickler gesendet.
Der Abgleich zwischen deinem eigenen Handy und deiner Uhr läuft über den Wear-OS-Data-Layer.
**Google Play-Dienste sind der technische Kanal** dafür. Dafür gilt die
[Datenschutzerklärung von Google](https://policies.google.com/privacy).

## Was EV Trigger Flows auf deinem Gerät speichert

- **Einstellungen und Fahrzeuge:** Name, FIN (VIN) und Karosserie, die du eingibst, deine Kacheln, Designs
  und Automatisierungs-Einstellungen.
- **Fahrzeugschlüssel:** ein Schlüsselpaar für das Auto, erzeugt im Android Keystore. Der private Schlüssel
  verlässt das Gerät nie und lässt sich nicht exportieren.
- **Letzter Fahrzeugstatus:** Akku, Reichweite, Temperaturen, Laden, Verriegelung usw., angezeigt in der
  App, in Widgets und auf der Uhr.
- **Letzte Parkposition (optional, „Auto finden“):** die Position des Handys, als es zuletzt mit dem Auto
  verbunden war, damit EV Trigger Flows Richtung und Entfernung zum Auto zeigen kann.
- **Kurze Diagnose-Logs** der Bluetooth- und NFC-Verbindung, nur für den Fehlerbericht unten.

Diese Daten werden gelöscht, wenn du EV Trigger Flows deinstallierst oder den Speicher der App löschst. EV Trigger Flows schaltet
die Android-Cloud-Sicherung ab (`allowBackup=false`), es landet also auch nichts in einem Backup.

## Export der Einstellungen

Wenn du Einstellungen exportierst, schreibt EV Trigger Flows die Datei nur dorthin, wo du sie im Android-Dateidialog
ablegst. Die Datei enthält Darstellung, Anordnung und die FIN **unverschlüsselt**, aber keine
Fahrzeugschlüssel und keine Freigaben. EV Trigger Flows lädt die Datei nicht hoch und überträgt sie nirgendwohin.
Das zusammengeführte Release-Manifest enthält kein `android.permission.INTERNET`, der EVTF-Prozess
kann die Datei also nicht über eine Internetverbindung versenden. Auf dem Handy fügen die Google-Play-Dienste
`ACCESS_NETWORK_STATE` hinzu (ob ein Netz verbunden ist). Das ist keine Berechtigung, das Internet zu
nutzen. Wenn du EV Trigger Flows deinstallierst, bleibt eine außerhalb der App gespeicherte Datei liegen.

## Berechtigungen und wofür EV Trigger Flows sie braucht

Die Namen unten sind genau die `uses-permission`-Einträge in den zusammengeführten Release-Manifesten
(`processReleaseMainManifest`) von Handy- und Uhr-App (ein Paket, `de.juliandigitalproducts.evtriggerflows`,
für Google Play und den Direkt-Download). Bibliotheken fügen Einträge hinzu, die
EV Trigger Flows in seinen eigenen Manifesten nicht deklariert. Keines der zusammengeführten Manifeste enthält
`android.permission.INTERNET`.

### Handy

| Berechtigung | Zweck |
|---|---|
| `android.permission.POST_NOTIFICATIONS` | Ergebnisse von Befehlen, Bestätigungen für kritische Aktionen und die Statusbenachrichtigung laufender Dienste. |
| `android.permission.BLUETOOTH_SCAN` | Das Auto per Bluetooth Low Energy suchen. Android meldet diese Suchergebnisse nur an Apps mit Standortzugriff. |
| `android.permission.BLUETOOTH_CONNECT` | Verbindung zum Auto per Bluetooth Low Energy (Befehle und Status). |
| `android.permission.ACCESS_COARSE_LOCATION` | Von Android zusammen mit der Bluetooth-Suche verlangt. *Entriegeln beim Herangehen* (falls eingeschaltet) läuft als Hintergrunddienst mit sichtbarer Benachrichtigung und wertet nur die Bluetooth-Signalstärke des Autos aus, keine Position. Während der Nutzung dient die Berechtigung außerdem *Auto finden* (Position des Handys beim letzten Kontakt zum Auto, auf dem Gerät) und der optionalen Richtungs-Animation. EV Trigger Flows speichert keinen Standortverlauf und sendet keinen Standort irgendwohin. |
| `android.permission.ACCESS_BACKGROUND_LOCATION` | Optional, nur für *Entriegeln beim Herangehen*. Android meldet die Bluetooth-Meldung des Autos an eine App im Hintergrund nur, wenn der Standort „immer“ erlaubt ist. EV Trigger Flows fragt danach erst, wenn du diese Funktion einschaltest, und braucht sie, um das Bluetooth-Signal des Autos zu empfangen, solange die Funktion läuft (sichtbare Benachrichtigung). Solange sie erteilt ist, können die letzte Parkposition für *Auto finden* und das *Auto finden*-Widget auch im Hintergrund aktualisiert werden (die letzte bekannte Position von Android, nur auf dem Gerät gespeichert). EV Trigger Flows speichert keinen Standortverlauf und sendet keinen Standort irgendwohin. **Die Version aus dem Google Play Store fragt diese Berechtigung nicht an;** dort funktioniert Entriegeln beim Herangehen nur, solange die App geöffnet ist. |
| `android.permission.ACCESS_FINE_LOCATION` | Derselbe Standortzweck wie die ungefähre Berechtigung, wenn *Auto finden* und die Richtungs-Animation eine genaue Position brauchen. |
| `android.permission.FOREGROUND_SERVICE` | Erlaubt den kurzen Befehlsdienst und *Entriegeln beim Herangehen* als Vordergrunddienst. |
| `android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE` | Art dieses Vordergrunddienstes: verbundenes Gerät (das Auto). Solange er läuft, ist eine Benachrichtigung sichtbar. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Startet *Entriegeln beim Herangehen* nach einem Neustart wieder, wenn du es eingeschaltet hast. |
| `android.permission.NFC` | Aktionen von NFC-Tags ausführen, die du mit EV Trigger Flows beschrieben hast, und das Handy als Schlüsselkarte für das Auto nutzen (Kartenemulation). |
| `android.permission.SYSTEM_ALERT_WINDOW` | Optional. Damit ein Tipp auf der Uhr oder eine Automatisierung die App des Fahrzeugherstellers oder die Navigation auf dem Handy öffnen kann, während EV Trigger Flows im Hintergrund ist. |
| `android.permission.USE_BIOMETRIC` | Optionale Bestätigung vor kritischen Aktionen wie dem Entriegeln. Kommt aus der AndroidX-Biometric-Bibliothek. Android prüft Fingerabdruck, Gesicht oder Displaysperre; EV Trigger Flows erfährt nur „bestätigt“ oder „nicht bestätigt“. |
| `android.permission.USE_FINGERPRINT` | Ältere Biometrie-Berechtigung. Die AndroidX-Biometric-Bibliothek führt sie weiterhin mit. Derselbe Zweck wie `USE_BIOMETRIC`. |
| `android.permission.WAKE_LOCK` | Von Bibliotheken zusammengeführt (WorkManager und Google Play-Dienste), damit kurze Hintergrundarbeit die CPU wach halten kann. EV Trigger Flows sendet damit keine Daten. |
| `android.permission.ACCESS_NETWORK_STATE` | Von den Google-Play-Diensten zusammengeführt. Meldet nur, ob ein Netz verbunden ist. Das ist nicht die Internet-Berechtigung, und EV Trigger Flows überträgt damit keine Daten. |
| `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Signatur-Berechtigung, die die App für AndroidX definiert. Nur EV Trigger Flows selbst darf bestimmte interne Broadcasts zustellen. `applicationId` ist `de.juliandigitalproducts.evtriggerflows`. |

### Uhr

| Berechtigung | Zweck |
|---|---|
| `android.permission.NFC` | Die Uhr als Schlüsselkarte für das Auto nutzen (Kartenemulation). |
| `android.permission.BLUETOOTH_CONNECT` | Verbindung zum Auto per Bluetooth Low Energy, wenn die Uhr einen eigenen Schlüssel hat. |
| `android.permission.BLUETOOTH_SCAN` | Das Auto per Bluetooth Low Energy suchen. |
| `android.permission.ACCESS_COARSE_LOCATION` | Android meldet die Bluetooth-Meldung des Autos nur an Apps mit Standortzugriff. |
| `android.permission.ACCESS_FINE_LOCATION` | Derselbe Standortzweck wie die ungefähre Berechtigung auf der Uhr. |
| `android.permission.FOREGROUND_SERVICE` | Hält den Verbindungstest und das Anlernen des Uhr-Schlüssels am Laufen (gestartet vom Uhr-Assistenten auf dem Handy). |
| `android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE` | Art dieser Vordergrundarbeit: verbundenes Gerät (das Auto). |
| `android.permission.WAKE_LOCK` | Von Bibliotheken zusammengeführt (WorkManager und Google Play-Dienste), damit kurze Hintergrundarbeit die CPU wach halten kann. |
| `android.permission.ACCESS_NETWORK_STATE` | Von Bibliotheken zusammengeführt (WorkManager und Google Play-Dienste). Meldet nur, ob ein Netz verbunden ist; das ist nicht die Internet-Berechtigung. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Von WorkManager zusammengeführt, um ausstehende Hintergrundarbeit nach einem Neustart neu einzuplanen. EV Trigger Flows startet auf der Uhr beim Hochfahren nichts Eigenes. |
| `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Dieselbe Signatur-Berechtigung wie auf dem Handy, mit der Anwendungs-ID der Uhr. |

Das Manifest der Uhr enthält kein `INTERNET`, kein `POST_NOTIFICATIONS`, kein `ACCESS_BACKGROUND_LOCATION`,
kein Einblenden über anderen Apps und keine Biometrie.

## Weitergabe an Dritte

EV Trigger Flows enthält keine Drittanbieter-SDKs für Analyse, Werbung oder Absturzberichte und sendet keine Daten
an den Entwickler.

- **Status-Broadcast an Automatisierungs-Apps (optional, standardmäßig aus):** Wenn du *Status-Broadcast senden*
  einschaltest, sendet EV Trigger Flows nach jeder Statusabfrage Fahrzeug-ID, Akku, Reichweite, Laden,
  Verriegelung, Klima und Temperaturen an Tasker, MacroDroid und Automate auf deinem Handy (nur an diese Apps).
  Was diese Apps damit tun, bestimmst du; dafür gelten deren Datenschutzerklärungen.
- **Wear OS Data Layer / Google Play-Dienste:** Aktionen, Einstellungen und der letzte Status werden
  zwischen deinem eigenen Handy und deiner Uhr über die Google-Play-Dienste abgeglichen. Google ist
  der technische Kanal. Dafür gilt die [Datenschutzerklärung von Google](https://policies.google.com/privacy).
  `com.google.android.gms:play-services-wearable` ist proprietär (Android-SDK- / Google-Play-Dienste-Bedingungen),
  nicht Open Source.
- **Andere Apps öffnen:** Wenn du navigierst, übergibt EV Trigger Flows das Ziel an die App deiner Wahl (z. B. Google
  Maps oder Waze). Die App des Fahrzeugherstellers wird nur gestartet. Von Google Maps, Waze und der
  Tesla-App ist nichts in EV Trigger Flows enthalten.
- **Fehlerbericht (nur wenn du ihn antippst):** EV Trigger Flows zeigt den Bericht, kopiert ihn in die Zwischenablage
  und kann ihn mit einer App deiner Wahl teilen. Er enthält App- und Android-Version, Handymodell, Einstellungen,
  eine maskierte FIN und die Verbindungs-Logs, aber keinen Standort und keine Schlüssel. Gesendet wird nur, was du
  selbst verschickst.
- **Links:** Links zur Website öffnen sich im Browser. Dort gilt deren Datenschutzerklärung.

## Kinder

EV Trigger Flows richtet sich nicht an Kinder.

## Änderungen

Änderungen dieser Erklärung werden in dieser Datei im Repository der App veröffentlicht.

## Kontakt

juliandigitalproducts — [juliandigitalproducts+kontakt@gmail.com](mailto:juliandigitalproducts+kontakt@gmail.com)

Website: [evtriggerflows.de](https://evtriggerflows.de/)

EV Trigger Flows ist eine unabhängige App und steht in keiner Verbindung zu Tesla, Inc. „Tesla“ ist eine Marke von Tesla, Inc.
