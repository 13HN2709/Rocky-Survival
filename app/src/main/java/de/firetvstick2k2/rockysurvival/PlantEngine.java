package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/** Offline-only image classifier. The model and label manifest ship in the APK. */
public final class PlantEngine {
    public static final String MODEL_SHA="301324bef838157b8d5b56a98ce90e1210125c3ff2a20a9ce93844e8989987a2";
    private static final String LABEL_SHA="1226fcbab5441062429cb7e332b89e657b4f15757f0d28a6db6787584c024c41";
    private static final long MODEL_SIZE=79237195L;
    private static final String ROOT="plantnet/";
    public record Suggestion(String species,String genus,String family,double score,String commonName) {
        public Suggestion(String species,String genus,String family,double score){this(species,genus,family,score,"");}
    }
    private PlantEngine(){}

    private static String hex(byte[] value){
        StringBuilder s=new StringBuilder(value.length*2);
        for(byte b:value)s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        return s.toString();
    }
    private static String sha(InputStream in) throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[128*1024];int n;
        while((n=in.read(b))!=-1)md.update(b,0,n);
        return hex(md.digest());
    }
    static synchronized File ensureModel(Context context) throws Exception{
        File dir=new File(context.getFilesDir(),"plant_model");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new java.io.IOException("Model directory unavailable");
        File model=new File(dir,"plantnet-hybrid-"+MODEL_SHA.substring(0,12)+".onnx");
        if(model.isFile()&&model.length()==MODEL_SIZE){
            try(InputStream in=new java.io.FileInputStream(model)){if(MODEL_SHA.equals(sha(in)))return model;}
        }
        File part=new File(dir,model.getName()+".part");
        try{
            try(InputStream in=context.getAssets().open(ROOT+"model.onnx"); FileOutputStream out=new FileOutputStream(part)){
                byte[] b=new byte[128*1024];int n;long total=0;MessageDigest md=MessageDigest.getInstance("SHA-256");
                while((n=in.read(b))!=-1){
                    total+=n;if(total>MODEL_SIZE)throw new java.io.IOException("Model asset too large");
                    out.write(b,0,n);md.update(b,0,n);
                }
                if(total!=MODEL_SIZE||!MODEL_SHA.equals(hex(md.digest())))throw new java.io.IOException("Model integrity mismatch");
                out.getFD().sync();
            }
            if(model.exists()&&!model.delete())throw new java.io.IOException("Invalid cached model");
            if(!part.renameTo(model))throw new java.io.IOException("Cannot install model");
            return model;
        }finally{if(part.exists())part.delete();}
    }
    static JSONArray labels(Context context) throws Exception{
        byte[] bytes;
        try(InputStream in=context.getAssets().open(ROOT+"labels.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[32*1024];int n;
            while((n=in.read(b))!=-1){if(out.size()+n>2_000_000)throw new java.io.IOException("Labels too large");out.write(b,0,n);}
            bytes=out.toByteArray();
        }
        if(!LABEL_SHA.equals(hex(MessageDigest.getInstance("SHA-256").digest(bytes))))throw new java.io.IOException("Label integrity mismatch");
        JSONArray labels=new JSONArray(new String(bytes,StandardCharsets.UTF_8));
        if(labels.length()!=PlantMath.CLASSES)throw new java.io.IOException("Label count mismatch");
        return labels;
    }
    public static List<Suggestion> identify(Context context,Uri photo) throws Exception{
        if(photo==null)throw new IllegalArgumentException("No photo");
        // ImageDecoder applies EXIF orientation. Bound decoded pixels before allocation.
        Bitmap bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.getContentResolver(),photo),
                (decoder,info,source)->{
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                    if(w<1||h<1)throw new IllegalArgumentException("Invalid image");
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB));
                    double factor=Math.min(1.0,2048.0/Math.max(w,h));
                    if(factor<1)decoder.setTargetSize(Math.max(1,(int)Math.round(w*factor)),Math.max(1,(int)Math.round(h*factor)));
                });
        float[] input;
        try{
            int w=bitmap.getWidth(),h=bitmap.getHeight();
            if(w>2048||h>2048||w<1||h<1)throw new IllegalArgumentException("Invalid decoded image");
            int[] pixels=new int[w*h];
            bitmap.getPixels(pixels,0,w,0,0,w,h);
            input=PlantMath.preprocess(pixels,w,h);
        }finally{bitmap.recycle();}
        File model=ensureModel(context);JSONArray labels=labels(context);
        OrtEnvironment env=OrtEnvironment.getEnvironment();
        try(OrtSession.SessionOptions options=new OrtSession.SessionOptions()){
            options.setIntraOpNumThreads(Math.min(4,Math.max(1,Runtime.getRuntime().availableProcessors())));
            try(OrtSession session=env.createSession(model.getAbsolutePath(),options);
                OnnxTensor tensor=OnnxTensor.createTensor(env,FloatBuffer.wrap(input),new long[]{1,3,512,512});
                OrtSession.Result result=session.run(java.util.Collections.singletonMap("pixel_values",tensor))){
                Object raw=result.get(0).getValue();
                if(!(raw instanceof float[][]))throw new IllegalStateException("Unsupported model result");
                float[][] output=(float[][])raw;
                if(output.length!=1)throw new IllegalStateException("Unexpected result count");
                List<Suggestion> suggestions=new ArrayList<>();
                for(PlantMath.Candidate c:PlantMath.rank(output[0],5)){
                    JSONObject label=labels.getJSONObject(c.index());
                    suggestions.add(new Suggestion(label.getString("species"),label.getString("genus"),label.getString("family"),c.score()));
                }
                return suggestions;
            }
        }
    }
}
