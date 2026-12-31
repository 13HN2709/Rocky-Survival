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

## 31.12.2026 – erster Nutzer-Gerätetest Pflanzenkamera / Galerie
- [x] Nutzer zeigt erfolgreiche Auswertung in 0.1.3 auf Android anhand eines Beispielbildes, dessen Bildbeschriftung Hain-Wachtelweizen (Melampyrum nemorosum) lautet. Top-1 Melampyrum catalaunicum Freyn, Modellwert 71,4 %, weitere Kandidaten angezeigt. Tatsächlicher Bildimport, Inferenz und Anzeige funktionieren für diesen Test; kein unabhängig botanisch bestimmtes Referenzbild, WLAN-Symbol sichtbar, Flugmodus separat prüfen. Foto/Screenshots nicht in dieses öffentliche Repo übernommen.
- [x] Botanische Namensprüfung: Kew POWO führt M. catalaunicum Freyn als Synonym von M. nemorosum subsp. catalaunicum; die Unterart ist in Nordostspanien heimisch. Artzuordnung damit zur Bildbeschriftung auf übergeordneter Artebene konsistent, Unterart und richtige Pflanzenbestimmung jedoch nicht bestätigt. Gepinnte Modell-Labeldatei nochmals tatsächlich heruntergeladen und SHA256 1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41 verifiziert. Melampyrum nemorosum L. selbst ist nicht als eigener Label-Eintrag vorhanden; M. catalaunicum dagegen schon. Modellabdeckung Südwesteuropa dokumentiert.
- [ ] Atlas-Ausbau: verifizierte akzeptierte Namen/Synonyme und deutsche Trivialnamen, regionale Abdeckung klar kennzeichnen; ursprüngliches Modell-Label niemals stillschweigend entfernen, Unterart nicht als sichere Erkennung behaupten. Keine Verzehrfreigabe. Weitere echte Geräte- und Offline-Funktionsprüfungen offen. Nur Dokumentation, kein zusätzlicher Build.

## 31.12.2026 – weitere Bildtests und größere Modelle
- [x] Pyrenäen-Drachenmaul: Top-1 andere Art 8,4 %; Gänseblümchen: Bellis perennis Rang 2 (17,2 %), Bellis annua davor 21,4 %. Auswertungen am Gerät funktionieren, keine sichere Artbestimmung. Details und Anbieter-/Taxonomiequellen in [MODEL_QUALIFICATION.md](MODEL_QUALIFICATION.md).
- [x] Nutzer akzeptiert größere Offline-Modelle ohne Größenlimit und wünscht in-App-Einstellungen zum Modellwechsel; optionaler Online-Modus für Alltag, niemals Voraussetzung für Tag X. Vorschläge Deutschland/BioCLIP, größerer Pl@ntNet-Teacher sowie Online-Pl@ntNet mit persönlichem API-Key und ausdrücklicher Fotoübertragung. Keine Änderung der bislang Internet-berechtigungsfreien App.
- [x] Teacher-Metadaten und 7806/7806 geordnete Labels tatsächlich verglichen. Separates Dev-CI-Exportpaket vorbereitet, kein Android-Build ausgelöst, keine manuell ausgeführten Modelle/Tests. App-Code, Signatur und Main unverändert.
- [ ] Teacher-Qualifizierung verifizieren, erst danach optionalen präziseren Gerätemodus bereitstellen; deutsche Artenliste und Online-Modul separat fachlich/technisch qualifizieren.
