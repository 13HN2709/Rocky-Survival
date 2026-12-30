package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Imports copies into private storage, never retains a reference to the source file. */
final class VideoStore {
    record Entry(String id,String name,long bytes) {}
    private static final long FREE_RESERVE=64L*1024*1024;
    private static final int MAX_ENTRIES=1000;
    private final Context context;
    private final SharedPreferences prefs;
    private final File directory;
    VideoStore(Context context){
        this.context=context.getApplicationContext();
        prefs=context.getSharedPreferences("videos-v1",Context.MODE_PRIVATE);
        directory=new File(context.getFilesDir(),"own_videos");
    }
    private static String validName(String name){
        String s=name==null?"":name.trim();
        if(s.isEmpty()||s.length()>120)throw new IllegalArgumentException("Invalid name");
        return s;
    }
    File file(Entry item){
        if(!UUID.fromString(item.id()).toString().equals(item.id()))throw new IllegalArgumentException("Invalid video id");
        return new File(directory,item.id()+".media");
    }
    private List<Entry> read() throws Exception{
        List<Entry> entries=new ArrayList<>();
        JSONArray data=new JSONArray(prefs.getString("index","[]"));
        if(data.length()>MAX_ENTRIES)throw new IOException("Too many videos");
        for(int i=0;i<data.length();i++){
            JSONObject row=data.getJSONObject(i);
            Entry item=new Entry(row.getString("id"),validName(row.getString("name")),row.getLong("bytes"));
            file(item);if(item.bytes()<1)throw new IOException("Invalid video index");
            entries.add(item);
        }
        return entries;
    }
    synchronized List<Entry> all() throws Exception{
        List<Entry> items=read();
        items.sort(Comparator.comparing(Entry::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::id));
        return items;
    }
    private void save(List<Entry> entries) throws Exception{
        JSONArray array=new JSONArray();
        for(Entry item:entries){
            JSONObject row=new JSONObject();row.put("id",item.id()).put("name",item.name()).put("bytes",item.bytes());array.put(row);
        }
        if(!prefs.edit().putString("index",array.toString()).commit())throw new IOException("Video index save failed");
    }
    Entry add(Uri source,String name) throws Exception{
        name=validName(name);
        synchronized(this){if(read().size()>=MAX_ENTRIES)throw new IOException("Video library full");}
        String mime=context.getContentResolver().getType(source);
        if(mime!=null&&!mime.startsWith("video/"))throw new IOException("Not a video");
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Storage unavailable");
        String id=UUID.randomUUID().toString();
        File part=new File(directory,id+".part"),target=new File(directory,id+".media");
        long count=0;boolean indexed=false;
        try{
            try(InputStream in=context.getContentResolver().openInputStream(source);FileOutputStream out=new FileOutputStream(part)){
                if(in==null)throw new IOException("Video unreadable");
                byte[] buffer=new byte[256*1024];int n;
                while((n=in.read(buffer))!=-1){
                    if(Thread.currentThread().isInterrupted())throw new IOException("Import canceled");
                    if(directory.getUsableSpace()<FREE_RESERVE+n)throw new IOException("Not enough internal storage");
                    out.write(buffer,0,n);count+=n;
                }
                out.getFD().sync();
            }
            if(count==0||part.length()!=count||!part.renameTo(target))throw new IOException("Import incomplete");
            Entry item=new Entry(id,name,count);
            synchronized(this){
                List<Entry> entries=read();if(entries.size()>=MAX_ENTRIES)throw new IOException("Video library full");
                entries.add(item);save(entries);indexed=true;return item;
            }
        }finally{
            if(part.exists())part.delete();
            if(!indexed&&target.exists())target.delete();
        }
    }
    synchronized void rename(Entry item,String name) throws Exception{
        name=validName(name);List<Entry> entries=read();
        for(int i=0;i<entries.size();i++)if(entries.get(i).id().equals(item.id())){
            Entry old=entries.get(i);entries.set(i,new Entry(old.id(),name,old.bytes()));save(entries);return;
        }
        throw new IOException("Video no longer exists");
    }
    synchronized void delete(Entry item) throws Exception{
        List<Entry> entries=read();int found=-1;
        for(int i=0;i<entries.size();i++)if(entries.get(i).id().equals(item.id())){found=i;break;}
        if(found<0)return;
        // Stage removal of this exact private copy, then update the index.
        // If saving fails, restore the local copy. Original untouched.
        File local=file(entries.get(found)),staged=new File(directory,item.id()+".remove");
        boolean moved=local.exists();
        if(moved&&!local.renameTo(staged))throw new IOException("Cannot stage removal");
        try{entries.remove(found);save(entries);}catch(Exception e){if(moved)staged.renameTo(local);throw e;}
        if(moved&&!staged.delete())throw new IOException("Cannot remove staged copy");
    }
}
