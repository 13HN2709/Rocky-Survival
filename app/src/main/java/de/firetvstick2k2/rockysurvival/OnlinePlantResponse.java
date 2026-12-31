package de.firetvstick2k2.rockysurvival;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Untrusted provider JSON; bounded plain text, finite scores, no image or URL fetching. */
final class OnlinePlantResponse {
    private OnlinePlantResponse(){}
    static List<PlantEngine.Suggestion> parse(String json) throws Exception{
        if(json==null||json.length()>1_048_576)throw new IllegalArgumentException("Response limit");
        JSONArray results=new JSONObject(json).getJSONArray("results");
        if(results.length()>100)throw new IllegalArgumentException("Result count");
        List<PlantEngine.Suggestion> out=new ArrayList<>();
        for(int i=0;i<results.length();i++){
            JSONObject row=results.getJSONObject(i),species=row.getJSONObject("species");
            double score=row.getDouble("score");
            if(!Double.isFinite(score)||score<0||score>1)continue;
            String name=clean(species.optString("scientificName",species.optString("scientificNameWithoutAuthor","")));
            if(name.isEmpty())continue;
            String genus=nameOf(species.optJSONObject("genus")),family=nameOf(species.optJSONObject("family"));
            JSONArray names=species.optJSONArray("commonNames");
            String common=names==null||names.length()==0?"":clean(names.optString(0,""));
            out.add(new PlantEngine.Suggestion(name,genus,family,score,common));
        }
        out.sort(Comparator.comparingDouble(PlantEngine.Suggestion::score).reversed());
        return new ArrayList<>(out.subList(0,Math.min(5,out.size())));
    }
    private static String nameOf(JSONObject obj){
        return obj==null?"":clean(obj.optString("scientificNameWithoutAuthor",obj.optString("scientificName","")));
    }
    private static String clean(String value){
        String s=value.replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").trim();
        if(s.length()>180)s=s.substring(0,180);
        return s;
    }
}
