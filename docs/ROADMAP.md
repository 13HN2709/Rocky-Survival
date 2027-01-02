# Roadmap Rocky Survival

Nutzeridee 31.12.2026: ein AIO-Outdoor-Handbuch für Tag X, unabhängig von Netz und WLAN. Praktisches Werkzeug, keine Panikmache. Kein Größenlimit für Modell/Offline-Inhalte; sinnvolle Geräteleistung und Speicherprüfung dennoch wichtig.

## Paket 1: Basis (auf Development vorbereitet)

- [x] Native Android-Oberfläche mit Waldgrün (#101D17), Karten in tiefem Oliv, Sandtext (#EADCC0), Orange für Aktionen (#FFB46B), Warnrot nur für Sicherheit.
- [x] Pflanzenmodell MobileNetV4-Hybrid-M lokal, Android ONNX Runtime, vorbereitete sichere Auswahl von Bild und Vollauflösung-Kamera via FileProvider; private temporäre Fotos nach Auswertung entfernen.
- [x] Packlogik für 1–50 Personen, 1–60 Tage: Gruppe, Person, Person×Tag; keine medizinisch/nutritiv begründeten Verbrauchsmengen vorgegeben. Nutzer kann Basismengen, Bestand, gepackte Anzahl, eigene Einträge und Profile bearbeiten. Personen und Tage ändern nur Soll, nicht tatsächlich gepackten Bestand.
- [x] Eigene Videos: interne dauerhafte Kopie, Titel frei editierbar, alphabetische Liste, Offline-Player und einzelne Löschbestätigung. Keine Originaldateien löschen/verschieben. Speicherreserve 64 MiB schützt vor Vollschreiben der Partition. App-Kopien gehen bei Deinstallation verloren; Export/Backup später.
- [x] Build/automatische Hostprüfung, Signatur, Offline-Asset/Berechtigung und APK-Prüfung: Run #3 (0.1.3) erfolgreich, 15 Tests, ONNX-Smoke kein Nachweis echter Pflanzenbestimmung.
- [x] Erster Geräte-Galerietest: tatsächliche Modellinitialisierung, Bildinferenz und Ergebnisanzeige funktionieren; konkreter regionaler/taxonomischer Abdeckungsfall dokumentiert (M. nemorosum / M. catalaunicum), keine gesicherte Bestimmung.
- [ ] Echtes Android-Gerät: Flugmodus direkt beim Erststart, Kamera, weitere lokal bekannte Referenzfotos und Fehlermeldung. Daten bleiben bei Neustart. Video nach Originalverschiebung und bei zu wenig Speicher, Pause/Exit, Formatfehler, Umbenennen/Löschen prüfen. Packlisten bei geänderter Personenanzahl/Reisedauer, Rotation, Neustart, Profilwechsel prüfen.

## Folgende Pakete (geplant, keine Platzhalter als fertig ausgeben)

1. Pflanzenatlas: taxonomische Abdeckung Deutschland/Mitteleuropa mit fachlicher Quellen-/Lizenzprüfung; explizite Merkmale und Verwechslungspartner, wissenschaftliche und deutsche Namen inklusive geprüfter taxonomischer Synonyme und Kennzeichnung regionaler Modellabdeckung, rechtmäßig weiterverteilbare Fotos mit Attribution. Offline-Suche. Modelle können nicht trainierte Pflanzen fälschlich zuordnen. Kein Verzehr-Ampelsystem aus KI.
2. Tarp-Falt-/Aufbauweisen, Knoten, Ausrüstung, geeignete Einsatzszenarien; klare eigene Illustrationen oder rechtmäßig lizenzierte Bilder. Persönliche Videothek erweitert mit Ordnern, Suche, Export und Backup der Dateien.
3. Mein Equipment: freier Inventarkatalog, Gewicht/Notiz/Kapazität, Packliste auf vorhandene Ausrüstung verknüpfen, optionale Vorschläge nach Aktivitäten. Gruppe/Tag und Personenbedarf trennen; Sicherheits-/Medikamentendosen niemals automatisch raten.
4. Orientierung: Kompass (Sensorkalibrierung/Fehlerzustände), Karte/Offline-Bereiche, GPS nur optional und lokal, Positionsnotiz.
5. Erste Hilfe, Trinkwasser und Notfallvorsorge: fachlich kuratierte Quellen wie DRK/DGUV, BBK und Behörden; Inhalte versionieren, Grenzen, Notruf und druck-/offline-lesbare Kurzanleitungen. Keine Selbstdiagnose und keine erfundenen Verfahren.
6. Weitere Natur-/Campingthemen, lokale Suchfunktion, Lesezeichen, Offline-Updates als geprüfte neue APK. Keine Internetberechtigung für Basisedition.

## 31.12.2026 – Pflanzenerkennung ausbauen
- [x] Drei Geräte-Galerietests dokumentiert, Modellklassengrenzen und Taxonomie geprüft; offizieller größerer Teacher mit gleicher Artenliste gefunden.
- [x] Teacher-Export/Host-Parität (Run 52870373935) erfolgreich; zweiter erweiterter Offline-Testmodus und niedrig-/nahes Score-Warnfeld in Dev-App vorbereitet. Kein automatischer Modellwechsel oder Prozentskalenanpassung.
- [ ] Android-CI, Geräte-A/B und sichere Bedienung/Fehlermeldungen prüfen. Offline-DE-Empfehlung erst nach belegtem Vergleich.
- [ ] Deutschland-Modus mit rechtmäßig nutzbarer Artenreferenz/Synonymen/deutschen Namen und unabhängiger Modellbewertung; mögliche BioCLIP-Integration separat.
- [x] Nutzerwunsch optionaler Online-Modus für Alltag auf Dev: Standard offline, bewusste Auswahl und Bestätigung vor Foto-Upload, persönlicher lokal verschlüsselter API-Key, Mitteleuropa als Deutschland-Online-Empfehlung und Weltflora; keine automatische Online-Fallbacks. Kombinierte AIO braucht dafür Internetberechtigung; bisherige Offline-Engine unverändert.
- [ ] CI und echte Online-API-/Offline-/Key-/Abbruch-Geräteprüfung. Offline Deutschland-Empfehlung erst aus belegtem Modellvergleich. [Qualifizierungsplan](MODEL_QUALIFICATION.md).

- [ ] Pflanzensteckbrief im Anschluss an die unbestätigten Vorschläge und im offline durchsuchbaren Atlas: deutsche Namen, rechtmäßig nutzbare Fotos, konkrete Merkmale, Verwechslungspartner, Schutzstatus, fachlich belegte Giftigkeit und ggf. sichere Zubereitung/essbare Pflanzenteile. Rotbuche/Bucheckern als erstes Beispiel, keine Verzehrfreigabe aus Foto. Wissensvermittlung für Camping und normale Spaziergänge, nicht nur Krisen.

## Gemeinsames Aufräumpaket (#6, CI grün)
- [x] ViT-B einziger Offline-Modus, beide Online-Floren; alter Standard migriert, kein MobileNet-Modell im APK.
- [x] Begrüßung mit Zelt/Lagerfeuer, Hamburger-Kategorien, eigener Einstellungen-Unterpunkt Pflanzenerkennung, Kamera/Galerie direkt nach aktiver Einwilligung ohne wiederholtes Online-Dialogfeld.
- [x] Deutscher Name zuerst, Fachname darunter, nachweisbar lizenzierte lokale Namensliste, sechs erste Offline-Steckbriefe und anklickbare Kandidaten. Fehlende Informationen ausdrücklich sagen.
- [ ] Repräsentativer Deutschland-Modellvergleich und Ausbau Atlas; fachlich sichere Verwechslungen und giftige Arten priorisieren. Kein Verzehr-Nachweis durch Foto.
- [ ] CI und echte Gerätetests dieses Pakets; übrige Outdoor-Module weiter geplant.

## Paket #7 – Pflanzenlexikon und Videoplayer
- [x] Nutzerwunsch deutschsprachiges kompaktes Offline-Lexikon, Volltext online; ein Efeu-Textprofil, belegte Nutzungsstatus für sieben Fachprofile, Suche nach Ganzwort und Dublettenbereinigung, explizite deutsche Online-Auszüge mit speicherbarer Offline-Kopie (max. 512). Kein pauschales Lebensmittelmerkmal aus Modell/Online-Abruf. Weitere geprüfte lokale Arten geplant, möglichst verbreitete heimische Wildpflanzen und gefährliche Verwechslungen zuerst.
- [x] Playerwechsel auf Media3 wie RMC DivX (lokale private Videos), Bildausgabe Texture/Surface, Vollbild, Zoom, Anpassen/Füllen, Tempo, Lautstärke-/Helligkeitsgesten, Position/Queue und Screen-on. Keine Video-/Packdaten-Migration.
- [ ] Build #7 und tatsächliche Wiedergabe/i/o/Flugmodus prüfen. LibVLC und PiP nur bei echtem Bedarf und nach Offline-/Lizenzprüfung.

## Paket #8 – einfaches Lexikon für Deutschland
- [x] #7 Build erfolgreich und Videoplayer am Handy ausdrücklich bestätigt, beide Erkennungswege demonstriert.
- [x] Standard Alltagsansicht/umschaltbarer Fachmodus, Lebensraumfilter für zehn Startprofile. Löwenzahn und Brombeere als Artengruppen, Kartoffel als Kulturpflanzen-/Nutzungshinweis. Alles weiterhin durchsuchbar, Fachtreffer optional und paginiert. UI-Ladevorgänge in separate Worker, laufende Abfragen abbrechbar.
- [ ] Nach Verifizierung weitere in Deutschland häufige, quellenbelegte Startprofile systematisch erweitern (Wald, Wiese, Hecken, gefährliche Verwechslungen); eventuell Lernkarten/Quiz auf Wunsch, keine Essentscheidung anhand Foto.
- [x] #8 Build erfolgreich, 54 Tests, signiertes Testpaket ausgeliefert.
- [ ] #8 Praxistest. Keine Main- oder Store-Veröffentlichung.

## Paket #9 – Outdoor-Wissen und Outdoor-Küche
- [x] Nutzerwunsch praktische Tipps/Tricks und einfache Gerichte mit wenigen Zutaten (31.12.2026). 19 offline mitgelieferte Artikel in sieben Themenbereichen; fünf einfache Rezeptbeispiele. Zutaten, Zubereitung, Praxistipp, Sicherheitsgrenze, Quellen pro Artikel. Kein Fremdtext/Werbeinhalt übernommen.
- [x] Kategorieübersicht, lokale Stichwortsuche, dauerhafte lokale Merkliste, direkter Notruf-Info-Einstieg (kein Anruf), Detailseiten mit Rücknavigation und Rotation. Quellen nur auf expliziten Klick im Browser. Keine neue Berechtigung oder Netzwerk-/Hintergrundfunktion.
- [ ] #9 CI und Gerätetest. Sprach-/Lesbarkeit, Kategorien, Suche, Merkliste über Neustart, Detail-Rücknavigation, Flugmodus, vorsichtige realistische Küchenpraxis.
- [ ] Weitere Ausbauschritte: illustrierte Tarp-Aufbauformen und nicht lebenssichernde Alltagsknoten (fachlich prüfen); Ausrüstung Gewicht/Notiz/Kapazität; Kompass mit Sensorfehler/Kalibrierung, Offline-Karte und Positionsnotiz; Erste-Hilfe-Kurzinfos aus DRK/DGUV; weitere lokale Rezepte/Videoorganisation. Eigenständige Arbeitspakete, keine automatische Verzehrfreigabe bzw. Dosierungs-/Versorgungsgarantie.


## Paket #10 – Eigene Videos organisieren
- [x] Frei benennbare lokale Kategorien (z. B. Tarp-Setups, Verpflegung, Medizin), Ordnerübersicht mit Anzahl, Rücknavigation; Import direkt in geöffnete Kategorie, vorhandene Videokopien unter „Ohne Kategorie“ und per Auswahl verschiebbar. Umbenennen/Entfernen einer Kategorie löscht keine Videodateien; enthaltene Kopien zurück zu „Ohne Kategorie“. Player-Vor/Zurück nur innerhalb derselben Kategorie.
- [x] Bisheriger Index bleibt kompatibel: UUID, Name, Dateigröße, private Mediendatei und Wiedergabeposition unverändert. Kategorie-Metadaten gemeinsam mit Index gespeichert; keine physischen Ordner, kein Netz, keine neuen Berechtigungen.
- [x] #10 CI grün: 70 Tests, signiertes Testpaket, Modell-/Atlas-Gates, Berechtigungsprüfung und 16K-Zipalign erfolgreich.
- [ ] Geräteprüfung mit bestehenden importierten Videos. Keine Main- oder Store-Veröffentlichung.

## Paket #11 – echte Notfallküche und eigenes Kochbuch (02.01.2027)
- [ ] Offline-Rezeptbuch weiter ausbauen: günstige, haltbare Vorratszutaten, möglichst wenige Zutaten und genaue Mengen/Portionen; einfache Schritte, Kochzeit, Trinkwasser- und Brennstoffbedarf, Campingkocher sowie kalte Gerichte ohne Kochenergie. Rezeptfilter nach Zutaten, verfügbarer Ausrüstung und Zeit als spätere Idee. Quellen und Lebensmittelhygiene prüfen, keine Wildpflanzen-/Pilzfreigabe, keine medizinischen Heilversprechen oder Versorgungsgarantie. Keine Spielrezepte oder fremden Rezeptbuchtexte übernehmen.
- [x] Nutzerwunsch umgesetzt: 15 weitere eigene Rezeptbeispiele (insgesamt 20), separater Einstieg Kochbuch und Outdoor-Küche, eigene Rezepte manuell anlegen/bearbeiten/löschen, anfangs drei frei änderbare Kategorien (Ohne Kocher, Ein Topf, Pfanne & Brot), Kategorieverwaltung und Verschieben auch mitgelieferter Rezepte. Kategorie löschen verschiebt Inhalte nach Ohne Kategorie. Keine Netz-/Berechtigungsänderung; kein Linkimport.
- [x] Eigenes atomar gespeichertes Kochbuch, getrennt von Video-/Pack-/Pflanzendaten und Ratgeber-Merkliste. Bestehende fünf Rezept-IDs unverändert. Beschädigter Index wird nicht überschrieben; Bearbeiten gesperrt.
- [ ] CI und Geräteprüfung: Flugmodus, Rezept hinzufügen, mehrzeilige Eingabe, Bearbeiten/Rotation, Neustart, Kategorie anlegen/umbenennen/entfernen, eingebautes/eigenes Rezept verschieben, Löschbestätigung, bisherige Merkliste und Videos erhalten. Suchfilter nach Ausrüstung/Zeit/Zutaten später; keine Versorgungsgarantie.


## Paket #12 – direkte APK statt ZIP
- [x] #11 CI tatsächlich grün: 78 Tests und signiertes Entwicklungspaket. Geräteprüfung offen.
- [x] Nutzerwunsch allgemeine Android-Direktdownloads: Survival veröffentlicht eine eindeutig gekennzeichnete signierte Development-Vorabversion mit direktem APK-Link und Prüfsummen; bestehende Tests, Build und ZIP als Rückfallebene bleiben, kein Debug-/Main-/Store-Release.
- [x] #12 CI und Release-Tag/Assets verifiziert: 78 Tests und signierte APK, direkt ausgeliefert.
- [ ] Direkte Installation und Kochbuch auf dem Gerät prüfen.


## Paket #13 – Offline-Orientierung, Kompass und ruhige Startseite (02.01.2027)
- [x] Gerätefeedback #12: Kochbuch mit 20 Rezepten, drei Kategorien und Eingabemaske sichtbar; eigenes Testrezept gespeichert und in Pfanne & Brot geöffnet, Löschbestätigung sichtbar. Neustart/Persistenz und tatsächliches Löschen/Umkategorisieren noch separat testen.
- [x] Android-Kompass: eigener Menüpunkt, magnetischer Nordkurs mit großem Kreis, Grad/Himmelsrichtung, Sensorstatus, flache Ausrichtung, Orientierung auch nach Bildschirmrotation. Bevorzugt TYPE_ROTATION_VECTOR, alternativ TYPE_GEOMAGNETIC_ROTATION_VECTOR bzw. Beschleunigung/Magnetfeld. Keine Standort-/Netzanfrage, kein Game-Rotation-/Gyroskop-allein-„Norden“, keine Richtung bei unzuverlässiger/fehlender/alter Messung, keine Standortaufzeichnung. Apppause beendet Sensorlistener.
- [x] Startseite nach Andrés Screenshot nur noch vorhandenes Campingbild und Willkommenstext ohne umrahmte Karte oder doppelte Schnellbuttons. Hamburger bleibt mit allen bisherigen Funktionen plus Kompass.
- [x] #13 CI grün: 85 Tests, signierte direkte APK ausgeliefert.
- [ ] #13 Gerätetest: ohne Netz, draußen fern von magnetischen Störquellen mit analogem Kompass vergleichen; N/O/S/W, Bildschirmausrichtung, Handy flach/nicht flach, niedrige Sensorqualität, keine Sensoren, Hintergrund/Neustart. Keine Navigation oder Genauigkeitsgarantie.

## Geplant – offline Wald-/Wanderkarte, Position und Wegführung
- [x] Nutzerwunsch 02.01.: Karten für bekannte Wälder, Fuß-/Wanderwege, Fußgängernavigation ohne Internet; Auswahl nicht nur NRW, sondern Deutschland komplett und Bundesländer einzeln antippbar, Speicher nicht in APK einbetten.
- [ ] Kartenpaket: Mapsforge als offline Vektorrenderer mit getrennt bezogenen OSM-Kartendateien. Offizieller [Regionalindex](https://download.mapsforge.org/maps/v5/europe/germany/) benennt alle 16 Länder, z. B. NRW 586M, Berlin 50M; [Deutschland](https://download.mapsforge.org/maps/v5/europe/) etwa 3,0G. Stand 02.01.2027, Größen/Daten ändern sich. Auswahl Deutschland/Baden-Württemberg/Bayern/Berlin/Brandenburg/Bremen/Hamburg/Hessen/Mecklenburg-Vorpommern/Niedersachsen/NRW/Rheinland-Pfalz/Saarland/Sachsen/Sachsen-Anhalt/Schleswig-Holstein/Thüringen; weitere Regionen später. Karte ausdrücklich wählen, Größe/Freiplatz/Quelle anzeigen, Download bewusst starten bzw. lokal vorhandene .map-Datei über SAF wählen, Version und tatsächliche Datei validieren. Keine automatische Komplettinstallation, keine Massenabfragen oder Kartenkopie ins Git. Mapsforge-Lizenz/Exception und exakte stabile Abhängigkeit vor Aufnahme prüfen; Kartenattribuierung sichtbar „© OpenStreetMap-Mitwirkende, ODbL“. Wald-/Wanderwege hängen von tatsächlichen OSM-Daten und gewähltem Renderstil ab, keine Garantie über Begehbarkeit, Sperrungen oder Privatgrund.
- [ ] GPS-Paket: lokale GNSS-Position nur auf ausdrücklichen Klick und mit Android-Laufzeitfreigabe beim Kartenbild, Güte/Alter und „keine Position“ anzeigen, Abbruch beim Verlassen, kein Internet, keine Hintergrund-/Standortfreigabe auf Dauer. Markierungen/Wegpunkte später optional privat. Karte und GPS funktionieren unabhängig, Kompass zeigt magnetischen Norden (Missweisung getrennt berücksichtigen).
- [ ] Routing-Paket: [BRouter](https://github.com/abrensch/brouter) (MIT, lokale OSM-Routingsegmente .rd5 zusätzlich erforderlich) oder andere geprüfte Offline-Engine, Fuß-/Wanderprofil, Wege und Zugangsregeln, getrennte Segment-/Lizenz-/Updateprüfung, Start/Ziel erst nach Auswahl, offline Route berechnen und auf Karte zeigen. Schrittweise Wegführung erst nach echten Wald-/Gerätetests, veraltete/ungenau erfasste Position und Routenlücken deutlich anzeigen. Kein Luftlinienpfeil als Wegeführung, keine Notfallrettungs-/Offline-Weggarantie; Karten/Kompass als Hilfsmittel, Verkehrsregeln/Betretungsregeln, Wetter und sichere Orientierung vor Ort beachten.


## Paket #14 – Offline-Kartenviewer mit Bundesland-Auswahl (02.01.2027)
- [x] #13 Gerät: Kompassanzeige 358° N, Android-Sensorstatus hoch und Drehvektor (Sensorfusion) sichtbar. Keine unabhängige Genauigkeitsmessung. Nutzer bestätigte Screenshot.
- [x] Startpunkt für regionale Karten vollständig vorbereitet: direkter Menüpunkt Offline-Karten, Deutschland gesamt + 16 Bundesländer, frei antippbare Auswahl mit ungefährem Speicherbedarf und Zustand „zugeordnet“. Offizieller HTTPS-Download auf bewusste Bestätigung im Standardbrowser (kein stiller Download), anschließend .map lokal zuordnen. Mehrere Regionen können separat zugeordnet werden, genau eine Datei wird jeweils geöffnet. Zuordnung wechseln/entfernen, ursprüngliche Karte niemals automatisch verschieben/löschen. Format v5, 4 GiB Obergrenze, lokale seekable Karte, Header/Dateilänge/Magic und Abdeckung eines Regionsstartpunkts geprüft (keine Garantie vollständiger Region). Gespeicherte Leseerlaubnis nur für gewählte Dokumente, keine breite Speicherberechtigung und keine zweite Kopie.
- [x] Mapsforge 0.25.0 Maven Central, exakte unveränderte Release-Bibliotheken, Binnendaten separat; gebündeltes DEFAULT-Theme zeichnet auch forest/wood/path/footway/track sofern in Daten vorhanden, keine Online-Layer. MapView mit Zoom/Schwenken/Maßstab und Regionszentrierung, tatsächliches Map-Headerdatum/OSM-Attribution, Ressourcen beim Verlassen schließen. Lizenztexte und Datensicherheit in APK, Quellen/Notices siehe [OFFLINE_MAPS.md](OFFLINE_MAPS.md). Keine neue Manifest-Berechtigung, GPS-/Wegführung ausdrücklich noch nicht aktiv. 5 neue reine Katalog-/Eingabepolicy-Tests (90 erwartet).
- [x] #14 CI automatisch grün: [Run 53274772276](https://github.com/13HN2709/Rocky-Survival/actions/runs/53274772276), Jobs 164983532318 und 164984335690, 90 Tests, 0 Fehler/Failures/Skips. Modell-/Atlas-/Kartenlizenz-/Theme-Gates, keine .map/.rd5 in APK, Berechtigungsallowlist, unveränderte Signatur c60dfdc891073bc345a1f71a7e7132b14e85d8073a276b97d25eb2f6f473a74a und direkter Release-Asset-Gate bestätigt. Quellcommit f3b9378b76a1803f1d00aa83c4a0d992a11cf53c, Tree 5d8e61726ca170650bb31a7ee2205f3ed370689e, [direkte APK](https://github.com/13HN2709/Rocky-Survival/releases/download/rocky-survival-test-build-14-1/Rocky-Survival.apk), 465561978 Bytes, SHA256 6d60d12831ba6afb15ee00dae3ed04ca4990a4f0b688af0a0b55206db3090423, Tag exakt, prerelease, Main unverändert. Gerätetest bleibt offen.
- [ ] Echte Mapsforge-Darstellung am Handy: kleine Bremen-Karte (~13 MB) optional zuerst, dann NRW; Karte aus lokalem Downloadordner zuordnen, Datei bleibt vorhanden, Flugmodus, Schwenken/Zoom/Wege, Regionszentrierung, Neustart, Zuordnung entfernen ohne Datei zu löschen; fehlerhafte/falsche Karte ablehnen. Keine Ortsdaten oder aktive Wegführung in #14.
- [ ] Folgepaket lokales GNSS/GPS nach ausdrücklichem Tippen; danach belastbare Offline-Routenberechnung zu Fuß mit separaten Daten/Navigationsschritten. Keine Routing-/GPS-Behauptung vor Integration.

## Geplant – legale Zeltplätze und Orientierung (02.01.2027)
- [ ] André bestätigt Interesse an offiziellen Zelt-/Trekkingplätzen als Karten-Ergänzung, nach erfolgreichem Kartentest schrittweise. Filter kostenlos/kostenpflichtig/unbekannt, Zelt ausdrücklich erlaubt (nicht bloße Wohnmobilstellplätze), Anreise, Saison, Buchung, Regeln, Betreiber/Quelle und Prüfdatum. Nur öffentlich freigegebene Koordinaten; private Grundstücke nicht als automatisch erlaubt ausweisen. Keine kostenfreien Plätze in Münsterland bestätigt. Keine Garantie über aktuelle Zugänglichkeit oder freie Plätze.
- [ ] Quellen als Ausgangspunkt: [Stiftung Naturschutz SH](https://www.stiftungsland.de/touren-und-termine/entdecken/trekkingplaetze/) (Landesforsten/Stiftungsland und weitere Anbieter, Einzelregeln), [Scheuereck Nationalpark Bayerischer Wald](https://www.nationalpark-bayerischer-wald.bayern.de/besucher/einrichtungen/camping/index.htm) (kostenlos, bis zu zwei Nächte, saisonal 1.4.–15.11.), [Trekking Eifel](https://www.trekking-eifel.de/de/) und [Naturpark Sauerland](https://www.naturpark-sauerland-rothaargebirge.de/de/naturerholung/trekking/trekkingplaetze) (buchbare Angebote gegen Gebühr). [NRW LFoG §3](https://recht.nrw.de/lrgv/gesetz/30102026-landesforstgesetz-lfog/) untersagt Zelten im Wald ohne besondere Befugnis. Vor Integration Datenlizenz/eigene kurze Fakten und Aktualisierung prüfen; keine fremden Karten-/Anbietertexte oder geheimen Buchungskoordinaten kopieren.
- [ ] Eigene lokale Wegpunkte und bewusst gestartete Wegaufzeichnung als spätere Ideen: Rückweg anhand aufgezeichneter Strecke, Qualitäts-/Alter-/Lückenanzeige, keine garantierte sichere Route und keine automatische Standortweitergabe. GPS und echte Karten-/Wegeprüfung zuerst. Stabilität vor Funktionsumfang.
