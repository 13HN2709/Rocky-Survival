package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.map.reader.header.MapFileInfo;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

/** Read-only, seekable local document grant; no network, copies, extraction or path traversal. */
final class OfflineMapFiles {
    private static final String PREFS="offline-regions-v1",PREFIX="region.";
    private OfflineMapFiles(){}
    static boolean localDocument(Context context,Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())||uri.getQuery()!=null||uri.getFragment()!=null)return false;
        String auth=uri.getAuthority();
        if(!"com.android.externalstorage.documents".equals(auth)&&!"com.android.providers.downloads.documents".equals(auth)&&
                !"com.android.providers.media.documents".equals(auth))return false;
        try{return DocumentsContract.isDocumentUri(context,uri);}catch(RuntimeException e){return false;}
    }
    static SharedPreferences prefs(Context context){return context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
    static Uri associated(Context context,MapRegions.Region region){
        String saved=prefs(context).getString(PREFIX+region.id(),null);
        if(saved==null)return null;Uri uri=Uri.parse(saved);return localDocument(context,uri)?uri:null;
    }
    private static boolean retained(Context context,Uri uri){
        for(UriPermission permission:context.getContentResolver().getPersistedUriPermissions())
            if(permission.isReadPermission()&&uri.equals(permission.getUri()))return true;
        return false;
    }
    private static boolean referenced(Context context,Uri uri){
        for(MapRegions.Region r:MapRegions.all())if(uri.equals(associated(context,r)))return true;return false;
    }
    private static void releaseUnused(Context context,Uri uri){
        if(uri==null||referenced(context,uri))return;
        try{context.getContentResolver().releasePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(RuntimeException ignored){}
    }
    static boolean associate(Context context,MapRegions.Region region,Uri uri){
        if(!localDocument(context,uri))return false;
        Uri old=associated(context,region);boolean wasRetained;
        try{wasRetained=retained(context,uri);}catch(RuntimeException e){return false;}
        try{
            context.getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if(!retained(context,uri))return false;
            if(!prefs(context).edit().putString(PREFIX+region.id(),uri.toString()).commit()){
                SharedPreferences.Editor restore=prefs(context).edit();if(old==null)restore.remove(PREFIX+region.id());else restore.putString(PREFIX+region.id(),old.toString());restore.commit();
                if(!wasRetained)releaseUnused(context,uri);return false;
            }
            if(old!=null&&!old.equals(uri))releaseUnused(context,old);
            return true;
        }catch(RuntimeException e){if(!wasRetained)releaseUnused(context,uri);return false;}
    }
    static boolean forget(Context context,MapRegions.Region region){
        Uri old=associated(context,region);
        if(!prefs(context).edit().remove(PREFIX+region.id()).commit()){
            if(old!=null)prefs(context).edit().putString(PREFIX+region.id(),old.toString()).commit();return false;
        }
        releaseUnused(context,old);return true;
    }
    static final class Lease implements AutoCloseable {
        final MapFile map;
        final ParcelFileDescriptor.AutoCloseInputStream input;
        final MapFileInfo info;
        private boolean closed;
        Lease(MapFile map,ParcelFileDescriptor.AutoCloseInputStream input){this.map=map;this.input=input;this.info=map.getMapFileInfo();}
        @Override public synchronized void close(){
            if(closed)return;closed=true;
            try{map.close();}catch(RuntimeException ignored){}
            try{input.close();}catch(IOException ignored){}
        }
    }
    static Lease open(Context context,MapRegions.Region region,Uri uri,boolean requirePersisted)throws IOException{
        if(!localDocument(context,uri)||(requirePersisted&&!retained(context,uri)))throw new IOException("Bitte eine lokale Karte aus dem Android-Dateiauswahldialog neu zuordnen.");
        String name=null;
        try(Cursor row=context.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(row!=null&&row.moveToFirst())name=row.getString(0);
        }catch(RuntimeException ignored){}
        if(!MapRegions.safeMapName(name))throw new IOException("Bitte die entpackte .map-Datei auswählen.");
        ParcelFileDescriptor.AutoCloseInputStream stream=null;MapFile map=null;
        try{
            ParcelFileDescriptor descriptor=context.getContentResolver().openFileDescriptor(uri,"r");
            if(descriptor==null)throw new IOException("Datei nicht verfügbar.");
            stream=new ParcelFileDescriptor.AutoCloseInputStream(descriptor);
            FileChannel channel=stream.getChannel();long size=channel.size();
            if(!MapRegions.sizeAllowed(size))throw new IOException("Dateigröße ungültig oder größer als 4 GiB.");
            channel.position(0);
            ByteBuffer header=ByteBuffer.allocate(MapRegions.MAGIC.length);
            while(header.hasRemaining()){int n=channel.read(header);if(n<=0)throw new IOException("Dateikopf unvollständig.");}
            if(!MapRegions.magicValid(header.array()))throw new IOException("Keine gültige Mapsforge-Datei.");
            channel.position(0);
            map=new MapFile(channel,"de");
            MapFileInfo info=map.getMapFileInfo();
            if(info.fileVersion!=5||info.fileSize!=size)throw new IOException("Nur vollständige Mapsforge-v5-Karten werden unterstützt.");
            if(!region.containsAnchor(info.boundingBox.minLatitude,info.boundingBox.minLongitude,info.boundingBox.maxLatitude,info.boundingBox.maxLongitude))
                throw new IOException("Die Karte deckt den Startpunkt der gewählten Region nicht ab. Passende Region auswählen.");
            return new Lease(map,stream);
        }catch(Exception e){
            if(map!=null)try{map.close();}catch(RuntimeException ignored){}
            if(stream!=null)try{stream.close();}catch(IOException ignored){}
            // Preserve only our short user-facing error messages, not arbitrary provider/engine text.
            if(e instanceof IOException&&e.getMessage()!=null&&(
                e.getMessage().equals("Datei nicht verfügbar.")||e.getMessage().equals("Dateigröße ungültig oder größer als 4 GiB.")||
                e.getMessage().equals("Dateikopf unvollständig.")||e.getMessage().equals("Keine gültige Mapsforge-Datei.")||
                e.getMessage().equals("Nur vollständige Mapsforge-v5-Karten werden unterstützt.")||
                e.getMessage().equals("Die Karte deckt den Startpunkt der gewählten Region nicht ab. Passende Region auswählen.")))throw (IOException)e;
            throw new IOException("Karte konnte nicht lokal gelesen werden. Bitte eine vollständige .map-Datei wählen.");
        }
    }
}
