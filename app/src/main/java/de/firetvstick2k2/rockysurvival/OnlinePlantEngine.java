package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.ColorSpace;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import javax.net.ssl.HttpsURLConnection;

/** One deliberate user-confirmed POST to Pl@ntNet. No automatic upload or redirect. */
final class OnlinePlantEngine {
    private static final int CAP=12*1024*1024, RESPONSE_CAP=1024*1024;
    private OnlinePlantEngine(){}
    static final class Rejected extends java.io.IOException{
        final String detail;
        Rejected(String detail){super("Provider request rejected");this.detail=detail;}
    }
    private static byte[] jpeg(Context context,Uri photo) throws Exception{
        // Re-decode and re-encode pixels, rather than transmit the user's original file.
        // EXIF, GPS, filename, and other metadata are not copied.
        Bitmap bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.getContentResolver(),photo),
                (decoder,info,source)->{
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                    if(w<1||h<1)throw new IllegalArgumentException("Invalid photo");
                    double factor=Math.min(1.0,2048.0/Math.max(w,h));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
                    if(factor<1)decoder.setTargetSize(Math.max(1,(int)Math.round(w*factor)),Math.max(1,(int)Math.round(h*factor)));
                });
        try{
            if(bitmap.getWidth()>2048||bitmap.getHeight()>2048)throw new java.io.IOException("Photo limit");
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            if(!bitmap.compress(Bitmap.CompressFormat.JPEG,90,out)||out.size()<1||out.size()>CAP)
                throw new java.io.IOException("Photo encoding limit");
            return out.toByteArray();
        }finally{bitmap.recycle();}
    }
    static List<PlantEngine.Suggestion> identify(Context context,Uri photo,PlantRecognitionMode mode,String key) throws Exception{
        if(photo==null||mode==null||!mode.isOnline()||!PlantRecognitionMode.validKey(key))
            throw new IllegalArgumentException("Online mode must be explicitly configured");
        byte[] image=jpeg(context,photo);
        String boundary="RockySurvival_"+UUID.randomUUID().toString().replace("-","");
        byte[] before=("--"+boundary+"\r\nContent-Disposition: form-data; name=\"organs\"\r\n\r\nauto\r\n"+
                "--"+boundary+"\r\nContent-Disposition: form-data; name=\"images\"; filename=\"plant.jpg\"\r\n"+
                "Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        byte[] after=("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.US_ASCII);
        if(Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException();
        HttpsURLConnection connection=(HttpsURLConnection)mode.endpoint(key).toURL().openConnection();
        connection.setRequestMethod("POST");connection.setConnectTimeout(12000);connection.setReadTimeout(20000);
        connection.setInstanceFollowRedirects(false);connection.setUseCaches(false);
        connection.setDoOutput(true);connection.setRequestProperty("Accept","application/json");
        connection.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
        connection.setFixedLengthStreamingMode(before.length+image.length+after.length);
        try{
            try(OutputStream out=connection.getOutputStream()){
                out.write(before);out.write(image);out.write(after);
            }
            int code=connection.getResponseCode();
            if(code!=200)throw new Rejected(PlantRecognitionMode.responseError(code));
            try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                long deadline=System.nanoTime()+30_000_000_000L;
                byte[] b=new byte[8192];int n;
                while((n=in.read(b))!=-1){
                    if(Thread.currentThread().isInterrupted()||System.nanoTime()>deadline)throw new java.io.InterruptedIOException();
                    if(out.size()+n>RESPONSE_CAP)throw new java.io.IOException("Response limit");
                    out.write(b,0,n);
                }
                List<PlantEngine.Suggestion> result=OnlinePlantResponse.parse(out.toString("UTF-8"));
                if(result.isEmpty())throw new Rejected("Keine verlässlichen Artvorschläge vom Anbieter.");
                return result;
            }
        }finally{connection.disconnect();java.util.Arrays.fill(image,(byte)0);}
    }
}
