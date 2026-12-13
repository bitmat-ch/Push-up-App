# repz (Android)

Liegestütz- und Klimmzug-Tracker: Sessions mit 5 Sets und Pausen, Zählen per Nasentipp oder Näherungssensor.
Paket bleibt `app.liegestuetze` (sonst kein Update über ältere Versionen möglich).

## Bauen
Ohne Gradle (Google-Maven ist in der Build-Umgebung gesperrt), reines Java 8 mit Framework-Views:

    apt-get install apksigner zipalign dalvik-exchange aapt android-sdk-platform-23
    # android.jar API 35 zum Kompilieren:
    curl -o /home/user/sdk/platforms/android-35/android.jar https://raw.githubusercontent.com/Reginer/aosp-android-jar/main/android-35/android.jar
    KS_PASS=... VERSION_CODE=8 VERSION_NAME=0.5.0 ./build.sh   # -> build/Liegestuetze.apk

Signiert mit keystore/release.jks (nicht im Repo, Passwort per KS_PASS=... übergeben). Für Updates immer denselben Keystore verwenden,
sonst lässt Android das Update nicht über die alte Version installieren.
Keine Lambdas verwenden (dx kann sie nicht).

## Stand 0.2.0
- Übungen: Liegestütze (Zählen per Nasentipp/Näherungssensor) und Klimmzüge (Wiederholungen pro Satz von Hand eintragen).
- Liegestütz-Niveaus 1-1 bis 8-3 (Einfacher/Normal/Hart) mit den echten Werten der alten App. Pause: x-1 60 s, x-2 90 s, x-3 120 s.
- Aufstieg nach erfülltem Training: gleiche Schwierigkeit, nächste Stufe (x-1 -> x-2 -> x-3 -> (x+1)-1).
- Jeder Pegel ist bearbeitbar (Sätze, Wiederholungen, Pause, letzter Satz offen); eigene Pegel mit Vorlagen aus dem Maximaltest (data/Presets.java).
- Statistik je Übung: Monats- und Jahresansicht, Monats- und Jahressumme, Balken nach Sätzen eingefärbt.

## Stand 0.2.3
- CSV-Export (Einstellungen -> Als CSV exportieren): eine Zeile pro Training, Spalten Datum;Uhrzeit;Übung;Art;Pegel;Gesamt;Ziel gesamt;Ziel erreicht;Satz 1..n;Ziel Satz 1..n. Trennzeichen ";", UTF-8 mit BOM.
- Freies Training mit mehreren Sätzen ("Neuer Satz"). Rekord im freien Training = meiste Wiederholungen in einem Satz.

## Stand 0.3.0
- Maximaltest auf der Startseite (je Übung): ein Satz so viele wie möglich, wird als Session "TEST" gespeichert.
- Empfehlung (data/Recommender.java): Einstiegspegel x-1 mit dem meisten Volumen, dessen größter Satz <= 70 % des Maximums ist. Alternativ eigener Pegel mit vorbelegtem Maximum.

## Stand 0.4.0
- Zweisprachig: Deutsch/Englisch (Einstellungen > Sprache, Standard = Systemsprache). Texte über L.t("de","en").
- Ziele: Monats- und Jahresziel je Übung (Tipp auf das Zielfeld der Startseite), Anzeige "noch X pro Tag" inkl. heute, Vorsprung/Rückstand.
- Metriken: Zeitstempel je Wiederholung, Satzbeginn/-ende, Sessiondauer; Statistik zeigt Trainingszeit Monat/Jahr/gesamt und Sekunden pro Wiederholung.
- Export: Trainings-CSV, Detail-CSV (eine Zeile pro Wiederholung), FIT-Dateien für Strava/Garmin. GPX passt nicht (reines GPS-Format); FIT trägt Sätze (set-Message, Kategorie push_up/pull_up) ohne GPS. Strava: Upload über strava.com/upload/select.
- Automatischer Export in einen wählbaren Ordner (Storage Access Framework) nach jedem Training.
- Geführter Modus (Tempo unten-Pause-oben-Pause in s, Ton-Signale), Expert-Parameter pro Pegel. Vorgaben nach Wilk et al. 2021 (PMC8310485): Niveau 1-3 3-1-1-0, 4-6 2-0-1-0, 7-8 1-0-1-0, Klimmzüge 2-0-1-1.
- Sensor-Kalibrierung: Fern/Nah messen -> Schwelle in der Mitte, Zählsperre 200-1500 ms. Viele Handys liefern nur 0/5 cm (binär), dann bringt die Schwelle nichts, die Sperre schon.
- Daten zurücksetzen: nur Trainings oder alles (zweistufige Bestätigung).
- build.sh bricht bei javac-Fehlern ab.

## Annahmen
- Klimmzug-Niveaus: Liegestütz-Werte x 0,35 (geschätzt, mit ≈ markiert, frei änderbar). Start: Niveau 1-1 (Normal).
- Letzter Satz der eingebauten Niveaus ist offen ("mindestens").
- Kalorien: 0,4 kcal pro Liegestütz, 1 kcal pro Klimmzug.
- Zählsperre 600 ms, damit Tipp und Sensor nicht doppelt zählen.
- Erinnerung: Standard 18:00 täglich, entfällt, wenn heute schon trainiert wurde.
- Daten nur lokal (files/sessions.json, Pegel in SharedPreferences "plans").
- Alte Trainings ohne Zeitstempel: FIT schätzt 2 s pro Wiederholung und 60 s Pause.
- Zielanzeige pro Tag = ceil(Rest / verbleibende Tage inkl. heute).

## Stand 0.5.0: Design „Nachtlauf“
- Eigenes Design: dunkel mit Mint-Akzent (#3DDC97), heller Modus; Erscheinungsbild in den Einstellungen (wie System / Dunkel / Hell). Farben und Helfer in `Ui.java` (`Ui.init(this)` vor `super.onCreate`).
- Titelschrift Sora (assets/fonts, SIL OFL), App-Name „repz“, neues Icon.
- Begriffe: Session (Training), Freies Set (Praxis), Logbuch (Statistik), Level x.y · Basis/Plus/Max (Niveau/Pegel), Set (Satz), Peak (Rekord), Max-Check (Maximaltest), Push/Pull.
- Startseite: Ring „heute“, Peak/Ø/Gesamt, Ziele, Wochenbalken, „Session starten“, Kacheln.
- Zählen: große Tippfläche (`CounterPadView`) von der Set-Leiste bis unten; die ganze Zone über der Zahl zählt mit.
- Logbuch: Monats-Heatmap, Balken nach Sets, Tag antippen = Tagesdetails (`stats/DayActivity`: Sets mit Ziel, Zeiten pro Set, Dauer).
