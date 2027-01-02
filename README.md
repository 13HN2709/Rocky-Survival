# Rocky Survival – Outdoor & Tag X

**Dein Offline-Begleiter für Natur, Camping und Notfallvorsorge.**

Waldgrün, Oliv, Sand und Orange. Eine einladende Camping-Startseite und ein Hamburger-Menü führen zu Pflanzenkamera, Pflanzenatlas, Packliste, Equipment, eigenen Videos, Outdoor-Wissen und Einstellungen. Android 9+ (API 28; arm64-v8a/x86_64). Offline bleibt Standard.

## Pflanzen erkennen und kennenlernen

- **Offline ViT-B:** ausschließlich das größere, lokal mitgelieferte Pl@ntNet-ViT-B-Modell (7.806 Modellklassen); kein Modell-Download zur Laufzeit. MobileNet wurde nach dem Nutzervergleich entfernt. Keine besondere Deutschland-Genauigkeitsgarantie.
- **Online Mitteleuropa** (regional für Deutschland empfohlen) und **Online Weltflora:** eigener verschlüsselt gespeicherter API-Key, optional, keine automatische Umschaltung. In Einstellungen → Pflanzenerkennung kann die wiederholte Foto-Rückfrage ausdrücklich abgeschaltet werden; bei gewähltem Online-Modus wird dann erst nach einer neuen bewussten Kamera-/Galerieauswahl direkt gesendet. Standard: Einzelbestätigung. Schlüssel löschen/ersetzen setzt Direktversand zurück. Nur neu codierte JPEG-Bildpixel via HTTPS zu Pl@ntNet, keine EXIF/GPS/Originaldateinamen. [API-Konditionen](https://my.plantnet.org/pricing) · [Anbieterbedingungen](https://my.plantnet.org/terms_of_use).
- Alltags-Treffer wie Wiesen-Löwenzahn und wilde Brombeere sind gekennzeichnete Artengruppen, nicht automatische Bestimmungen; weitere Kleinarten bleiben über die Fachansicht erreichbar. Filter Wald, Wiese/Weg, Sträucher/Gehölze, Giftpflanzen und Kulturpflanzen. Deutsche Bezeichnungen stehen zuerst, der wissenschaftliche Name darunter. 7.314 lokale Namenseinträge aus zwei CC-BY-4.0-GBIF-Datensätzen (2.878/7.806 Modelllabels zugeordnet); fehlende deutsche Namen werden nicht erfunden. Die Namensliste verändert weder Klassen noch Scores.
- Anklickbare Pflanzenvorschläge führen zu einem unabhängigen Offline-Atlas. Zehn lokale Steckbriefe (sechs mit Bild), Alltagsansicht Deutschland und optionale Fachansicht mit seitenweiser Namenssuche und historischer Rote-Liste-Stand (2018), wenn belegt. Bei anderen Arten klar gekennzeichnete Teilinformationen; auf Wunsch deutschsprachiger Wikipedia-Auszug mit Namensabgleich und Quellen-/Revisionslink, ausdrücklich lokal speicherbar (maximal 512). Volltext bleibt online. Quellen und Lizenzen in der App. **Keine Verzehrfreigabe.**

## Weitere Funktionen

- Drei individuell anpassbare Packlisten, Personenanzahl und Tage, Gruppen-/Person-/Personentag-Bedarf, Bestand und Packzustand. Planungseinheiten statt vorgegebener Trinkwasser- oder Nahrungsmengen.
- Mein Equipment, gemeinsamer lokaler Bestand.
- Eigene Videos: lokal kopieren, benennen, frei benennbare Kategorien anlegen/umbenennen und bestehende Videos ohne erneutes Kopieren verschieben, mit dem Media3-basierten RMC-DivX-Ansatz abspielen und nur die App-Kopie nach Bestätigung entfernen. Eigene Playerseite mit umschaltbarer Texture-/Surface-Bildausgabe, Vollbild, Format/Zoom, Tempo, Spulen, Ton, Video-Wechsel, Resume und sichtbarkeitsgebundener Display-Wachhaltung. Keine Übertragung, Originale bleiben unberührt.
- **Outdoor-Wissen**: 19 eigenständige Offline-Ratgeber in sieben Bereichen, darunter fünf einfache Outdoor-Rezepte (Pfannenbrot, Wasser-Haferbrei, Rote-Linsen-Suppe, Couscous mit Dosenbohnen, Bohnensalat ohne Kocher). Themennavigation, Stichwortsuche, lokale Merkliste, Notruf-Info und Hinweise/Quellen je Artikel. Vollständige Texte offline; externe Quellen nur auf Wunsch im Browser.
- Weitere Module (illustrierte Tarp-Varianten und Knoten, Equipment-Ausbau, Kompass/GPS/Karte, weitere fachlich geprüfte Erste-Hilfe-Informationen) in Vorbereitung.

## Entwicklungsstand

- [x] #5: 28 Unit-Tests, zwei geprüfte Modellpfade und Signatur/Assets, [Testpaket, 449 MB ZIP](https://github.com/13HN2709/Rocky-Survival/actions/runs/52872086642/artifacts/18291546392). Beide Offline-Modelle und beide Online-Modi am Handy tatsächlich benutzt. Fünf beschriftete Referenzfotos vergleichend getestet; keine allgemeine Genauigkeitsmessung.
- [x] #6: 31 Tests, Signatur/Assets, [APK-ZIP](https://github.com/13HN2709/Rocky-Survival/actions/runs/52883861987/artifacts/18295783476); Nutzer bestätigt Startseite, Menü/Packliste/Atlas-Namenssuche und Videoimport am Handy. Video: Ton vorhanden, Bild bei allen Videos schwarz.
- [x] #7 Player- und Lexikon-Paket: 47 Tests, Signatur geprüft und [Testpaket geliefert](https://github.com/13HN2709/Rocky-Survival/actions/runs/52889173081/artifacts/18298208368). Videofunktion ausdrücklich am Handy bestätigt; Online-Rotklee und Offline-Fingerhut-Ergebnis nach Bildschirmfoto bestätigt.
- [x] #8 Alltags-Suche, lokale Gruppen-Steckbriefe, Kartoffel, Hintergrundarbeit und Abbruch: 54 Unit-Tests und signierte APK tatsächlich grün, Geräteprüfung offen. Zehn quellenbelegte Startprofile, Nutzer kann deutsche Online-Auszüge lokal speichern; keine KI-Essbarkeitsentscheidung.
- [x] #9 Offline-Ratgeber und fünf Original-Rezeptbeispiele: 62 Unit-Tests, signiertes Testpaket, Modell- und Atlas-Gates erfolgreich.
- [x] #10 Videokategorien vorbereitet: vorhandene Videos erscheinen unter „Ohne Kategorie“, eigene Kategorien und Zuordnung per „Verschieben“, Kategorie entfernen ohne Dateilöschung. #10 CI grün (70 Tests), Geräteprüfung offen.
- [x] #11 vorbereitet: Offline-Kochbuch mit 20 Original-Rezeptbeispielen (15 neu), eigenen Rezepten (Titel, Zutaten, Zubereitung), frei benennbaren Kategorien, Verschieben von eingebauten/eigenen Rezepten und Löschen eigener Rezepte mit Bestätigung. 78 Tests und signierte APK #11 geprüft; Geräteprüfung offen.
- [x] #12 vorbereitet: direkte signierte Test-APK als GitHub-Vorabversion (kein ZIP nötig), zusätzliche unabhängige Zertifikat-/Paket-/Digest-Prüfung. 78 Tests und signierte APK verifiziert. [Direkte APK #12](https://github.com/13HN2709/Rocky-Survival/releases/download/rocky-survival-test-build-12-1/Rocky-Survival.apk). Geräteprüfung offen.
- [x] #13 vorbereitet: Offline-Kompass (magnetischer Nordkurs aus Android-Sensorfusion bzw. Magnetfeld/Beschleunigung), große Kompassrose, sichtbarer Sensorstatus, keine Standort-/Netzabfrage. Auf Wunsch aufgeräumte Startseite nur Bild und Willkommenstext; alle Funktionen im Hamburger. 85 Tests und signierte APK verifiziert. [Direkte APK #13](https://github.com/13HN2709/Rocky-Survival/releases/download/rocky-survival-test-build-13-1/Rocky-Survival.apk); Gerätetest offen.
- [x] #14 vorbereitet: Offline-Karten mit vollständigem Deutschland-/16-Länder-Katalog, bewusster direkter Karten-Download im Browser, lokale schreibgeschützte .map-Zuordnung und realer Mapsforge-Vektorkartenviewer (Schwenken/Zoom). Karten bleiben separat. #14: 90 Tests, #15 Kachelpuffer: 96 Tests und Android-Gerätetest bestätigt.
- [x] #16: freiwilliger lokaler GNSS-Standort auf der Offline-Karte, blauer Punkt/Genauigkeitskreis und Aktualität; Genau-Standortfreigabe nur auf Klick, GPS stoppt beim Verlassen. Keine Standortaufzeichnung oder Standortübermittlung durch die App.
- [x] #16 CI grün: 103 Tests, Signatur und Berechtigungsprüfung bestätigt. [Direkte Test-APK #16](https://github.com/13HN2709/Rocky-Survival/releases/download/rocky-survival-test-build-16-1/Rocky-Survival.apk); GPS-Gerätetest offen.
- [ ] Offline-Fußgängerrouting ist ein gesondertes Folgepaket.
- [ ] Flugmodus, Kamera, Datenmigration, Schlüsselersatz/-löschung, Direktversand an/aus, Menü/Atlas, Packlisten und private Videokopien am Handy prüfen.
- [ ] Weitere fachlich belegte Steckbriefe und unabhängige Deutschland-Modellqualifizierung. Kein Store-Release/Main-Push.

**Wichtig:** Das Modell kann auch mit hohen Werten falsch liegen. Jeder Vorschlag bleibt unbestätigt. Keine Pflanze, Frucht oder Pilz auf Grundlage einer Fotoauswertung essen oder selbst als Heilmittel verwenden.

[Roadmap](docs/ROADMAP.md) · [Datenquellen und Sicherheit](docs/SAFETY_AND_SOURCES.md) · [Build](docs/BUILD.md) · [Übergabe](docs/CURRENT_HANDOFF.md)

[Pl@ntNet ViT-B, Apache-2.0](https://huggingface.co/PlantNet/vit_base_patch14_reg4_dinov2_lvd142m.pc24_all), ONNX Runtime MIT, AndroidX Media3 1.9.1 Apache-2.0. App-Lizenz separat zu entscheiden. Fotos und Datensätze haben ihre eigenen angegebenen Lizenzen.
