# Build und Verifikation

Development branch, Main nur auf ausdrückliche Freigabe. Kein manuell ausgelöster Build/Tests/Flash durch den Assistenten.

Toolchain wie bereits im Rocky Speed Browser erprobt: AGP 9.5.0, Gradle 9.6.0, JDK 17, Android SDK 36.1/build-tools 36.1.0, min 28 / target 35, arm64-v8a und x86_64. Für AKTUELLE Android-16KB-Kompatibilität wird APK-Zipalign überprüft; native Gerätestabilität bleibt offen. Kein Gradle-Wrapper-JAR im Repo; CI nutzt den gepinnten Gradle-Setup.

CI-Push auf development:
1. `scripts/prepare_model.sh`: genau gepinnte Modelldatei mit offizieller SHA256, Labels, Metadaten, Apache-Text und Microsoft-Lizenzen; ausschließlich Build-Netz, keine laufzeitseitige Nachladung. Kein externes Skript ausführen. Die Modellgewichte sind nicht in Git gespeichert.
2. Host CPU-Smoke mit ONNX Runtime 1.32.0 und zwei synthetischen Eingaben: 7806 endliche Scores, unterschiedliche Ausgaben; keine Behauptung tatsächlicher Artbestimmung.
3. Java Unit Tests: Eingaben, RGB/NCHW, stabile Ranking-Softmax, Fehlerfälle sowie Gruppen-/Person-/Personentag-Berechnung.
4. Bei vollständig vorhandenen **Repository Secrets** `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` signierte Entwicklungs-APK; Secrets niemals in Repo oder Chat, nur direkt in GitHub Settings → Secrets and variables → Actions. Ohne alle vier Werte wird nur ein klar gekennzeichneter Debug-Test-Build erstellt; bei teilweiser Konfiguration kontrollierter Fehler.Debug-Key nicht für reguläre Updates verwenden.
5. Überprüfe tatsächliche APK-Dateien (Modelldigest, Label-/Lizenz-Digests, native ABI), Android-Berechtigungen ohne INTERNET, APK-Signatur und Zipalign. Prüfsumme/SIGNER/SIGNING-STATUS als Artefakt zusammen mit dem APK. Noch keine öffentliche Store-Veröffentlichung und kein Main-Push.

Echter Test: sofort nach Installation Flugmodus, Pflanzenfoto/Galerie öffnen, Modell initialisieren, Ergebnis als unbestätigte Vorschläge. Layout und Kontrast auf S22/Razr, Modellgröße/Tempo/RAM und Verhalten bei unleserlichen Fotos, fehlendem Speicher sowie App-Neustart. Packliste Personen/Tag und Bestandsabgleich prüfen. Eigenes Video importieren, Original testweise verschieben, App-Kopie abspielen (Android-Codec), Umbenennen, Entfernen nur App-Kopie. Keine echten Geräteprüfungen durch CI simuliert.

## CI-Korrektur nach Run #1 (31.12.2026)
Run 52863134407 / Commit 4c638c1963748f0fd44897c3920bb1660c200336 stoppte bei „Install Android SDK“ mit `sdkmanager: command not found` (Exit 127). Kein Modell-/Unit-Test, keine APK und keine Signaturprüfung wurden ausgeführt. Vor dem SDK-Installationsschritt wird nun wie im verifizierten Rocky-Speed-Browser-Workflow `android-actions/setup-android@v4` eingesetzt. Die 15 vorhandenen Unit-Tests werden zusätzlich über die XML-Reports gezählt; die Paketkennung, Versionsnummer, minSDK und Debug-Freiheit der signierten APK werden ausdrücklich geprüft. Toolchain-Versionen, App-Code und Modellassets unverändert. Nächster Dev-CI-Lauf offen.
