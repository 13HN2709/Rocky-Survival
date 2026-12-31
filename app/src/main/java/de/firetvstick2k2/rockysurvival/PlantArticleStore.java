package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

/** Only user-saved articles, with their original attribution and revision. */
final class PlantArticleStore {
    private static final int MAX=512;
    private final SharedPreferences prefs;
    PlantArticleStore(Context context){prefs=context.getSharedPreferences("atlas_articles_v1",Context.MODE_PRIVATE);}
    OnlinePlantArticle.Article read(String scientific){
        String key=PlantAtlas.normalize(scientific);
        try{
            String value=prefs.getString(key,null);if(value==null||value.length()>12000)return null;
            JSONObject j=new JSONObject(value);
            String title=j.getString("title"),text=j.getString("text");long revision=j.getLong("revision");
            if(title.isEmpty()||title.length()>250||text.isEmpty()||text.length()>1210||revision<=0)return null;
            return new OnlinePlantArticle.Article(key,title,text,revision);
        }catch(Exception e){return null;}
    }
    synchronized boolean save(OnlinePlantArticle.Article a){
        if(a==null||(!prefs.contains(a.scientific())&&prefs.getAll().size()>=MAX))return false;
        try{
            JSONObject j=new JSONObject();j.put("title",a.title());j.put("text",a.text());j.put("revision",a.revision());
            return prefs.edit().putString(a.scientific(),j.toString()).commit();
        }catch(Exception e){return false;}
    }
    boolean remove(String scientific){return prefs.edit().remove(PlantAtlas.normalize(scientific)).commit();}
}
