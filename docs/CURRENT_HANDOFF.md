# Entwicklungsübergabe – 31.12.2026

- [x] Nutzer legt öffentliches Repository 13HN2709/Rocky-Survival an; main enthält nur ursprüngliche README, Commit 43993551323301648ec4341ae53d4b8f63faf4cb. Branch development von genau diesem Commit angelegt.
- [x] Wunsch: Outdoor-/Tag-X-Farbwelt (Waldgrün, Oliv, Sand, Orange), AIO offline. Größe des Modells zweitrangig. Eigene Videos im privaten internen Speicher, auch nach Verschieben/Löschen der Originale, benennen, offline abspielen. Packliste für Anzahl Personen und Tage, gemeinsam genutzte Ausrüstung nicht mit Personen multiplizieren, individuelle Empfehlungen und Equipment-Bestand. Keine persönlichen Inventarangaben oder Medien öffentlich gespeichert, nur generische Templates.
- [x] Offizielles Modell und geordnete Namensliste tatsächlich heruntergeladen und Digests geprüft, 79.237.195 Bytes und 7.806 Klassen; keine manuell ausgeführten Inferenz-/Softwaretests. Modellassets beim CI-Build aus unveränderlicher Revision nach SHA-Prüfung in die APK. Lizenz-/Security-/Gerätenachweise siehe SAFETY_AND_SOURCES.md.
- [x] Arbeitsdateien für erste native Oberfläche, Offline-Inferenz, Pack-/Inventar und private Videokopien, Unit-/Smoke-Tests und automatischen CI-Workflow vorbereitet. App-Lizenz noch nicht entschieden, keine stillschweigende GPL/Apache-Lizenzierung des eigenen Projekts. Keine finale Release-Veröffentlichung.
- [x] CI-Ergebnis, Signer und Artefakt in Run #3 verifiziert (siehe unten). Android-Ersttest im Flugmodus noch offen. Weitere Module in ROADMAP.md, fachliche Sicherheitsinformationen erst nach Quellenprüfung.

## Nach Run #1 – CI-Infrastruktur
- [x] Job-Log geprüft: SDK-Manager fehlte (Exit 127), alle eigentlichen App-/Modellprüfungen übersprungen; keine APK erzeugt.
- [x] SDK-Setup wie im bereits grün verifizierten Schwesterprojekt ergänzt; CI-Reportprüfung (mindestens 15 Tests, keine Fehler/Skips), Paket-/Versions-/Debug-Prüfung ergänzt. Nur Development, keine Änderungen am App-Code und an Main.
- [x] Nutzer meldet Signing-Secrets in GitHub eingerichtet; Werte wurden nicht eingesehen. Signer in Run #3 verifiziert.
- [x] Automatisch folgenden erfolgreichen CI-Lauf #3 vollständig verifiziert. Echte Gerätetests bleiben offen.

## Nach Run #2 – tatsächliche Prüfungen und Offline-Gate
- [x] SDK-Setup funktioniert, ONNX-Host-Smoke mit 7806 Outputs pro synthetischer Eingabe, Modell-/Label-/Lizenzdigests und 15/15 Unit-Tests; assembleRelease erfolgreich. Modell und native ABI-Dateien im APK verifiziert.
- [x] CI hat die Auslieferung wegen transitive INTERNET/ACCESS_NETWORK_STATE-Berechtigungen gestoppt. Manifest entfernt beide ausdrücklich, APK-Prüfung akzeptiert nur die eigene AndroidX-interne Receiver-Berechtigung. Keine Netz-API im eigenen Java-Code gefunden; echte Offline-Nutzung weiterhin am Gerät prüfen.
- [x] #3: vollständige Prüfung des zusammengeführten Manifests, Signatur, Zipalign, SHA256 und Artefakt. Keine Auslieferung von #2, kein Main-Push.

## Nach Run #3 – 0.1.3 Testpaket verfügbar
- [x] APK-Quellcommit 138b094120f85905d3fd18d40e247342f092e34e (Tree d97f90510ce688524d0b88a1972cefce5224559d), 15/15 Tests, ONNX-Smoke und Hashes, keine Netzberechtigungen in der APK, Signatur v2 mit eingerichtetem Zertifikat, Zipalign und SHA256 erfolgreich. [Verifizierter ZIP-Download](https://github.com/13HN2709/Rocky-Survival/actions/runs/52866989900/artifacts/18287888818) (105 MB, bis 07.01.2027). Details in BUILD.md.
- [ ] Nutzer-Gerätetest: Flugmodus direkt beim Erststart, Foto/Kamera, Packliste Personen×Tage, Video importieren und Original verschieben. Nicht als Verzehrfreigabe verwenden; spätere Fachmodule geplant.
- [x] Main unverändert; nach dem Build nur Dokumentation des tatsächlichen Ergebnisses, kein zusätzlicher Build angestoßen.
