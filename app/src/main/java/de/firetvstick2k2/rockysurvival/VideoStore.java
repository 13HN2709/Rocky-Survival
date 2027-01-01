package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Imports copies into private storage, never retains a reference to the source file. */
final class VideoStore {
    private static final long FREE_RESERVE=64L*1024*1024;
    // MainActivity and player / recreated activities must use the same metadata transaction lock.
    private static final Object LOCK=new Object();
    private final Context context;
    private final SharedPreferences prefs;
    private final File directory;
    VideoStore(Context context){
        this.context=context.getApplicationContext();
        prefs=context.getSharedPreferences("videos-v1",Context.MODE_PRIVATE);
        directory=new File(context.getFilesDir(),"own_videos");
    }
    File file(VideoCatalog.Entry item){
        VideoCatalog.validId(item.id());return new File(directory,item.id()+".media");
    }
    private VideoCatalog read() throws Exception{
        return VideoCatalog.read(prefs.getString("index","[]"),prefs.getString("categories","[]"));
    }
    VideoCatalog catalog() throws Exception{
        synchronized(LOCK){return read();}
    }
    List<VideoCatalog.Entry> queueFor(String id) throws Exception{
        synchronized(LOCK){
            VideoCatalog data=read();VideoCatalog.Entry entry=data.entry(id);
            if(entry==null)throw new IOException("Video no longer exists");
            return data.inCategory(entry.categoryId());
        }
    }
    private void save(VideoCatalog data) throws Exception{
        // One synchronous commit for the existing index and the new category metadata.
        // Never rewrite video file names or resume keys during a category operation.
        String oldIndex=prefs.getString("index","[]"),oldCategories=prefs.getString("categories","[]");
        if(!prefs.edit().putString("index",data.indexJson().toString())
                .putString("categories",data.categoriesJson().toString()).commit()){
            // Commit can change the in-memory SharedPreferences before a disk error.
            // Best-effort restore of the previous catalog, without deleting any media.
            prefs.edit().putString("index",oldIndex).putString("categories",oldCategories).commit();
            throw new IOException("Video index save failed");
        }
    }
    VideoCatalog.Entry add(Uri source,String name,String categoryId) throws Exception{
        name=VideoCatalog.validName(name);
        synchronized(LOCK){if(read().size()>=VideoCatalog.MAX_ENTRIES)throw new IOException("Video library full");}
        String mime=context.getContentResolver().getType(source);
        if(mime!=null&&!mime.startsWith("video/"))throw new IOException("Not a video");
        if(!directory.isDirectory()&&!directory.mkdirs()&&!directory.isDirectory())throw new IOException("Storage unavailable");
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
            synchronized(LOCK){
                VideoCatalog data=read();
                VideoCatalog.Entry item=data.add(id,name,count,categoryId);
                save(data);indexed=true;return item;
            }
        }finally{
            if(part.exists())part.delete();
            if(!indexed&&target.exists())target.delete();
        }
    }
    void createCategory(String name) throws Exception{
        synchronized(LOCK){VideoCatalog data=read();data.createCategory(UUID.randomUUID().toString(),name);save(data);}
    }
    void renameCategory(String id,String name) throws Exception{
        synchronized(LOCK){VideoCatalog data=read();data.renameCategory(id,name);save(data);}
    }
    void removeCategory(String id) throws Exception{
        synchronized(LOCK){VideoCatalog data=read();data.removeCategory(id);save(data);}
    }
    void move(VideoCatalog.Entry item,String id) throws Exception{
        synchronized(LOCK){VideoCatalog data=read();data.move(item.id(),id);save(data);}
    }
    void rename(VideoCatalog.Entry item,String name) throws Exception{
        synchronized(LOCK){VideoCatalog data=read();data.rename(item.id(),name);save(data);}
    }
    void delete(VideoCatalog.Entry item) throws Exception{
        synchronized(LOCK){
            VideoCatalog data=read();VideoCatalog.Entry found=data.entry(item.id());if(found==null)return;
            // Keep the existing staged private-copy removal. The original is never touched.
            File local=file(found),staged=new File(directory,item.id()+".remove");
            boolean moved=local.exists();
            if(moved&&!local.renameTo(staged))throw new IOException("Cannot stage removal");
            try{data.delete(item.id());save(data);}catch(Exception e){if(moved)staged.renameTo(local);throw e;}
            if(moved&&!staged.delete())throw new IOException("Cannot remove staged copy");
        }
    }
}
