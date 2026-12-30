package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Private local pack lists. Suggestions are counts, not safety or nutrition recommendations. */
final class PackingStore {
    static final String[] PROFILES={"Tageswanderung","Übernachtung","Notfallvorsorge"};
    static final int MAX_ITEMS=250,MAX_COUNT=3_000_000;
    static final class Item {
        final String id;
        String name;
        int base,packed;
        PackMath.Scale scale;
        Item(String id,String name,int base,PackMath.Scale scale,int packed){
            this.id=id;this.name=name;this.base=base;this.scale=scale;this.packed=packed;
        }
    }
    static final class Plan {
        final int profile;
        int persons=1,days=1;
        final List<Item> items=new ArrayList<>();
        Plan(int profile){this.profile=profile;}
    }
    private final SharedPreferences prefs;
    PackingStore(Context context){prefs=context.getSharedPreferences("packing-v1",Context.MODE_PRIVATE);}
    int selected(){return Math.max(0,Math.min(PROFILES.length-1,prefs.getInt("profile",0)));}
    void select(int p){prefs.edit().putInt("profile",p).apply();}
    int owned(String id){return Math.max(0,Math.min(MAX_COUNT,prefs.getInt("owned."+id,0)));}
    void owned(String id,int value){prefs.edit().putInt("owned."+id,Math.max(0,Math.min(MAX_COUNT,value))).apply();}
    Plan load(int profile){
        if(profile<0||profile>=PROFILES.length)profile=0;
        String saved=prefs.getString("plan."+profile,null);
        if(saved==null)return defaults(profile);
        try{
            JSONObject j=new JSONObject(saved);Plan plan=new Plan(profile);
            plan.persons=bounded(j.getInt("persons"),1,PackMath.MAX_PEOPLE);
            plan.days=bounded(j.getInt("days"),1,PackMath.MAX_DAYS);
            JSONArray array=j.getJSONArray("items");
            if(array.length()>MAX_ITEMS)throw new JSONException("Too many items");
            for(int i=0;i<array.length();i++){
                JSONObject row=array.getJSONObject(i);
                String id=row.getString("id"),name=row.getString("name");
                if(id.length()>80||name.trim().isEmpty()||name.length()>120)throw new JSONException("Invalid item");
                plan.items.add(new Item(id,name,bounded(row.getInt("base"),0,PackMath.MAX_BASE),
                    PackMath.Scale.valueOf(row.getString("scale")),bounded(row.getInt("packed"),0,MAX_COUNT)));
            }
            return plan;
        }catch(JSONException|IllegalArgumentException ex){
            // Preserve a damaged stored list rather than silently overwrite it.
            prefs.edit().putString("recovery."+profile,saved).apply();
            return defaults(profile);
        }
    }
    boolean save(Plan plan){
        try{
            JSONObject root=new JSONObject();JSONArray list=new JSONArray();
            root.put("persons",plan.persons);root.put("days",plan.days);
            for(Item item:plan.items){
                JSONObject j=new JSONObject();j.put("id",item.id);j.put("name",item.name);
                j.put("base",item.base);j.put("scale",item.scale.name());j.put("packed",item.packed);list.put(j);
            }
            root.put("items",list);
            prefs.edit().putString("plan."+plan.profile,root.toString()).apply();
            return true;
        }catch(JSONException e){return false;}
    }
    private static int bounded(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
    static Item custom(String name,int base,PackMath.Scale scale,int packed){return new Item(UUID.randomUUID().toString(),name,base,scale,packed);}
    private static void add(Plan p,String id,String name,PackMath.Scale scale){p.items.add(new Item(id,name,1,scale,0));}
    static Plan defaults(int profile){
        Plan p=new Plan(profile);p.days=profile==1?2:1;
        add(p,"backpack","Rucksack",PackMath.Scale.PERSON);
        add(p,"water-container","Trinkflasche / Wasserbehälter",PackMath.Scale.PERSON);
        add(p,"water-day","Wasser-Tagesmenge (selbst festlegen)",PackMath.Scale.PERSON_DAY);
        add(p,"food-day","Verpflegung-Tagesmenge (selbst festlegen)",PackMath.Scale.PERSON_DAY);
        add(p,"rain-gear","Wetterschutz / Kleidung",PackMath.Scale.PERSON);
        add(p,"headlamp","Stirnlampe",PackMath.Scale.PERSON);
        add(p,"first-aid-kit","Erste-Hilfe-Set",PackMath.Scale.GROUP);
        add(p,"map","Offline-Karte / Kompass",PackMath.Scale.GROUP);
        add(p,"powerbank","Powerbank / Ladekabel",PackMath.Scale.GROUP);
        if(profile>0){
            add(p,"shelter","Tarp / Zelt (Kapazität prüfen)",PackMath.Scale.GROUP);
            add(p,"sleeping-bag","Schlafsack",PackMath.Scale.PERSON);
            add(p,"sleeping-mat","Isomatte",PackMath.Scale.PERSON);
            add(p,"stove","Outdoor-Kocher (nur im Freien)",PackMath.Scale.GROUP);
            add(p,"dishes","Geschirr / Besteck",PackMath.Scale.PERSON);
        }
        if(profile==2){
            add(p,"radio","Radio / Empfangsgerät",PackMath.Scale.GROUP);
            add(p,"documents","Wichtige Unterlagen (Kopien)",PackMath.Scale.GROUP);
            add(p,"personal-medications","Persönlich benötigte Medikamente",PackMath.Scale.PERSON);
        }
        return p;
    }
}
