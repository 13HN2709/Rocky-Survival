package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.HashSet;
import java.util.concurrent.CancellationException;
import java.util.regex.Pattern;

/** Offline reference data, independent of AI scores. Construction and searches run off the UI thread.
 * Index is immutable after loading; everyday aliases never modify the scientific names or model labels. */
final class PlantAtlas {
    record Name(String scientific,String german,String source,String redList){}
    record SearchResult(List<Name> entries,int everydayCount){
        int simpleCount(){return everydayCount>0?everydayCount:Math.min(5,entries.size());}
    }
    private record Row(Name name,List<String> fields,List<String> everyday,String key,boolean finer,boolean de,boolean profile){}
    private record Hit(Row row,int score){}
    private static final Pattern SPACE=Pattern.compile("\\s+");
    private static final Pattern FINER=Pattern.compile(".*\\s(?:subsp\\.|ssp\\.|var\\.|f\\.|agg\\.|sect\\.|s\\.\\s?[ls]\\.).*");
    private static final Pattern COSMETIC=Pattern.compile("[.\\s]");
    private static final Pattern ALIASES=Pattern.compile("[,·;]");
    private final Map<String,Name> names=new LinkedHashMap<>();
    private final Map<String,JSONObject> profiles=new LinkedHashMap<>();
    private final List<Row> index=new ArrayList<>();
    private final List<Name> starters=new ArrayList<>();
    private PlantAtlas(){}
    static PlantAtlas empty(){return new PlantAtlas();}
    interface Assets{InputStream open(String path)throws java.io.IOException;}
    PlantAtlas(Context context){this(path->context.getAssets().open(path));}
    PlantAtlas(Assets source){
        try(BufferedReader r=new BufferedReader(new InputStreamReader(source.open("atlas/german_names.tsv"),StandardCharsets.UTF_8))){
            String line;int total=0;
            while((line=r.readLine())!=null){
                interrupted();
                if(++total>10000||line.length()>800)throw new java.io.IOException("Name list limit");
                String[] a=line.split("\\t",-1);
                if(a.length!=4||a[0].trim().isEmpty()||a[1].trim().isEmpty()||!(a[2].equals("DE2018")||a[2].equals("BAV")))continue;
                names.put(normalize(a[0]),new Name(a[0],a[1],a[2],a[3]));
            }
        }catch(CancellationException e){throw e;}catch(Exception e){names.clear();}
        try(InputStream in=source.open("atlas/profiles.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){interrupted();if(out.size()+n>100000)throw new java.io.IOException("Atlas limit");out.write(b,0,n);}
            JSONArray a=new JSONArray(out.toString("UTF-8"));
            for(int i=0;i<a.length();i++){JSONObject p=a.getJSONObject(i);profiles.put(normalize(p.getString("scientific")),p);}
        }catch(CancellationException e){throw e;}catch(Exception e){profiles.clear();}
        for(Name n:names.values()){
            interrupted();JSONObject p=profile(n.scientific());String label=p==null?n.german():p.optString("name",n.german());
            Name display=new Name(n.scientific(),label,n.source(),n.redList());
            List<String> everyday=new ArrayList<>();
            if(p!=null){JSONArray a=p.optJSONArray("everydayAliases");if(a!=null)for(int i=0;i<a.length();i++){String alias=fold(a.optString(i));if(!alias.isEmpty())everyday.add(alias);}}
            List<String> fields=fields(label,n.german(),n.scientific());fields.addAll(everyday);
            index.add(new Row(display,fields,everyday,dedupeKey(n.scientific(),label),isInfraspecific(n.scientific()),n.source().equals("DE2018"),p!=null));
        }
        for(JSONObject p:profiles.values()){
            String sci=p.optString("scientific");Name n=lookup(sci);
            starters.add(new Name(sci,p.optString("name"),n==null?"":n.source(),n==null?"":n.redList()));
        }
    }
    boolean available(){return !names.isEmpty()&&!profiles.isEmpty();}
    static String normalize(String s){return s==null?"":SPACE.matcher(s.trim()).replaceAll(" ");}
    static String fold(String s){return normalize(s).toLowerCase(Locale.GERMAN).replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss");}
    Name lookup(String scientific){return names.get(normalize(scientific));}
    JSONObject profile(String scientific){return profiles.get(normalize(scientific));}
    String preferredName(String scientific,String provider){
        JSONObject p=profile(scientific);if(p!=null)return p.optString("name","");
        Name n=lookup(scientific);if(n!=null)return n.german();
        return provider==null?"":provider.trim();
    }
    String sourceLabel(String scientific,String provider){
        if(profile(scientific)!=null)return "Rocky-Atlas · Fachquellen";
        Name n=lookup(scientific);
        if(n!=null)return n.source().equals("DE2018")?"Deutsche Rote Liste 2018 / GBIF":"SNSB Bayern / GBIF";
        return provider!=null&&!provider.trim().isEmpty()?"Pl@ntNet": "";
    }
    List<Name> starterProfiles(String habitat){
        if("ALL".equals(habitat))return new ArrayList<>(starters);
        List<Name> result=new ArrayList<>();
        for(Name n:starters){JSONObject p=profile(n.scientific());if(p==null)continue;
            if("GIFTIG".equals(habitat)){if("TOXIC".equals(p.optString("foodStatus")))result.add(n);continue;}
            JSONArray a=p.optJSONArray("habitats");if(a!=null)for(int i=0;i<a.length();i++)if(habitat.equals(a.optString(i))){result.add(n);break;}
        }
        return result;
    }
    SearchResult search(String query){
        String q=fold(query);if(q.isEmpty())return new SearchResult(Collections.emptyList(),0);
        List<Hit> hits=new ArrayList<>();
        for(Row r:index){
            interrupted();
            int score=r.everyday().contains(q)?-1:rank(q,r.fields());
            if(score<9)hits.add(new Hit(r,score));
        }
        interrupted();
        hits.sort(Comparator.comparingInt(Hit::score)
            .thenComparingInt(h->h.row().finer()?1:0)
            .thenComparingInt(h->h.row().de()?0:1)
            .thenComparingInt(h->h.row().profile()?0:1)
            .thenComparing(h->h.row().name().german(),String.CASE_INSENSITIVE_ORDER)
            .thenComparing(h->h.row().name().scientific()));
        List<Name> entries=new ArrayList<>();HashSet<String> seen=new HashSet<>();int everyday=0;
        for(Hit h:hits){
            interrupted();
            if(seen.add(h.row().key())){entries.add(h.row().name());if(h.score()<0)everyday++;}
        }
        return new SearchResult(Collections.unmodifiableList(entries),everyday);
    }
    private static void interrupted(){if(Thread.currentThread().isInterrupted())throw new CancellationException();}
    static boolean isInfraspecific(String scientific){return FINER.matcher(normalize(scientific)).matches();}
    static String dedupeKey(String scientific,String german){
        return COSMETIC.matcher(normalize(scientific)).replaceAll("")+"|"+normalize(german).toLowerCase(Locale.GERMAN);
    }
    private static List<String> fields(String... names){
        List<String> fields=new ArrayList<>();
        for(String name:names)for(String alias:ALIASES.split(fold(name))){String s=alias.trim();if(!s.isEmpty())fields.add(s);}
        return fields;
    }
    static int matchRank(String q,String... names){return rank(fold(q),fields(names));}
    private static int rank(String q,List<String> fields){
        if(q.isEmpty())return 9;
        int best=9;
        for(String s:fields){
            if(s.equals(q))return 0;
            int at=s.indexOf(q);
            while(at>=0){
                int end=at+q.length();
                if((at==0||!Character.isLetterOrDigit(s.charAt(at-1)))&&(end==s.length()||!Character.isLetterOrDigit(s.charAt(end))))best=Math.min(best,1);
                else if(at==0)best=Math.min(best,2);
                else best=Math.min(best,3);
                at=s.indexOf(q,at+1);
            }
        }
        return best;
    }
    static String redListLabel(String code){
        return switch(code==null?"":code){
            case "*" -> "Ungefährdet";
            case "0" -> "Ausgestorben oder verschollen";
            case "1" -> "Vom Aussterben bedroht";
            case "2" -> "Stark gefährdet";
            case "3" -> "Gefährdet";
            case "G" -> "Gefährdung unbekannten Ausmaßes";
            case "R" -> "Extrem selten";
            case "V" -> "Vorwarnliste";
            case "D" -> "Daten unzureichend";
            case "nb" -> "Nicht bewertet";
            default -> "";
        };
    }
}
