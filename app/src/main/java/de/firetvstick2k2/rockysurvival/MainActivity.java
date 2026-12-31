package de.firetvstick2k2.rockysurvival;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.FileProvider;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int BG=0xff101d17, PANEL=0xff23362a, OLIVE=0xff4a603d, SAND=0xffeadcc0,
            MUTED=0xffbdc8b3, ORANGE=0xffffb46b, RED=0xffffb4a8, WARNING=0xff3d2422;
    private static final int PICK_PHOTO=4101, CAMERA=4102, PICK_VIDEO=4103;
    private static final String HOME="home", PLANT="plant", PACK="pack", EQUIPMENT="equipment", ABOUT="about", VIDEOS="videos", PLAYER="player", SETTINGS="settings";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private PackingStore packing;
    private VideoStore videos;
    private PlantRecognitionSettings recognition;
    private PlantRecognitionMode resultMode=PlantRecognitionMode.OFFLINE;
    private File pendingConsentFile;
    private VideoStore.Entry selectedVideo;
    private android.widget.VideoView playing;
    private boolean importingVideo=false;
    private PackingStore.Plan plan;
    private LinearLayout body;
    private String page=HOME, plantStatus="Ein einzelnes, gut fokussiertes Pflanzenfoto wählen oder aufnehmen.";
    private List<PlantEngine.Suggestion> plantResults=new ArrayList<>();
    private boolean busy=false;
    private File cameraFile;
    private Uri cameraUri;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        packing=new PackingStore(this);videos=new VideoStore(this);recognition=new PlantRecognitionSettings(this);
        plan=packing.load(packing.selected());
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        if(state!=null){
            page=state.getString("page",HOME);if(PLAYER.equals(page))page=VIDEOS;
            String path=state.getString("cameraFile");
            if(path!=null){
                File candidate=new File(path);
                File allowed=new File(getCacheDir(),"plant_camera");
                if(candidate.getParentFile()!=null&&candidate.getParentFile().equals(allowed)){
                    cameraFile=candidate;cameraUri=FileProvider.getUriForFile(this,getPackageName()+".photos",candidate);
                }
            }
        }
        render();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putString("page",page);
        if(cameraFile!=null)out.putString("cameraFile",cameraFile.getAbsolutePath());
    }
    @Override protected void onDestroy(){
        if(pendingConsentFile!=null){pendingConsentFile.delete();pendingConsentFile=null;}
        stopPlayer();worker.shutdownNow();super.onDestroy();
    }
    @Override protected void onPause(){
        if(playing!=null&&playing.isPlaying())playing.pause();super.onPause();
    }
    @Override public void onBackPressed(){
        if(PLAYER.equals(page)){open(VIDEOS);return;}
        if(!HOME.equals(page)){page=HOME;render();}else super.onBackPressed();
    }
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    private LinearLayout row(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    private GradientDrawable shape(int fill,int outline,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));if(outline!=0)g.setStroke(dp(1),outline);return g;
    }
    private TextView text(String value,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(sp);t.setTextColor(color);
        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private void paragraph(LinearLayout l,String value,int size,int color){
        TextView t=text(value,size,color,false);t.setLineSpacing(dp(2),1f);l.addView(t);
    }
    private void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private TextView button(String title,Runnable click,boolean accent){
        TextView b=text(title,16,accent?BG:SAND,true);
        b.setGravity(Gravity.CENTER);b.setPadding(dp(13),dp(10),dp(13),dp(10));b.setMinHeight(dp(48));
        b.setBackground(shape(accent?ORANGE:PANEL,accent?0:OLIVE,12));b.setClickable(true);b.setFocusable(true);
        b.setOnClickListener(v->click.run());return b;
    }
    private void wideButton(LinearLayout l,String title,Runnable action,boolean accent){
        TextView b=button(title,action,accent);l.addView(b,new LinearLayout.LayoutParams(-1,-2));space(l,10);
    }
    private LinearLayout card(LinearLayout parent){
        LinearLayout c=column();c.setBackground(shape(PANEL,OLIVE,16));c.setPadding(dp(15),dp(15),dp(15),dp(15));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);parent.addView(c,lp);return c;
    }
    private void cardTitle(LinearLayout c,String title,String desc){
        c.addView(text(title,21,SAND,true));space(c,5);paragraph(c,desc,16,MUTED);space(c,10);
    }
    private void warning(LinearLayout l,String value){
        TextView t=text(value,15,RED,true);t.setPadding(dp(13),dp(12),dp(13),dp(12));t.setBackground(shape(WARNING,RED,12));l.addView(t);space(l,12);
    }
    private void open(String dest){page=dest;render();}
    private void render(){
        stopPlayer();
        LinearLayout base=column();base.setBackgroundColor(BG);
        base.setPadding(dp(17),0,dp(17),0);
        base.setOnApplyWindowInsetsListener((v,insets)->{
            int top,bottom,left,right;
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                top=a.top;bottom=a.bottom;left=a.left;right=a.right;
            }else{top=bottom=left=right=0;}
            v.setPadding(dp(17)+left,top,dp(17)+right,bottom);
            return insets;
        });
        LinearLayout header=row();header.setPadding(0,dp(10),0,dp(8));
        if(!HOME.equals(page)){
            TextView back=button("‹",()->open(PLAYER.equals(page)?VIDEOS:HOME),false);header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        }
        LinearLayout title=column();title.setPadding(dp(8),0,dp(8),0);
        title.addView(text("ROCKY SURVIVAL",21,SAND,true));title.addView(text("OUTDOOR  ·  TAG X",12,MUTED,true));
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        boolean onlinePage=(PLANT.equals(page)||SETTINGS.equals(page))&&recognition.mode().isOnline();
        TextView badge=text(onlinePage?"ONLINE":"OFFLINE",12,ORANGE,true);badge.setPadding(dp(8),dp(7),dp(8),dp(7));badge.setBackground(shape(PANEL,OLIVE,10));
        header.addView(badge);base.addView(header);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        body=column();body.setPadding(0,dp(6),0,dp(22));scroll.addView(body);base.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(base);
        base.requestApplyInsets();
        switch(page){
            case PLANT -> plants();
            case SETTINGS -> recognitionSettings();
            case PACK -> pack();
            case EQUIPMENT -> equipment();
            case ABOUT -> about();
            case VIDEOS -> ownVideos();
            case PLAYER -> videoPlayer();
            default -> home();
        }
    }
    private void home(){
        LinearLayout hero=card(body);
        hero.addView(text("Draußen vorbereitet.",28,SAND,true));
        space(hero,6);paragraph(hero,"Dein Begleiter für Natur, Camping und Notfallvorsorge. Offline nutzbar; Online-Pflanzenerkennung freiwillig.",17,MUTED);
        space(hero,8);paragraph(hero,"Offline ohne Anmeldung oder Internetverbindung",14,ORANGE);
        LinearLayout plants=card(body);cardTitle(plants,"🌿  Pflanzen erkennen","Ein Foto auswerten, bis zu fünf mögliche Arten ansehen. Offline-Modell oder bewusst gewählter Online-Dienst.");
        wideButton(plants,"Pflanzenkamera öffnen",()->open(PLANT),true);
        wideButton(plants,"⚙ Einstellungen · Pflanzenerkennung",()->open(SETTINGS),false);
        LinearLayout gear=card(body);cardTitle(gear,"🎒  Packlisten & Equipment","Personen, Tage, Ausrüstung, Bestand und fehlende Teile.");
        wideButton(gear,"Packliste öffnen",()->open(PACK),true);
        wideButton(gear,"Mein Equipment",()->open(EQUIPMENT),false);
        LinearLayout media=card(body);cardTitle(media,"▶  Eigene Videos","Eigene Outdoor-Anleitungen in den internen App-Speicher kopieren, benennen und offline ansehen.");
        wideButton(media,"Videothek öffnen",()->open(VIDEOS),true);
        LinearLayout guide=card(body);cardTitle(guide,"Outdoor-Wissen","Diese Bereiche bekommen später geprüfte Offline-Inhalte. Noch nicht verfügbar.");
        for(String label:new String[]{"Pflanzenatlas und Verwechslungen","Tarp, Knoten und Unterschlupf","Wasser und Verpflegung","Orientierung und Karten","Erste Hilfe und Notfallinformation"}){
            paragraph(guide,"· "+label,16,MUTED);space(guide,6);
        }
        wideButton(body,"Über Rocky Survival / Datenquellen",()->open(ABOUT),false);
    }
    private void about(){
        body.addView(text("Über Rocky Survival",26,SAND,true));space(body,12);
        paragraph(body,"Entwicklungsstand: Offline-Pflanzenvorschläge und individuell anpassbare Packlisten. Weitere Module und der fachlich geprüfte Pflanzenatlas befinden sich in Vorbereitung.",17,SAND);
        space(body,12);
        paragraph(body,"Pl@ntNet MobileNetV4-Hybrid-M (PlantCLEF 2024), Apache-2.0. Modellrevision 68d5fb48ce03173dc18026a0465276e89b6b6961, 7.806 Arten aus Südwesteuropa. Modell und Namensliste werden beim Erstellen der APK geprüft und lokal mitgeliefert.",16,MUTED);
        space(body,8);paragraph(body,"ONNX Runtime für Android, Microsoft / MIT License. Quelle: huggingface.co/PlantNet/mobilenetv4-hybrid-m-plantclef2024",16,MUTED);
        wideButton(body,"Modell-Lizenz ansehen",()->showAssetText("plantnet/LICENSE","Pl@ntNet · Apache-2.0"),false);
        wideButton(body,"ONNX Runtime Lizenz",()->showAssetText("plantnet/ort-LICENSE","ONNX Runtime · MIT"),false);
        paragraph(body,"Optionaler ViT-B Offline-Teacher: Pl@ntNet PlantCLEF2024, Apache-2.0; gleiche 7.806 Klassen, technischer Vergleich, kein bestätigter Geräte-Genauigkeitsnachweis.",16,MUTED);
        wideButton(body,"ViT-B Quelle",()->showAssetText("plantnet_teacher/SOURCE-NOTICE.txt","Pl@ntNet ViT-B · Quelle"),false);
        wideButton(body,"ViT-B Apache-2.0 Lizenz",()->showAssetText("plantnet_teacher/LICENSE","Pl@ntNet ViT-B · Apache-2.0"),false);
        warning(body,"Keine Verzehrfreigabe. Die Artvorschläge sind nicht sicher und ersetzen keine fachliche Bestimmung. Unbekannte oder nicht trainierte Arten können falsch zugeordnet werden.");
        paragraph(body,"Fotos: Offline-Modell verarbeitet lokal. Nur im ausdrücklich gewählten Online-Modus und nach einzelner Bestätigung wird ein neu codiertes Pflanzenfoto über HTTPS an Pl@ntNet gesendet. Keine Standort-/EXIF-Daten. Persönlicher API-Key im Android-Keystore geschützt. Packlisten, Bestand und Videokopien bleiben lokal; Deinstallation löscht App-Daten. Originale bleiben unverändert.",16,MUTED);
    }
    private void showAssetText(String path,String title){
        try(java.io.InputStream in=getAssets().open(path);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
            byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            new AlertDialog.Builder(this).setTitle(title).setMessage(new String(out.toByteArray(),java.nio.charset.StandardCharsets.UTF_8)).setPositiveButton("Schließen",null).show();
        }catch(java.io.IOException e){toast("Lizenzdatei nicht verfügbar.");}
    }
    private void plants(){
        body.addView(text("Pflanzenkamera",26,SAND,true));
        space(body,8);
        warning(body,"NICHT anhand eines Fotos essen oder als Heilmittel verwenden. Auch sehr hohe Modellwerte können falsch sein. Fachliche Bestimmung erforderlich.");
        PlantRecognitionMode chosen=recognition.mode();
        paragraph(body,chosen.isOnline()?"Online-Modus ausgewählt. Ein Foto wird erst nach gesonderter Bestätigung an Pl@ntNet gesendet.":"Erkennung ausschließlich auf dem Gerät.",16,MUTED);
        paragraph(body,"Fotografiere eine einzelne Pflanze möglichst mit Blüte und Blatt. Jeder Vorschlag ist unbestätigt.",16,MUTED);
        space(body,8);wideButton(body,"Modus: "+chosen.label,()->open(SETTINGS),false);
        space(body,12);
        wideButton(body,busy?"Auswertung läuft …":"Foto aufnehmen",()->{if(!busy)capture();},true);
        wideButton(body,"Foto aus Galerie wählen",()->{if(!busy)pick();},false);
        paragraph(body,plantStatus,16,ORANGE);
        space(body,12);
        if(!plantResults.isEmpty()){
            paragraph(body,"Quelle: "+resultMode.label+" · "+plantResults.size()+" mögliche Arten, keine sichere Bestimmung",15,MUTED);space(body,8);
            double first=plantResults.get(0).score(),second=plantResults.size()>1?plantResults.get(1).score():0;
            if(PlantRecognitionMode.unclear(first,second))warning(body,"Keine eindeutige Artzuordnung. Die Vorschläge haben einen niedrigen oder sehr ähnlichen Modellwert. Weitere Merkmale fachlich vergleichen.");
            int i=0;
            for(PlantEngine.Suggestion s:plantResults){
                LinearLayout c=card(body);c.addView(text((++i)+". "+s.species(),19,SAND,true));space(c,4);
                if(!s.commonName().isEmpty())paragraph(c,"Trivialname (Anbieter): "+s.commonName(),16,SAND);
                paragraph(c,"Gattung: "+s.genus()+"  ·  Familie: "+s.family(),15,MUTED);
                space(c,5);paragraph(c,String.format(Locale.GERMAN,resultMode.isOnline()?"Anbieterwert %.1f %%":"Modellwert %.1f %%",100*s.score()),16,ORANGE);
                paragraph(c,"Unbestätigt  ·  keine Essbarkeitsaussage",14,RED);
            }
        }
    }
    private void pick(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("image/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(intent,PICK_PHOTO);}catch(android.content.ActivityNotFoundException ex){toast("Kein Dateiauswahldienst vorhanden.");}
    }
    private void capture(){
        try{
            File dir=new File(getCacheDir(),"plant_camera");if(!dir.exists()&&!dir.mkdirs())throw new java.io.IOException();
            cameraFile=File.createTempFile("photo-",".jpg",dir);
            cameraUri=FileProvider.getUriForFile(this,getPackageName()+".photos",cameraFile);
            Intent intent=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);intent.putExtra(MediaStore.EXTRA_OUTPUT,cameraUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri("plant photo",cameraUri));
            startActivityForResult(intent,CAMERA);
        }catch(Exception e){cleanupCapture();toast("Kamera nicht verfügbar. Bitte Galerie verwenden.");}
    }
    private void cleanupCapture(){
        if(cameraUri!=null)try{revokeUriPermission(cameraUri,Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        if(cameraFile!=null)cameraFile.delete();
        cameraFile=null;cameraUri=null;
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PICK_PHOTO&&result==RESULT_OK&&data!=null&&data.getData()!=null)identify(data.getData(),null);
        if(request==PICK_VIDEO&&result==RESULT_OK&&data!=null&&data.getData()!=null)nameVideo(data.getData());
        if(request==CAMERA){
            if(result==RESULT_OK&&cameraFile!=null&&cameraFile.length()>0&&cameraUri!=null){
                Uri uri=cameraUri;File file=cameraFile;
                try{revokeUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);}catch(SecurityException ignored){}
                cameraFile=null;cameraUri=null;identify(uri,file);
            }else cleanupCapture();
        }
    }
    private void recognitionSettings(){
        body.addView(text("Einstellungen · Pflanzenerkennung",25,SAND,true));space(body,10);
        paragraph(body,"Wähle die Erkennungsquelle. Offline ist Standard und braucht keinen Schlüssel. Online-Anfragen sind freiwillig; keine automatische Übertragung oder Umschaltung.",16,MUTED);space(body,10);
        for(PlantRecognitionMode mode:PlantRecognitionMode.values()){
            LinearLayout c=card(body);
            boolean selected=recognition.mode()==mode;
            c.addView(text((selected?"✓  ":"")+mode.label,19,SAND,true));
            if(mode==PlantRecognitionMode.OFFLINE)paragraph(c,"7.806 Modellklassen · immer lokal, kein Internet nötig. Kein geprüftes Deutschland-Spezialmodell.",15,MUTED);
            else if(mode==PlantRecognitionMode.OFFLINE_TEACHER)paragraph(c,"Größeres 518-Pixel-Modell · technisch qualifizierte Konvertierung · 7.806 gleiche Artklassen. Gerätegenauigkeit, Dauer und RAM noch offen.",15,MUTED);
            else if(mode.regionalRecommendation)paragraph(c,"🇩🇪 Regionale Online-Auswahl für deutsche Wildpflanzen · Pl@ntNet Mitteleuropa. Empfehlung zur Region, keine Garantie der Artgenauigkeit.",15,ORANGE);
            else paragraph(c,"Weltweite Online-Auswahl, z. B. für nicht heimische Pflanzen.",15,MUTED);
            wideButton(c,selected?"Ausgewählt":"Auswählen",()->selectRecognitionMode(mode),selected);
        }
        LinearLayout keyCard=card(body);cardTitle(keyCard,"Pl@ntNet API","Persönlicher Schlüssel; nur lokal verschlüsselt gespeichert und bei bestätigter Online-Anfrage verwendet.");
        paragraph(keyCard,recognition.hasKey()?"Schlüssel hinterlegt (nicht angezeigt)":"Kein API-Schlüssel hinterlegt",16,recognition.hasKey()?ORANGE:MUTED);
        space(keyCard,8);wideButton(keyCard,recognition.hasKey()?"Schlüssel ersetzen":"API-Schlüssel eingeben",()->editApiKey(),false);
        if(recognition.hasKey())wideButton(keyCard,"Schlüssel löschen / zurück zu Offline",()->deleteApiKey(),false);
        paragraph(keyCard,"Kostenloser Tarif laut Anbieter: bis 500 Bestimmungen pro Tag. Kein Schlüssel in Repo oder Chat nötig. Eigenes Konto unter my.plantnet.org; keine automatische Buchung.",14,MUTED);
        paragraph(keyCard,"Datenschutz/Anbieterbedingungen: my.plantnet.org/terms_of_use",14,MUTED);
        space(body,10);paragraph(body,"Deutschland-Vergleich weiterer lokaler Modelle in Prüfung. Eine Offline-Empfehlung folgt erst aus nachvollziehbaren Vergleichsergebnissen.",15,MUTED);
        space(body,10);wideButton(body,"Zur Pflanzenkamera",()->open(PLANT),true);
    }
    private void selectRecognitionMode(PlantRecognitionMode mode){
        if(busy){toast("Bitte laufende Auswertung beenden.");return;}
        if(mode.isOnline()&&!recognition.hasKey()){toast("Bitte persönlichen API-Schlüssel hinterlegen.");return;}
        if(!recognition.select(mode)){toast("Modus konnte nicht gespeichert werden.");return;}
        plantResults.clear();plantStatus="Ein Pflanzenfoto wählen oder aufnehmen.";render();
    }
    private void editApiKey(){
        if(busy){toast("Bitte laufende Auswertung beenden.");return;}
        LinearLayout form=dialogForm();EditText value=input("",false,256);
        value.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        value.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        labelled(form,"Persönlicher API-Schlüssel",value);
        paragraph(form,"Der Schlüssel wird nicht angezeigt und erst bei einer bestätigten Online-Anfrage an Pl@ntNet verwendet.",15,MUTED);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Pl@ntNet-Schlüssel")
            .setView(form).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        d.setOnShowListener(v->{
            if(d.getWindow()!=null)d.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
                String key=value.getText().toString().trim();
                if(!PlantRecognitionMode.validKey(key)){value.setError("Gültigen Schlüssel ohne Leerzeichen eingeben");return;}
                try{recognition.saveKey(key);value.setText("");d.dismiss();render();}
                catch(Exception e){value.setError("Schlüssel konnte nicht sicher gespeichert werden.");}
            });
        });d.setOnDismissListener(v->value.setText(""));d.show();
    }
    private void deleteApiKey(){
        if(busy){toast("Bitte laufende Auswertung beenden.");return;}
        new AlertDialog.Builder(this).setTitle("API-Schlüssel löschen?")
            .setMessage("Nur der lokal gespeicherte Schlüssel wird entfernt. Rocky kehrt zum Offline-Modus zurück.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,which)->{
                try{recognition.removeKey();plantResults.clear();plantStatus="Offline ausgewählt.";render();}
                catch(Exception e){toast("Schlüssel konnte nicht vollständig entfernt werden.");render();}
            }).show();
    }
    private void identify(Uri uri,File temporary){
        if(busy){if(temporary!=null)temporary.delete();return;}
        PlantRecognitionMode mode=recognition.mode();
        if(!mode.isOnline()){startIdentification(uri,temporary,mode);return;}
        if(!recognition.hasKey()){if(temporary!=null)temporary.delete();toast("Bitte API-Schlüssel hinterlegen.");open(SETTINGS);return;}
        // No network call until this exact photo's explicit consent.
        busy=true;pendingConsentFile=temporary;
        final boolean[] approved={false};
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Dieses Foto online bestimmen?")
            .setMessage(mode.label+"\n\nNur dieses Foto wird neu als JPEG codiert und über HTTPS an Pl@ntNet übertragen. Keine EXIF- oder Standortdaten, kein ursprünglicher Dateiname. Dein eigener API-Schlüssel wird verwendet. Eine Anfrage verbraucht Kontingent. Offline bleibt jederzeit verfügbar.")
            .setNegativeButton("Nicht senden",null).setPositiveButton("Foto senden",(dialog,which)->{
                if(isDestroyed()||isFinishing()||recognition.mode()!=mode||!recognition.hasKey()){toast("Online-Auswertung abgebrochen.");return;}
                approved[0]=true;pendingConsentFile=null;startIdentification(uri,temporary,mode);
            }).create();
        d.setOnDismissListener(v->{
            if(!approved[0]){
                if(temporary!=null)temporary.delete();pendingConsentFile=null;busy=false;
                if(!isDestroyed()&&!isFinishing()){plantStatus="Nicht gesendet.";if(PLANT.equals(page))render();}
            }
        });d.show();
    }
    private void startIdentification(Uri uri,File temporary,PlantRecognitionMode mode){
        busy=true;plantResults.clear();resultMode=mode;plantStatus=mode.isOnline()?"Bestätigte Online-Auswertung läuft …":"Modell lädt und wertet das Foto aus …";page=PLANT;render();
        worker.execute(()->{
            List<PlantEngine.Suggestion> found=new ArrayList<>();String message;
            try{
                if(mode.isOnline())found=OnlinePlantEngine.identify(getApplicationContext(),uri,mode,recognition.readKey());
                else found=PlantEngine.identify(getApplicationContext(),uri,mode==PlantRecognitionMode.OFFLINE_TEACHER);
                message="Auswertung abgeschlossen";
            }catch(OnlinePlantEngine.Rejected e){message=e.detail;}
            catch(Exception|LinkageError|OutOfMemoryError e){
                message=mode.isOnline()?"Online-Auswertung nicht möglich. Verbindung, Schlüssel oder Foto prüfen; Offline manuell auswählen.":"Auswertung nicht möglich. Bitte ein anderes Foto versuchen oder den Modell-/Speicherstatus prüfen.";
            }finally{if(temporary!=null)temporary.delete();}
            List<PlantEngine.Suggestion> answer=found;String info=message;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                busy=false;plantResults=answer;plantStatus=info;resultMode=mode;if(PLANT.equals(page))render();
            });
        });
    }
    private TextView numberControl(LinearLayout parent,String name,int value,int max,java.util.function.IntConsumer update){
        LinearLayout r=row();
        TextView valueView=text(name+": "+value,17,SAND,true);r.addView(valueView,new LinearLayout.LayoutParams(0,-2,1));
        TextView minus=button("−",()->update.accept(Math.max(1,value-1)),false);
        TextView plus=button("+",()->update.accept(Math.min(max,value+1)),false);
        r.addView(minus,new LinearLayout.LayoutParams(dp(48),dp(48)));spaceH(r,6);
        r.addView(plus,new LinearLayout.LayoutParams(dp(48),dp(48)));parent.addView(r);space(parent,8);return valueView;
    }
    private void spaceH(LinearLayout row,int n){View v=new View(this);row.addView(v,new LinearLayout.LayoutParams(dp(n),1));}
    private Spinner selector(String[] choices,int selection){
        Spinner sp=new Spinner(this,Spinner.MODE_DROPDOWN);
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);sp.setAdapter(a);
        sp.setSelection(selection);sp.setMinimumHeight(dp(48));sp.setBackground(shape(PANEL,OLIVE,8));return sp;
    }
    private void updatePlan(){if(!packing.save(plan))toast("Liste konnte nicht gespeichert werden.");render();}
    private void pack(){
        body.addView(text("Packliste",26,SAND,true));space(body,10);
        Spinner profiles=selector(PackingStore.PROFILES,plan.profile);
        body.addView(profiles,new LinearLayout.LayoutParams(-1,dp(54)));
        profiles.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> p,View v,int pos,long id){
                if(pos!=plan.profile){packing.select(pos);plan=packing.load(pos);render();}
            }
            @Override public void onNothingSelected(AdapterView<?> p){}
        });
        space(body,8);
        LinearLayout numbers=card(body);numberControl(numbers,"Personen",plan.persons,PackMath.MAX_PEOPLE,v->{plan.persons=v;updatePlan();});
        numberControl(numbers,"Tage",plan.days,PackMath.MAX_DAYS,v->{plan.days=v;updatePlan();});
        paragraph(numbers,"Gruppenmenge bleibt gleich. Persönliche Ausrüstung × Personen; Tagesbedarf × Personen × Tage. Mengen selbst festlegen.",15,MUTED);
        warning(body,"Die Vorschläge sind keine garantierte Vollversorgung. Wasser-/Verpflegungsbedarf, Zeltkapazität, Wetter und individuelle Anforderungen selbst planen.");
        int complete=0,missing=0;
        for(PackingStore.Item item:plan.items){
            int required=PackMath.required(item.base,item.scale,plan.persons,plan.days);
            if(item.packed>=required)complete++;
            if(PackMath.missing(required,packing.owned(item.id))>0)missing++;
        }
        paragraph(body,complete+" / "+plan.items.size()+" Positionen gepackt · "+missing+" Positionen mit fehlendem Bestand",16,ORANGE);space(body,10);
        wideButton(body,"+ Eigener Gegenstand",()->editItem(null),true);
        for(PackingStore.Item item:plan.items){
            int required=PackMath.required(item.base,item.scale,plan.persons,plan.days);
            int owned=packing.owned(item.id),need=PackMath.missing(required,owned);
            LinearLayout c=card(body);c.addView(text(item.name,19,SAND,true));space(c,4);
            paragraph(c,"Basis "+item.base+"  ·  "+item.scale.label,14,MUTED);
            paragraph(c,"Soll "+required+"  ·  Bestand "+owned+"  ·  Gepackt "+item.packed,16,SAND);
            paragraph(c,need==0?"Bestand ausreichend für diesen Listeneintrag":"Noch "+need+" laut Bestand",15,need==0?MUTED:ORANGE);
            CheckBox check=new CheckBox(this);check.setText("Vollständig gepackt");check.setTextColor(SAND);check.setTextSize(15);
            check.setChecked(item.packed>=required);check.setEnabled(required>0);
            check.setOnCheckedChangeListener((b,on)->{item.packed=on?required:0;updatePlan();});c.addView(check);
            wideButton(c,"Mengen / Eintrag bearbeiten",()->editItem(item),false);
        }
        wideButton(body,"Mein Equipment",()->open(EQUIPMENT),false);
    }
    private void equipment(){
        body.addView(text("Mein Equipment",26,SAND,true));space(body,8);
        paragraph(body,"Bestand wird gemeinsam für gleiche Gegenstände in allen Packlisten gespeichert. Eigene Gegenstände kannst du in der Packliste ergänzen.",16,MUTED);
        space(body,12);
        Map<String,String> items=new LinkedHashMap<>();
        for(int p=0;p<PackingStore.PROFILES.length;p++)for(PackingStore.Item i:packing.load(p).items)items.putIfAbsent(i.id,i.name);
        for(Map.Entry<String,String> e:items.entrySet()){
            LinearLayout c=card(body);c.addView(text(e.getValue(),19,SAND,true));
            paragraph(c,"Vorhanden: "+packing.owned(e.getKey()),16,MUTED);space(c,5);
            wideButton(c,"Bestand ändern",()->editOwned(e.getKey(),e.getValue()),false);
        }
        wideButton(body,"Eigene Gegenstände → Packliste",()->open(PACK),true);
    }
    private EditText input(String value,boolean numeric,int maxLength){
        EditText e=new EditText(this);e.setText(value);e.setTextColor(SAND);e.setTextSize(17);e.setSingleLine(true);
        e.setInputType(numeric?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});return e;
    }
    private int parse(EditText text,int max){
        try{int n=Integer.parseInt(text.getText().toString().trim());if(n>=0&&n<=max)return n;}catch(NumberFormatException ignored){}
        return -1;
    }
    private void labelled(LinearLayout form,String label,View field){form.addView(text(label,14,MUTED,true));form.addView(field);space(form,7);}
    private LinearLayout dialogForm(){LinearLayout form=column();form.setPadding(dp(18),dp(12),dp(18),dp(12));return form;}
    private void editOwned(String id,String name){
        LinearLayout form=dialogForm();EditText value=input(String.valueOf(packing.owned(id)),true,7);labelled(form,"Vorhandene Stückzahl",value);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(name).setView(form).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            int n=parse(value,PackingStore.MAX_COUNT);if(n<0){value.setError("Gültige Menge eingeben");return;}
            packing.owned(id,n);d.dismiss();render();
        }));d.show();
    }
    private void editItem(PackingStore.Item old){
        if(old==null&&plan.items.size()>=PackingStore.MAX_ITEMS){toast("Diese Liste ist voll.");return;}
        LinearLayout form=dialogForm();ScrollView scroll=new ScrollView(this);scroll.addView(form);
        EditText name=input(old==null?"":old.name,false,120),
            base=input(old==null?"1":String.valueOf(old.base),true,3),
            owned=input(old==null?"0":String.valueOf(packing.owned(old.id)),true,7),
            packed=input(old==null?"0":String.valueOf(old.packed),true,7);
        String[] scales=new String[PackMath.Scale.values().length];for(int i=0;i<scales.length;i++)scales[i]=PackMath.Scale.values()[i].label;
        Spinner type=selector(scales,old==null?0:old.scale.ordinal());
        labelled(form,"Bezeichnung",name);labelled(form,"Basismenge",base);labelled(form,"Berechnung",type);labelled(form,"Vorhandene Stückzahl",owned);labelled(form,"Tatsächlich gepackt",packed);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(old==null?"Eigener Gegenstand":"Gegenstand bearbeiten").setView(scroll).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null);
        if(old!=null)builder.setNeutralButton("Entfernen",(d,which)->new AlertDialog.Builder(this).setTitle("Eintrag entfernen?").setMessage("Nur diese Packlistenposition wird entfernt. Der gespeicherte Bestand bleibt erhalten.").setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(x,y)->{plan.items.remove(old);updatePlan();}).show());
        AlertDialog dialog=builder.create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            String label=name.getText().toString().trim();int n=parse(base,PackMath.MAX_BASE),o=parse(owned,PackingStore.MAX_COUNT),p=parse(packed,PackingStore.MAX_COUNT);
            if(label.isEmpty()){name.setError("Bezeichnung eingeben");return;}
            if(n<0){base.setError("0 bis "+PackMath.MAX_BASE+" eingeben");return;}
            if(o<0){owned.setError("Gültige Menge eingeben");return;}if(p<0){packed.setError("Gültige Menge eingeben");return;}
            PackMath.Scale scale=PackMath.Scale.values()[type.getSelectedItemPosition()];
            PackingStore.Item item=old;
            if(item==null){item=PackingStore.custom(label,n,scale,p);plan.items.add(item);}
            else{item.name=label;item.base=n;item.scale=scale;item.packed=p;}
            packing.owned(item.id,o);dialog.dismiss();updatePlan();
        }));dialog.show();
    }

    private void pickVideo(){
        if(importingVideo)return;
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(intent,PICK_VIDEO);}catch(android.content.ActivityNotFoundException ex){toast("Kein Dateiauswahldienst vorhanden.");}
    }
    private void nameVideo(Uri source){
        String name="Mein Outdoor-Video";
        try(android.database.Cursor cursor=getContentResolver().query(source,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0)){
                String value=cursor.getString(0);if(value!=null&&!value.trim().isEmpty())name=value.substring(0,Math.min(120,value.length()));
            }
        }catch(Exception ignored){}
        final EditText label=input(name,false,120);
        LinearLayout form=dialogForm();labelled(form,"Name in der App",label);
        paragraph(form,"Die App legt eine eigene Kopie an. Das Original wird nicht verändert.",15,MUTED);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Video importieren").setView(form).setNegativeButton("Abbrechen",null).setPositiveButton("Kopieren",(v,i)->{
            String title=label.getText().toString().trim();
            if(title.isEmpty()){toast("Bitte einen Namen eingeben.");return;}
            importVideo(source,title);
        }).create();d.show();
    }
    private void importVideo(Uri source,String name){
        if(importingVideo)return;
        importingVideo=true;page=VIDEOS;render();
        worker.execute(()->{
            String error=null;
            try{videos.add(source,name);}
            catch(Exception e){error="Import nicht abgeschlossen. Prüfe freien internen Speicher und ob das Video lesbar ist.";}
            String result=error;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                importingVideo=false;
                toast(result==null?"Video lokal kopiert":result);
                if(VIDEOS.equals(page))render();
            });
        });
    }
    private void ownVideos(){
        body.addView(text("Eigene Videos",26,SAND,true));space(body,8);
        paragraph(body,"Importierte Kopien bleiben auch nach Verschieben oder Löschen des Originals zugänglich. Beim Löschen der App gehen die Kopien verloren.",16,MUTED);
        space(body,12);wideButton(body,importingVideo?"Video wird kopiert …":"+ Video importieren",()->pickVideo(),true);
        try{
            List<VideoStore.Entry> list=videos.all();
            if(list.isEmpty())paragraph(body,"Noch keine Videos. Importiere z. B. deine Tarp-Anleitungen.",16,MUTED);
            for(VideoStore.Entry item:list){
                LinearLayout c=card(body);c.addView(text(item.name(),20,SAND,true));
                paragraph(c,String.format(Locale.GERMAN,"%.1f MB · interne Kopie",item.bytes()/1_000_000.0),15,MUTED);
                space(c,7);wideButton(c,"▶ Abspielen",()->{selectedVideo=item;open(PLAYER);},true);
                LinearLayout buttons=row();TextView rename=button("Umbenennen",()->renameVideo(item),false),remove=button("Entfernen",()->confirmVideoDelete(item),false);
                buttons.addView(rename,new LinearLayout.LayoutParams(0,-2,1));spaceH(buttons,8);buttons.addView(remove,new LinearLayout.LayoutParams(0,-2,1));c.addView(buttons);
            }
        }catch(Exception e){warning(body,"Videoverzeichnis kann nicht gelesen werden. Keine Dateien wurden automatisch entfernt.");}
    }
    private void renameVideo(VideoStore.Entry item){
        EditText name=input(item.name(),false,120);LinearLayout form=dialogForm();labelled(form,"Neuer Name",name);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Video umbenennen").setView(form).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            try{videos.rename(item,name.getText().toString());d.dismiss();render();}
            catch(Exception e){name.setError("Name oder Speicherung ungültig");}
        }));d.show();
    }
    private void confirmVideoDelete(VideoStore.Entry item){
        new AlertDialog.Builder(this).setTitle("App-Kopie entfernen?").setMessage(item.name()+" wird nur aus Rocky Survival entfernt. Das Original in der Galerie bleibt erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(d,which)->{
                try{videos.delete(item);render();}catch(Exception e){toast("Kopie konnte nicht entfernt werden.");}
            }).show();
    }
    private void stopPlayer(){
        if(playing!=null){playing.setKeepScreenOn(false);playing.stopPlayback();playing=null;}
    }
    private void videoPlayer(){
        if(selectedVideo==null){paragraph(body,"Kein Video ausgewählt.",16,MUTED);wideButton(body,"Zurück",()->open(VIDEOS),false);return;}
        body.addView(text(selectedVideo.name(),22,SAND,true));space(body,10);
        File file=videos.file(selectedVideo);
        if(!file.isFile()){
            warning(body,"Die interne Videokopie wurde nicht gefunden.");
            wideButton(body,"Zurück",()->open(VIDEOS),false);return;
        }
        android.widget.VideoView player=new android.widget.VideoView(this);playing=player;
        player.setBackgroundColor(Color.BLACK);
        body.addView(player,new LinearLayout.LayoutParams(-1,dp(260)));
        android.widget.MediaController controller=new android.widget.MediaController(this);
        controller.setAnchorView(player);player.setMediaController(controller);
        player.setOnPreparedListener(mp->{mp.setScreenOnWhilePlaying(true);player.start();});
        player.setOnCompletionListener(mp->player.setKeepScreenOn(false));
        player.setOnErrorListener((mp,what,extra)->{player.setKeepScreenOn(false);toast("Dieses Videoformat kann auf diesem Gerät nicht abgespielt werden.");return true;});
        player.setVideoPath(file.getAbsolutePath());space(body,10);
        paragraph(body,"Tippe auf das Video für die Wiedergabesteuerung. Wiedergabe nur aus intern kopierten Dateien.",15,MUTED);
        wideButton(body,"Zurück zur Videothek",()->open(VIDEOS),false);
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
}
