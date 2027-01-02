package de.firetvstick2k2.rockysurvival;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Small, curated offline reference. No file reads, permissions or network calls. */
public final class OutdoorGuide {
    private OutdoorGuide() {}
    public static final String REVIEW_DATE="02.01.2027";
    // Avoid newer Android platform collection factories: minimum API 28.
    @SafeVarargs private static <T> List<T> immutable(T... values){
        return Collections.unmodifiableList(new ArrayList<>(Arrays.asList(values)));
    }
    private static <T> List<T> immutableCopy(List<T> values){
        return Collections.unmodifiableList(new ArrayList<>(values));
    }
    public enum Category {
        TOUR("Tour & Ausrüstung"),
        CAMP("Tarp & Lager"),
        WATER("Trinkwasser & Hygiene"),
        FIRE("Feuer & Wetter"),
        NAV("Orientierung & Notruf"),
        PREP("Notfallvorsorge"),
        COOK("Outdoor-Küche");
        public final String label;
        Category(String label){this.label=label;}
        public static Category fromKey(String key){
            for(Category c:values())if(c.name().equals(key))return c;
            return null;
        }
    }
    public record Source(String title,String url) {}
    public record Entry(String id,Category category,String title,String preview,String keywords,
                        List<String> steps,String tip,String caution,List<Source> sources) {
        public Entry {steps=immutableCopy(steps);sources=immutableCopy(sources);}
    }
    private static final Source DAV=new Source("DAV · Sichere Wanderungen","https://www.alpenverein.de/artikel/bergwandern-10-dav-empfehlungen_e09a9e41-9785-4aa2-94fb-a2a8f960909b");
    private static final Source GEAR=new Source("DAV · Ausrüstung beim Bergwandern","https://www.alpenverein.de/artikel/ausruestung-beim-bergwandern_54393172-b5e7-42fa-b84e-1525920a0ba0");
    private static final Source PLAN=new Source("DAV · Tourenplanung","https://www.alpenverein.de/artikel/das-ist-tourenplanung_82118fe9-ae5f-4fec-9dcf-36e8241cac25");
    private static final Source NAV=new Source("DAV · Wandern mit App","https://www.alpenverein.de/artikel/wandern-mit-app-verlasslich-oder-nicht_5c9291bd-19e9-4cc2-ac0a-86b72aa40607");
    private static final Source CAMP=new Source("Decathlon · Zeltaufbau (Herstellerhinweise)","https://www.decathlon.de/c/disc/anleitung-zum-zeltaufbau_fc9282a5-4fa2-4259-b460-b325e56414cc");
    private static final Source TARP=new Source("Decathlon · Tarp-Pflege und Aufbau (Herstellerhinweise)","https://support.decathlon.de/tarp-schutzplane-instandhalten-und-reparieren");
    private static final Source STORM=new Source("BBK · Verhalten bei Sturm, Gewitter und Hagel","https://www.bbk.bund.de/DE/Service/LeichteSprache/LS-Ratgeber/Naturgefahren/Sturm-Gewitter-Hagel/sturm-gewitter-hagel_node.html");
    private static final Source AFTER=new Source("BBK · Nach einem Unwetter","https://www.bbk.bund.de/DE/Warnung-Vorsorge/Vorsorge/Mit-Naturgefahren-umgehen/Unwetter/_documents/unwetter-danach_dossier3.html");
    private static final Source FOREST=new Source("Wald und Holz NRW · Miteinander im Wald","https://www.wald-und-holz.nrw.de/fileadmin/Publikationen/Informationsmaterial/Information_EUS-Miteinander-Wald.pdf");
    private static final Source WATER=new Source("CDC · Wasseraufbereitung unterwegs (englisch)","https://www.cdc.gov/drinking-water/prevention/water-treatment-hiking-camping-traveling.html");
    private static final Source WATER2=new Source("CDC · Wasser im Notfall (englisch)","https://www.cdc.gov/water-emergency/about/");
    private static final Source CO=new Source("BfR · Kohlenmonoxid-Gefahr","https://www.bfr.bund.de/presseinformation/kohlenmonoxid-unsichtbare-gefahr-beim-heizen-mit-holz/");
    private static final Source GRILL=new Source("BfR · Grillen nur im Freien","https://www.bfr.bund.de/presseinformation/grillen-eine-sommerfreude-nur-fuer-den-aussenbereich/");
    private static final Source DRK=new Source("DRK · Notruf 112","https://www.kv-nr.drk.de/angebote/erste-hilfe/kleiner-lebensretter/notruf-112.html");
    private static final Source STOCK=new Source("BBK · Essen und Trinken bevorraten","https://www.bbk.bund.de/DE/Warnung-Vorsorge/Vorsorge/So-koennen-Sie-sich-vorbereiten/Bevorraten/bevorraten.html");
    private static final Source POWER=new Source("BBK · Stromausfall","https://www.bbk.bund.de/DE/Warnung-Vorsorge/Vorsorge/Stromausfall/stromausfall_node.html");
    private static final Source COOK=new Source("BZfE · Gut essen im Campingurlaub","https://www.bzfe.de/presse/pressemeldungen-archiv/gut-essen-im-campingurlaub");
    private static final Source FLOUR=new Source("BfR · Mehl und roher Teig","https://www.bfr.bund.de/fragen-und-antworten/thema/escherichia-coli-in-mehl-und-teig-was-ist-wichtig-fuer-einen-genuss-ohne-reue/");
    private static final Source HYGIENE=new Source("BfR · Lebensmittelinfektionen vermeiden","https://www.bfr.bund.de/fragen-und-antworten/thema/lebensmittelinfektionen-im-privathaushalt-quellen-erkennen-risiken-vermeiden");
    private static final Source LEGUMES=new Source("BZfE · Hülsenfrüchte zubereiten","https://www.bzfe.de/kueche-und-alltag/vom-acker-bis-zum-teller/huelsenfruechte/huelsenfruechte-vom-einkauf-in-die-kueche");
    private static final Source LENTILS=new Source("BZfE · Rote und gelbe Linsen","https://www.bzfe.de/presse/pressemeldungen-archiv/rote-und-gelbe-linsen");
    private static final Source BBKCOOK=new Source("BBK · Notfallkochbuch","https://www.bbk.bund.de/DE/Warnung-Vorsorge/Vorsorge/Stromausfall/Kochen-ohne-Strom/kochen-ohne-strom_node.html");

    private static Entry entry(String id,Category category,String title,String preview,String keywords,
                               List<String> steps,String tip,String caution,Source... sources){
        return new Entry(id,category,title,preview,keywords,steps,tip,caution,immutable(sources));
    }
    // Texts are original summaries; source links are displayed inside each entry.
    private static final List<Entry> ENTRIES=immutable(
        entry("tour-plan",Category.TOUR,"Vor dem Aufbruch","Tour planen, Rückweg kennen, Reserve einrechnen.","Wanderung Planung Route Wetter Tageslicht Checkliste",
            immutable("Wähle eine Strecke, die auch das langsamste Gruppenmitglied sicher bewältigt.",
                "Prüfe vor dem Start Wetter, Wegsperrungen, Tageslicht und Möglichkeiten zur Umkehr.",
                "Gib einer Vertrauensperson die geplante Route und Rückkehrzeit; melde dich nach der Rückkehr.",
                "Plane Trinkwasser, Proviant, warme Kleidung und einen Zeitpuffer ein."),
            "Eine kurze Ausweichroute vorher festlegen. So musst du bei schlechtem Wetter nicht erst improvisieren.",
            "Eine App ersetzt weder die Beurteilung vor Ort noch aktuelle Warnungen. Bei unerwarteten Gefahren rechtzeitig umkehren.",DAV,PLAN),
        entry("pack-smart",Category.TOUR,"Rucksack sinnvoll packen","Wichtige Dinge griffbereit, Wechselkleidung trocken.","Rucksack Ausrüstung Packliste Regen Kleidung Stirnlampe",
            immutable("Verteile das Gewicht so, dass der Rucksack stabil und nah am Körper sitzt.",
                "Packe Regenschutz, Lampe, Wasser, Karte und Erste-Hilfe-Material leicht erreichbar.",
                "Schütze trockene Wechselkleidung und Elektronik in getrennten wasserdichten Beuteln.",
                "Kontrolliere vor der Tour, ob die Ausrüstung vollständig und funktionsfähig ist."),
            "Eine kleine, immer gleich gepackte Tasche mit Lampe und Ersatzbatterien spart Sucherei.",
            "Gewicht an Strecke, Können und Bedingungen anpassen; lieber eine passende kurze Tour als einen zu schweren Rucksack.",GEAR,DAV),
        entry("camp-site",Category.CAMP,"Schlafplatz auswählen","Ebene Fläche, keine Wasserfallen und keine losen Äste.","Zelt Camping Schlafplatz Tarp Boden Fluss Bach",
            immutable("Nutze einen ausdrücklich erlaubten Camping- oder Trekkingplatz und prüfe örtliche Vorgaben.",
                "Suche einen trockenen, möglichst ebenen Boden und prüfe den Bereich über dir.",
                "Halte Abstand von Gewässern, Senken, trockenen Bachrinnen und beschädigten Bäumen.",
                "Richte den Eingang möglichst von der Hauptwindrichtung weg."),
            "Den Standort im Hellen prüfen und Aufbau einmal zu Hause üben.",
            "Nicht bei Sturm im Wald oder in gefährdeten Uferbereichen bleiben. Zelt oder Tarp bieten keinen sicheren Schutz bei Gewitter.",CAMP,STORM,AFTER),
        entry("tarp-basics",Category.CAMP,"Tarp als Regenschutz","Schräg abspannen, Wasser ableiten, Befestigungen prüfen.","Tarp Plane Regendach Abspannung Hering Leine Unterstand",
            immutable("Kontrolliere Plane, Stangen und die vom Hersteller vorgesehenen Abspannpunkte.",
                "Für ein einfaches Schrägdach eine Kante höher und die gegenüberliegende Kante niedriger befestigen; für ein A-Dach die Mitte anheben und beide Seiten abspannen.",
                "Stelle ein Gefälle her, damit Regen seitlich abläuft. Abspannungen gleichmäßig und nach Herstelleranleitung einstellen.",
                "Markiere oder positioniere Leinen so, dass niemand darüber stolpert; Plane anschließend vollständig trocknen."),
            "Im Regen vor dem Schlafplatz zuerst das Regendach aufbauen, sofern die Bedingungen sicher sind.",
            "Keine Feuerstelle oder Kocher unter dem Tarp oder im Zelt. Bei starken Böen/Gewitter Schutz in sicherem Gebäude suchen; keine improvisierten Last- oder Personensicherungen.",TARP,CAMP,CO,STORM),
        entry("warm-dry",Category.CAMP,"Warm und trocken übernachten","Isoliermatte, trockene Kleidung und Windschutz.","Schlafsack Isomatte Unterkühlung Feuchtigkeit Kondenswasser",
            immutable("Schlafsystem passend zur erwarteten Kälte auswählen: Schlafsack und isolierende Unterlage.",
                "Feuchte Kleidung wechseln und trockenes Material vor Nässe schützen.",
                "Zelt nach Herstellerhinweisen lüften, ohne den Wetterschutz aufzugeben.",
                "Bei zunehmend kalten, nassen oder unsicheren Bedingungen den Aufenthalt abbrechen."),
            "Kleine trockene Ersatzsocken getrennt von nasser Ausrüstung lagern.",
            "Nicht mit Campingkocher, Grill oder offener Flamme im Zelt heizen. Bei erheblicher Auskühlung oder gesundheitlichen Beschwerden Hilfe holen.",GEAR,CAMP,CO),
        entry("water-supply",Category.WATER,"Trinkwasser einplanen","Sicheres Wasser mitnehmen und Nachfüllpunkte vorab klären.","Flasche Trinkwasser Quelle Bach Fluss See Brunnen",
            immutable("Fülle saubere Trinkflaschen an einer nachweislich sicheren Trinkwasserquelle.",
                "Plane ausreichend Wasser für deine Tour und das Kochen; Bedarf hängt unter anderem von Hitze, Belastung und Dauer ab.",
                "Kläre vorab, wo du legal und verlässlich Trinkwasser nachfüllen kannst.",
                "Halte saubere Trinkgefäße von Rohwasser und verschmutzten Händen getrennt."),
            "Zwei kleinere Flaschen sind eine praktische Reserve, wenn eine undicht wird.",
            "Auch klares Quell- oder Bachwasser kann Krankheitserreger oder Schadstoffe enthalten. Unbekannte Wasserqualität nicht aus Aussehen, Geruch oder Geschmack ableiten.",WATER,DAV),
        entry("water-treat",Category.WATER,"Wasseraufbereitung: Grenzen kennen","Abkochen, geeignete Filter und sichere Alternativen.","Wasser filtern Abkochen Desinfektion Keime Viren Bakterien Chemikalien",
            immutable("Bevorzuge abgefülltes oder amtlich freigegebenes Trinkwasser.",
                "Bei rein mikrobiologischer Unsicherheit ist kräftiges sprudelndes Kochen eine wirksame Maßnahme gegen Keime; CDC empfiehlt mindestens 1 Minute, oberhalb etwa 2.000 m 3 Minuten.",
                "Falls Kochen nicht möglich ist, nutze für Trinkwasser geeignete Filter und anschließende geeignete Desinfektion nach Produktanleitung. Nicht jeder Filter erfasst Viren.",
                "Abgekühltes Wasser in saubere, verschlossene Gefäße füllen."),
            "Rohwasserflaschen und saubere Flaschen deutlich unterschiedlich markieren.",
            "Abkochen und einfache Filter machen chemisch belastetes, salziges oder mit Giftstoffen belastetes Wasser nicht zuverlässig trinkbar. Bei Verdacht auf solche Stoffe andere sichere Quelle wählen. Keine improvisierten Chemikaliendosierungen.",WATER,WATER2),
        entry("food-hygiene",Category.WATER,"Sauber kochen und lagern","Keime vermeiden, Kühlung und Trinkwasser beachten.","Hygiene Hände Essen Lebensmittel Konserven Kühlung",
            immutable("Wasche Hände und benutzte Kochutensilien mit sicherem Wasser und geeignetem Reinigungsmittel.",
                "Trenne rohe Lebensmittel von verzehrfertigen Speisen; transportiere Kühlware ausreichend gekühlt.",
                "Nutze kleine Mengen, die direkt gegessen werden können. Ohne sichere Kühlung keine verderblichen Reste aufheben.",
                "Verwende nur intakte Lebensmittelverpackungen und beachte die Hinweise auf der Packung."),
            "Bei kurzer Tour haltbare Lebensmittel statt empfindlicher Kühlware einplanen.",
            "Verdächtige, beschädigte oder aufgeblähte Konserven nicht probieren. Rohes Mehl und ungegarter Teig sind keine sichere Notnahrung.",HYGIENE,FLOUR,COOK),
        entry("fire-safety",Category.FIRE,"Kocher und Lagerfeuer: Sicherheit","Nur erlaubte Feuerstellen, brandsicher und im Freien.","Lagerfeuer Grill Kocher Gas Holzkohle Waldbrand Kohlenmonoxid CO",
            immutable("Prüfe lokale Vorschriften, Platzregeln, Waldbrandwarnungen und Brennverbote; ohne Erlaubnis kein Feuer.",
                "Campingkocher nur im Freien standsicher nach Herstelleranleitung nutzen, Abstand zu brennbaren Gegenständen halten.",
                "Nie unbeaufsichtigt lassen. Erlaubtes Feuer erst verlassen, wenn keine Glut mehr vorhanden und die Stelle vollständig kalt ist.",
                "Für kalte Gerichte Lebensmittel einplanen, falls Kochen nicht möglich oder erlaubt ist."),
            "Alle warmen Rezepte funktionieren auch auf einem passenden Campingkocher an einem sicheren erlaubten Ort.",
            "Lebensgefahr durch Kohlenmonoxid: Grill, Kocher oder Glut niemals in Zelt, Tarp-Unterstand, Fahrzeug oder geschlossenen Raum bringen. Bei Verdacht auf Vergiftung an die frische Luft, ohne dich selbst zu gefährden, und 112 rufen.",FOREST,CO,GRILL),
        entry("weather",Category.FIRE,"Gewitter, Sturm und Starkregen","Frühzeitig sicheren Schutz aufsuchen.","Gewitter Blitz Sturm Wind Hagel Starkregen Warnung",
            immutable("Wetterwarnungen vor und während der Tour beachten und rechtzeitig umkehren.",
                "Bei Gewitter Schutz in einem festen Gebäude oder einem geschlossenen Auto mit Metalldach suchen.",
                "Offene Flächen, einzeln stehende Bäume, Gewässer sowie exponierte Stellen meiden.",
                "Nach einem Sturm den Wald erst wieder betreten, wenn die örtliche Lage sicher ist."),
            "Vor der Tour einen erlaubten sicheren Zufluchtsort und eine kurze Rückroute notieren.",
            "Ein Zelt oder Tarp ist kein Blitzschutz. Abstand von gefährdeten Bäumen und überfluteten Bereichen halten; örtliche Behördenanweisungen beachten.",STORM,AFTER,PLAN),
        entry("orientation",Category.NAV,"Wenn du die Orientierung verlierst","Anhalten statt weiter in unbekanntes Gelände gehen.","Orientierung Karte Kompass GPS verlaufen Handy offline",
            immutable("Halte an und prüfe ruhig die letzte eindeutig bekannte Wegstelle.",
                "Gleiche Karte, Wegmarkierungen und sichere Geländeanhaltspunkte ab. GPS kann unterstützen, aber nicht alle Gefahren erkennen.",
                "Nur wenn der Weg zurück bekannt und gefahrlos ist, zum letzten sicheren Orientierungspunkt zurückkehren.",
                "Bei Gefahr oder wenn du nicht sicher zurückfindest, bleib an einem möglichst sicheren Ort und organisiere Hilfe."),
            "Papierkarte und Kompass mitnehmen, Offline-Karten anderer Karten-Apps vorher laden; Akkureserve einplanen.",
            "Nicht blind einem Track, einer Abkürzung, Flussrichtung oder vermeintlichen GPS-Linie folgen. Bei akuter Gefahr 112.",DAV,NAV),
        entry("notruf",Category.NAV,"Notruf 112","Hilferuf vorbereiten: Standort, Lage und Rückfragen.","112 Rettung Unfall Notruf Notfall Erste Hilfe Standort",
            immutable("Achte auf deine eigene Sicherheit und die unmittelbaren Gefahren am Ort.",
                "Bei akuter Gefahr, schweren Verletzungen oder unklarer lebensbedrohlicher Lage 112 wählen.",
                "Beginne mit einer möglichst genauen Ortsangabe: Weg, markanter Punkt oder bekannte Koordinaten; schildere, was geschehen ist und wie viele Menschen betroffen sind.",
                "Bleibe in der Leitung und folge den Anweisungen. Wenn erreichbar, hilf den Rettungskräften den Ort zu finden."),
            "Die Nummer 112 ist in der EU kostenfrei. Lerne die Erste-Hilfe-Praxis in einem anerkannten Kurs.",
            "Dieser Offline-Text setzt keinen Notruf ab. Für einen Anruf wird ein erreichbares Netz benötigt. Keine Zeit mit Lesen verlieren, wenn sofort Hilfe nötig ist.",DRK),
        entry("stock",Category.PREP,"Vorrat für den Alltag","Essbares rotieren statt Notvorrat verstauben lassen.","Vorrat Trinkwasser Lebensmittel Notfall Tag X",
            immutable("Plane einen gut erreichbaren Vorrat, der zu deinem Haushalt, Allergien und Bedürfnissen passt.",
                "Lagere ausreichend sicheres Trinkwasser sowie haltbare Lebensmittel, auch kalt verzehrbare Produkte.",
                "Ergänze bei normalen Einkäufen kleine Mengen und verbrauche ältere Ware zuerst.",
                "Berücksichtige Kinder, Haustiere und persönliche Hilfsmittel."),
            "Eine Liste mit Mindesthaltbarkeit und Bestandsmenge erleichtert den laufenden Austausch.",
            "Keine pauschale Versorgungsgarantie durch unsere Packliste. Vorrat regelmäßig kontrollieren und amtliche Hinweise beachten.",STOCK),
        entry("power",Category.PREP,"Stromausfall vorbereiten","Licht, Informationen, Wärme und kalte Gerichte.","Stromausfall Blackout Radio Lampe Powerbank Batterie Heizung",
            immutable("Halte Taschenlampen, passende Batterien, geladene Powerbank und ein batteriebetriebenes Radio bereit.",
                "Notiere wichtige Telefonnummern und halte nötige Dokumente erreichbar.",
                "Öffne Kühl- und Gefriergeräte möglichst selten; beachte die Lebensmittelsicherheit.",
                "Verfolge amtliche Angaben, nutze sichere Wärmequellen und plane Mahlzeiten ohne Strom."),
            "Geräte regelmäßig laden und an einem festen Ort lagern. Batterien getrennt aufbewahren.",
            "Keine Campingkocher, Grills oder Notstromaggregate in geschlossenen Räumen. Keine riskante improvisierte elektrische Einspeisung.",POWER,CO),
        entry("flatbread",Category.COOK,"Pfannenbrot: Mehl und Wasser","2 Grundzutaten, optional Salz. Ohne Hefe.","Brot Fladenbrot Pfannenbrot Stockbrot Mehl Wasser Rezept",
            immutable("Zutaten für 2 kleine Fladen: 100 g Weizenmehl, etwa 60 ml sicheres Trinkwasser, optional eine Prise Salz und etwas Öl.",
                "In sauberer Schüssel mischen; Wasser nach und nach zugeben, bis ein weicher formbarer Teig entsteht.",
                "Zwei dünne Fladen formen. In einer Pfanne bei mittlerer Hitze auf einem zugelassenen Kocher oder einer erlaubten, sicheren Kochstelle von beiden Seiten backen.",
                "Weiter garen, bis auch die Mitte vollständig durchgebacken ist. Außen goldbraun allein genügt nicht."),
            "Dünne Fladen brauchen weniger Garzeit als ein dicker Laib. Optional nach dem Backen mit bekannten, sicheren Zutaten belegen.",
            "Rohen Teig oder rohes Mehl nicht essen. Hände und Geräte reinigen. Nur im Freien und an erlaubter Stelle kochen.",FLOUR,HYGIENE,CO,BBKCOOK),
        entry("oatmeal",Category.COOK,"Wasser-Haferbrei","Wärmendes Frühstück mit einem Topf.","Haferflocken Porridge Brei Frühstück Hafer Wasser Rezept",
            immutable("Zutaten als Portionsbeispiel: 50 g Haferflocken, 200 ml sicheres Trinkwasser, optional Salz oder Zucker.",
                "Wasser und Flocken in einen Topf geben, aufkochen und bei kleiner Hitze unter Rühren nach Packungsangabe weich garen.",
                "Bei Bedarf etwas sicheres Wasser nachgießen. Frisch essen; optional haltbare Nüsse oder Trockenfrüchte ergänzen, wenn verträglich."),
            "Für eine einfachere Reinigung den Topf gleich nach der Mahlzeit spülen.",
            "Nur sauberes Trinkwasser verwenden; Verderbliches ohne Kühlung nicht aufbewahren. Kocher nur im Freien.",COOK,HYGIENE,CO),
        entry("lentil-soup",Category.COOK,"Ein-Topf-Linsensuppe","Rote Linsen, Wasser und Gewürz – wenig Kochgeschirr.","Linsen Eintopf Suppe One Pot rote Linsen Rezept",
            immutable("Zutaten als Portionsbeispiel: 80 g rote Linsen, 300–400 ml sicheres Trinkwasser, optional Brühe oder Salz.",
                "Linsen nach Packungsangabe kontrollieren und mit Trinkwasser abspülen.",
                "Mit Wasser zum Kochen bringen und nach Packungsangabe garen, bis alle Linsen weich sind; ab und zu rühren und bei Bedarf Wasser ergänzen.",
                "Nach Wunsch würzen und direkt essen."),
            "Ein Deckel reduziert Wärmeverluste. Geschälte rote Linsen sind für kurze Kochzeiten praktisch.",
            "Keine rohen oder halb gegarten Hülsenfrüchte essen. Rote Linsen nicht durch ungekochte Trockenbohnen mit gleicher Garzeit ersetzen. Nur im Freien kochen.",LENTILS,LEGUMES,CO),
        entry("couscous",Category.COOK,"Couscous mit Dosenbohnen","Eine Schüssel, heißes Wasser, vorgegarte Hülsenfrüchte.","Couscous Bohnen Kichererbsen Konserve Rezept",
            immutable("Zutaten als Portionsbeispiel: 80 g Instant-Couscous, Trinkwasser nach Packungsangabe, etwa 100 g vorgegarte verzehrfertige Bohnen aus intakter Konserve; optional Öl oder Gewürz.",
                "Couscous mit der auf der Packung genannten Menge heißem Trinkwasser übergießen und zugedeckt quellen lassen.",
                "Fertige Bohnen je nach Verpackungsangabe abgießen, bei Bedarf erhitzen und unterheben. Abschmecken und direkt verzehren."),
            "Couscous benötigt häufig nur heißes Wasser und ein Gefäß; die Packung ist maßgeblich.",
            "Nur ausdrücklich verzehrfertig vorgegarte Bohnen verwenden, keine rohen Trockenbohnen. Reste ohne Kühlung nicht aufheben.",COOK,LEGUMES,HYGIENE),
        entry("cold-beans",Category.COOK,"Bohnensalat ohne Kocher","Zwei Zutaten, kein Feuer notwendig.","Bohnensalat Dosenbohnen Mais kalt Notvorrat Rezept",
            immutable("Zutaten als Portionsbeispiel: eine kleine Dose verzehrfertige vorgegarte Bohnen und eine kleine Dose verzehrfertiger Mais; optional Öl oder Gewürz.",
                "Intakte Dosen mit sauberem Öffner öffnen, nach Verpackungshinweis abgießen und in sauberem Gefäß vermischen.",
                "Optional würzen und direkt essen."),
            "Sinnvoll als Ausweichmahlzeit, wenn Feuer verboten ist oder Brennstoff fehlt.",
            "Nur verzehrfertige Produkte aus unbeschädigten Packungen; keine Trockenbohnen. Keine Reste ohne sichere Kühlung.",COOK,LEGUMES,HYGIENE,STOCK),
        entry("crispbread-peanut",Category.COOK,"Knäckebrot mit Nussmus","Kalt und ohne Kochgeschirr.","Knäckebrot Erdnussmus Nussmus kalt Frühstück Rezept",
            immutable("Zutaten für 1 Portion: 4 Scheiben Knäckebrot, 30 g Erdnussmus, optional 20 g Rosinen.","Knäckebrot auf einem sauberen Teller bereitlegen.","Mit einem sauberen Messer bestreichen und nach Wunsch Rosinen darauf verteilen."),
            "Ein kleiner Portionsbeutel ist praktisch.",
            "Nur bei verträglichen Nüssen bzw. Erdnüssen. Aufbewahrungshinweise beachten.",COOK,HYGIENE,STOCK),
        entry("muesli-milk",Category.COOK,"Müsli mit haltbarer Milch","Ohne Herd; schnelle Frühstücksschüssel.","Müsli Hafer Milch UHT kalt Frühstück Rezept",
            immutable("Zutaten für 1 Portion: 60 g verzehrfertiges Müsli, 200 ml H-Milch aus einer kleinen ungeöffneten Packung, 20 g Trockenobst.","Müsli in eine saubere Schüssel geben, Milch darüber gießen.","Trockenobst dazugeben und direkt essen."),
            "Kleine Milchpackungen vermeiden ungekühlte Reste.",
            "Milch nach Öffnen kühlen oder sofort verbrauchen. Nur verzehrfertiges Müsli verwenden.",COOK,HYGIENE,STOCK),
        entry("chickpea-corn",Category.COOK,"Kichererbsen-Mais-Salat","Zwei Konserven, kalt essbar.","Kichererbsen Mais Öl Essig kalt Rezept",
            immutable("Zutaten für 1 Portion: 150 g verzehrfertige Kichererbsen, 100 g verzehrfertiger Mais, 1 EL Öl, 1 TL Essig.","Konserven öffnen und nach Verpackungsangabe abgießen.","Mit Öl und Essig vermengen; sofort essen."),
            "Kleine Dosen passend zur Personenzahl wählen.",
            "Keine rohen getrockneten Kichererbsen. Reste ohne sichere Kühlung nicht lagern.",COOK,HYGIENE,STOCK,LEGUMES),
        entry("tuna-crispbread",Category.COOK,"Thunfisch-Knäckebrot","Schnell und kalt mit Fischkonserve.","Thunfisch Fisch Knäckebrot kalt Rezept",
            immutable("Zutaten für 1 Portion: 1 kleine Dose verzehrfertiger Thunfisch, 4 Scheiben Knäckebrot, optional Pfeffer.","Dose mit sauberem Öffner öffnen; Thunfisch nach Bedarf abtropfen lassen.","Auf Knäckebrot verteilen und unmittelbar essen."),
            "Eine Portionsdose spart Verpackungsreste.",
            "Nur intakte Konserven; Fisch nach Öffnen sofort verzehren oder sicher kühlen.",COOK,HYGIENE,STOCK),
        entry("fruit-muesli",Category.COOK,"Frucht-Müsli ohne Milch","Konservenobst und Trockenmüsli.","Obstkompott Müsli Früchte kalt Rezept",
            immutable("Zutaten für 1 Portion: 60 g verzehrfertiges Müsli, 150 g Dosenobst mitsamt etwas Saft.","Obst in einer sauberen Schale klein schneiden, falls nötig.","Müsli mit etwas Fruchtsaft vermengen und Obst darübergeben; direkt essen."),
            "Auch ungesüßtes Obst eignet sich.",
            "Geöffnete Obstkonserven ohne Kühlung nicht aufheben.",COOK,HYGIENE,STOCK),
        entry("tomato-pasta",Category.COOK,"Tomaten-Nudeln aus einem Topf","Wenige haltbare Zutaten.","Nudeln Tomaten Pasta One Pot Rezept",
            immutable("Zutaten für 1 Portion: 100 g kleine Nudeln, 200 g stückige Tomaten aus der Dose, etwa 200 ml Trinkwasser, 1 TL Öl, optional Salz.","Tomaten, Wasser und Nudeln im Topf aufkochen.","Unter regelmäßigem Rühren bei kleiner Hitze nach Packungsangabe vollständig garen; nach Bedarf Trinkwasser hinzufügen."),
            "Kleine Nudelformen sind praktisch für einen Kocher.",
            "Nudeln frisch essen; keine gegarten Reste ohne sichere Kühlung. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO),
        entry("rice-peas",Category.COOK,"Reis mit Erbsen","Reis und Gemüse aus der Konserve.","Reis Erbsen Ein Topf Rezept",
            immutable("Zutaten für 1 Portion: 80 g Reis, Trinkwasser nach Packungsangabe, 100 g verzehrfertige Dosenerbsen, 1 TL Öl.","Reis mit Trinkwasser nach Packungsangabe vollständig garen.","Erbsen abgießen, mit dem Reis in den letzten Minuten erhitzen und würzen."),
            "Kochbeutel sind nicht erforderlich; Deckel nutzen.",
            "Gegarten Reis frisch essen; ohne sichere Kühlung nicht aufbewahren. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO),
        entry("potato-mash",Category.COOK,"Kartoffelbrei mit Dosenmöhren","Kurze Garzeit mit Instantflocken.","Kartoffelflocken Püree Möhren Wasser Topf Rezept",
            immutable("Zutaten für 1 Portion: 1 Portion Instant-Kartoffelbrei für Wasserzubereitung laut Packung, Wasser laut Packung, 100 g verzehrfertige Dosenmöhren.","Wasser erhitzen, Kartoffelflocken nach Packungsangabe einrühren.","Möhren abgießen, klein drücken und mit dem Brei gründlich erhitzen."),
            "Bei Auswahl auf Zubereitung ausschließlich mit Wasser achten.",
            "Nur mit Trinkwasser zubereiten; keine Reste ohne sichere Kühlung. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO),
        entry("chickpea-tomato",Category.COOK,"Tomaten-Kichererbsen-Topf","Wärmender Eintopf aus Konserven.","Tomaten Kichererbsen Curry Eintopf Rezept",
            immutable("Zutaten für 1 Portion: 150 g stückige Dosentomaten, 150 g verzehrfertige Kichererbsen, 50 ml Trinkwasser, optional Currygewürz.","Tomaten und Wasser in den Topf geben; zum Kochen bringen.","Kichererbsen abgießen, dazugeben und alles unter Rühren gründlich erhitzen."),
            "Ein Deckel hilft beim Erwärmen.",
            "Keine ungegarten Trockenhülsenfrüchte verwenden. Frisch verzehren. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO,LEGUMES),
        entry("red-lentil-tomato",Category.COOK,"Rote Linsen mit Tomate","Sättigendes Ein-Topf-Gericht.","Rote Linsen Tomaten Dal Eintopf Rezept",
            immutable("Zutaten für 1 Portion: 80 g rote Linsen, etwa 300 ml Trinkwasser, 100 g Dosentomaten, optional Gewürze.","Linsen nach Packungsangabe abspülen und in Wasser vollständig weich kochen.","Tomaten zugeben, alles erneut erhitzen und bei Bedarf etwas Wasser ergänzen."),
            "Geschälte rote Linsen benötigen wenig Garzeit; Packung beachten.",
            "Linsen vollständig garen; Reste ohne Kühlung nicht aufheben. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO,LEGUMES),
        entry("instant-semolina",Category.COOK,"Grießbrei mit Trockenobst","Ein kleiner Topf für ein warmes Frühstück.","Grieß Hartweizengrieß Trockenfrüchte Brei Rezept",
            immutable("Zutaten für 1 Portion: 50 g Grieß, 250 ml Trinkwasser, 20 g Trockenobst, optional Zucker.","Wasser aufkochen und Grieß unter Rühren einrieseln lassen.","Bei kleiner Hitze nach Packungsangabe vollständig garen; Trockenobst einrühren."),
            "Einen Topf mit ausreichend Platz verwenden.",
            "Grieß nicht roh essen. Brei sofort verzehren. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO),
        entry("pasta-tuna",Category.COOK,"Nudeln mit Thunfisch und Tomate","Mit haltbaren Zutaten aus Dose und Tüte.","Nudeln Thunfisch Tomaten Fisch Rezept",
            immutable("Zutaten für 1 Portion: 100 g Nudeln, Trinkwasser nach Packungsangabe, 1 kleine verzehrfertige Thunfischdose, 100 g Dosentomaten.","Nudeln mit Trinkwasser nach Packungsangabe garen und abgießen.","Tomaten und Thunfisch in den Topf geben und zusammen gründlich erhitzen."),
            "Den Topf nach dem Garen direkt als Kochgefäß für die Soße nutzen.",
            "Fischreste und gegarte Nudeln ohne Kühlung nicht aufheben. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO),
        entry("pan-oat-flatbread",Category.COOK,"Hafer-Fladen aus der Pfanne","Einfache Abwechslung zum Pfannenbrot.","Haferflocken Mehl Fladen Pfanne Rezept",
            immutable("Zutaten für 1 Portion: 50 g Haferflocken, 50 g Weizenmehl, etwa 80 ml Trinkwasser, 1 TL Öl, Prise Salz.","Alles bis auf das Öl zu einem formbaren Teig mischen, etwas quellen lassen und flache kleine Fladen formen.","Pfanne mit Öl bei mittlerer Hitze erhitzen und Fladen beidseitig bis zur vollständigen Durchgarung backen."),
            "Dünne Fladen lassen sich leichter durchbacken.",
            "Rohes Mehl und rohen Teig nicht essen. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO,FLOUR),
        entry("pan-potato-beans",Category.COOK,"Kartoffel-Bohnen-Pfanne","Vorgegarte Lebensmittel, eine Pfanne.","Kartoffeln Bohnen Pfanne Konserven Rezept",
            immutable("Zutaten für 1 Portion: 200 g verzehrfertige Dosenkartoffeln, 100 g verzehrfertige weiße Bohnen, 1 EL Öl.","Kartoffeln und Bohnen abgießen; Kartoffeln in kleine Stücke schneiden.","Öl in einer Pfanne erhitzen, Kartoffeln und Bohnen zusammen gründlich erhitzen und würzen."),
            "Bohnen gegen anderes verzehrfertiges Dosengemüse tauschen.",
            "Nur vorgegarte verzehrfertige Konserven, keine Trockenbohnen. Sofort essen. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO,LEGUMES),
        entry("pan-fruit-toast",Category.COOK,"Süße Brotpfanne mit Obst","Haltbares Brot und Dosenobst.","Brot Obst Pfanne süß Rezept",
            immutable("Zutaten für 1 Portion: 2 Scheiben haltbares verzehrfertiges Brot, 100 g Dosenobst, 1 TL Öl, optional Zimt.","Brot in Würfel schneiden und in etwas Öl in der Pfanne rösten.","Obst abgießen, dazugeben und warm werden lassen; sofort servieren."),
            "Auch Brot aus einer geeigneten haltbaren Packung ist möglich.",
            "Keine bereits verdorbenen oder verschimmelten Lebensmittel verwenden. Nur im Freien an erlaubter Stelle kochen.",COOK,HYGIENE,CO)
    );

    public static List<Entry> all(){return ENTRIES;}
    public static Entry find(String id){
        if(id==null)return null;
        for(Entry entry:ENTRIES)if(entry.id().equals(id))return entry;
        return null;
    }
    // Use the same folding for German and keyboard transliterations; only local text is searched.
    static String fold(String value){
        if(value==null)return "";
        String s=value.toLowerCase(Locale.ROOT).replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss");
        s=Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}+","");
        return s.replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
    }
    public static List<Entry> search(String query,Category category,Set<String> favorites,boolean favoritesOnly){
        String folded=fold(query);
        String[] parts=folded.isEmpty()?new String[0]:folded.split(" ");
        List<Entry> result=new ArrayList<>();
        for(Entry e:ENTRIES){
            if(category!=null&&e.category()!=category)continue;
            if(favoritesOnly&&(favorites==null||!favorites.contains(e.id())))continue;
            if(parts.length==0){result.add(e);continue;}
            String field=fold(e.title()+" "+e.preview()+" "+e.keywords()+" "+e.category().label+" "+String.join(" ",e.steps())+" "+e.tip()+" "+e.caution());
            boolean match=true;
            for(String part:parts)if(!field.contains(part)){match=false;break;}
            if(match)result.add(e);
        }
        return immutableCopy(result);
    }
}
