package de.firetvstick2k2.rockysurvival;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Local editorial selection. Provider websites open only on an explicit tap. */
public final class CampDirectoryActivity extends Activity {
    private static final int BG=0xff101d17,PANEL=0xff23362a,OLIVE=0xff4a603d,SAND=0xffeadcc0,
            MUTED=0xffbdc8b3,ORANGE=0xffffb46b;
    private CampDirectory.Price price;
    private String region;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){
            region=state.getString("region");
            if(MapRegions.byId(region)==null||"germany".equals(region))region=null;
            try{price=CampDirectory.Price.valueOf(state.getString("price",""));}catch(IllegalArgumentException ignored){}
        }
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("region",region);out.putString("price",price==null?"":price.name());}
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView label(String t,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;
    }
    private void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    private void button(LinearLayout l,String text,Runnable run){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(16);b.setTextColor(SAND);b.setMinHeight(dp(50));
        GradientDrawable bg=new GradientDrawable();bg.setColor(PANEL);bg.setStroke(dp(1),OLIVE);bg.setCornerRadius(dp(12));b.setBackground(bg);
        b.setOnClickListener(v->run.run());l.addView(b,new LinearLayout.LayoutParams(-1,-2));space(l,6);
    }
    private void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(a.left,a.top,a.right,a.bottom);
            }return insets;
        });
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(18),dp(14),dp(18),dp(24));scroll.addView(body);
        body.addView(label("ROCKY SURVIVAL · OFFLINE",14,ORANGE,true));space(body,10);
        body.addView(label("Zelt- & Trekkingplätze",27,SAND,true));space(body,8);
        body.addView(label("Kleine geprüfte Auswahl offizieller Angebote · Stand "+CampDirectory.REVIEW_DATE,16,ORANGE,true));
        space(body,5);
        body.addView(label("Zelten nur dort, wo es ausdrücklich erlaubt ist. Vor der Tour aktuelle Regeln, Zugang, Saison, Buchung, Gebühren und Sperrungen prüfen. Keine Garantie für freie Plätze. Nicht vollständig.",15,MUTED,false));space(body,10);
        MapRegions.Region r=MapRegions.byId(region);
        button(body,"Region: "+(r==null?"Deutschland":r.title()),this::chooseRegion);
        button(body,"Preis: "+(price==null?"Alle":price.label),this::choosePrice);
        List<CampDirectory.Site> result=CampDirectory.filter(region,price);
        body.addView(label(result.size()+" geprüfte Einträge / Angebote",16,ORANGE,true));space(body,8);
        if(result.isEmpty())body.addView(label("Für diese Auswahl sind noch keine geprüften Einträge enthalten. Das bedeutet nicht, dass es dort keine legalen Plätze gibt.",17,MUTED,false));
        for(CampDirectory.Site site:result)card(body,site);
        space(body,8);body.addView(label("Weitere Informationen",18,SAND,true));space(body,5);
        button(body,"Wildes Schleswig-Holstein · Übersicht (online)",()->source(CampDirectory.SH_OVERVIEW));
        button(body,"Land Schleswig-Holstein · kostenloses Projekt (online)",()->source(CampDirectory.SH_PROGRAM));
        button(body,"Zurück",this::finish);
        setContentView(root);root.requestApplyInsets();
    }
    private void card(LinearLayout body,CampDirectory.Site site){
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(14),dp(12),dp(14),dp(10));
        GradientDrawable bg=new GradientDrawable();bg.setColor(PANEL);bg.setStroke(dp(1),OLIVE);bg.setCornerRadius(dp(14));c.setBackground(bg);
        body.addView(c,new LinearLayout.LayoutParams(-1,-2));space(body,10);
        c.addView(label(site.title(),21,SAND,true));space(c,5);
        List<String> labels=new ArrayList<>();for(String id:site.regions()){MapRegions.Region r=MapRegions.byId(id);if(r!=null)labels.add(r.title());}
        c.addView(label(String.join(" / ",labels)+" · "+(site.directory()?"Regionalangebot":"Zeltplatz"),14,MUTED,false));
        c.addView(label(site.price().label+" · "+site.priceText(),16,ORANGE,true));space(c,8);
        c.addView(label(site.details(),16,SAND,false));space(c,5);c.addView(label(site.access(),15,MUTED,false));space(c,9);
        if(site.position()!=null){
            String coords=String.format(Locale.ROOT,"%.6f, %.6f",site.position().lat(),site.position().lon());
            c.addView(label("Öffentlich veröffentlichte Lage: "+coords,14,MUTED,false));space(c,4);
            button(c,"Auf Offline-Karte zeigen",()->showMap(site));
            button(c,"Koordinaten kopieren",()->{
                ClipboardManager cm=getSystemService(ClipboardManager.class);
                if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText(site.title(),coords));toast("Öffentliche Koordinaten kopiert");}
            });
        }else c.addView(label("Genaue Lage nicht als Kartenpunkt hinterlegt. Betreiberinformationen nutzen.",14,MUTED,false));
        button(c,"Offizielle Quelle (online)",()->source(site.source()));
    }
    private void chooseRegion(){
        List<String> labels=new ArrayList<>();List<String> ids=new ArrayList<>();labels.add("Deutschland · alle");ids.add(null);
        for(MapRegions.Region r:MapRegions.all())if(!"germany".equals(r.id())){labels.add(r.title());ids.add(r.id());}
        new AlertDialog.Builder(this).setTitle("Bundesland wählen").setItems(labels.toArray(new String[0]),(d,i)->{region=ids.get(i);render();}).setNegativeButton("Abbrechen",null).show();
    }
    private void choosePrice(){
        new AlertDialog.Builder(this).setTitle("Preisfilter").setItems(new String[]{"Alle","Kostenlos","Kostenpflichtig"},(d,i)->{price=i==0?null:i==1?CampDirectory.Price.FREE:CampDirectory.Price.PAID;render();}).setNegativeButton("Abbrechen",null).show();
    }
    private void showMap(CampDirectory.Site site){
        String id=CampDirectory.mapFor(site,key->{
            MapRegions.Region r=MapRegions.byId(key);return r!=null&&OfflineMapFiles.associated(this,r)!=null;
        });
        if(id==null){
            new AlertDialog.Builder(this).setTitle("Keine passende Offline-Karte")
                    .setMessage("Bitte zuerst Schleswig-Holstein bzw. Deutschland komplett herunterladen und in Survival zuordnen. Es wird nichts automatisch heruntergeladen.")
                    .setPositiveButton("Offline-Karten öffnen",(d,w)->startActivity(new Intent(this,OfflineMapsActivity.class)))
                    .setNegativeButton("Abbrechen",null).show();return;
        }
        startActivity(new Intent(this,OfflineMapViewerActivity.class).putExtra("region",id).putExtra("campId",site.id()));
    }
    private void source(String url){
        // All URLs are fixed official sources in the curated catalogue.
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(RuntimeException e){toast("Kein Browser verfügbar");}
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
}
