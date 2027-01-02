package de.firetvstick2k2.rockysurvival;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/** Deliberately small, locally curated selection; not a complete camping database. */
final class CampDirectory {
    static final String REVIEW_DATE="02.01.2027";
    static final String SH_PROGRAM="https://www.schleswig-holstein.de/DE/landesregierung/ministerien-behoerden/VII/_startseite/Artikel2023/III/230906_Wildcampen_Radurlaub?nn=3c8c09c4-aabe-487a-96a9-2d699ae9cf12";
    static final String SH_OVERVIEW="https://www.stiftungsland.de/touren-und-termine/entdecken/trekkingplaetze/";
    enum Price {FREE("Kostenlos"),PAID("Kostenpflichtig");
        final String label;Price(String label){this.label=label;}}
    record Geo(double lat,double lon){Geo {
        if(!Double.isFinite(lat)||!Double.isFinite(lon)||lat<47||lat>56||lon<5||lon>16)
            throw new IllegalArgumentException("Invalid Germany coordinate");
    }}
    record Site(String id,String title,List<String> regions,Price price,String priceText,
                String details,String access,String source,boolean directory,Geo position){}
    private static List<String> regions(String... ids){return Collections.unmodifiableList(Arrays.asList(ids));}
    private static final String SH="schleswig-holstein";
    private static final String SH_BASE="https://www.stiftungsland.de/touren-und-termine/entdecken/trekkingplatz/";
    private static Site sh(String id,String title,String details,String path,double lat,double lon){
        return new Site(id,title,regions(SH),Price.FREE,"Laut Programm gratis",
                details,"Zu Fuß/Rad; eine Nacht, kleine Zelte, kein Feuer. Vor Ort auf Hinweise achten.",
                SH_BASE+path,false,new Geo(lat,lon));
    }
    private static final List<Site> SITES=Collections.unmodifiableList(Arrays.asList(
        sh("segeberger-heide","Segeberger Heide","Landesforsten; vorgesehener Waldplatz. Saisonale mobile Toilette und Müllcontainer am Waldspielplatz. Keine Anmeldung laut Betreiberseite.","segeberger-heide/",53.932890,10.086360),
        sh("trappenkamp","Erlebniswald Trappenkamp","Landesforsten; öffentlicher Teil des Erlebniswalds, auch außerhalb seiner regulären Öffnungszeiten erreichbar. Keine Anmeldung laut Betreiberseite.","erlebniswald-trappenkamp/",54.023902,10.237641),
        sh("gieselautal","Gieselautal · Albersdorf","Gemeinde Albersdorf; ausgewiesener Platz im öffentlich zugänglichen Abschnitt des Steinzeitparks, keine Sanitärräume. Keine Anmeldung laut Betreiberseite.","gieselautal/",54.133197,9.291780),
        sh("winderatter-see","Winderatter See","Stiftung Naturschutz; ausgewiesener Platz westlich des Sees. Keine Anmeldung laut Betreiberseite.","winderatter-see",54.740806,9.588111),
        new Site("scheuereck","Scheuereck · Bayerischer Wald",regions("bayern"),Price.FREE,"0 € laut Nationalparkverwaltung",
                "Vier ausgewiesene Zeltstellplätze. Einfaches WC und Wasseranschluss laut Betreiber; Trinkwasserqualität vor Ort klären.",
                "Saison 1.4.–15.11., bis zwei Nächte. Vorher mit Haus zur Wildnis Anmeldung/Verfügbarkeit klären. Nur ausgewiesene Plätze; kein Feuer.",
                "https://www.nationalpark-bayerischer-wald.bayern.de/besucher/einrichtungen/camping/index.htm",false,null),
        new Site("trekking-eifel","Trekking Eifel",regions("nordrhein-westfalen","rheinland-pfalz"),Price.PAID,"18 € pro Zelt, ggf. örtliche Abgabe",
                "Regionalangebot mit Naturlagerplätzen. Plätze und Verfügbarkeit auf Betreiberseite; die Saison 2027 soll im Frühjahr buchbar werden.",
                "Vorab buchen; öffentliche Parkplätze verwenden, zu Fuß weiter. Feuerverbot beachten. Genaue Anfahrt beim Anbieter.",
                "https://www.trekking-eifel.de/de/jetzt-buchen/",true,null),
        new Site("trekking-sauerland","Trekking Sauerland · Hallenberg",regions("nordrhein-westfalen"),Price.PAID,"20 € je Plattform/Nacht",
                "Regionalangebot; Platz für bis zu zwei kleine Zelte auf Plattformen, Komposttoiletten. Wasser und Verpflegung selbst mitbringen.",
                "Buchung erforderlich; Standortkoordinaten erst nach Buchung. Aktuelle Saison und Platzverfügbarkeit prüfen.",
                "https://www.naturpark-sauerland-rothaargebirge.de/de/naturerholung/trekking/trekkingplaetze",true,null),
        new Site("trekking-pfalz","Trekking Pfalz",regions("rheinland-pfalz"),Price.PAID,"18 € je Zelt/Nacht laut Buchungsseite",
                "Regionalangebot für kleine Zelte, Wanderstrecken zwischen Naturlagerplätzen.",
                "April–Oktober laut Betreiber; vorher verbindlich buchen, Wasser mitbringen, Koordinaten nach Zahlung. Brand-/Betretungsregeln prüfen.",
                "https://www.trekking-pfalz.de/buchung",true,null),
        new Site("trekking-schwarzwald","Trekking Schwarzwald",regions("baden-wuerttemberg"),Price.PAID,"15 € je Zelt/Nacht laut Camp-Übersicht",
                "Regionalangebot mit Plätzen für kleine Zelte, nur zu Fuß erreichbar. Wasser selbst mitbringen.",
                "Regulär Mai–Oktober, 2027 Buchungsbeginn voraussichtlich Mitte März; einzelne Ausnahmen laut Betreiber. Vorher buchen.",
                "https://www.trekking-schwarzwald.de/regionen/nordschwarzwald/camps/",true,null)
    ));
    private CampDirectory(){}
    static List<Site> all(){return SITES;}
    static Site byId(String id){for(Site s:SITES)if(s.id().equals(id))return s;return null;}
    static List<Site> filter(String region,Price price){
        List<Site> result=new ArrayList<>();
        for(Site s:SITES)if((region==null||s.regions().contains(region))&&(price==null||s.price()==price))result.add(s);
        return Collections.unmodifiableList(result);
    }
    /** Only an already associated site region or the whole-country map. Never guess a secret location. */
    static String mapFor(Site site,Predicate<String> associated){
        if(site==null||site.position()==null||site.directory())return null;
        for(String id:site.regions())if(associated.test(id))return id;
        return associated.test("germany")?"germany":null;
    }
    static boolean visibleOn(Site site,String region,double minLat,double minLon,double maxLat,double maxLon){
        if(site==null||site.position()==null||site.directory()||
                !("germany".equals(region)||site.regions().contains(region)))return false;
        Geo g=site.position();return g.lat()>=minLat&&g.lat()<=maxLat&&g.lon()>=minLon&&g.lon()<=maxLon;
    }
}
