package de.firetvstick2k2.rockysurvival;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.core.graphics.Paint;
import org.mapsforge.core.graphics.Style;
import org.mapsforge.map.layer.overlay.FixedPixelCircle;
import org.mapsforge.core.util.Parameters;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.view.MapView;
import org.mapsforge.map.layer.cache.InMemoryTileCache;
import org.mapsforge.map.layer.renderer.TileRendererLayer;
import org.mapsforge.map.rendertheme.internal.MapsforgeThemes;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Real on-device offline vector rendering of a single chosen, locally available map. */
public final class OfflineMapViewerActivity extends Activity {
    private static final int BG=0xff101d17,PANEL=0xff23362a,OLIVE=0xff4a603d,SAND=0xffeadcc0,
       MUTED=0xffbdc8b3,ORANGE=0xffffb46b;
    private static boolean graphicReady;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout mapContainer;
    private TextView status;
    private MapView mapView;
    private OfflineMapFiles.Lease lease;
    private MapRegions.Region region;
    private static final int GPS_PERMISSION=417;
    private MapGpsOverlay gps;
    private FootRoutePlanner footRoute;
    private TextView routeStatus;
    private Button routeButton,navStart,navTarget,navGo,navEnd,navSetup;
    private LinearLayout gpsControls,navControls;
    private boolean navOwnsGps,navPermissionRequest;
    private TextView gpsStatus;
    private Button gpsToggle,gpsCenter;
    private boolean resumed,permissionPending,startAfterPermission;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        region=MapRegions.byId(getIntent().getStringExtra("region"));if(region==null){finish();return;}
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(a.left,a.top,a.right,a.bottom);
            }return insets;
        });
        LinearLayout header=new LinearLayout(this);header.setOrientation(LinearLayout.VERTICAL);header.setPadding(dp(12),dp(8),dp(12),dp(6));
        TextView title=label(region.title()+" · OFFLINE",22,SAND,true);header.addView(title);
        status=label("Lokale Karte wird geöffnet …",14,ORANGE,false);header.addView(status);
        gpsStatus=label("GPS aus · Standort bleibt lokal",13,MUTED,false);header.addView(gpsStatus);
        routeStatus=label("",13,ORANGE,false);routeStatus.setVisibility(View.GONE);header.addView(routeStatus);root.addView(header);
        mapContainer=new LinearLayout(this);mapContainer.setOrientation(LinearLayout.VERTICAL);root.addView(mapContainer,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout footer=new LinearLayout(this);footer.setOrientation(LinearLayout.VERTICAL);footer.setPadding(dp(10),dp(4),dp(10),dp(8));
        footer.addView(label("© OpenStreetMap-Mitwirkende · ODbL · Mapsforge",14,SAND,true));
        footer.addView(label("openstreetmap.org/copyright · Wege können fehlen oder gesperrt sein.",12,MUTED,false));
        LinearLayout controls=new LinearLayout(this);controls.setOrientation(LinearLayout.HORIZONTAL);
        Button back=button("Zurück",this::finish);controls.addView(back,new LinearLayout.LayoutParams(0,dp(48),1));
        Button center=button("Region zentrieren",()->{if(mapView!=null)centerRegion();});controls.addView(center,new LinearLayout.LayoutParams(0,dp(48),1));footer.addView(controls);
        gpsControls=new LinearLayout(this);gpsControls.setOrientation(LinearLayout.HORIZONTAL);
        gpsToggle=button("GPS einschalten",this::toggleGps);gpsToggle.setEnabled(false);
        gpsCenter=button("Mein Standort",()->{if(gps!=null)gps.center();});gpsCenter.setEnabled(false);
        gpsControls.addView(gpsToggle,new LinearLayout.LayoutParams(0,dp(48),1));
        gpsControls.addView(gpsCenter,new LinearLayout.LayoutParams(0,dp(48),1));footer.addView(gpsControls);
        routeButton=button("Navigation",()->{if(footRoute!=null)footRoute.open();});routeButton.setEnabled(false);
        footer.addView(routeButton,new LinearLayout.LayoutParams(-1,dp(48)));
        navControls=new LinearLayout(this);navControls.setOrientation(LinearLayout.VERTICAL);navControls.setVisibility(View.GONE);
        LinearLayout points=new LinearLayout(this);points.setOrientation(LinearLayout.HORIZONTAL);
        navStart=button("Start: GPS",()->{if(footRoute!=null)footRoute.chooseStart();});
        navTarget=button("Ziel markieren",()->{if(footRoute!=null)footRoute.chooseGoal();});
        points.addView(navStart,new LinearLayout.LayoutParams(0,dp(48),1));
        points.addView(navTarget,new LinearLayout.LayoutParams(0,dp(48),1));navControls.addView(points);
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.HORIZONTAL);
        navGo=button("Los",()->{if(footRoute!=null)footRoute.go();});
        navSetup=button("BRouter",()->{if(footRoute!=null)footRoute.setup();});
        navEnd=button("Beenden",()->{if(footRoute!=null)footRoute.exit();});
        actions.addView(navGo,new LinearLayout.LayoutParams(0,dp(48),1));
        actions.addView(navSetup,new LinearLayout.LayoutParams(0,dp(48),1));
        actions.addView(navEnd,new LinearLayout.LayoutParams(0,dp(48),1));navControls.addView(actions);
        footer.addView(navControls);root.addView(footer);
        setContentView(root);root.requestApplyInsets();
        Uri uri=OfflineMapFiles.associated(this,region);
        if(uri==null){status.setText("Keine lokale Karte zugeordnet. Bitte zurückgehen und Datei wählen.");return;}
        worker.execute(()->{
            OfflineMapFiles.Lease opened=null;String error=null;
            try{opened=OfflineMapFiles.open(getApplicationContext(),region,uri,true);}
            catch(Exception e){error=e.getMessage()==null?"Karte konnte nicht geöffnet werden.":e.getMessage();}
            final OfflineMapFiles.Lease result=opened;final String problem=error;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()){if(result!=null)result.close();return;}
                if(result==null){status.setText(problem+" Bitte Datei erneut zuordnen.");return;}
                display(result);
            });
        });
    }
    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private TextView label(String text,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;
    }
    private Button button(String text,Runnable action){
        Button b=new Button(this);b.setText(text);b.setTextSize(15);b.setAllCaps(false);b.setTextColor(SAND);
        GradientDrawable bg=new GradientDrawable();bg.setColor(PANEL);bg.setStroke(dp(1),OLIVE);bg.setCornerRadius(dp(10));b.setBackground(bg);
        b.setOnClickListener(v->action.run());return b;
    }
    private void display(OfflineMapFiles.Lease opened){
        lease=opened;InMemoryTileCache cache=null;TileRendererLayer layer=null;boolean added=false;
        try{
            if(!graphicReady){AndroidGraphicFactory.createInstance(getApplication());graphicReady=true;}
            // Mapsforge defaults to a square frame buffer, much larger than a tall phone viewport.
            // Survival uses Mapsforge only here. Keep the viewport rectangular before creating it.
            Parameters.SQUARE_FRAME_BUFFER=false;
            mapView=new MapView(this);
            mapView.setBuiltInZoomControls(true);mapView.getMapScaleBar().setVisible(true);
            mapView.setZoomLevelMin((byte)6);mapView.setZoomLevelMax((byte)20);
            int tileSize=mapView.getModel().displayModel.getTileSize();
            // Full maximum window bounds conservatively cover the map area and ordinary resize.
            android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
            int width=metrics.widthPixels,height=metrics.heightPixels;
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Rect bounds=getWindowManager().getMaximumWindowMetrics().getBounds();
                width=Math.max(width,bounds.width());height=Math.max(height,bounds.height());
            }
            MapTileBudget.Plan plan=MapTileBudget.plan(width,height,tileSize,Runtime.getRuntime().maxMemory());
            if(plan==null){
                closeMap();
                status.setText("Für die vollständige Kartenanzeige reicht der verfügbare Kartenpuffer nicht aus. Bitte die Anzeigeauflösung verkleinern.");
                return;
            }
            mapView.getModel().frameBufferModel.setOverdrawFactor(plan.overdraw());
            cache=new InMemoryTileCache(plan.capacity());
            layer=new TileRendererLayer(cache,opened.map,mapView.getModel().mapViewPosition,AndroidGraphicFactory.INSTANCE);
            // Only the trusted built-in render theme, no custom XML/SVG and no online layers.
            layer.setXmlRenderTheme(MapsforgeThemes.DEFAULT);
            mapView.getLayerManager().getLayers().add(layer);added=true;
            centerRegion();
            mapContainer.addView(mapView,new LinearLayout.LayoutParams(-1,-1));
            String date=opened.info.mapDate>0?new SimpleDateFormat("dd.MM.yyyy",Locale.GERMANY).format(new Date(opened.info.mapDate)):"unbekannt";
            status.setText("Lokale Karte · Datenstand "+date+" · Fußnavigation");
            gps=new MapGpsOverlay(this,mapView,opened.info.boundingBox,gpsStatus,gpsToggle,gpsCenter);
            gpsToggle.setEnabled(true);
            footRoute=new FootRoutePlanner(this,mapView,opened.info.boundingBox,routeStatus,routeButton,
                    gpsControls,navControls,navStart,navTarget,navGo,navSetup,
                    this::precisePermission,this::startNavigationGps,this::stopNavigationGps,
                    ()->gps!=null&&gps.active(),()->gps==null?null:gps.routeStartPoint());
            if(resumed)footRoute.resume();
            try{showRequestedCamp(opened);}catch(RuntimeException ignored){routeStatus.setText("Zeltplatzmarkierung nicht verfügbar.");routeStatus.setVisibility(View.VISIBLE);}
        }catch(RuntimeException e){
            if(!added){
                if(layer!=null)try{layer.onDestroy();}catch(RuntimeException ignored){}
                if(cache!=null)try{cache.destroy();}catch(RuntimeException ignored){}
            }
            closeMap();status.setText("Karte konnte nicht dargestellt werden. Bitte andere vollständige Datei zuordnen.");
        }
    }
    // Only catalogue entries with intentionally published coordinates can open a fresh map on a camp.
    private void showRequestedCamp(OfflineMapFiles.Lease opened){
        String id=getIntent().getStringExtra("campId");
        if(id==null)return;
        CampDirectory.Site site=CampDirectory.byId(id);
        var bounds=opened.info.boundingBox;
        if(!CampDirectory.visibleOn(site,region.id(),bounds.minLatitude,bounds.minLongitude,bounds.maxLatitude,bounds.maxLongitude)){
            status.setText("Der Zeltplatzpunkt ist nicht in dieser Kartendatei enthalten.");return;
        }
        LatLong point=new LatLong(site.position().lat(),site.position().lon());
        Paint fill=AndroidGraphicFactory.INSTANCE.createPaint();fill.setColor(0xff9a62d8);fill.setStyle(Style.FILL);
        Paint stroke=AndroidGraphicFactory.INSTANCE.createPaint();stroke.setColor(0xffffffff);stroke.setStyle(Style.STROKE);stroke.setStrokeWidth(dp(2));
        FixedPixelCircle camp=new FixedPixelCircle(point,dp(9),fill,stroke);camp.setScaleRadius(false);
        mapView.getLayerManager().getLayers().add(camp);
        mapView.setCenter(point);mapView.setZoomLevel((byte)16);
        routeStatus.setText("Zeltplatz (violett): "+site.title()+" · Regeln und Zugang prüfen.");
        routeStatus.setVisibility(View.VISIBLE);
    }
    private void centerRegion(){
        if(mapView==null)return;
        mapView.setCenter(new LatLong(region.lat(),region.lon()));mapView.setZoomLevel((byte)region.zoom());
    }
    private boolean precisePermission(){
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }
    // Explicit navigation "Los" is the only new entry point that can enable GNSS.
    private void startNavigationGps(){
        if(!resumed||gps==null||gps.active()||permissionPending)return;
        navOwnsGps=true;
        if(!precisePermission()){
            navPermissionRequest=true;
            permissionPending=true;
            gpsStatus.setText("GPS benötigt genaue Standortfreigabe. Danach Los erneut wählen.");
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},GPS_PERMISSION);
            return;
        }
        gps.start(false);
    }
    private void stopNavigationGps(){
        if(!navOwnsGps)return;
        navOwnsGps=false;
        if(gps!=null&&gps.active())gps.stop("GPS aus · Navigation beendet");
        if(navPermissionRequest)startAfterPermission=false;
    }
    private void toggleGps(){
        if(!resumed||gps==null||permissionPending)return;
        if(gps.active()){gps.stop("GPS aus · Standort bleibt lokal");return;}
        if(!precisePermission()){
            navPermissionRequest=false;permissionPending=true;
            gpsStatus.setText("GPS benötigt genaue Standortfreigabe. Keine Hintergrundabfrage.");
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},GPS_PERMISSION);
            return;
        }
        gps.start();
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code!=GPS_PERMISSION||!permissionPending)return;
        permissionPending=false;
        boolean fromNav=navPermissionRequest;navPermissionRequest=false;
        if(fromNav&&!navOwnsGps)return;
        if(gps==null||isFinishing()||isDestroyed())return;
        if(!precisePermission()){
            gpsStatus.setText("GPS aus · Genaue Standortfreigabe fehlt. Karte bleibt nutzbar.");
            return;
        }
        if(resumed)gps.start(!fromNav);else startAfterPermission=true;
    }
    @Override protected void onResume(){
        super.onResume();resumed=true;
        if(footRoute!=null)footRoute.resume();
        if(startAfterPermission){startAfterPermission=false;if(gps!=null&&precisePermission())gps.start(!navOwnsGps);}
    }
    @Override protected void onPause(){
        resumed=false;startAfterPermission=false;
        if(footRoute!=null)footRoute.pause();
        if(gps!=null&&gps.active())gps.stop("GPS aus · beim Verlassen gestoppt");
        super.onPause();
    }
    private void closeMap(){
        if(footRoute!=null){footRoute.close();footRoute=null;}
        if(routeButton!=null)routeButton.setEnabled(false);
        if(gps!=null){gps.stop("GPS aus · Standort bleibt lokal");gps=null;}
        if(gpsToggle!=null)gpsToggle.setEnabled(false);
        if(gpsCenter!=null)gpsCenter.setEnabled(false);
        if(mapView!=null){
            try{mapContainer.removeView(mapView);mapView.destroyAll();}catch(RuntimeException ignored){}
            mapView=null;
        }
        if(lease!=null){lease.close();lease=null;}
        if(graphicReady)try{AndroidGraphicFactory.clearResourceMemoryCache();}catch(RuntimeException ignored){}
    }
    @Override public void onDestroy(){worker.shutdownNow();closeMap();super.onDestroy();}
}
