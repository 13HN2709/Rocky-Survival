package de.firetvstick2k2.rockysurvival;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** User-selected regional map downloads and local read-only file associations. */
public final class OfflineMapsActivity extends Activity {
    private static final int PICK_MAP=6121;
    private static final int BG=0xff101d17,PANEL=0xff23362a,OLIVE=0xff4a603d,SAND=0xffeadcc0,
           MUTED=0xffbdc8b3,ORANGE=0xffffb46b;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private String pendingRegion;
    private boolean busy;
    private TextView status;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);if(state!=null)pendingRegion=state.getString("pendingRegion");
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        render();
    }
    @Override public void onResume(){super.onResume();if(!busy)render();}
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("pendingRegion",pendingRegion);}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView label(String t,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.START);
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;
    }
    private void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private void button(LinearLayout l,String text,Runnable run){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(17);b.setTextColor(SAND);b.setMinHeight(dp(54));
        GradientDrawable bg=new GradientDrawable();bg.setColor(PANEL);bg.setStroke(dp(1),OLIVE);bg.setCornerRadius(dp(12));b.setBackground(bg);
        b.setOnClickListener(v->{if(!busy)run.run();});l.addView(b,new LinearLayout.LayoutParams(-1,-2));space(l,8);
    }
    private void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),0,dp(18),0);root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(dp(18)+a.left,a.top,dp(18)+a.right,a.bottom);
            }return insets;
        });
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(0,dp(12),0,dp(24));scroll.addView(content);
        content.addView(label("ROCKY SURVIVAL · OFFLINE",14,ORANGE,true));space(content,12);
        content.addView(label("Offline-Karten",28,SAND,true));space(content,6);
        content.addView(label("Deutschland oder Bundesländer einzeln auswählen. Karte einmal im Browser herunterladen und die lokale .map-Datei zuordnen. Danach ohne Internet öffnen. GPS und lokale Fußrouten sind verfügbar; für Routen braucht BRouter eigene Routendaten.",17,MUTED,false));space(content,8);
        content.addView(label("Ungefähre Downloadgrößen (Mapsforge-Server, Stand 02.01.2027). Datei auf dem Handy behalten; keine zweite Kopie in Survival.",14,ORANGE,false));space(content,10);
        status=label("",15,ORANGE,true);content.addView(status);
        button(content,"Zelt- & Trekkingplätze",()->startActivity(new Intent(this,CampDirectoryActivity.class)));
        for(MapRegions.Region region:MapRegions.all()){
            Uri current=OfflineMapFiles.associated(this,region);
            button(content,region.title()+"\nca. "+region.sizeHint()+(current==null?"":" · zugeordnet"),()->choose(region));
        }
        space(content,8);content.addView(label("© OpenStreetMap-Mitwirkende · ODbL · Kartenquelle: Mapsforge",14,MUTED,false));
        space(content,8);button(content,"Quellen & Lizenzen",this::sources);button(content,"Zurück zu Rocky Survival",this::finish);
        setContentView(root);root.requestApplyInsets();
    }
    private void choose(MapRegions.Region region){
        Uri current=OfflineMapFiles.associated(this,region);
        List<String> options=new ArrayList<>();
        if(current!=null)options.add("Offline-Karte öffnen");
        options.add("Karte herunterladen (Browser)");options.add(current==null?"Lokale .map-Datei zuordnen":"Andere .map-Datei zuordnen");
        if(current!=null)options.add("Zuordnung entfernen (Datei behalten)");
        new AlertDialog.Builder(this).setTitle(region.title()).setItems(options.toArray(new String[0]),(d,i)->{
            String choice=options.get(i);
            if(choice.equals("Offline-Karte öffnen"))openViewer(region);
            else if(choice.startsWith("Karte herunterladen"))confirmDownload(region);
            else if(choice.contains(".map-Datei zuordnen"))pick(region);
            else forget(region);
        }).setNegativeButton("Schließen",null).show();
    }
    private void confirmDownload(MapRegions.Region region){
        new AlertDialog.Builder(this).setTitle(region.title()+" herunterladen?")
            .setMessage("Ca. "+region.sizeHint()+" zusätzlicher Speicher. Der Browser öffnet die offizielle HTTPS-Kartendatei von Mapsforge. Nach dem vollständigen Download hier die .map-Datei zuordnen. Keine automatische Entpackung oder zweite Kopie.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Im Browser öffnen",(d,i)->{
                try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(region.url())).addCategory(Intent.CATEGORY_BROWSABLE));}
                catch(RuntimeException e){Toast.makeText(this,"Kein Browser verfügbar.",Toast.LENGTH_LONG).show();}
            }).show();
    }
    private void pick(MapRegions.Region region){
        pendingRegion=region.id();
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_LOCAL_ONLY,true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try{startActivityForResult(intent,PICK_MAP);}
        catch(RuntimeException e){pendingRegion=null;toast("Dateiauswahl nicht verfügbar.");}
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=PICK_MAP)return;
        MapRegions.Region region=MapRegions.byId(pendingRegion);pendingRegion=null;
        if(resultCode!=RESULT_OK||region==null||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(!OfflineMapFiles.localDocument(this,uri)||(data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0){
            toast("Bitte lokale Datei auf dem Gerät auswählen.");return;
        }
        busy=true;status.setText("Karte wird geprüft …");
        worker.execute(()->{
            String error=null;
            try(OfflineMapFiles.Lease ignored=OfflineMapFiles.open(getApplicationContext(),region,uri,false)){}
            catch(Exception e){error=e.getMessage()==null?"Datei konnte nicht geöffnet werden.":e.getMessage();}
            final String result=error;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                busy=false;
                if(result!=null){status.setText(result);toast(result);return;}
                if(!OfflineMapFiles.associate(this,region,uri)){status.setText("Lesezugriff konnte nicht dauerhaft gespeichert werden. Bitte erneut zuordnen.");return;}
                render();openViewer(region);
            });
        });
    }
    private void openViewer(MapRegions.Region region){
        startActivity(new Intent(this,OfflineMapViewerActivity.class).putExtra("region",region.id()));
    }
    private void forget(MapRegions.Region region){
        new AlertDialog.Builder(this).setTitle("Karten-Zuordnung entfernen?")
            .setMessage("Nur der lokale Verweis für "+region.title()+" wird entfernt. Die heruntergeladene Datei bleibt unberührt.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(d,i)->{
                if(OfflineMapFiles.forget(this,region))render();else toast("Zuordnung konnte nicht entfernt werden.");
            }).show();
    }
    private void sources(){
        new AlertDialog.Builder(this).setTitle("Kartenquellen & Lizenzen")
            .setMessage("OpenStreetMap-Mitwirkende: ODbL, openstreetmap.org/copyright\n\nMapsforge 0.25.0, LGPL v3 mit Linking-Ausnahme, github.com/mapsforge/mapsforge/tree/0.25.0\nAndroidSVG 1.4, Apache 2.0, github.com/BigBadaboom/androidsvg/tree/Release_1.4\n\nLizenztexte sind in der APK enthalten. Karten können unvollständig oder veraltet sein und zeigen nicht zuverlässig aktuelle Sperrungen, Gefahren oder Betretungsrechte. GPS wird nur auf Wunsch im Vordergrund aktiviert. Lokale Routenvorschläge sind keine Garantie für sichere oder erlaubte Wege.")
            .setPositiveButton("Schließen",null).show();
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
}
