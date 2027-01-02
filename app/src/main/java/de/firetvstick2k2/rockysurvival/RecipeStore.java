package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.util.AtomicFile;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Private, atomic, versioned storage. A failed parse must never replace a user's cookbook. */
public final class RecipeStore {
    private static final int MAX_BYTES=8*1024*1024;
    private final AtomicFile file;
    private RecipeBook book;
    private boolean readable=true;
    public RecipeStore(Context context){
        file=new AtomicFile(new File(context.getFilesDir(),"cookbook-v1.json"));
        try(FileInputStream in=file.openRead()){
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];int count;
            while((count=in.read(buf))!=-1){if(bytes.size()+count>MAX_BYTES)throw new IOException("Kochbuch zu groß");bytes.write(buf,0,count);}
            book=decode(new JSONObject(StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes.toByteArray())).toString()));
        }catch(java.io.FileNotFoundException e){
            File base=file.getBaseFile();
            if(base.exists()||new File(base.getPath()+".bak").exists()||new File(base.getPath()+".new").exists())readable=false;
            book=RecipeBook.initial();
        }catch(Exception e){readable=false;book=RecipeBook.initial();}
    }
    public RecipeBook book(){return book;}
    public boolean writable(){return readable;}
    public boolean save(RecipeBook next){
        if(!readable)return false;
        FileOutputStream out=null;
        try{
            byte[] bytes=encode(next).toString().getBytes(StandardCharsets.UTF_8);
            if(bytes.length>MAX_BYTES)return false;
            out=file.startWrite();out.write(bytes);out.getFD().sync();file.finishWrite(out);out=null;
            // AtomicFile.finishWrite logs some failures rather than throwing. Verify persisted bytes.
            try(FileInputStream in=file.openRead()){
                int offset=0;byte[] buf=new byte[8192];int count;
                while((count=in.read(buf))!=-1){if(offset+count>bytes.length)throw new IOException("Kochbuchabweichung");
                    for(int i=0;i<count;i++)if(buf[i]!=bytes[offset+i])throw new IOException("Kochbuchabweichung");offset+=count;}
                if(offset!=bytes.length)throw new IOException("Kochbuchabweichung");
            }
            book=next;return true;
        }catch(Exception e){if(out!=null)file.failWrite(out);else readable=false;return false;}
    }
    private static JSONObject encode(RecipeBook book)throws Exception{
        JSONObject root=new JSONObject();root.put("version",1);JSONArray c=new JSONArray(),r=new JSONArray();JSONObject p=new JSONObject();
        for(RecipeBook.Category category:book.categories())c.put(new JSONObject().put("id",category.id()).put("name",category.name()));
        for(RecipeBook.Recipe recipe:book.own())r.put(new JSONObject().put("id",recipe.id()).put("title",recipe.title()).put("ingredients",recipe.ingredients()).put("preparation",recipe.preparation()));
        for(Map.Entry<String,String> entry:book.placements().entrySet())p.put(entry.getKey(),entry.getValue());
        return root.put("categories",c).put("own",r).put("placement",p);
    }
    private static String string(JSONObject object,String key)throws Exception{
        Object value=object.get(key);if(!(value instanceof String))throw new IOException("Ungültiger Text");return (String)value;
    }
    private static RecipeBook decode(JSONObject root)throws Exception{
        if(root.getInt("version")!=1)throw new IOException("Unbekannte Version");
        JSONArray categories=root.getJSONArray("categories"),recipes=root.getJSONArray("own");
        if(categories.length()>RecipeBook.MAX_CATEGORIES||recipes.length()>RecipeBook.MAX_RECIPES)throw new IOException("Kochbuch zu groß");
        List<RecipeBook.Category> c=new ArrayList<>();List<RecipeBook.Recipe> r=new ArrayList<>();
        for(int i=0;i<categories.length();i++){JSONObject item=categories.getJSONObject(i);c.add(new RecipeBook.Category(string(item,"id"),string(item,"name")));}
        for(int i=0;i<recipes.length();i++){JSONObject item=recipes.getJSONObject(i);r.add(new RecipeBook.Recipe(string(item,"id"),string(item,"title"),string(item,"ingredients"),string(item,"preparation")));}
        JSONObject p=root.getJSONObject("placement");Map<String,String> placement=new LinkedHashMap<>();java.util.Iterator<String> keys=p.keys();
        while(keys.hasNext()){String id=keys.next();placement.put(id,string(p,id));}
        return new RecipeBook(c,r,placement);
    }
}
