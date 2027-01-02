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
    private static final String HOME="home", PLANT="plant", PACK="pack", EQUIPMENT="equipment", ABOUT="about", VIDEOS="videos", SETTINGS="settings", RECOGNITION="recognition", ATLAS="atlas", PROFILE="profile", GUIDE="guide", GUIDE_DETAIL="guide_detail", RECIPES="recipes", RECIPE_DETAIL="recipe_detail", RECIPE_EDIT="recipe_edit", COMPASS="compass", MAPS="maps", CAMPS="camps";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ExecutorService atlasWorker=Executors.newSingleThreadExecutor();
    private final ExecutorService articleWorker=Executors.newSingleThreadExecutor();
    private final ExecutorService imageWorker=Executors.newSingleThreadExecutor();
    private final android.util.LruCache<String,android.graphics.Bitmap> imageCache=new android.util.LruCache<>(12*1024*1024){
        @Override protected int sizeOf(String key,android.graphics.Bitmap value){return value.getAllocationByteCount();}
    };
    private long viewGeneration;
    private boolean redrawAfterStop;
    private PackingStore packing;
    private VideoStore videos;
    private PlantRecognitionSettings recognition;
    private PlantRecognitionMode resultMode=PlantRecognitionMode.OFFLINE_TEACHER;
    private PlantAtlas atlas=PlantAtlas.empty();
    private boolean atlasReady,atlasLoadFailed,atlasSearchBusy,atlasExpanded,atlasExpert;
    private String atlasHabitat="ALL";
    private long atlasGeneration;
    private java.util.concurrent.Future<?> atlasFuture,articleFuture;
    private OnlinePlantArticle.Request articleRequest;
    private PlantAtlas.SearchResult atlasResult;
    private int atlasOffset;
    private static final int ATLAS_PAGE_SIZE=10;
    private PlantArticleStore articleStore;
    private OnlinePlantArticle.Article article;
    private String articleStatus="";
    private boolean articleBusy;
    private long articleGeneration;
    private PlantEngine.Suggestion selectedPlant;
    private String profileBack=ATLAS, atlasQuery="";
    private File pendingConsentFile;
    private OutdoorGuide.Category guideCategory;
    private String guideQuery="",guideArticleId="";
    private boolean guideFavoritesOnly, guideFromRecipes;
    private RecipeStore recipes;
    private String recipeFilter,recipeId="",recipeEditId;
    private EditText recipeTitle,recipeIngredients,recipePreparation;
    private Spinner recipeCategorySelector;
    private List<String> recipeEditorCategories;
    private String draftTitle="",draftIngredients="",draftPreparation="",draftCategory=RecipeBook.UNCATEGORIZED;
    private boolean importingVideo=false;
    private String videoCategory=VideoCatalog.ROOT,videoImportCategory=VideoCatalog.ROOT;
    private PackingStore.Plan plan;
    private LinearLayout body;
    private String page=HOME, plantStatus="Ein einzelnes, gut fokussiertes Pflanzenfoto wählen oder aufnehmen.";
    private List<PlantEngine.Suggestion> plantResults=new ArrayList<>();
    private boolean busy=false;
    private File cameraFile;
    private Uri cameraUri;
    private PlantRecognitionMode photoModeAtSelection;
    private boolean photoDirectAtSelection;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        packing=new PackingStore(this);videos=new VideoStore(this);recipes=new RecipeStore(this);recognition=new PlantRecognitionSettings(this);articleStore=new PlantArticleStore(this);atlasExpert=getSharedPreferences("atlas-ui-v1",MODE_PRIVATE).getBoolean("expert",false);
        plan=packing.load(packing.selected());
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        if(state!=null){
            page=state.getString("page",HOME);if("player".equals(page))page=VIDEOS;if(PROFILE.equals(page))page=ATLAS;if("settings".equals(page))page=SETTINGS;
            videoCategory=state.getString("videoCategory",VideoCatalog.ROOT);
            videoImportCategory=state.getString("videoImportCategory",VideoCatalog.ROOT);
            guideCategory=OutdoorGuide.Category.fromKey(state.getString("guideCategory"));
            guideQuery=state.getString("guideQuery","");
            guideArticleId=state.getString("guideArticleId","");
            guideFavoritesOnly=state.getBoolean("guideFavoritesOnly",false);
            guideFromRecipes=state.getBoolean("guideFromRecipes",false);
            recipeFilter=state.getString("recipeFilter");
            if(recipeFilter!=null&&!recipes.book().hasFilter(recipeFilter))recipeFilter=null;
            recipeId=state.getString("recipeId","");recipeEditId=state.getString("recipeEditId");
            draftTitle=state.getString("recipeDraftTitle","");draftIngredients=state.getString("recipeDraftIngredients","");
            draftPreparation=state.getString("recipeDraftPreparation","");draftCategory=state.getString("recipeDraftCategory",RecipeBook.UNCATEGORIZED);
            if(RECIPE_DETAIL.equals(page)&&recipes.book().recipe(recipeId)==null)page=RECIPES;
            if(RECIPE_EDIT.equals(page)&&(!recipes.writable()||(recipeEditId!=null&&recipes.book().recipe(recipeEditId)==null)))page=RECIPES;
            if(GUIDE_DETAIL.equals(page)&&OutdoorGuide.find(guideArticleId)==null)page=GUIDE;
            String savedPhotoMode=state.getString("photoMode");
            if(savedPhotoMode!=null){photoModeAtSelection=PlantRecognitionMode.fromSaved(savedPhotoMode);photoDirectAtSelection=state.getBoolean("photoDirect",false);}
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
        atlasWorker.execute(()->{
            PlantAtlas loaded;
            try{loaded=new PlantAtlas(getApplicationContext());}
            catch(java.util.concurrent.CancellationException e){return;}
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                atlas=loaded;atlasReady=true;atlasLoadFailed=!loaded.available();
                if(ATLAS.equals(page)||PROFILE.equals(page)||(PLANT.equals(page)&&!busy&&!plantResults.isEmpty()))render();
            });
        });
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putString("page",page);
        out.putString("videoCategory",videoCategory);out.putString("videoImportCategory",videoImportCategory);
        if(guideCategory!=null)out.putString("guideCategory",guideCategory.name());
        out.putString("guideQuery",guideQuery);out.putString("guideArticleId",guideArticleId);
        out.putBoolean("guideFavoritesOnly",guideFavoritesOnly);out.putBoolean("guideFromRecipes",guideFromRecipes);
        out.putString("recipeFilter",recipeFilter);out.putString("recipeId",recipeId);out.putString("recipeEditId",recipeEditId);
        if(RECIPE_EDIT.equals(page)){captureRecipeDraft();out.putString("recipeDraftTitle",draftTitle);out.putString("recipeDraftIngredients",draftIngredients);out.putString("recipeDraftPreparation",draftPreparation);out.putString("recipeDraftCategory",draftCategory);}
        if(cameraFile!=null)out.putString("cameraFile",cameraFile.getAbsolutePath());
        if(photoModeAtSelection!=null){out.putString("photoMode",photoModeAtSelection.name());out.putBoolean("photoDirect",photoDirectAtSelection);}
    }
    @Override protected void onStop(){
        if(atlasSearchBusy){cancelAtlasSearch();redrawAfterStop=true;}
        if(articleBusy){cancelArticle();articleStatus="Abruf beendet.";redrawAfterStop=true;}
        super.onStop();
    }
    @Override protected void onResume(){
        super.onResume();if(redrawAfterStop){redrawAfterStop=false;render();}
    }
    @Override protected void onDestroy(){
        if(pendingConsentFile!=null){pendingConsentFile.delete();pendingConsentFile=null;}
        cancelAtlasSearch();cancelArticle();atlasWorker.shutdownNow();articleWorker.shutdownNow();imageWorker.shutdownNow();imageCache.evictAll();worker.shutdownNow();super.onDestroy();
    }
    @Override public void onBackPressed(){
        if(VIDEOS.equals(page)&&!VideoCatalog.ROOT.equals(videoCategory)){videoCategory=VideoCatalog.ROOT;render();return;}
        if(GUIDE_DETAIL.equals(page)){open(guideFromRecipes?RECIPES:GUIDE);return;}
        if(RECIPE_EDIT.equals(page)){leaveRecipeEditor(()->open(recipeEditId==null?RECIPES:RECIPE_DETAIL));return;}
        if(RECIPE_DETAIL.equals(page)){open(RECIPES);return;}
        if(RECIPES.equals(page)){if(recipeFilter!=null){recipeFilter=null;render();}else open(GUIDE);return;}
        if(PROFILE.equals(page)){open(profileBack);return;}
        if(RECOGNITION.equals(page)){open(SETTINGS);return;}
        if(!HOME.equals(page)){open(HOME);}else super.onBackPressed();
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
    private void open(String dest){
        if(COMPASS.equals(dest)||MAPS.equals(dest)||CAMPS.equals(dest)){
            if(RECIPE_EDIT.equals(page))open(HOME);
            startActivity(new Intent(this,COMPASS.equals(dest)?CompassActivity.class:CAMPS.equals(dest)?CampDirectoryActivity.class:OfflineMapsActivity.class));return;
        }
        if(ATLAS.equals(page)&&!ATLAS.equals(dest))cancelAtlasSearch();
        if(PROFILE.equals(page)&&!PROFILE.equals(dest))cancelArticle();
        if(VIDEOS.equals(dest)&&!VIDEOS.equals(page))videoCategory=VideoCatalog.ROOT;
        page=dest;render();
    }
    private void render(){
        viewGeneration++;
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
        TextView menu=button("☰",()->navigationMenu(),false);menu.setContentDescription("Hauptmenü öffnen");
        header.addView(menu,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout title=column();title.setPadding(dp(8),0,dp(8),0);
        title.addView(text("ROCKY SURVIVAL",21,SAND,true));title.addView(text("OUTDOOR  ·  TAG X",12,MUTED,true));
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        boolean onlinePage=((PLANT.equals(page)||RECOGNITION.equals(page))&&recognition.mode().isOnline())||(PROFILE.equals(page)&&articleBusy);
        TextView badge=text(onlinePage?"ONLINE":"OFFLINE",12,ORANGE,true);badge.setPadding(dp(8),dp(7),dp(8),dp(7));badge.setBackground(shape(PANEL,OLIVE,10));
        header.addView(badge);base.addView(header);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        body=column();body.setPadding(0,dp(6),0,dp(22));scroll.addView(body);base.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(base);
        base.requestApplyInsets();
        switch(page){
            case PLANT -> plants();
            case SETTINGS -> settingsHome();
            case RECOGNITION -> recognitionSettings();
            case ATLAS -> atlasPage();
            case PROFILE -> profilePage();
            case GUIDE -> guidePage();
            case GUIDE_DETAIL -> guideDetail();
            case RECIPES -> recipePage();
            case RECIPE_DETAIL -> recipeDetail();
            case RECIPE_EDIT -> recipeEditor();
            case PACK -> pack();
            case EQUIPMENT -> equipment();
            case ABOUT -> about();
            case VIDEOS -> ownVideos();
            default -> home();
        }
    }
    private void navigationMenu(){
        String[] labels={"Startseite","Pflanzenkamera","Pflanzenatlas","Packliste","Mein Equipment","Eigene Videos","Outdoor-Wissen","Kochbuch","Kompass","Offline-Karten","Zelt- & Trekkingplätze","Einstellungen","Über Rocky Survival"};
        String[] pages={HOME,PLANT,ATLAS,PACK,EQUIPMENT,VIDEOS,GUIDE,RECIPES,COMPASS,MAPS,CAMPS,SETTINGS,ABOUT};
        new AlertDialog.Builder(this).setTitle("Rocky Survival · Menü")
            .setItems(labels,(d,i)->{Runnable go=()->{if(RECIPES.equals(pages[i]))recipeFilter=null;open(pages[i]);};if(RECIPE_EDIT.equals(page))leaveRecipeEditor(go);else go.run();}).setNegativeButton("Schließen",null).show();
    }
    private void addAssetPhoto(LinearLayout parent,String asset,String description){
        android.widget.ImageView image=new android.widget.ImageView(this);
        image.setAdjustViewBounds(true);image.setMaxHeight(dp(420));
        image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setContentDescription(description);
        parent.addView(image,new LinearLayout.LayoutParams(-1,-2));space(parent,12);
        android.graphics.Bitmap cached=imageCache.get(asset);
        if(cached!=null){image.setImageBitmap(cached);return;}
        image.setMinimumHeight(dp(100));
        long token=viewGeneration;
        imageWorker.execute(()->{
            android.graphics.Bitmap bmp=null;
            try{
                android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();
                options.inJustDecodeBounds=true;
                try(java.io.InputStream in=getAssets().open(asset)){android.graphics.BitmapFactory.decodeStream(in,null,options);}
                if(options.outWidth<1||options.outHeight<1)throw new java.io.IOException("Photo unavailable");
                options.inJustDecodeBounds=false;options.inSampleSize=1;
                while(Math.max(options.outWidth,options.outHeight)/options.inSampleSize>1600)options.inSampleSize*=2;
                try(java.io.InputStream in=getAssets().open(asset)){bmp=android.graphics.BitmapFactory.decodeStream(in,null,options);}
                if(bmp!=null&&!Thread.currentThread().isInterrupted())imageCache.put(asset,bmp);
            }catch(Exception|OutOfMemoryError ignored){}
            android.graphics.Bitmap answer=bmp;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||token!=viewGeneration)return;
                image.setMinimumHeight(0);
                if(answer!=null)image.setImageBitmap(answer);
                else image.setContentDescription("Bild derzeit nicht verfügbar.");
            });
        });
    }
    private void home(){
        LinearLayout hero=body;
        addAssetPhoto(hero,"welcome.jpg","Waldcamp mit Zelt und Lagerfeuer, KI-generiertes Willkommensmotiv");
        hero.addView(text("Willkommen draußen.",28,SAND,true));space(hero,8);
        paragraph(hero,"Natur entdecken. Camping planen. Für den Ernstfall vorsorgen.",19,SAND);
        space(hero,8);paragraph(hero,"DEIN OFFLINE-OUTDOOR-BEGLEITER",14,ORANGE);space(hero,12);
    }
    private void settingsHome(){
        body.addView(text("Einstellungen",26,SAND,true));space(body,12);
        LinearLayout c=card(body);cardTitle(c,"Pflanzenerkennung","Erkennungsmodus, persönlicher API-Schlüssel und freiwillige Online-Fotoübertragung.");
        wideButton(c,"Pflanzenerkennung",()->open(RECOGNITION),true);
        wideButton(body,"Über Rocky Survival / Datenquellen",()->open(ABOUT),false);
    }
    private java.util.Set<String> guideFavorites(){
        return new java.util.HashSet<>(getSharedPreferences("outdoor-guide-v1",MODE_PRIVATE)
                .getStringSet("favorites",java.util.Collections.emptySet()));
    }
    private void toggleGuideFavorite(String id){
        if(OutdoorGuide.find(id)==null)return;
        java.util.Set<String> next=guideFavorites();
        if(!next.remove(id))next.add(id);
        getSharedPreferences("outdoor-guide-v1",MODE_PRIVATE).edit().putStringSet("favorites",next).apply();
        render();
    }
    private void openGuideEntry(String id){
        if(OutdoorGuide.find(id)==null)return;
        guideArticleId=id;guideFromRecipes=false;open(GUIDE_DETAIL);
    }
    private void guidePage(){
        body.addView(text("Outdoor-Wissen",26,SAND,true));space(body,8);
        paragraph(body,OutdoorGuide.all().size()+" Praxistipps & Rezepte · vollständig offline lesbar",16,ORANGE);space(body,8);
        wideButton(body,"Notruf 112 · Info",()->openGuideEntry("notruf"),true);
        wideButton(body,"Kochbuch · Rezepte & eigene Kategorien",()->{recipeFilter=null;open(RECIPES);},false);
        EditText query=input(guideQuery,false,120);query.setHint("z. B. Tarp, Wasser, Pfannenbrot");query.setSingleLine(true);
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);body.addView(query);
        Runnable submit=()->{
            guideQuery=query.getText().toString().trim();
            android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(query.getWindowToken(),0);
            render();
        };
        query.setOnEditorActionListener((v,id,event)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){submit.run();return true;}return false;});
        wideButton(body,"Suchen",submit,true);
        wideButton(body,guideFavoritesOnly?"★ Merkliste · EIN":"☆ Merkliste anzeigen",()->{
            guideFavoritesOnly=!guideFavoritesOnly;
            if(guideFavoritesOnly){guideCategory=null;guideQuery="";}
            render();
        },false);
        if(guideCategory!=null||!guideQuery.isEmpty()||guideFavoritesOnly){
            wideButton(body,"Alle Themen",()->{guideCategory=null;guideQuery="";guideFavoritesOnly=false;render();},false);
        }
        java.util.Set<String> favorites=guideFavorites();
        if(guideCategory==null&&guideQuery.isEmpty()&&!guideFavoritesOnly){
            for(OutdoorGuide.Category category:OutdoorGuide.Category.values()){
                int size=OutdoorGuide.search("",category,favorites,false).size();
                wideButton(body,category.label+" · "+size,()->{if(category==OutdoorGuide.Category.COOK){recipeFilter=null;open(RECIPES);}else{guideCategory=category;render();}},false);
            }
            wideButton(body,"Pflanzenatlas",()->open(ATLAS),false);
            paragraph(body,"Wissensstand: "+OutdoorGuide.REVIEW_DATE+". Eigenständige Kurztexte mit Quellen; örtliche Regeln, Wetterwarnungen und Herstelleranleitungen beachten.",14,MUTED);
            return;
        }
        List<OutdoorGuide.Entry> entries=OutdoorGuide.search(guideQuery,guideCategory,favorites,guideFavoritesOnly);
        String heading=guideFavoritesOnly?"Merkliste":guideCategory==null?"Suchergebnisse":guideCategory.label;
        body.addView(text(heading+" · "+entries.size(),20,SAND,true));space(body,8);
        if(entries.isEmpty()){
            paragraph(body,guideFavoritesOnly?"Noch keine passenden gemerkten Tipps.":"Keine passenden Tipps. Suche ändern oder alle Themen öffnen.",16,MUTED);
        }
        for(OutdoorGuide.Entry e:entries){
            LinearLayout c=card(body);
            cardTitle(c,(favorites.contains(e.id())?"★ ":"")+e.title(),e.preview());
            paragraph(c,e.category().label,14,ORANGE);space(c,6);
            wideButton(c,"Lesen",()->openGuideEntry(e.id()),false);
        }
    }
    private void guideDetail(){
        OutdoorGuide.Entry e=OutdoorGuide.find(guideArticleId);
        if(e==null){open(GUIDE);return;}
        body.addView(text(e.title(),26,SAND,true));space(body,6);
        paragraph(body,e.category().label+" · Offline",15,ORANGE);space(body,8);
        paragraph(body,e.preview(),17,SAND);space(body,10);
        wideButton(body,guideFromRecipes?"Zurück zum Kochbuch":"Zurück zu Outdoor-Wissen",()->open(guideFromRecipes?RECIPES:GUIDE),false);
        wideButton(body,guideFavorites().contains(e.id())?"★ Aus Merkliste entfernen":"☆ Merken",()->toggleGuideFavorite(e.id()),false);
        warning(body,e.caution());
        LinearLayout c=card(body);
        c.addView(text(e.category()==OutdoorGuide.Category.COOK?"Zutaten & Zubereitung":"Schritt für Schritt",21,SAND,true));space(c,7);
        int i=0;for(String step:e.steps()){
            boolean ingredients=e.category()==OutdoorGuide.Category.COOK&&i==0&&step.startsWith("Zutaten");
            if(ingredients){paragraph(c,step,17,SAND);space(c,10);c.addView(text("Zubereitung",19,SAND,true));i++;}
            else {paragraph(c,(e.category()==OutdoorGuide.Category.COOK?i++:++i)+". "+step,17,SAND);space(c,8);}
        }
        LinearLayout tip=card(body);cardTitle(tip,"Rockys Praxistipp",e.tip());
        LinearLayout sourceCard=card(body);cardTitle(sourceCard,"Quellen & Hinweise","Wissensstand "+OutdoorGuide.REVIEW_DATE+" · Eigene Kurztexte und Rezeptbeispiele. Links öffnen nur auf deinen Wunsch den Browser (online).");
        for(OutdoorGuide.Source s:e.sources())wideButton(sourceCard,s.title()+" (online)",()->externalSource(s.url()),false);
        if(e.category()==OutdoorGuide.Category.COOK)paragraph(body,"Portionsangaben sind Rezeptbeispiele, keine Bedarfs- oder Notrationsberechnung. Örtliche Feuerverbote und sichere Kochbedingungen beachten.",15,MUTED);
        wideButton(body,guideFromRecipes?"Zurück zum Kochbuch":"Zurück zu Outdoor-Wissen",()->open(guideFromRecipes?RECIPES:GUIDE),true);
    }
    private boolean saveRecipes(RecipeBook next){
        if(!recipes.save(next)){toast("Kochbuch konnte nicht sicher gespeichert werden.");return false;}
        return true;
    }
    private void recipePage(){
        RecipeBook book=recipes.book();
        body.addView(text("Kochbuch",26,SAND,true));space(body,8);
        paragraph(body,book.ids(RecipeBook.ALL).size()+" Rezepte · "+book.own().size()+" eigene · offline",16,ORANGE);space(body,8);
        if(!recipes.writable())warning(body,"Das eigene Kochbuch konnte nicht gelesen oder sicher gespeichert werden. Vorhandene Daten werden nicht überschrieben; Bearbeiten ist gesperrt.");
        if(recipes.writable())wideButton(body,"+ Neues Rezept erstellen",()->startRecipeEdit(null),true);
        if(recipeFilter==null){
            if(recipes.writable())wideButton(body,"+ Kategorie anlegen",()->editRecipeCategory(null),false);
            for(String filter:new String[]{RecipeBook.ALL,RecipeBook.OWN,RecipeBook.UNCATEGORIZED})
                wideButton(body,book.categoryName(filter)+" · "+book.ids(filter).size(),()->{recipeFilter=filter;render();},false);
            for(RecipeBook.Category category:book.categories()){
                LinearLayout c=card(body);cardTitle(c,"📁 "+category.name(),book.ids(category.id()).size()+" Rezepte");
                wideButton(c,"Öffnen",()->{recipeFilter=category.id();render();},false);
                if(recipes.writable())wideButton(c,"Kategorie verwalten",()->manageRecipeCategory(category.id()),false);
            }
            paragraph(body,"Mitgelieferte Rezepte sind eigene Portionsbeispiele mit Quellen. Eigene Rezepte sind persönliche, ungeprüfte Notizen.",15,MUTED);
            wideButton(body,"Zurück zu Outdoor-Wissen",()->open(GUIDE),false);return;
        }
        wideButton(body,"← Kategorien",()->{recipeFilter=null;render();},false);
        if(!book.hasFilter(recipeFilter)){recipeFilter=null;render();return;}
        List<String> ids=book.ids(recipeFilter);
        body.addView(text(book.categoryName(recipeFilter)+" · "+ids.size(),21,SAND,true));space(body,8);
        if(ids.isEmpty())paragraph(body,"Noch keine Rezepte hier. Du kannst Rezepte anlegen oder aus einer anderen Kategorie verschieben.",16,MUTED);
        for(String id:ids){
            RecipeBook.Recipe own=book.recipe(id);OutdoorGuide.Entry entry=OutdoorGuide.find(id);
            if(own==null&&entry==null)continue;
            LinearLayout c=card(body);
            cardTitle(c,own==null?entry.title():own.title(),(own==null?"Mitgeliefert · "+entry.preview():"Eigenes Rezept")+" · "+book.categoryName(book.categoryOf(id)));
            wideButton(c,"Rezept öffnen",()->{
                if(own==null){guideArticleId=id;guideFromRecipes=true;open(GUIDE_DETAIL);}
                else{recipeId=id;open(RECIPE_DETAIL);}
            },false);
            if(recipes.writable())wideButton(c,"Verschieben",()->moveRecipe(id),false);
        }
    }
    private void editRecipeCategory(String id){
        if(!recipes.writable())return;
        RecipeBook.Category old=recipes.book().category(id);
        LinearLayout form=dialogForm();EditText name=input(old==null?"":old.name(),false,RecipeBook.MAX_CATEGORY);labelled(form,"Kategoriename",name);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(old==null?"Kategorie anlegen":"Kategorie umbenennen").setView(form)
                .setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            try{
                RecipeBook current=recipes.book();
                if(saveRecipes(id==null?current.addCategory(name.getText().toString()):current.renameCategory(id,name.getText().toString()))){
                    dialog.dismiss();render();
                }
            }catch(IllegalArgumentException ex){name.setError(ex.getMessage());}
        }));dialog.show();
    }
    private void manageRecipeCategory(String id){
        RecipeBook.Category category=recipes.book().category(id);if(category==null)return;
        new AlertDialog.Builder(this).setTitle(category.name()).setItems(new String[]{"Umbenennen","Kategorie entfernen"},(d,i)->{
            if(i==0){editRecipeCategory(id);return;}
            new AlertDialog.Builder(this).setTitle("Kategorie entfernen?").setMessage("Alle enthaltenen Rezepte bleiben erhalten und landen unter „Ohne Kategorie“.")
                .setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(x,y)->{
                    if(saveRecipes(recipes.book().removeCategory(id))){if(id.equals(recipeFilter))recipeFilter=null;render();}
                }).show();
        }).setNegativeButton("Schließen",null).show();
    }
    private List<String> recipeTargets(){
        List<String> targets=new ArrayList<>();targets.add(RecipeBook.UNCATEGORIZED);
        for(RecipeBook.Category c:recipes.book().categories())targets.add(c.id());
        return targets;
    }
    private String[] recipeTargetNames(List<String> targets){
        String[] names=new String[targets.size()];for(int i=0;i<names.length;i++)names[i]=recipes.book().categoryName(targets.get(i));return names;
    }
    private void moveRecipe(String id){
        if(!recipes.writable())return;
        List<String> targets=recipeTargets();
        int selected=Math.max(0,targets.indexOf(recipes.book().categoryOf(id)));
        new AlertDialog.Builder(this).setTitle("Rezept verschieben").setSingleChoiceItems(recipeTargetNames(targets),selected,(d,i)->{
            if(saveRecipes(recipes.book().move(id,targets.get(i)))){d.dismiss();render();}
        }).setNegativeButton("Abbrechen",null).show();
    }
    private void recipeDetail(){
        RecipeBook.Recipe r=recipes.book().recipe(recipeId);if(r==null){open(RECIPES);return;}
        body.addView(text(r.title(),26,SAND,true));space(body,7);
        paragraph(body,"Eigenes Rezept · "+recipes.book().categoryName(recipes.book().categoryOf(r.id())),15,ORANGE);space(body,10);
        warning(body,"Persönliches, ungeprüftes Rezept. Nur sichere Lebensmittel und Trinkwasser verwenden; Kocher nur im Freien nach Herstellerangabe. Keine Verzehrentscheidung anhand einer Pflanzenfoto-App.");
        LinearLayout ingredients=card(body);cardTitle(ingredients,"Zutaten",r.ingredients());
        LinearLayout preparation=card(body);cardTitle(preparation,"Zubereitung",r.preparation());
        if(recipes.writable()){
            wideButton(body,"Bearbeiten",()->startRecipeEdit(r.id()),true);
            wideButton(body,"Verschieben",()->moveRecipe(r.id()),false);
            wideButton(body,"Rezept löschen",()->new AlertDialog.Builder(this).setTitle("Eigenes Rezept löschen?").setMessage(r.title()+" wird aus dem lokalen Kochbuch entfernt.")
                .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,i)->{if(saveRecipes(recipes.book().deleteOwn(r.id())))open(RECIPES);}).show(),false);
        }
        wideButton(body,"Zurück zum Kochbuch",()->open(RECIPES),false);
    }
    private void startRecipeEdit(String id){
        if(!recipes.writable())return;
        RecipeBook.Recipe old=recipes.book().recipe(id);
        if(id!=null&&old==null)return;
        if(id==null&&recipes.book().own().size()>=RecipeBook.MAX_RECIPES){toast("Maximale Anzahl eigener Rezepte erreicht.");return;}
        recipeEditId=id;
        draftTitle=old==null?"":old.title();draftIngredients=old==null?"":old.ingredients();draftPreparation=old==null?"":old.preparation();
        draftCategory=old!=null?recipes.book().categoryOf(id):recipes.book().category(recipeFilter)!=null?recipeFilter:RecipeBook.UNCATEGORIZED;
        open(RECIPE_EDIT);
    }
    private EditText recipeMultiline(String value,String hint){
        EditText field=input(value,false,RecipeBook.MAX_TEXT);
        field.setSingleLine(false);
        field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setGravity(Gravity.TOP|Gravity.START);field.setMinLines(4);field.setHint(hint);return field;
    }
    private void captureRecipeDraft(){
        if(recipeTitle==null||recipeIngredients==null||recipePreparation==null||recipeCategorySelector==null)return;
        draftTitle=recipeTitle.getText().toString();draftIngredients=recipeIngredients.getText().toString();draftPreparation=recipePreparation.getText().toString();
        int index=recipeCategorySelector.getSelectedItemPosition();
        if(index>=0&&index<recipeEditorCategories.size())draftCategory=recipeEditorCategories.get(index);
    }
    private void leaveRecipeEditor(Runnable leave){
        new AlertDialog.Builder(this).setTitle("Rezeptbearbeitung verlassen?").setMessage("Nicht gespeicherte Änderungen gehen verloren.")
            .setNegativeButton("Weiter bearbeiten",null).setPositiveButton("Verlassen",(d,i)->{clearRecipeDraft();leave.run();}).show();
    }
    private void clearRecipeDraft(){
        recipeTitle=null;recipeIngredients=null;recipePreparation=null;recipeCategorySelector=null;recipeEditorCategories=null;
        draftTitle="";draftIngredients="";draftPreparation="";draftCategory=RecipeBook.UNCATEGORIZED;
    }
    private void recipeEditor(){
        if(!recipes.writable()){open(RECIPES);return;}
        body.addView(text(recipeEditId==null?"Neues Rezept":"Rezept bearbeiten",26,SAND,true));space(body,10);
        recipeTitle=input(draftTitle,false,RecipeBook.MAX_TITLE);recipeTitle.setHint("z. B. Pfannenbrot");
        recipeIngredients=recipeMultiline(draftIngredients,"Mengen und Zutaten, je eine pro Zeile");
        recipePreparation=recipeMultiline(draftPreparation,"Schritt für Schritt");
        recipeEditorCategories=recipeTargets();
        recipeCategorySelector=selector(recipeTargetNames(recipeEditorCategories),Math.max(0,recipeEditorCategories.indexOf(draftCategory)));
        labelled(body,"Rezeptname",recipeTitle);labelled(body,"Zutaten",recipeIngredients);labelled(body,"Zubereitung",recipePreparation);labelled(body,"Kategorie",recipeCategorySelector);
        wideButton(body,"Speichern",()->{
            captureRecipeDraft();
            if(draftTitle.trim().isEmpty()){recipeTitle.setError("Rezeptname eingeben");return;}
            if(draftIngredients.trim().isEmpty()){recipeIngredients.setError("Zutaten eingeben");return;}
            if(draftPreparation.trim().isEmpty()){recipePreparation.setError("Zubereitung eingeben");return;}
            try{
                if(saveRecipes(recipes.book().saveRecipe(recipeEditId,draftTitle,draftIngredients,draftPreparation,draftCategory))){
                    android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
                    if(keyboard!=null)keyboard.hideSoftInputFromWindow(recipeTitle.getWindowToken(),0);
                    clearRecipeDraft();toast("Rezept gespeichert");
                    open(recipeEditId==null?RECIPES:RECIPE_DETAIL);
                }
            }catch(IllegalArgumentException ex){toast(ex.getMessage());}
        },true);
        wideButton(body,"Abbrechen",()->leaveRecipeEditor(()->open(recipeEditId==null?RECIPES:RECIPE_DETAIL)),false);
    }
    private static String habitatLabel(String habitat){
        return switch(habitat){case "WALD"->"Wald";case "WIESE"->"Wiese und Weg";case "GEHOELZ"->"Sträucher und Gehölze";case "GIFTIG"->"Giftpflanzen";case "KULTUR"->"Kulturpflanzen";default->"Alle";};
    }
    private void atlasPage(){
        body.addView(text("Pflanzenatlas",26,SAND,true));space(body,8);
        if(!atlasReady){paragraph(body,"Lokales Lexikon wird einmalig vorbereitet … Das Menü bleibt nutzbar.",16,MUTED);return;}
        if(atlasLoadFailed){warning(body,"Die lokalen Lexikondaten konnten nicht vollständig geladen werden.");return;}
        paragraph(body,"Deutschland · Lerne typische Pflanzen kennen. Die zehn Startprofile können nach Lebensraum gefiltert werden. Die vollständige Namensliste bleibt durchsuchbar.",16,MUTED);
        space(body,10);
        wideButton(body,atlasExpert?"Ansicht: Fachdetails":"Ansicht: Alltag Deutschland",()->{
            atlasExpert=!atlasExpert;atlasExpanded=false;atlasOffset=0;
            getSharedPreferences("atlas-ui-v1",MODE_PRIVATE).edit().putBoolean("expert",atlasExpert).apply();render();
        },false);
        EditText query=input(atlasQuery,false,120);query.setHint("z. B. Löwenzahn oder Brombeere");query.setSingleLine(true);query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);body.addView(query);
        Runnable submit=()->{
            String value=query.getText().toString();
            android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(query.getWindowToken(),0);
            startAtlasSearch(value);
        };
        query.setOnEditorActionListener((v,id,event)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){submit.run();return true;}return false;});
        wideButton(body,"Suchen",submit,true);
        if(!atlasQuery.isEmpty())wideButton(body,"Zurück zu Alltags-Steckbriefen",()->startAtlasSearch(""),false);
        if(atlasSearchBusy){
            paragraph(body,"Lokale Namenssuche läuft …",16,ORANGE);
            wideButton(body,"Suche abbrechen",()->{cancelAtlasSearch();render();},false);
            return;
        }
        if(atlasQuery.isEmpty()){
            wideButton(body,"Bereich: "+habitatLabel(atlasHabitat),()->{
                String[] labels={"Alle","Wald","Wiese und Weg","Sträucher und Gehölze","Giftpflanzen","Kulturpflanzen"};
                String[] values={"ALL","WALD","WIESE","GEHOELZ","GIFTIG","KULTUR"};
                new AlertDialog.Builder(this).setTitle("Alltags-Steckbriefe filtern").setItems(labels,(d,i)->{atlasHabitat=values[i];render();}).setNegativeButton("Abbrechen",null).show();
            },false);
            paragraph(body,"Ausgewählte Startprofile · keine vollständige Liste aller dort vorkommenden Arten.",14,MUTED);
            for(PlantAtlas.Name n:atlas.starterProfiles(atlasHabitat))atlasCard(n,false);
            return;
        }
        if(atlasResult==null){paragraph(body,"Suche wurde beendet. Tippe auf Suchen, um erneut zu starten.",16,MUTED);return;}
        List<PlantAtlas.Name> entries=atlasResult.entries();int total=entries.size();
        if(total==0){paragraph(body,"Keine passenden lokalen Namen gefunden.",16,MUTED);return;}
        boolean details=atlasExpert||atlasExpanded;
        int simple=atlasResult.simpleCount();
        int from=details?Math.max(0,Math.min(atlasOffset,((total-1)/ATLAS_PAGE_SIZE)*ATLAS_PAGE_SIZE)):0;
        int to=details?Math.min(from+ATLAS_PAGE_SIZE,total):simple;
        if(!details&&atlasResult.everydayCount()>0)paragraph(body,"Alltags-Treffer · typischer Lexikon-Einstieg, keine Artbestätigung.",16,ORANGE);
        else paragraph(body,"Treffer "+(from+1)+"–"+to+" von "+total+".",15,MUTED);
        for(int i=from;i<to;i++)atlasCard(entries.get(i),i<atlasResult.everydayCount());
        if(!details&&total>simple)wideButton(body,"Weitere botanische Treffer ("+(total-simple)+")",()->{atlasExpanded=true;atlasOffset=0;render();},false);
        if(details){
            if(to<total)wideButton(body,"Nächste "+Math.min(ATLAS_PAGE_SIZE,total-to)+" Treffer",()->{atlasOffset=to;render();},true);
            if(from>0)wideButton(body,"Vorherige Treffer",()->{atlasOffset=Math.max(0,from-ATLAS_PAGE_SIZE);render();},false);
            if(!atlasExpert&&atlasExpanded)wideButton(body,"Nur Alltags-Treffer anzeigen",()->{atlasExpanded=false;atlasOffset=0;render();},false);
        }
    }
    private void atlasCard(PlantAtlas.Name n,boolean everyday){
        LinearLayout c=card(body);c.addView(text(n.german(),20,SAND,true));paragraph(c,n.scientific(),14,MUTED);
        org.json.JSONObject detail=atlas.profile(n.scientific());
        if(detail!=null){
            if(detail.optBoolean("group"))paragraph(c,"Artengruppe · umfasst zahlreiche ähnliche Kleinarten",14,MUTED);
            String food=detail.optString("foodStatus","UNKNOWN");
            if(food.equals("TOXIC"))paragraph(c,"Artinfo: GIFTIG · nicht verzehren",15,RED);
            else paragraph(c,switch(food){case "PARTS"->"Artinfo: essbare Pflanzenteile beschrieben";case "PREPARATION"->"Artinfo: geeignete Verarbeitung nötig";default->"Artinfo: keine geprüfte Essbarkeitsangabe";},14,MUTED);
        }
        wideButton(c,detail!=null?"Steckbrief ansehen":articleStore.read(n.scientific())!=null?"Offline-Infos ansehen":"Pflanzeninfos ansehen",()->showProfile(new PlantEngine.Suggestion(n.scientific(),"","",0,n.german()),ATLAS),everyday);
    }
    private void cancelAtlasSearch(){
        atlasGeneration++;atlasSearchBusy=false;
        if(atlasFuture!=null){atlasFuture.cancel(true);atlasFuture=null;}
    }
    private void startAtlasSearch(String query){
        cancelAtlasSearch();atlasQuery=PlantAtlas.normalize(query);
        atlasResult=null;atlasExpanded=false;atlasOffset=0;
        if(atlasQuery.isEmpty()){render();return;}
        if(!atlasReady||atlasLoadFailed){render();return;}
        long token=atlasGeneration;String selected=atlasQuery;PlantAtlas snapshot=atlas;
        atlasSearchBusy=true;render();
        atlasFuture=atlasWorker.submit(()->{
            PlantAtlas.SearchResult result;
            try{result=snapshot.search(selected);}
            catch(java.util.concurrent.CancellationException e){return;}
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||!ATLAS.equals(page)||token!=atlasGeneration)return;
                atlasSearchBusy=false;atlasFuture=null;atlasResult=result;render();
            });
        });
    }
    private void showProfile(PlantEngine.Suggestion s,String back){
        cancelArticle();selectedPlant=s;profileBack=back;articleStatus="";article=articleStore.read(s.species());open(PROFILE);
    }
    private void externalSource(String url){
        try{
            Uri u=Uri.parse(url);
            if(!"https".equals(u.getScheme())||u.getHost()==null)return;
            startActivity(new Intent(Intent.ACTION_VIEW,u));
        }catch(Exception e){toast("Kein Browser verfügbar.");}
    }
    private void profilePage(){
        if(selectedPlant==null){open(ATLAS);return;}
        PlantEngine.Suggestion s=selectedPlant;
        String de=atlas.preferredName(s.species(),s.commonName());
        body.addView(text(de.trim().isEmpty()?s.species():de,27,SAND,true));
        if(!de.trim().isEmpty())paragraph(body,s.species(),15,MUTED);
        space(body,8);
        warning(body,"Nachschlagewerk – nicht der Beweis, dass dein Foto diese Art zeigt. Unbekannte Pflanzen nicht essen oder als Heilmittel verwenden.");
        org.json.JSONObject detail=atlas.profile(s.species());
        if(detail!=null&&detail.optBoolean("group"))paragraph(body,"Artengruppe – fasst viele ähnliche Kleinarten zusammen; keine genaue Bestimmung.",16,ORANGE);
        String food=detail==null?"UNKNOWN":detail.optString("foodStatus","UNKNOWN");
        if("TOXIC".equals(food))warning(body,"Artinfo: GIFTIG. Nicht verzehren.");
        else{
            LinearLayout status=card(body);
            status.addView(text("Essbarkeit · Artinformation",19,SAND,true));space(status,5);
            paragraph(status,switch(food){
                case "PARTS" -> "Essbare Pflanzenteile sind für diese Art bzw. Gruppe dokumentiert. Welche Teile geeignet sind, steht unter Nutzung und Vorsicht. Nur sicher bestimmte Pflanzen verwenden.";
                case "PREPARATION" -> "Nur mit geeigneter Verarbeitung. Rohe Teile können schädlich sein; siehe Nutzung und Vorsicht.";
                default -> "Unbekannt: keine geprüfte Angabe verfügbar. Nicht als essbar einstufen.";
            },15,MUTED);
        }
        if(detail!=null){
            if(!detail.optString("image").isEmpty()){
                addAssetPhoto(body,"atlas/"+detail.optString("image"),"Referenzbild: "+de);
                paragraph(body,"Referenzfoto: "+detail.optString("credit"),13,MUTED);
                wideButton(body,"Bildquelle / Lizenz (online)",()->externalSource(detail.optString("imageUrl")),false);
            }
            paragraph(body,"Gattung: "+detail.optString("genus")+" · Familie: "+detail.optString("family"),15,MUTED);
            for(String[] field:new String[][]{{"Erkennungsmerkmale","traits"},{"Standort und Jahreszeit","habitat"},{"Ähnliche Arten","compare"},{"Nutzung und Vorsicht","use"}}){
                LinearLayout panel=card(body);panel.addView(text(field[0],19,SAND,true));space(panel,6);
                if(field[1].equals("use")&&detail.optString("use").startsWith("GIFTIG"))warning(panel,detail.optString("use"));
                else paragraph(panel,detail.optString(field[1]),16,MUTED);
            }
            org.json.JSONArray sources=detail.optJSONArray("sources");
            if(sources!=null)for(int i=0;i<sources.length();i++){
                final String url=sources.optString(i);
                wideButton(body,"Fachquelle "+(i+1)+" öffnen (online)",()->externalSource(url),false);
            }
        }else{
            if(!s.genus().trim().isEmpty()||!s.family().trim().isEmpty())paragraph(body,"Gattung: "+s.genus()+" · Familie: "+s.family(),15,MUTED);
            paragraph(body,"Für diese Art ist noch kein ausführlicher fachlich zusammengestellter Steckbrief vorhanden.",16,MUTED);
            if("Digitalis".equals(s.genus()))warning(body,"Fingerhut-Vorschlag: nicht verzehren. Der Rote Fingerhut ist giftig (BfR).");
        }
        articlePanel(s.species());
        PlantAtlas.Name n=atlas.lookup(s.species());
        if(n!=null){
            LinearLayout panel=card(body);cardTitle(panel,"Deutsche Namensdaten",atlas.sourceLabel(s.species(),s.commonName()));
            paragraph(panel,"Bezeichnung in der Liste: "+n.german(),16,MUTED);
            String red=PlantAtlas.redListLabel(n.redList());
            if(!red.trim().isEmpty())paragraph(panel,"Rote Liste Deutschland, Stand 2018: "+red+". Historische Gefährdungseinstufung, kein Nachweis eines aktuellen gesetzlichen Schutzstatus.",15,MUTED);
            wideButton(panel,"Namensquelle / Lizenz (online)",()->externalSource(n.source().equals("DE2018")?"https://doi.org/10.15468/dntyqe":"https://doi.org/10.48580/d45hp"),false);
        }
        String flora=OnlinePlantArticle.floraWeb(s.species());
        if(!flora.isEmpty())wideButton(body,"FloraWeb · diese Art (online)",()->externalSource(flora),false);
        if(OnlinePlantArticle.taxon(s.species()).length()>0)wideButton(body,"Wikipedia · gezielte deutsche Suche (online)",()->externalSource("https://de.wikipedia.org/w/index.php?search="+OnlinePlantArticle.encode(OnlinePlantArticle.taxon(s.species()))),false);
        wideButton(body,"Kew · gezielte Artensuche (online)",()->externalSource(OnlinePlantArticle.externalSearch(s.species())),false);
        wideButton(body,"Zurück",()->open(profileBack),true);
    }
    private void articlePanel(String scientific){
        LinearLayout panel=card(body);
        cardTitle(panel,"Deutsches Pflanzenlexikon","Wikipedia-Einleitung als Nachschlageinformation; keine fachlich bestätigte Artbestimmung oder Verzehrfreigabe.");
        if(article!=null&&article.scientific().equals(PlantAtlas.normalize(scientific))){
            OnlinePlantArticle.Article cached=articleStore.read(scientific);
            boolean saved=cached!=null&&cached.revision()==article.revision();
            panel.addView(text(article.title(),21,SAND,true));space(panel,6);
            paragraph(panel,article.text(),16,SAND);space(panel,8);
            paragraph(panel,(saved?"Offline-Kopie vorhanden. ":"")+"Quelle: deutschsprachige Wikipedia, Autorinnen und Autoren des Artikels, Auszug (ggf. gekürzt). CC BY-SA 4.0.",13,MUTED);
            wideButton(panel,"Vollständiger Artikel / Autoren (online)",()->externalSource(article.source()),false);
            wideButton(panel,"Textlizenz CC BY-SA 4.0 (online)",()->externalSource("https://creativecommons.org/licenses/by-sa/4.0/"),false);
            if(!saved)wideButton(panel,cached==null?"Für offline speichern":"Offline-Kopie aktualisieren",()->{
                if(articleStore.save(article)){articleStatus="Offline-Kopie gespeichert.";}else articleStatus="Offline-Speicherung nicht möglich (max. 512 Einträge).";
                render();
            },true);
            else wideButton(panel,"Offline-Kopie entfernen",()->new AlertDialog.Builder(this).setTitle("Gespeicherten Lexikontext entfernen?")
                .setMessage("Nur deine lokale Lexikon-Kopie wird entfernt. Der Pflanzenname und der öffentliche Artikel bleiben erhalten.")
                .setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(d,w)->{
                    if(articleStore.remove(scientific)){article=null;articleStatus="Offline-Kopie entfernt.";render();}
                    else toast("Kopie konnte nicht entfernt werden.");
                }).show(),false);
        }
        if(!articleStatus.isEmpty())paragraph(panel,articleStatus,15,ORANGE);
        if(articleBusy)wideButton(panel,"Online-Abruf abbrechen",()->{cancelArticle();articleStatus="Abruf abgebrochen.";render();},false);
        paragraph(panel,"Online-Anfrage überträgt nur den wissenschaftlichen Artnamen an Wikipedia (neben üblichen Verbindungsdaten), kein Foto, keine Position, keinen Pl@ntNet-Schlüssel.",14,MUTED);
        if(OnlinePlantArticle.taxon(scientific).isEmpty())paragraph(panel,"Für diesen uneindeutigen Taxonnamen ist kein sicherer automatischer Namensabgleich möglich.",14,MUTED);
        else wideButton(panel,articleBusy?"Deutsche Infos werden geladen …":article==null?"Deutsche Online-Infos laden":"Online-Infos aktualisieren",()->{if(!articleBusy)loadArticle(scientific);},article==null);
    }
    private void loadArticle(String scientific){
        if(!PROFILE.equals(page)||selectedPlant==null||!selectedPlant.species().equals(scientific)||articleBusy)return;
        cancelArticle();long token=++articleGeneration;articleBusy=true;articleStatus="Deutsche Beschreibung wird abgerufen …";render();
        OnlinePlantArticle.Request request=new OnlinePlantArticle.Request();articleRequest=request;
        articleFuture=articleWorker.submit(()->{
            OnlinePlantArticle.Article answer=null;String status;
            try{
                answer=OnlinePlantArticle.fetch(scientific,request);
                status=answer==null?"Kein eindeutig passender deutschsprachiger Artikel gefunden. Fachquelle oder gezielte Artensuche verwenden.":"Online-Auszug geladen. Bei Bedarf offline speichern.";
            }catch(Exception e){status="Online-Infos derzeit nicht erreichbar. Vorhandene Offline-Daten bleiben erhalten.";}
            OnlinePlantArticle.Article result=answer;String info=status;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||token!=articleGeneration)return;
                articleBusy=false;articleFuture=null;articleRequest=null;articleStatus=info;if(result!=null)article=result;
                if(PROFILE.equals(page)&&selectedPlant!=null&&selectedPlant.species().equals(scientific))render();
            });
        });
    }
    private void cancelArticle(){
        articleGeneration++;articleBusy=false;
        if(articleRequest!=null){articleRequest.cancel();articleRequest=null;}
        if(articleFuture!=null){articleFuture.cancel(true);articleFuture=null;}
    }
    private void about(){
        body.addView(text("Über Rocky Survival",26,SAND,true));space(body,12);
        paragraph(body,"Entwicklungsstand: Lokale Pflanzenvorschläge, freiwillige Online-Erkennung, ein erster Pflanzenatlas, individuelle Packlisten und eigene Videos sowie ein Offline-Outdoor-Ratgeber mit 19 Tipps und Rezepten. Weitere Module sind in Vorbereitung.",17,SAND);
        space(body,12);
        paragraph(body,"Pl@ntNet ViT-B (PlantCLEF 2024), Apache-2.0; 7.806 Klassen, vollständig lokal. Deutscher Feldvergleich mit kleiner Stichprobe, keine allgemeine Genauigkeitsgarantie. MobileNet ist nicht mehr enthalten.",16,MUTED);
        space(body,8);paragraph(body,"ONNX Runtime für Android, Microsoft / MIT License.",16,MUTED);
        paragraph(body,"Videoplayer: AndroidX Media3 1.9.1 (Apache-2.0), wie im Rocky Media Center; lokale Dateien, keine Streaming-Funktion.",15,MUTED);
        wideButton(body,"Media3 Lizenz",()->showAssetText("player/LICENSE","AndroidX Media3 · Apache-2.0"),false);
        wideButton(body,"ONNX Runtime Lizenz",()->showAssetText("plantnet_teacher/ort-LICENSE","ONNX Runtime · MIT"),false);
        wideButton(body,"Pflanzenatlas · Quellen und Bildlizenzen",()->showAssetText("atlas/SOURCES.txt","Pflanzenatlas · Quellen"),false);
        wideButton(body,"ViT-B Quelle",()->showAssetText("plantnet_teacher/SOURCE-NOTICE.txt","Pl@ntNet ViT-B · Quelle"),false);
        wideButton(body,"ViT-B Apache-2.0 Lizenz",()->showAssetText("plantnet_teacher/LICENSE","Pl@ntNet ViT-B · Apache-2.0"),false);
        warning(body,"Keine Verzehrfreigabe. Die Artvorschläge sind nicht sicher und ersetzen keine fachliche Bestimmung. Unbekannte oder nicht trainierte Arten können falsch zugeordnet werden.");
        paragraph(body,"Fotos: Offline-Modell verarbeitet lokal. Nur im ausdrücklich gewählten Online-Modus wird ein ausgewähltes Foto über HTTPS an Pl@ntNet übertragen: standardmäßig nach Einzelbestätigung, optional nach vorheriger dauerhafter Einwilligung direkt. Keine Standort-/EXIF-Daten. Lexikon-Online-Infos senden nur den wissenschaftlichen Namen an Wikipedia; gespeicherte Auszüge bleiben lokal. Persönlicher API-Key im Android-Keystore geschützt. Packlisten, Bestand und Videokopien bleiben lokal; Deinstallation löscht App-Daten. Originale bleiben unverändert.",16,MUTED);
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
        boolean direct=chosen.directPhotoUpload(recognition.directUpload(),recognition.hasKey());
        paragraph(body,chosen.label,16,ORANGE);
        paragraph(body,chosen.isOnline()?(direct?"Ausgewähltes Foto wird direkt an Pl@ntNet gesendet.":"Einzelbestätigung vor Online-Versand."):"Erkennung ausschließlich auf dem Gerät.",15,MUTED);
        paragraph(body,"Fotografiere möglichst eine einzelne Pflanze mit Blüte und Blatt.",15,MUTED);
        space(body,12);
        wideButton(body,busy?"Auswertung läuft …":direct?"Kamera · online bestimmen":"Kamera",()->{if(!busy)capture();},true);
        wideButton(body,direct?"Galerie · online bestimmen":"Galerie",()->{if(!busy)pick();},false);
        paragraph(body,plantStatus,16,ORANGE);
        space(body,12);
        if(!plantResults.isEmpty()){
            paragraph(body,"Quelle: "+resultMode.label+" · "+plantResults.size()+" mögliche Arten, keine sichere Bestimmung",15,MUTED);space(body,8);
            double first=plantResults.get(0).score(),second=plantResults.size()>1?plantResults.get(1).score():0;
            if(PlantRecognitionMode.unclear(first,second))warning(body,"Keine eindeutige Artzuordnung. Die Vorschläge haben einen niedrigen oder sehr ähnlichen Modellwert. Weitere Merkmale fachlich vergleichen.");
            int i=0;
            for(PlantEngine.Suggestion s:plantResults){
                LinearLayout c=card(body);String de=atlas.preferredName(s.species(),s.commonName());
                c.addView(text((++i)+". "+(de.trim().isEmpty()?s.species():de),21,SAND,true));space(c,4);
                if(!de.trim().isEmpty())paragraph(c,s.species(),14,MUTED);
                paragraph(c,"Gattung: "+s.genus()+"  ·  Familie: "+s.family(),15,MUTED);
                space(c,5);paragraph(c,String.format(Locale.GERMAN,resultMode.isOnline()?"Anbieterwert %.1f %%":"Modellwert %.1f %%",100*s.score()),16,ORANGE);
                paragraph(c,"Unbestätigt  ·  keine Essbarkeitsaussage",14,RED);
                wideButton(c,"Steckbrief ansehen",()->showProfile(s,PLANT),false);
            }
        }
    }
    private void rememberPhotoSelection(){
        photoModeAtSelection=recognition.mode();
        photoDirectAtSelection=photoModeAtSelection.directPhotoUpload(recognition.directUpload(),recognition.hasKey());
    }
    private void pick(){
        rememberPhotoSelection();
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("image/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(intent,PICK_PHOTO);}catch(android.content.ActivityNotFoundException ex){photoModeAtSelection=null;photoDirectAtSelection=false;toast("Kein Dateiauswahldienst vorhanden.");}
    }
    private void capture(){
        rememberPhotoSelection();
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
        cameraFile=null;cameraUri=null;photoModeAtSelection=null;photoDirectAtSelection=false;
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PICK_PHOTO){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null)identify(data.getData(),null);
            else {photoModeAtSelection=null;photoDirectAtSelection=false;}
        }
        if(request==PICK_VIDEO){
            String target=videoImportCategory;videoImportCategory=VideoCatalog.ROOT;
            if(result==RESULT_OK&&data!=null&&data.getData()!=null)nameVideo(data.getData(),target);
        }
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
        paragraph(body,"Wähle die Erkennungsquelle. Offline ist Standard und braucht keinen Schlüssel. Online-Anfragen sind freiwillig; keine Übertragung durch bloßen Moduswechsel.",16,MUTED);space(body,10);
        for(PlantRecognitionMode mode:PlantRecognitionMode.values()){
            LinearLayout c=card(body);
            boolean selected=recognition.mode()==mode;
            c.addView(text((selected?"✓  ":"")+mode.label,19,SAND,true));
            if(mode==PlantRecognitionMode.OFFLINE_TEACHER)paragraph(c,"7.806 Modellklassen · ViT-B · kein Internet nötig. Bevorzugte Offline-Auswahl, kein geprüftes Deutschland-Spezialmodell.",15,MUTED);
            else if(mode.regionalRecommendation)paragraph(c,"🇩🇪 Regionale Online-Auswahl für deutsche Wildpflanzen · Pl@ntNet Mitteleuropa. Empfehlung zur Region, keine Garantie der Artgenauigkeit.",15,ORANGE);
            else paragraph(c,"Weltweite Online-Auswahl, z. B. für nicht heimische Pflanzen.",15,MUTED);
            wideButton(c,selected?"Ausgewählt":"Auswählen",()->selectRecognitionMode(mode),selected);
        }
        LinearLayout keyCard=card(body);cardTitle(keyCard,"Pl@ntNet API","Persönlicher Schlüssel, lokal verschlüsselt gespeichert und bei gewählter Online-Auswertung verwendet.");
        paragraph(keyCard,recognition.hasKey()?"Schlüssel hinterlegt (nicht angezeigt)":"Kein API-Schlüssel hinterlegt",16,recognition.hasKey()?ORANGE:MUTED);
        space(keyCard,8);wideButton(keyCard,recognition.hasKey()?"Schlüssel ersetzen":"API-Schlüssel eingeben",()->editApiKey(),false);
        if(recognition.hasKey())wideButton(keyCard,"Schlüssel löschen / zurück zu Offline",()->deleteApiKey(),false);
        paragraph(keyCard,"Kostenloser Tarif laut Anbieter: bis 500 Bestimmungen pro Tag. Kein Schlüssel in Repo oder Chat nötig. Eigenes Konto unter my.plantnet.org; keine automatische Buchung.",14,MUTED);
        paragraph(keyCard,"Datenschutz/Anbieterbedingungen: my.plantnet.org/terms_of_use",14,MUTED);
        LinearLayout directCard=card(body);
        cardTitle(directCard,"Online-Fotos direkt senden","Optional. Nur bei gewähltem Online-Modus; niemals bei Offline. Kamera/Galerie senden nach Auswahl direkt an Pl@ntNet. Jeder Versand verbraucht Kontingent.");
        wideButton(directCard,recognition.directUpload()?"Direkt senden: EIN · ausschalten":"Direkt senden: AUS · aktivieren",()->editDirectUpload(),recognition.directUpload());
        space(body,10);paragraph(body,"Deutschland-Vergleich weiterer lokaler Modelle in Prüfung. Eine Offline-Empfehlung folgt erst aus nachvollziehbaren Vergleichsergebnissen.",15,MUTED);
        space(body,10);wideButton(body,"Zur Pflanzenkamera",()->open(PLANT),true);
    }
    private void selectRecognitionMode(PlantRecognitionMode mode){
        if(busy){toast("Bitte laufende Auswertung beenden.");return;}
        if(mode.isOnline()&&!recognition.hasKey()){toast("Bitte persönlichen API-Schlüssel hinterlegen.");return;}
        if(!recognition.select(mode)){toast("Modus konnte nicht gespeichert werden.");return;}
        plantResults.clear();plantStatus="Ein Pflanzenfoto wählen oder aufnehmen.";render();
    }
    private void editDirectUpload(){
        if(busy){toast("Bitte laufende Auswertung beenden.");return;}
        if(recognition.directUpload()){
            if(!recognition.setDirectUpload(false))toast("Einstellung konnte nicht gespeichert werden.");
            render();return;
        }
        if(!recognition.hasKey()){toast("Bitte persönlichen API-Schlüssel hinterlegen.");return;}
        new AlertDialog.Builder(this).setTitle("Online-Fotos ohne erneute Rückfrage?")
            .setMessage("Wenn du einen Online-Modus auswählst, wird jedes bewusst aufgenommene oder aus der Galerie gewählte Foto sofort als neu codiertes JPEG an Pl@ntNet gesendet. Keine EXIF- oder Standortdaten. Kontingent wird verbraucht. Offline bleibt lokal. Du kannst diese Einstellung jederzeit ausschalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Direkt senden erlauben",(d,w)->{
                if(!busy&&!isDestroyed()&&!isFinishing()&&recognition.hasKey()){
                    if(!recognition.setDirectUpload(true))toast("Einstellung konnte nicht gespeichert werden.");render();
                }
            }).show();
    }
    private void editApiKey(){
        if(busy){toast("Bitte laufende Auswertung beenden.");return;}
        LinearLayout form=dialogForm();EditText value=input("",false,256);
        value.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        value.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        labelled(form,"Persönlicher API-Schlüssel",value);
        paragraph(form,"Der Schlüssel wird nicht angezeigt und nur für eine ausdrücklich gewählte Online-Auswertung verwendet. Beim Ersetzen wird direktes Senden wieder ausgeschaltet.",15,MUTED);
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
        PlantRecognitionMode mode=photoModeAtSelection;boolean allowedDirect=photoDirectAtSelection;
        photoModeAtSelection=null;photoDirectAtSelection=false;
        if(busy||mode==null||mode!=recognition.mode()||isDestroyed()||isFinishing()){
            if(temporary!=null)temporary.delete();toast("Fotoauswahl abgebrochen. Bitte erneut wählen.");return;
        }
        if(!mode.isOnline()){startIdentification(uri,temporary,mode);return;}
        if(!recognition.hasKey()){if(temporary!=null)temporary.delete();toast("Bitte API-Schlüssel hinterlegen.");open(RECOGNITION);return;}
        // Direct transfer is opt-in and only from a new, explicitly selected online photo.
        if(allowedDirect&&mode.directPhotoUpload(recognition.directUpload(),recognition.hasKey())){
            startIdentification(uri,temporary,mode);return;
        }
        // Otherwise retain explicit single-photo consent.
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
                else found=PlantEngine.identify(getApplicationContext(),uri);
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
        videoImportCategory=videoCategory;
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(intent,PICK_VIDEO);}catch(android.content.ActivityNotFoundException ex){videoImportCategory=VideoCatalog.ROOT;toast("Kein Dateiauswahldienst vorhanden.");}
    }
    private void nameVideo(Uri source,String requestedCategory){
        String name="Mein Outdoor-Video";
        try(android.database.Cursor cursor=getContentResolver().query(source,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0)){
                String value=cursor.getString(0);if(value!=null&&!value.trim().isEmpty())name=value.substring(0,Math.min(120,value.length()));
            }
        }catch(Exception ignored){}
        final EditText label=input(name,false,120);
        LinearLayout form=dialogForm();labelled(form,"Name in der App",label);
        String categoryId,categoryName;
        try{
            VideoCatalog data=videos.catalog();
            categoryId=data.existingOrRoot(requestedCategory);
            VideoCatalog.Category category=data.category(categoryId);
            categoryName=category==null?"Ohne Kategorie":category.name();
        }catch(Exception e){toast("Videoverzeichnis kann nicht gelesen werden.");return;}
        final String target=categoryId;
        paragraph(form,"Ziel: "+categoryName,16,SAND);
        paragraph(form,"Die App legt eine eigene Kopie an. Das Original wird nicht verändert.",15,MUTED);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Video importieren").setView(form).setNegativeButton("Abbrechen",null).setPositiveButton("Kopieren",(v,i)->{
            String title=label.getText().toString().trim();
            if(title.isEmpty()){toast("Bitte einen Namen eingeben.");return;}
            importVideo(source,title,target);
        }).create();d.show();
    }
    private void importVideo(Uri source,String name,String categoryId){
        if(importingVideo)return;
        importingVideo=true;page=VIDEOS;videoCategory=categoryId;render();
        worker.execute(()->{
            String result;
            try{
                VideoCatalog.Entry item=videos.add(source,name,categoryId);
                result=item.categoryId().equals(categoryId)?"Video lokal kopiert":"Kategorie entfernt. Video unter Ohne Kategorie gespeichert.";
            }catch(Exception e){result="Import nicht abgeschlossen. Prüfe freien internen Speicher und ob das Video lesbar ist.";}
            String message=result;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                importingVideo=false;
                toast(message);
                if(VIDEOS.equals(page))render();
            });
        });
    }
    private void ownVideos(){
        body.addView(text("Eigene Videos",26,SAND,true));space(body,8);
        try{
            VideoCatalog data=videos.catalog();
            videoCategory=data.existingOrRoot(videoCategory);
            VideoCatalog.Category current=data.category(videoCategory);
            if(current==null){
                paragraph(body,"Lege Kategorien an, z. B. Tarp-Setups, Verpflegung oder Medizin. Verschieben ändert nur die Zuordnung; die Videokopien bleiben unverändert.",16,MUTED);
                space(body,12);wideButton(body,"+ Neue Kategorie",()->editVideoCategory(null),true);
                for(VideoCatalog.Category folder:data.categories()){
                    int count=data.count(folder.id());
                    wideButton(body,"▸  "+folder.name()+"  ("+count+")",()->{videoCategory=folder.id();render();},false);
                }
                body.addView(text("Ohne Kategorie  ("+data.count(VideoCatalog.ROOT)+")",21,SAND,true));space(body,8);
            }else{
                wideButton(body,"‹ Alle Kategorien",()->{videoCategory=VideoCatalog.ROOT;render();},false);
                body.addView(text("▸  "+current.name()+"  ("+data.count(current.id())+")",22,SAND,true));space(body,8);
                wideButton(body,"Kategorie verwalten",()->manageVideoCategory(current),false);
            }
            TextView importer=button(importingVideo?"Video wird kopiert …":"+ Video importieren",()->pickVideo(),true);
            importer.setEnabled(!importingVideo);body.addView(importer,new LinearLayout.LayoutParams(-1,-2));space(body,10);
            List<VideoCatalog.Entry> list=data.inCategory(videoCategory);
            if(list.isEmpty())paragraph(body,current==null?"Keine unsortierten Videos. Importiere ein Video oder öffne eine Kategorie.":"Noch keine Videos in dieser Kategorie. Importiere oder verschiebe Videos hierher.",16,MUTED);
            for(VideoCatalog.Entry item:list){
                LinearLayout c=card(body),titleRow=row();
                titleRow.addView(text(item.name(),20,SAND,true),new LinearLayout.LayoutParams(0,-2,1));
                LinearLayout buttons=row();
                TextView play=button("▶ Abspielen",()->startActivity(new Intent(this,OutdoorVideoActivity.class).putExtra(OutdoorVideoActivity.EXTRA_ID,item.id())),true);
                TextView move=button("Verschieben",()->moveVideo(item),false);
                TextView more=button("⋯",()->new AlertDialog.Builder(this).setTitle(item.name())
                    .setItems(new String[]{"Umbenennen","App-Kopie entfernen"},(d,i)->{if(i==0)renameVideo(item);else confirmVideoDelete(item);})
                    .setNegativeButton("Schließen",null).show(),false);
                more.setContentDescription("Weitere Videoaktionen");
                titleRow.addView(more,new LinearLayout.LayoutParams(dp(50),-2));c.addView(titleRow);
                paragraph(c,String.format(Locale.GERMAN,"%.1f MB · interne Kopie",item.bytes()/1_000_000.0),15,MUTED);
                space(c,7);buttons.addView(play,new LinearLayout.LayoutParams(0,-2,1));spaceH(buttons,8);
                buttons.addView(move,new LinearLayout.LayoutParams(0,-2,1));c.addView(buttons);
            }
            paragraph(body,"Nur Rocky-Survival-Kopien: Auch nach Löschen des Originals zugänglich. Deinstallation entfernt die App-Kopien.",14,MUTED);
        }catch(Exception e){warning(body,"Videoverzeichnis kann nicht gelesen werden. Keine Dateien wurden automatisch entfernt.");}
    }
    private void editVideoCategory(VideoCatalog.Category category){
        EditText name=input(category==null?"":category.name(),false,64);
        LinearLayout form=dialogForm();labelled(form,"Name der Kategorie",name);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(category==null?"Neue Kategorie":"Kategorie umbenennen")
            .setView(form).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            try{
                if(category==null)videos.createCategory(name.getText().toString());
                else videos.renameCategory(category.id(),name.getText().toString());
                d.dismiss();render();
            }catch(Exception e){name.setError("Name doppelt, ungültig oder Speicherung nicht möglich");}
        }));d.show();
    }
    private void manageVideoCategory(VideoCatalog.Category category){
        new AlertDialog.Builder(this).setTitle(category.name())
            .setItems(new String[]{"Umbenennen","Kategorie entfernen"},(d,i)->{
                if(i==0)editVideoCategory(category);
                else new AlertDialog.Builder(this).setTitle("Kategorie entfernen?")
                    .setMessage("Alle enthaltenen Videos landen wieder unter Ohne Kategorie. Keine Videodatei wird gelöscht.")
                    .setNegativeButton("Abbrechen",null).setPositiveButton("Kategorie entfernen",(confirm,w)->{
                        try{videos.removeCategory(category.id());videoCategory=VideoCatalog.ROOT;render();}
                        catch(Exception e){toast("Kategorie konnte nicht entfernt werden.");}
                    }).show();
            }).setNegativeButton("Schließen",null).show();
    }
    private void moveVideo(VideoCatalog.Entry item){
        try{
            VideoCatalog data=videos.catalog();
            VideoCatalog.Entry latest=data.entry(item.id());
            if(latest==null){toast("Video nicht mehr vorhanden.");render();return;}
            List<String> ids=new ArrayList<>(),labels=new ArrayList<>();
            ids.add(VideoCatalog.ROOT);labels.add("Ohne Kategorie");
            for(VideoCatalog.Category folder:data.categories()){ids.add(folder.id());labels.add(folder.name());}
            final int[] selected={Math.max(0,ids.indexOf(latest.categoryId()))};
            new AlertDialog.Builder(this).setTitle("Video verschieben")
                .setSingleChoiceItems(labels.toArray(new String[0]),selected[0],(d,i)->selected[0]=i)
                .setNegativeButton("Abbrechen",null).setPositiveButton("Verschieben",(d,i)->{
                    try{videos.move(latest,ids.get(selected[0]));toast("Zuordnung gespeichert.");render();}
                    catch(Exception e){toast("Verschieben nicht möglich. Video bleibt unverändert.");}
                }).show();
        }catch(Exception e){toast("Kategorien konnten nicht gelesen werden.");}
    }
    private void renameVideo(VideoCatalog.Entry item){
        EditText name=input(item.name(),false,120);LinearLayout form=dialogForm();labelled(form,"Neuer Name",name);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Video umbenennen").setView(form).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            try{videos.rename(item,name.getText().toString());d.dismiss();render();}
            catch(Exception e){name.setError("Name oder Speicherung ungültig");}
        }));d.show();
    }
    private void confirmVideoDelete(VideoCatalog.Entry item){
        new AlertDialog.Builder(this).setTitle("App-Kopie entfernen?").setMessage(item.name()+" wird nur aus Rocky Survival entfernt. Das Original in der Galerie bleibt erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(d,which)->{
                try{videos.delete(item);render();}catch(Exception e){toast("Kopie konnte nicht entfernt werden.");}
            }).show();
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
}
