# Rocky Survival – Outdoor & Tag X

**Dein Offline-Begleiter für Natur, Camping und Notfallvorsorge.**

Waldgrün, Oliv, Sand und warme Orange-Akzente; große Bedienelemente, klarer Text, Warnfarbe nur für Warnungen. Für Android 9+ (API 28; arm64-v8a und x86_64). Offline ist Standard. Der bewusst wählbare Online-Pflanzenmodus verwendet ausschließlich nach Einzelbestätigung HTTPS; das kombinierte APK besitzt deshalb die Internetberechtigung. Die Offline-Grundfunktionen bleiben unabhängig vom Netz.

## Erkennungseinstellungen (Entwicklung, 31.12.2026)

- Offline-Pl@ntNet bleibt standardmäßig ausgewählt. In Einstellungen → Pflanzenerkennung stehen zusätzlich **Online Mitteleuropa (für Deutschland empfohlen)** und **Online Weltflora** zur Auswahl; Empfehlung bezieht sich auf regionale Artenliste, nicht bewiesene Trefferquote. Eigener Pl@ntNet-API-Key, in der App verschlüsselt, kein eingebauter gemeinsamer Schlüssel. Pro Foto ausdrückliche Bestätigung; kein automatischer Online-Fallback. Deutsche/Trivialnamen aus Anbieterantwort, wenn verfügbar; unsichere Vorschläge werden deutlich markiert, keine Ergebnisfreigabe. Zweiter lokaler Modus **Offline ViT-B Genau (TEST)** ist nach technischem Exportvergleich vorbereitet: gleiche 7.806 Klassen, Modell im APK, kein Download beim Start. Reale Gerätegenauigkeit/Tempo und Deutschland-Offline-Vergleich bleiben offen.
- Der optionale Online-Modus sendet nur nach Zustimmung die neu codierten Bildpixel (JPEG, ohne EXIF, GPS oder ursprünglichen Dateinamen) per HTTPS an Pl@ntNet. [API-Konditionen](https://my.plantnet.org/pricing) · [Anbieterbedingungen](https://my.plantnet.org/terms_of_use). Kein automatischer Key-Test, keine Serveranfrage durch bloße Auswahl. Online-Gerätetest offen.

## Erstes Entwicklungs-Arbeitspaket (31.12.2026)

- [x] Startseite mit eigenem Outdoor-Design und transparent gekennzeichneten geplanten Modulen.
- [x] Pflanzenkamera / Foto aus Galerie: lokale ONNX-Inferenz mit Pl@ntNet MobileNetV4-Hybrid-M (7.806 Modellklassen aus Südwesteuropa). Fünf unbestätigte wissenschaftliche Artvorschläge, Modellwerte und Gattung/Familie. Keine automatische Verzehrfreigabe. Modell, Namen und Lizenztext bei Build in der APK mitgeliefert; keine nachträgliche Internetverbindung erforderlich.
- [x] Drei individuelle Packlisten (Tageswanderung, Übernachtung, Notfallvorsorge), Personenanzahl und Tage. Bedarf = Gruppenmenge, pro Person oder pro Person/Tag. Eigene Einträge, Bestand und Packzustand lokal bearbeiten. Mengen sind Planungseinheiten, keine Empfehlungen für Wasser-/Kalorienbedarf.
- [x] Mein Equipment: gemeinsamer lokaler Bestand für die Gegenstände in den Packlisten.
- [x] Eigene Videos: vom Handy importierte Kopien im privaten internen App-Speicher, frei benennen, alphabetisch anzeigen, abspielen und nach Bestätigung die App-Kopie entfernen. Originaldateien bleiben unverändert. Kein Upload. Die Wiedergabe hängt von den Android-Codecs ab.
- [x] Automatisch ausgelöste CI: Build 0.1.3, 15/15 Unit-Tests, ONNX-Funktionsprüfung auf synthetischen Inputs, signierte APK, Modell-Assets und Offline-Berechtigungen geprüft. [Entwicklungs-Testpaket (ZIP, ca. 105 MB, zeitlich begrenzt)](https://github.com/13HN2709/Rocky-Survival/actions/runs/52866989900/artifacts/18287888818).
- [ ] Echte Geräteprüfung auf S22/Razr, insbesondere Offline-Pflanzenkamera, Packlisten und private Videokopien.
- [ ] Geprüfte Pflanzensteckbriefe und frei nutzbare Referenzbilder für Deutschland, Verwechslungen und Sicherheitsinformationen; Tarp-/Knotentechniken, Erste Hilfe, Trinkwasser, Orientierung, Notfallvorsorge und Checklisten-Ausbau.

**Wichtig:** Das Erkennungsmodell kann falsch liegen, auch bei hohen Modellwerten. Kein Ergebnis darf als Essbarkeits-, Heilmittel- oder Pilzbestätigung verstanden werden. Ohne sichere fachliche Bestimmung nichts verzehren. Fachinformationen und Lebensgefahren werden separat anhand belastbarer Quellen bearbeitet, nicht vom Modell generiert.

Details: [Roadmap](docs/ROADMAP.md) · [Datenquellen und Sicherheit](docs/SAFETY_AND_SOURCES.md) · [Build](docs/BUILD.md) · [aktueller Entwicklungsstand](docs/CURRENT_HANDOFF.md)

Pl@ntNet-Modell: [Apache-2.0, offizielles Modell](https://huggingface.co/PlantNet/mobilenetv4-hybrid-m-plantclef2024). Die ONNX Runtime ist MIT-lizenziert. Eigene App-Lizenz separat zu entscheiden; das öffentliche Repository bedeutet nicht automatisch die Freigabe sämtlicher eigener Bestandteile unter einer bestimmten Lizenz.
