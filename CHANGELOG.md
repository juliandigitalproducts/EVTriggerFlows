# Changelog

## 0.1.10

- Google Play: EV Trigger Flows kommt in den Play Store, als Einmalkauf für Handy und Uhr zusammen. Die APK von
  evtriggerflows.de bleibt kostenlos.
- Google Play: In der Play-Version reagiert „Bei Annäherung entriegeln“ nur, solange die App geöffnet ist. Die APK
  kann das weiterhin auch im Hintergrund.
- Uhr: Lange Namen wie „Verriegeln“ passen jetzt in die Kacheln des Rasters, und die Vorschau in der Kachel-Auswahl
  zeigt die echte Kachel.

## 0.1.9

- Uhr: Die Kachel zeigt jetzt das App-Symbol, und in der Kachel-Auswahl erscheint eine echte Vorschau der Kachel
  (Deutsch und Englisch).

## 0.1.8

Ältere Versionen wurden aus Kompatibilitätsgründen entfernt. Bitte diese Version neu installieren, falls sich die alte
nicht aktualisieren lässt.

EV Trigger Flows macht dein Handy und deine Wear-OS-Uhr zur schnellen Fernbedienung und Automatisierungs-Zentrale für
dein Tesla-Fahrzeug: ein Tipp, ein Widget, eine Routine oder ein NFC-Tag, und das Auto tut, was du willst. Ohne
Tesla-Konto in der App, ohne Fleet API und ohne Cloud. EV Trigger Flows steht in keiner Verbindung zu Tesla, Inc.

### Downloads: welche Datei passt?

- **Handy:** `EVTriggerFlows-Phone-arm64-v8a-0.1.8.apk` für fast alle aktuellen Handys (64 Bit).
  `EVTriggerFlows-Phone-armeabi-v7a-0.1.8.apk` nur für ältere Geräte mit 32-Bit-System.
- **Uhr (Wear OS):** `EVTriggerFlows-Wear-arm64-v8a-0.1.8.apk` für Uhren mit 64-Bit-System,
  `EVTriggerFlows-Wear-armeabi-v7a-0.1.8.apk` für Uhren mit 32-Bit-System (z. B. Galaxy Watch 4 bis 6).
  Lässt sich eine Datei nicht installieren, die andere nehmen.
- Handy und Uhr immer in derselben Version installieren.

### Direkte Steuerung per Bluetooth

- EV Trigger Flows spricht direkt per Bluetooth Low Energy mit dem Auto, über Teslas öffentlich dokumentiertes
  Fahrzeugbefehl-Protokoll. Keine Server, kein ständiges Abfragen über das Internet.
- Ver- und Entriegeln, Fahrer- und Beifahrertür öffnen, Kofferraum öffnen und schließen, Frunk, Fenster lüften
  oder schließen, Ladeklappe öffnen und schließen.
- Klima ein/aus, Temperatur für Fahrer und Beifahrer, Enteisen, Klima halten, Hundemodus, Campingmodus,
  Bioschutz-Modus, Überhitzungsschutz (auch nur Lüfter), Lenkradheizung.
- Sitzheizung für jeden Sitz, Sitzbelüftung vorne, Sitz-Automatik.
- Laden starten und stoppen, Ladelimit und Ladestrom einstellen.
- Musik (Play/Pause, nächster und vorheriger Titel), Lautstärke, Wächtermodus, Hupen, Lichthupe, Aufwecken,
  Fahren ohne Schlüssel.
- Die Bluetooth-Steuerung ist zunächst aus. Einschalten unter Einstellungen → Verhalten, Status, Bluetooth & NFC,
  Fahrzeug mit FIN anlegen und das Handy einmal mit deiner Schlüsselkarte koppeln. Der Schlüssel des Handys bleibt
  im Android Keystore.
- Manche Funktionen gibt es nur bei bestimmten Fahrzeugen.

### App-Verknüpfungen und Navigation (auch ohne Bluetooth)

- Tesla-App öffnen, wenn möglich direkt bei Laden, Klima, Steuerung oder Standort.
- Nach Hause, zur Arbeit oder zu jeder Adresse navigieren, mit Google Maps, Waze oder der Standard-App; Ziel teilen.
- Heim- und Arbeitsadresse allgemein oder je Fahrzeug hinterlegen.

### Live-Status

- Akku, Reichweite, Innen- und Außentemperatur, Verriegelung, Türen, Fenster, Ladeklappe, Sitzheizung,
  Lautstärke und aktueller Titel.
- Beim Laden: Leistung in kW, Zeit bis voll, Ladelimit und Ladestrom; die Werte zählen zwischen zwei Abfragen weiter.
- Du bestimmst, wann gelesen wird: Akkuschutz (nur beim Herunterziehen), Smart oder festes Intervall.
  Automatische Abfragen wecken das Auto nie.

### Design, Kacheln und Fahrzeugansicht

- Zwei Designs, jeweils hell und dunkel: Neon und Material.
- Tabs Favoriten, Fahrzeug und Einstellungen. Jede Kachel lässt sich verschieben, entfernen oder zu den Favoriten
  hinzufügen (lange drücken für den Bearbeitungsmodus).
- Mehrfach-Kacheln fassen zusammengehörige Aktionen zusammen (Sitze, Klima, Laden, Türen …) und zeigen den Zustand
  des Autos; Schieberegler senden erst beim Loslassen. 2 bis 6 Kacheln pro Reihe oder automatisch.
- Dein Auto im Akkuring mit Ladelimit-Markierung und Ladeanimation, als drehbares 3D-Auto oder ruhige 2D-Seitenansicht,
  mit Vollbild, Zoom und leuchtenden Punkten zum Antippen. Jede Aktion hat ihre eigene Animation.
- Karosserien für Model 3, Model Y, Model S, Model X, Cybertruck und Roadster, mit eigener Farbe je Fahrzeug.
- Tablet-Layout: das Auto links, die Kacheln rechts.

### Mehrere Fahrzeuge, Auto finden und Annäherung

- Mehrere Fahrzeuge anlegen und zwischen ihnen wechseln.
- Auto finden: Kompass zum zuletzt bekannten Parkplatz (Position beim letzten Bluetooth-Kontakt oder von Hand
  gespeichert), Anzeige in Karten.
- Entriegeln beim Herangehen (optional): einmal entriegeln, wenn du mit dem Handy auf das Auto zugehst, mit einstellbarer
  Entfernung von etwa 2 bis 20 m. Ist das Handy gesperrt, fragt EV Trigger Flows vorher per Benachrichtigung.

### Automatisierung

- Samsung Routinen (empfohlen): Routinen starten die App-Verknüpfungen von EV Trigger Flows.
- Verknüpfungen auf dem Startbildschirm, App-Icon-Menü mit bis zu 4 Aktionen.
- Widgets: Status, bis zu 8 Aktionen und Auto finden, jeweils Neon oder Material, hell oder dunkel.
- Tasker und andere Apps über Broadcasts, optional mit Verzögerung; auf Wunsch sendet EV Trigger Flows nach jeder
  Statusabfrage einen Status-Broadcast (standardmäßig aus).
- EV Trigger Flows aktiv oder passiv schalten, auch per Routine: Automationen laufen nur im aktiven Zustand.

### NFC

- NFC-Tags beschreiben: Tag antippen und die gewählte Aktion läuft. Jedes Tag hat ein eigenes Token, alle Tags lassen
  sich auf einmal ungültig machen, kritische Aktionen von einem Tag fragen immer nach.
- Handy als NFC-Schlüsselkarte am Kartenleser des Autos (wo das Handy Kartenemulation unterstützt), mit geführter
  Einrichtung. Es antwortet nur, solange das Handy entsperrt ist.

### Wear OS

- Eigene Uhr-App: große Kacheln auf dem ersten Bildschirm, Statuskarte, alle weiteren Aktionen als Liste,
  Komplikationen für jedes Zifferblatt und eine Kachel für das Karussell.
- Standardmäßig über das Handy; mit „Uhr koppeln“ bekommt die Uhr einen eigenen Schlüssel und steuert das Auto direkt
  per Bluetooth, auch ohne Handy (Wear OS 4 oder neuer).
- Uhr als NFC-Schlüsselkarte, Einrichtung vom Handy aus.
- Kritische Aktionen brauchen auf der Uhr einen zweiten Tipp und laufen nie bei gesperrter Uhr.
- Alles wird vom Handy aus eingerichtet und automatisch auf die Uhr übertragen.

### Sicherheit

- Jede Anfrage wird vor dem Ausführen von einer zentralen Regel geprüft. Jede Aktion hat ihr eigenes Token, damit eine
  Verknüpfung, ein Widget, eine Routine oder ein NFC-Tag nur genau die Aktion auslösen kann, für die sie gemacht wurde.
- Kritische Aktionen (Entriegeln, Kofferraum, Frunk, Ladeklappe, Fenster lüften, Wächtermodus aus) fragen nach, außer
  du erlaubst sie ausdrücklich; Apps ohne Token können sie nie auslösen.
- Optional biometrische Sperre: Fingerabdruck oder Gesicht vor kritischen Aktionen.

### Ausprobieren, Einrichtung und Hilfe

- Demo-Modus: ein ausgedachtes, verbundenes Model Y zum Ausprobieren ohne Auto. Es wird nichts gesendet.
- Anleitung und Einrichtung: zu jedem Thema die Schritte und Knöpfe, die direkt hinführen, mit Live-Status.
- Einstellungen sichern: Export und Import für den Umzug auf ein anderes Handy (Fahrzeugschlüssel sind nicht in der
  Datei und werden auf dem neuen Handy einmal neu angelernt).
- Fehlerbericht teilen oder kopieren (die FIN wird gekürzt, Schlüssel und Tokens sind nicht enthalten).
- Deutsch und Englisch, je nach Systemsprache. Open-Source-Lizenzen und Datenschutzerklärung in der App.

### Neu in dieser Version

- Für Handy und Uhr gibt es jetzt je eine Datei für 64-Bit- (arm64-v8a) und 32-Bit-Geräte (armeabi-v7a). Für das
  Handy gab es bisher nur eine 64-Bit-Datei.
- Neue Versionsnummerierung ab 0.1.8 (vorher 1.0.x). Installierte Versionen lassen sich normalerweise direkt mit
  dieser Version aktualisieren; sonst die alte App deinstallieren und diese Version neu installieren.
