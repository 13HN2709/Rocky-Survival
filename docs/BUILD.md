# Build und Verifikation

Development branch, Main nur auf ausdrückliche Freigabe. Kein manuell ausgelöster Build/Tests/Flash durch den Assistenten.

Toolchain wie bereits im Rocky Speed Browser erprobt: AGP 9.5.0, Gradle 9.6.0, JDK 17, Android SDK 36.1/build-tools 36.1.0, min 28 / target 35, arm64-v8a und x86_64. Für AKTUELLE Android-16KB-Kompatibilität wird APK-Zipalign überprüft; native Gerätestabilität bleibt offen. Kein Gradle-Wrapper-JAR im Repo; CI nutzt den gepinnten Gradle-Setup.

CI-Push auf development:
1. `scripts/prepare_model.sh`: genau gepinnte Modelldatei mit offizieller SHA256, Labels, Metadaten, Apache-Text und Microsoft-Lizenzen; ausschließlich Build-Netz, keine laufzeitseitige Nachladung. Kein externes Skript ausführen. Die Modellgewichte sind nicht in Git gespeichert.
2. Host CPU-Smoke mit ONNX Runtime 1.32.0 und zwei synthetischen Eingaben: 7806 endliche Scores, unterschiedliche Ausgaben; keine Behauptung tatsächlicher Artbestimmung.
3. Java Unit Tests: Eingaben, RGB/NCHW, stabile Ranking-Softmax, Fehlerfälle sowie Gruppen-/Person-/Personentag-Berechnung.
4. Bei vollständig vorhandenen **Repository Secrets** `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` signierte Entwicklungs-APK; Secrets niemals in Repo oder Chat, nur direkt in GitHub Settings → Secrets and variables → Actions. Ohne alle vier Werte wird nur ein klar gekennzeichneter Debug-Test-Build erstellt; bei teilweiser Konfiguration kontrollierter Fehler.Debug-Key nicht für reguläre Updates verwenden.
5. Überprüfe tatsächliche APK-Dateien (Modelldigest, Label-/Lizenz-Digests, native ABI), Android-Berechtigungsallowlist (seit optionalem Online-Modul INTERNET ausdrücklich zugelassen, keine ACCESS_NETWORK_STATE oder breiten Rechte), APK-Signatur und Zipalign. Prüfsumme/SIGNER/SIGNING-STATUS als Artefakt zusammen mit dem APK. Noch keine öffentliche Store-Veröffentlichung und kein Main-Push.

Echter Test: sofort nach Installation Flugmodus, Pflanzenfoto/Galerie öffnen, Modell initialisieren, Ergebnis als unbestätigte Vorschläge. Layout und Kontrast auf S22/Razr, Modellgröße/Tempo/RAM und Verhalten bei unleserlichen Fotos, fehlendem Speicher sowie App-Neustart. Packliste Personen/Tag und Bestandsabgleich prüfen. Eigenes Video importieren, Original testweise verschieben, App-Kopie abspielen (Android-Codec), Umbenennen, Entfernen nur App-Kopie. Keine echten Geräteprüfungen durch CI simuliert.

## CI-Korrektur nach Run #1 (31.12.2026)
Run 52863134407 / Commit 4c638c1963748f0fd44897c3920bb1660c200336 stoppte bei „Install Android SDK“ mit `sdkmanager: command not found` (Exit 127). Kein Modell-/Unit-Test, keine APK und keine Signaturprüfung wurden ausgeführt. Vor dem SDK-Installationsschritt wird nun wie im verifizierten Rocky-Speed-Browser-Workflow `android-actions/setup-android@v4` eingesetzt. Die 15 vorhandenen Unit-Tests werden zusätzlich über die XML-Reports gezählt; die Paketkennung, Versionsnummer, minSDK und Debug-Freiheit der signierten APK werden ausdrücklich geprüft. Toolchain-Versionen, App-Code und Modellassets unverändert. Nächster Dev-CI-Lauf offen.

## Run #2 – Offline-Berechtigungsprüfung (31.12.2026)
Run 52865433942 / Commit b2ad2c8e902a55875d0b62e8daa602f72b440809: SDK erfolgreich, gepinnte Modelldatei/7806 Labels und Lizenzen validiert, ONNX-CPU-Smoke auf zwei synthetischen Inputs bestanden (7806 endliche Scores), 15 Java-Tests ohne Fehler/Skips, assembleRelease erfolgreich. Die APK-Asset-Hashprüfung und beide ABI-Varianten bestanden. Die strikte APK-Prüfung stoppte jedoch vor Signatur-/Zipalign-/Artefaktprüfung: zusammengeführtes Manifest enthielt INTERNET und ACCESS_NETWORK_STATE. Der eigene Java-Code benötigt keine Netz-API; die Bibliotheksberechtigungen werden jetzt explizit mit Androids [Manifest-Merge-Regeln](https://developer.android.com/build/manage-manifests#merge_rule_markers) entfernt. Die Prüfung erlaubt nur die AndroidX-interne DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION; zusätzliche Berechtigungen verhindern die Auslieferung. Keine Abschwächung der Offline-Anforderung. App-Logik, Modell und Signing unverändert. Lauf #3 offen.

## Run #3 – erstes grünes signiertes Entwicklungspaket
- [x] [CI-Run 52866989900](https://github.com/13HN2709/Rocky-Survival/actions/runs/52866989900), Job 163662622025, APK-Quellcommit 138b094120f85905d3fd18d40e247342f092e34e; Erfolg laut vollständigem Job-Log.
- [x] Gepinnte Modell-/Label-/Metadaten-/Lizenz-Hashes und zwei native ABI-Dateien im APK verifiziert. ONNX CPU-Smoke: 7806 endliche Werte je synthetischer Eingabe. Unit-Tests 15/15, keine Fehler/Skips. Keine echte Pflanzenbestimmungsprüfung.
- [x] Berechtigungsallowlist: ausschließlich AndroidX-interne DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. Kein INTERNET/ACCESS_NETWORK_STATE. APK ID de.firetvstick2k2.rockysurvival, Version 0.1.3 (Code 3), minSDK 28.
- [x] APK-Signatur v2, Zertifikat-SHA256 `c60dfdc891073bc345a1f71a7e7132b14e85d8073a276b97d25eb2f6f473a74a`, kein Debug-Zertifikat/Debug-Flag, Zipalign 16K und interne APK-SHA256-Prüfung erfolgreich. Signaturstatus und SHA256SUMS im ZIP.
- [x] [Rocky-Survival-build-3.zip](https://github.com/13HN2709/Rocky-Survival/actions/runs/52866989900/artifacts/18287888818) 105.266.167 Bytes, ZIP SHA256 `869f6d69888588d036e17831b28c0fc6d69485825bb23d9057925e0a6506826f`; API/Job-Log stimmen überein. Artefakt läuft am 07.01.2027 ab. Kein Store-Release.
- [ ] Gerätetest im Flugmodus; echte Pflanzenerkennung, App-Stabilität, Packliste und Videoimport noch nicht bestätigt.

## Optionaler Online-Modus – neuer Nutzerwunsch
- [x] Manifest erhält bewusst INTERNET, weiterhin ACCESS_NETWORK_STATE entfernt, usesCleartextTraffic=false, kein neuer Standort-/Kamera-/Speicherzugriff. #3 war vollständig netzberechtigungsfrei; jetzt benötigt die kombinierte AIO eine Netzberechtigung ausschließlich für ausdrücklich bestätigt gewählte Online-Bilder. Gate prüft genau erlaubte eigene AndroidX-Receiver-Berechtigung und INTERNET; andere Berechtigungen verhindern Auslieferung.
- [x] 9 zusätzliche Hostfälle (6 Mode/Endpoint/Key/Fehler/Unklarheit, 3 Provider-JSON-Mock) ergänzen 15 bestehende; mindestens 24 Tests, kein manuell ausgeführter Netzwerk-/Build-/Gerätetest. org.json:json 20250517 ausschließlich Testabhängigkeit, Android nutzt System-JSON.
- [ ] Live-API erst am Gerät mit eigenem Nutzer-Key, pro Bild bestätigen oder abbrechen; Offline im Flugmodus, kein Netzfallback, HTTP 401/403/429-Fehlermeldungen, Schlüsselersatz/-löschung und Online/Offline-Umschalten testen. Nicht als neue Store-Version ausgegeben.
