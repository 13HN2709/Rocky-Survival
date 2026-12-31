package de.firetvstick2k2.rockysurvival;

import java.net.URI;
import java.net.URLEncoder;

/** Only explicitly selected, fixed provider modes. No automatic network fallback. */
enum PlantRecognitionMode {
    OFFLINE_TEACHER("Offline · ViT-B", null, false),
    ONLINE_DE("Online · Mitteleuropa (für Deutschland empfohlen)", "k-middle-europe", true),
    ONLINE_WORLD("Online · Weltflora", "all", false);
    final String label,project;
    final boolean regionalRecommendation;
    PlantRecognitionMode(String label,String project,boolean recommendation){
        this.label=label;this.project=project;regionalRecommendation=recommendation;
    }
    boolean isOnline(){return project!=null;}
    static PlantRecognitionMode fromSaved(String value){
        if(value!=null)for(PlantRecognitionMode m:values())if(m.name().equals(value))return m;
        return OFFLINE_TEACHER;
    }
    boolean directPhotoUpload(boolean optedIn,boolean keyPresent){return isOnline()&&optedIn&&keyPresent;}
    static boolean validKey(String key){
        return key!=null&&!key.isEmpty()&&key.length()<=256&&key.chars().allMatch(c->c>=33&&c<=126);
    }
    URI endpoint(String key){
        if(!isOnline()||!validKey(key))throw new IllegalArgumentException("Invalid recognition configuration");
        return URI.create("https://my-api.plantnet.org/v2/identify/"+project+
            "?type=kt&lang=de&nb-results=5&include-related-images=false&api-key="+
            encode(key));
    }
    private static String encode(String key){
        try{return URLEncoder.encode(key,"UTF-8");}catch(java.io.UnsupportedEncodingException e){throw new AssertionError(e);}
    }
    static String responseError(int code){
        return switch(code){
            case 401,403 -> "Pl@ntNet hat den API-Schlüssel abgelehnt. Bitte Einstellungen prüfen.";
            case 404 -> "Keine Art vom Anbieter gefunden oder regionale Liste derzeit nicht verfügbar.";
            case 429 -> "Pl@ntNet-Kontingent oder Anfragelimit erreicht. Offline bleibt verfügbar.";
            case 400,413,415,422 -> "Der Anbieter konnte dieses Foto nicht verarbeiten.";
            default -> "Online-Auswertung derzeit nicht verfügbar. Offline manuell auswählen.";
        };
    }
    /** UI hint only, not a calibrated probability or safety classification. */
    static boolean unclear(double first,double second){
        return !Double.isFinite(first)||!Double.isFinite(second)||first<0.5||first-second<0.15;
    }
}
