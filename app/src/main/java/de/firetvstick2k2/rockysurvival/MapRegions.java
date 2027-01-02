package de.firetvstick2k2.rockysurvival;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Fixed public Mapsforge catalogue; sizes are approximate directory listings, not file verification. */
final class MapRegions {
    static final long MAX_MAP_BYTES=4L*1024*1024*1024;
    static final byte[] MAGIC="mapsforge binary OSM".getBytes(StandardCharsets.US_ASCII);
    record Region(String id,String title,String sizeHint,double lat,double lon,int zoom) {
        String fileName(){return id+".map";}
        String url(){
            return "https://download.mapsforge.org/maps/v5/europe/"+(id.equals("germany")?"":"germany/")+fileName();
        }
        boolean containsAnchor(double minLat,double minLon,double maxLat,double maxLon){
            return Double.isFinite(minLat)&&Double.isFinite(minLon)&&Double.isFinite(maxLat)&&Double.isFinite(maxLon)&&
                minLat>=-90&&maxLat<=90&&minLon>=-180&&maxLon<=180&&minLat<maxLat&&minLon<maxLon&&
                lat>=minLat&&lat<=maxLat&&lon>=minLon&&lon<=maxLon;
        }
    }
    private static final List<Region> ALL=Collections.unmodifiableList(Arrays.asList(
        new Region("germany","Deutschland komplett","3,0 GB",51.16,10.45,7),
        new Region("baden-wuerttemberg","Baden-Württemberg","406 MB",48.78,9.18,12),
        new Region("bayern","Bayern","551 MB",48.14,11.58,12),
        new Region("berlin","Berlin","50 MB",52.52,13.405,12),
        new Region("brandenburg","Brandenburg","188 MB",52.39,13.06,12),
        new Region("bremen","Bremen","13 MB",53.08,8.80,12),
        new Region("hamburg","Hamburg","28 MB",53.55,9.99,12),
        new Region("hessen","Hessen","219 MB",50.08,8.24,12),
        new Region("mecklenburg-vorpommern","Mecklenburg-Vorpommern","96 MB",53.63,11.41,12),
        new Region("niedersachsen","Niedersachsen","349 MB",52.37,9.73,12),
        new Region("nordrhein-westfalen","Nordrhein-Westfalen","586 MB",51.962,7.625,13),
        new Region("rheinland-pfalz","Rheinland-Pfalz","183 MB",50.0,8.27,12),
        new Region("saarland","Saarland","35 MB",49.24,6.99,12),
        new Region("sachsen","Sachsen","166 MB",51.05,13.74,12),
        new Region("sachsen-anhalt","Sachsen-Anhalt","124 MB",52.12,11.63,12),
        new Region("schleswig-holstein","Schleswig-Holstein","110 MB",54.32,10.14,12),
        new Region("thueringen","Thüringen","112 MB",50.98,11.03,12)
    ));
    private MapRegions(){}
    static List<Region> all(){return ALL;}
    static Region byId(String id){for(Region r:ALL)if(r.id().equals(id))return r;return null;}
    static boolean sizeAllowed(long n){return n>=94&&n<=MAX_MAP_BYTES;}
    static boolean magicValid(byte[] header){return Arrays.equals(header,MAGIC);}
    static boolean safeMapName(String name){
        if(name==null||name.length()>240||name.length()<5||name.contains("/")||name.contains("\\")||name.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT))return false;
        return name.toLowerCase(java.util.Locale.ROOT).endsWith(".map");
    }
}
