package de.firetvstick2k2.rockysurvival;

import java.net.URI;
import java.net.URLEncoder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

/** Explicitly requested, attributed German encyclopedia excerpt. No photos, API key,
 * location or user data. Never used to infer edibility or validate a photographed plant. */
final class OnlinePlantArticle {
    private static final Pattern NAME=Pattern.compile("^([A-Z][A-Za-z-]+ [a-z][a-z-]+)(?:(?: (subsp\\.|ssp\\.|var\\.|f\\.) ([a-z][a-z-]+)))?(?:$| (?:[A-Z(].*))");
    private static final int CAP=262144, TEXT_CAP=1200;
    record Article(String scientific,String title,String text,long revision){
        String source(){return "https://de.wikipedia.org/w/index.php?oldid="+revision;}
    }
    private OnlinePlantArticle(){}
    /** Cancellation is cooperative; close an active TLS connection off the UI thread. */
    static final class Request {
        private volatile boolean cancelled;
        private volatile HttpsURLConnection active;
        void check() throws java.io.InterruptedIOException{
            if(cancelled||Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException("Article cancelled");
        }
        void attach(HttpsURLConnection connection) throws java.io.InterruptedIOException{
            active=connection;check();
        }
        synchronized void cancel(){
            if(cancelled)return;cancelled=true;
            HttpsURLConnection connection=active;
            if(connection!=null){
                Thread closer=new Thread(()->{try{connection.disconnect();}catch(RuntimeException ignored){}},"rocky-article-cancel");
                closer.setDaemon(true);closer.start();
            }
        }
        void clear(){active=null;}
    }
    static String taxon(String scientific){
        java.util.regex.Matcher m=NAME.matcher(PlantAtlas.normalize(scientific));
        if(!m.matches())return "";
        return m.group(2)==null?m.group(1):m.group(1)+" "+m.group(2)+" "+m.group(3);
    }
    static String encode(String v){
        try{return URLEncoder.encode(v,"UTF-8");}catch(java.io.UnsupportedEncodingException e){throw new AssertionError(e);}
    }
    static URI endpoint(String scientific){
        String taxon=taxon(scientific);if(taxon.isEmpty())throw new IllegalArgumentException("Unclear taxon name");
        return URI.create("https://de.wikipedia.org/w/api.php?action=query&titles="+encode(taxon)+
            "&redirects=1&prop=extracts%7Cpageprops%7Cinfo&exintro=1&explaintext=1&exchars=1200&format=json&formatversion=2");
    }
    static String externalSearch(String scientific){
        String name=taxon(scientific);
        return "https://powo.science.kew.org/results?q="+encode(name.isEmpty()?PlantAtlas.normalize(scientific):name);
    }
    static String floraWeb(String scientific){
        return switch(PlantAtlas.normalize(scientific).replaceAll("[.\\s]","")){
            case "HederahelixL" -> "https://www.floraweb.de/php/artenhome.php?suchnr=2760";
            case "Hederacolchica(KKoch)KKoch" -> "https://www.floraweb.de/php/artenhome.php?name-use-id=30112";
            case "Hederahelixsubsphelix" -> "https://www.floraweb.de/php/artenhome.php?name-use-id=29709";
            case "CyclamenhederifoliumAiton" -> "https://www.floraweb.de/php/artenhome.php?name-use-id=32255";
            case "TaraxacumsectRuderaliaKirschneretal" -> "https://www.floraweb.de/php/artenhome.php?name-use-id=7477";
            case "RubussectRubus" -> "https://www.floraweb.de/php/artenhome.php?suchnr=11351";
            case "SolanumtuberosumL" -> "https://www.floraweb.de/php/artenhome.php?suchnr=7022";
            default -> "";
        };
    }
    static Article parse(String scientific,String json) throws Exception{
        String expected=taxon(scientific);if(expected.isEmpty())return null;
        JSONObject root=new JSONObject(json);JSONObject query=root.optJSONObject("query");
        if(query==null)return null;JSONArray pages=query.optJSONArray("pages");
        if(pages==null||pages.length()!=1)return null;
        JSONObject page=pages.getJSONObject(0),props=page.optJSONObject("pageprops");
        if(page.optBoolean("missing")||page.optInt("ns",-1)!=0||!"de".equals(page.optString("pagelanguage"))||
            props==null||props.has("disambiguation")||!props.optString("wikibase_item").matches("Q[1-9][0-9]{0,15}"))return null;
        String title=page.optString("title").trim(),text=page.optString("extract").trim();
        long revision=page.optLong("lastrevid",0);
        // Exact requested scientific name must occur in the lead, not merely the common-name title.
        // This is a conservative name check, not an expert taxonomic determination.
        if(revision<=0||title.isEmpty()||title.length()>250||text.isEmpty()||
            !Pattern.compile("(?<![\\p{L}\\p{N}])"+Pattern.quote(expected)+"(?![\\p{L}\\p{N}])",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(text.substring(0,Math.min(text.length(),500))).find())return null;
        if(text.length()>TEXT_CAP)text=text.substring(0,TEXT_CAP)+" …";
        return new Article(PlantAtlas.normalize(scientific),title,text,revision);
    }
    static Article fetch(String scientific,Request request) throws Exception{
        request.check();
        HttpsURLConnection connection=(HttpsURLConnection)endpoint(scientific).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);connection.setUseCaches(false);
        connection.setConnectTimeout(10000);connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept","application/json");
        connection.setRequestProperty("User-Agent","RockySurvival/0.1 (https://github.com/13HN2709/Rocky-Survival; German on-demand plant reference)");
        try{
            request.attach(connection);
            if(connection.getResponseCode()!=200)throw new java.io.IOException("Online reference unavailable");
            try(InputStream in=connection.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] buffer=new byte[4096];int n;long deadline=System.nanoTime()+25_000_000_000L;
                while((n=in.read(buffer))!=-1){
                    request.check();
                    if(System.nanoTime()>deadline||bytes.size()+n>CAP)throw new java.io.IOException("Reference request limit");
                    bytes.write(buffer,0,n);
                }
                request.check();return parse(scientific,bytes.toString("UTF-8"));
            }
        }finally{request.clear();connection.disconnect();}
    }
}
