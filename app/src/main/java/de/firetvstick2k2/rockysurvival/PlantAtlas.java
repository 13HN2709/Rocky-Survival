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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/** Offline reference data, independent of AI scores. Source attribution accompanies every entry. */
final class PlantAtlas {
    record Name(String scientific,String german,String source,String redList){}
    private final Map<String,Name> names=new LinkedHashMap<>();
    private final Map<String,JSONObject> profiles=new LinkedHashMap<>();
    PlantAtlas(Context context){
        try(BufferedReader r=new BufferedReader(new InputStreamReader(context.getAssets().open("atlas/german_names.tsv"),StandardCharsets.UTF_8))){
            String line;int total=0;
            while((line=r.readLine())!=null){
                if(++total>10000||line.length()>800)throw new java.io.IOException("Name list limit");
                String[] a=line.split("\\t",-1);
                if(a.length!=4||a[0].trim().isEmpty()||a[1].trim().isEmpty()||!(a[2].equals("DE2018")||a[2].equals("BAV")))continue;
                names.put(normalize(a[0]),new Name(a[0],a[1],a[2],a[3]));
            }
        }catch(Exception e){names.clear();}
        try(InputStream in=context.getAssets().open("atlas/profiles.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>100000)throw new java.io.IOException("Atlas limit");out.write(b,0,n);}
            JSONArray a=new JSONArray(out.toString("UTF-8"));
            for(int i=0;i<a.length();i++){JSONObject p=a.getJSONObject(i);profiles.put(normalize(p.getString("scientific")),p);}
        }catch(Exception e){profiles.clear();}
    }
    static String normalize(String s){return s==null?"":s.trim().replaceAll("\\s+"," ");}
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
    List<Name> search(String query){
        String q=normalize(query).toLowerCase(Locale.GERMAN);List<Name> result=new ArrayList<>();
        if(q.isEmpty()){
            for(JSONObject p:profiles.values()){
                String sci=p.optString("scientific");Name n=lookup(sci);
                result.add(new Name(sci,p.optString("name"),n==null?"":n.source(),n==null?"":n.redList()));
            }
            return result;
        }
        for(Name n:names.values()){
            String de=preferredName(n.scientific(),"");
            if(matchRank(q,de,n.german(),n.scientific())<9)
                result.add(new Name(n.scientific(),de,n.source(),n.redList()));
        }
        result.sort(java.util.Comparator
            .comparingInt((Name n)->matchRank(q,n.german(),lookup(n.scientific()).german(),n.scientific()))
            .thenComparingInt(n->isInfraspecific(n.scientific())?1:0)
            .thenComparingInt(n->n.source().equals("DE2018")?0:1)
            .thenComparingInt(n->profile(n.scientific())!=null?0:1)
            .thenComparing(Name::german,String.CASE_INSENSITIVE_ORDER).thenComparing(Name::scientific));
        List<Name> unique=new ArrayList<>();java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(Name n:result){
            // Only cosmetic punctuation/spacing variants of the same full authorship; don't merge species or subspecies.
            if(seen.add(dedupeKey(n.scientific(),n.german())))unique.add(n);
            if(unique.size()>=60)break;
        }
        return unique;
    }
    static boolean isInfraspecific(String scientific){
        return normalize(scientific).matches(".*\\s(?:subsp\\.|ssp\\.|var\\.|f\\.|agg\\.|s\\.\\s?[ls]\\.).*");
    }
    static String dedupeKey(String scientific,String german){
        return normalize(scientific).replaceAll("[.\\s]","")+"|"+normalize(german).toLowerCase(Locale.GERMAN);
    }
    static int matchRank(String q,String... names){
        int best=9;
        for(String name:names){
            String n=normalize(name).toLowerCase(Locale.GERMAN);
            for(String alias:n.split("[,·;]")){
                String s=alias.trim();
                if(s.equals(q))best=Math.min(best,0);
                else if(java.util.regex.Pattern.compile("(?:^|[^\\p{L}\\p{N}])"+java.util.regex.Pattern.quote(q)+"(?:$|[^\\p{L}\\p{N}])").matcher(s).find())best=Math.min(best,1);
                else if(s.startsWith(q))best=Math.min(best,2);
                else if(s.contains(q))best=Math.min(best,3);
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
