# Entwicklungsübergabe – 31.12.2026

- [x] Nutzer legt öffentliches Repository 13HN2709/Rocky-Survival an; main enthält nur ursprüngliche README, Commit 43993551323301648ec4341ae53d4b8f63faf4cb. Branch development von genau diesem Commit angelegt.
- [x] Wunsch: Outdoor-/Tag-X-Farbwelt (Waldgrün, Oliv, Sand, Orange), AIO offline. Größe des Modells zweitrangig. Eigene Videos im privaten internen Speicher, auch nach Verschieben/Löschen der Originale, benennen, offline abspielen. Packliste für Anzahl Personen und Tage, gemeinsam genutzte Ausrüstung nicht mit Personen multiplizieren, individuelle Empfehlungen und Equipment-Bestand. Keine persönlichen Inventarangaben oder Medien öffentlich gespeichert, nur generische Templates.
- [x] Offizielles Modell und geordnete Namensliste tatsächlich heruntergeladen und Digests geprüft, 79.237.195 Bytes und 7.806 Klassen; keine manuell ausgeführten Inferenz-/Softwaretests. Modellassets beim CI-Build aus unveränderlicher Revision nach SHA-Prüfung in die APK. Lizenz-/Security-/Gerätenachweise siehe SAFETY_AND_SOURCES.md.
- [x] Arbeitsdateien für erste native Oberfläche, Offline-Inferenz, Pack-/Inventar und private Videokopien, Unit-/Smoke-Tests und automatischen CI-Workflow vorbereitet. App-Lizenz noch nicht entschieden, keine stillschweigende GPL/Apache-Lizenzierung des eigenen Projekts. Keine finale Release-Veröffentlichung.
- [ ] CI-Ergebnis abwarten, tatsächliche Testergebnisse/Signerstatus und Größe/Hashes verifizieren; Nutzer richtet Signing Secrets in GitHub ein. Danach Android-Ersttest im Flugmodus. Weitere Module in ROADMAP.md, fachliche Sicherheitsinformationen erst nach Quellenprüfung.

## Nach Run #1 – CI-Infrastruktur
- [x] Job-Log geprüft: SDK-Manager fehlte (Exit 127), alle eigentlichen App-/Modellprüfungen übersprungen; keine APK erzeugt.
- [x] SDK-Setup wie im bereits grün verifizierten Schwesterprojekt ergänzt; CI-Reportprüfung (mindestens 15 Tests, keine Fehler/Skips), Paket-/Versions-/Debug-Prüfung ergänzt. Nur Development, keine Änderungen am App-Code und an Main.
- [x] Nutzer meldet Signing-Secrets in GitHub eingerichtet; Werte wurden nicht eingesehen. Signer noch nicht verifiziert.
- [ ] Automatisch folgenden CI-Lauf einschließlich Modell-Smoke, Android-Tests, Signatur, APK-Hash und Artefakt verifizieren. Echte Gerätetests bleiben offen.
