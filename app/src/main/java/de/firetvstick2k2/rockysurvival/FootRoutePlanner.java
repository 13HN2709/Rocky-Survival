package de.firetvstick2k2.rockysurvival;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import btools.routingapp.IBRouterService;
import org.mapsforge.core.graphics.Canvas;
import org.mapsforge.core.graphics.Paint;
import org.mapsforge.core.graphics.Style;
import org.mapsforge.core.model.BoundingBox;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.core.model.Point;
import org.mapsforge.core.model.Rotation;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.view.MapView;
import org.mapsforge.map.layer.Layer;
import org.mapsforge.map.layer.overlay.FixedPixelCircle;
import org.mapsforge.map.layer.overlay.Polyline;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Opt-in, foreground local IPC to the separately installed BRouter app.
 *  No network fallback, no automatic GPS requests or route recalculation. */
final class FootRoutePlanner {
    private static final String PKG="btools.routingapp";
    private static final ComponentName SERVICE=new ComponentName(PKG,PKG+".BRouterService");
    private final Activity host;
    private final MapView map;
    private final FootRoute.Bounds bounds;
    private final TextView status;
    private final Button button,startButton,targetButton,goButton,setupButton;
    private final View gpsControls,navControls;
    private final BooleanSupplier gpsPermission,gpsActive;
    private final Runnable gpsStart,gpsStop;
    private final Supplier<FootRoute.Point> gpsPoint;
    private boolean navigation,gpsAsStart=true,waitingFix;
    private long fixDeadline;
    private enum Pick {NONE,START,TARGET}
    private Pick pick=Pick.NONE;
    private final Runnable fixCheck=new Runnable(){@Override public void run(){checkFix();}};
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Layer selector;
    private FootRoute.Point start,end;
    private FixedPixelCircle startMarker,endMarker;
    private Polyline line;
    private Request pending;
    private boolean closed,paused=true,callRunning;
    private AlertDialog dialog;
    private final RouteDialogFlow dialogFlow=new RouteDialogFlow();

    FootRoutePlanner(Activity host,MapView map,BoundingBox bounds,TextView status,Button button,
                     View gpsControls,View navControls,Button startButton,Button targetButton,Button goButton,Button setupButton,
                     BooleanSupplier gpsPermission,Runnable gpsStart,Runnable gpsStop,BooleanSupplier gpsActive,
                     Supplier<FootRoute.Point> gpsPoint){
        this.host=host;this.map=map;this.status=status;this.button=button;
        this.gpsControls=gpsControls;this.navControls=navControls;this.startButton=startButton;this.targetButton=targetButton;
        this.goButton=goButton;this.setupButton=setupButton;this.gpsPermission=gpsPermission;this.gpsStart=gpsStart;
        this.gpsStop=gpsStop;this.gpsActive=gpsActive;this.gpsPoint=gpsPoint;
        this.bounds=new FootRoute.Bounds(bounds.minLatitude,bounds.minLongitude,bounds.maxLatitude,bounds.maxLongitude);
        selector=new Layer(){
            @Override public void draw(BoundingBox b,byte z,Canvas c,Point p,Rotation r){}
            @Override public boolean onTap(LatLong point,Point layerXY,Point tapXY){
                if(closed||paused||!navigation||busy()||dialog!=null||pick==Pick.NONE)return false;
                FootRoute.Point pos=validPoint(point);
                if(pos!=null)setPoint(pos,pick==Pick.START);
                return true;
            }
            @Override public boolean onLongPress(LatLong point,Point layerXY,Point tapXY){
                if(closed||paused||!navigation||busy()||dialog!=null)return false;
                if(map.getModel().mapViewPosition.getZoomLevel()<15){
                    message("Bitte näher heranzoomen, bevor du einen Punkt auswählst.");return true;
                }
                try{
                    FootRoute.Point pos=new FootRoute.Point(point.latitude,point.longitude);
                    if(!FootRoutePlanner.this.bounds.contains(pos)){message("Punkt außerhalb der Kartengrenze.");return true;}
                    show(new AlertDialog.Builder(host).setTitle("Fußroute · Kartenpunkt")
                            .setItems(new String[]{"Als Start setzen","Als Ziel setzen"},(d,i)->setPoint(pos,i==0)));
                }catch(IllegalArgumentException ex){message("Ungültiger Kartenpunkt.");}
                return true;
            }
        };
        map.getLayerManager().getLayers().add(selector);
        button.setEnabled(true);
    }
    private void show(AlertDialog.Builder b){
        if(closed||paused||dialog!=null||host.isFinishing())return;
        AlertDialog shown=b.create();
        dialog=shown;
        dialogFlow.opened(shown);
        shown.setOnDismissListener(d->{
            if(dialog!=shown)return;
            dialog=null;
            Runnable next=dialogFlow.dismissed(shown);
            if(next!=null&&!closed&&!paused&&!host.isFinishing()&&!host.isDestroyed())next.run();
        });
        shown.show();
    }
    private void message(String text){status.setText(text);status.setVisibility(android.view.View.VISIBLE);}
    private Paint paint(int color,Style style,float width){
        Paint p=AndroidGraphicFactory.INSTANCE.createPaint();p.setColor(color);p.setStyle(style);
        p.setStrokeWidth(width*host.getResources().getDisplayMetrics().density);return p;
    }
    private FixedPixelCircle marker(FootRoute.Point p,int color){
        FixedPixelCircle c=new FixedPixelCircle(new LatLong(p.lat(),p.lon()),8*host.getResources().getDisplayMetrics().density,
                paint(color,Style.FILL,1),paint(0xffffffff,Style.STROKE,2));
        c.setScaleRadius(false);map.getLayerManager().getLayers().add(c,false);return c;
    }
    private void remove(Layer layer){if(layer!=null)map.getLayerManager().getLayers().remove(layer,false);}
    private void clearLine(){remove(line);line=null;}
    private boolean busy(){return waitingFix||pending!=null||callRunning;}
    private void controls(){
        if(closed)return;
        startButton.setText(gpsAsStart?"Start: GPS":start==null?"Start markieren":"Start gesetzt");
        targetButton.setText(end==null?"Ziel markieren":"Ziel gesetzt");
        startButton.setEnabled(!busy());targetButton.setEnabled(!busy());
        setupButton.setEnabled(!busy());
        goButton.setEnabled(!busy()&&pick==Pick.NONE&&NavigationStartPolicy.ready(gpsAsStart,start,end,bounds));
    }
    private FootRoute.Point validPoint(LatLong point){
        if(map.getModel().mapViewPosition.getZoomLevel()<15){
            message("Bitte näher heranzoomen, bevor du einen Punkt auswählst.");return null;
        }
        try{
            FootRoute.Point pos=new FootRoute.Point(point.latitude,point.longitude);
            if(bounds.contains(pos))return pos;
        }catch(IllegalArgumentException ignored){}
        message("Punkt außerhalb der Kartengrenze.");return null;
    }
    private void setPoint(FootRoute.Point p,boolean isStart){
        if(closed||paused||!navigation||busy())return;
        clearLine();pick=isStart&&end==null?Pick.TARGET:Pick.NONE;
        if(isStart){gpsAsStart=false;start=p;remove(startMarker);startMarker=marker(p,0xff38ae62);}
        else{end=p;remove(endMarker);endMarker=marker(p,0xffef785d);}
        map.getLayerManager().redrawLayers();controls();
        message(end==null?"Ziel auf der Karte markieren":(!gpsAsStart&&start==null)?"Start markieren":
                (gpsAsStart?"Start: Mein Standort · Ziel gesetzt · Los":
                 NavigationStartPolicy.ready(false,start,end,bounds)?"Start und Ziel gesetzt · Los":"Start/Ziel ändern (20 m bis 25 km Luftlinie)."));
    }
    void open(){
        if(closed||paused||dialog!=null||navigation)return;
        navigation=true;gpsAsStart=true;pick=Pick.TARGET;
        button.setVisibility(View.GONE);gpsControls.setVisibility(View.GONE);navControls.setVisibility(View.VISIBLE);
        controls();message("Navigation · Start: Mein Standort · Ziel auf Karte antippen");
    }
    void chooseStart(){
        if(closed||paused||!navigation||busy())return;
        show(new AlertDialog.Builder(host).setTitle("Start wählen")
                .setItems(new String[]{"Mein Standort (GPS)","Start auf Karte markieren"},(d,i)->{
                    if(closed||paused||busy()||!navigation)return;
                    gpsAsStart=i==0;start=null;remove(startMarker);startMarker=null;clearLine();
                    pick=i==0?(end==null?Pick.TARGET:Pick.NONE):Pick.START;
                    map.getLayerManager().redrawLayers();controls();
                    message(i==0?(end==null?"Start: GPS · Ziel antippen":"Start: GPS · Los"):
                            "Startpunkt auf der Karte antippen");
                }));
    }
    void chooseGoal(){
        if(closed||paused||!navigation||busy())return;
        pick=Pick.TARGET;controls();message("Ziel auf der Karte antippen");
    }
    void go(){
        if(closed||paused||!navigation||busy()||pick!=Pick.NONE||!NavigationStartPolicy.ready(gpsAsStart,start,end,bounds))return;
        confirm();
    }
    void exit(){
        if(!navigation)return;
        stopWaiting();
        if(pending!=null)release(pending);
        clear();navigation=false;pick=Pick.NONE;
        navControls.setVisibility(View.GONE);gpsControls.setVisibility(View.VISIBLE);button.setVisibility(View.VISIBLE);
        gpsStop.run();
    }
    void setup(){
        if(closed||paused||!navigation||busy())return;
        show(new AlertDialog.Builder(host).setTitle("Lokalen Routenplaner einrichten")
                .setMessage("Installiere BRouter aus einer offiziellen Quelle, öffne ihn und lade die Routendaten für dein Wandergebiet. Die .map-Datei bleibt in Survival. Wenn schon installiert, öffnet sich BRouter ohne Koordinaten.")
                .setPositiveButton("BRouter öffnen",(d,w)->{
                    try{host.startActivity(new Intent().setClassName(PKG,PKG+".BRouterActivity"));}
                    catch(RuntimeException e){message("BRouter fehlt · Offizielle Installation über F-Droid.");}
                }).setNeutralButton("F-Droid öffnen",(d,w)->{
                    try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://f-droid.org/packages/btools.routingapp/")));}
                    catch(RuntimeException e){message("F-Droid-Seite konnte nicht geöffnet werden.");}
                }).setNegativeButton("Zurück",null));
    }
    private void confirm(){
        if(closed||paused||!navigation||busy()||!NavigationStartPolicy.ready(gpsAsStart,start,end,bounds))return;
        show(new AlertDialog.Builder(host).setTitle("Fußroute starten?")
                .setMessage((gpsAsStart?"Start ist dein aktueller genauer GPS-Standort, Ziel dein gewählter Kartenpunkt. ":"Start und Ziel sind deine zwei Kartenpunkte. GPS wird mit vorhandener Freigabe zur Orientierung aktiviert. ")+
                        "Die beiden Start-/Zielpunkte werden einmalig an die installierte lokale BRouter-App übergeben. Diese kann sie lokal zwischenspeichern. Keine automatische neue Route, kein Online-Fallback. Wege können gesperrt oder ungeeignet sein.")
                .setPositiveButton("Los",(d,w)->dialogFlow.choose(d,this::startRoute)).setNegativeButton("Abbrechen",null));
    }
    private void startRoute(){
        if(closed||paused||!navigation||busy()||!NavigationStartPolicy.ready(gpsAsStart,start,end,bounds))return;
        clearLine();map.getLayerManager().redrawLayers();
        if(gpsAsStart){
            start=null;remove(startMarker);startMarker=null;map.getLayerManager().redrawLayers();
            if(!gpsPermission.getAsBoolean()){
                message("GPS-Freigabe erteilen, anschließend einmal erneut Los wählen.");
                gpsStart.run();return;
            }
            gpsStart.run();
            waitingFix=true;fixDeadline=SystemClock.elapsedRealtime()+40_000L;controls();checkFix();
        }else{
            if(gpsPermission.getAsBoolean())gpsStart.run();
            begin();
        }
    }
    private void checkFix(){
        if(!waitingFix||closed||paused||!navigation)return;
        if(!gpsActive.getAsBoolean()||!gpsPermission.getAsBoolean()||SystemClock.elapsedRealtime()>=fixDeadline){
            stopWaiting();message("Kein ausreichend genauer GPS-Fix · GPS prüfen oder Start auf Karte wählen.");return;
        }
        FootRoute.Point point=gpsPoint.get();
        if(point==null){
            message("GPS sucht aktuellen genauen Startpunkt …");
            ui.postDelayed(fixCheck,500);return;
        }
        stopWaiting();
        if(!FootRoute.canRoute(point,end,bounds)){message("GPS-Start/Ziel ändern (20 m bis 25 km Luftlinie).");return;}
        start=point;remove(startMarker);startMarker=marker(point,0xff38ae62);
        map.getLayerManager().redrawLayers();map.setCenter(new LatLong(point.lat(),point.lon()));begin();
    }
    private void stopWaiting(){
        waitingFix=false;ui.removeCallbacks(fixCheck);controls();
    }
    private final class Request implements ServiceConnection {
        final FootRoute.Point from,to;
        boolean bound;
        final Runnable timeout=()->{if(pending==this)cancel("Fußroute · Zeitlimit. Kürzere Strecke oder Routendaten prüfen.");};
        Request(FootRoute.Point from,FootRoute.Point to){this.from=from;this.to=to;}
        @Override public void onServiceConnected(ComponentName name,IBinder binder){
            if(pending!=this||closed||paused||!SERVICE.equals(name)||callRunning)return;
            IBRouterService router=IBRouterService.Stub.asInterface(binder);
            if(router==null){cancel("BRouter-Dienst nicht verfügbar.");return;}
            callRunning=true;
            worker.execute(()->{
                FootRoute.Track track=null;
                try{
                    Bundle params=new Bundle();
                    params.putString("lonlats",from.lon()+","+from.lat()+"|"+to.lon()+","+to.lat());
                    params.putString("profile","hiking-mountain");
                    params.putString("extraParams","SAC_scale_limit=1&allow_ferries=0&add_beeline=0");
                    params.putString("trackFormat","json");
                    params.putString("maxRunningTime","20");
                    params.putString("timode","0");
                    track=FootRoute.parse(router.getTrackFromParams(params),from,to,bounds);
                }catch(Exception ignored){}
                final FootRoute.Track result=track;
                ui.post(()->{
                    callRunning=false;controls();
                    if(pending!=this||closed||paused||!navigation)return;
                    release(this);
                    if(result==null){message("Keine gültige Fußroute · BRouter-Routendaten, Wege und Streckenlänge prüfen.");return;}
                    drawRoute(result);
                });
            });
        }
        @Override public void onServiceDisconnected(ComponentName name){if(pending==this)cancel("BRouter-Dienst getrennt.");}
        @Override public void onBindingDied(ComponentName name){if(pending==this)cancel("BRouter-Dienst beendet.");}
        @Override public void onNullBinding(ComponentName name){if(pending==this)cancel("BRouter-Dienst nicht verfügbar.");}
    }
    private void begin(){
        if(closed||paused||!navigation||pending!=null||callRunning||!FootRoute.canRoute(start,end,bounds))return;
        clearLine();map.getLayerManager().redrawLayers();
        Request request=new Request(start,end);pending=request;controls();
        message("BRouter berechnet Fußroute …");
        try{
            request.bound=host.bindService(new Intent().setComponent(SERVICE),request,Context.BIND_AUTO_CREATE);
            if(!request.bound){cancel("BRouter fehlt oder ist nicht eingerichtet · Fußroute → BRouter einrichten.");return;}
            ui.postDelayed(request.timeout,35_000);
        }catch(RuntimeException e){cancel("BRouter-Dienst nicht verfügbar · Einrichtung prüfen.");}
    }
    private void release(Request request){
        if(pending==request)pending=null;
        ui.removeCallbacks(request.timeout);
        if(request.bound){request.bound=false;try{host.unbindService(request);}catch(RuntimeException ignored){}}
        controls();
    }
    private void cancel(String reason){if(pending!=null)release(pending);message(reason);}
    private void drawRoute(FootRoute.Track track){
        clearLine();
        ArrayList<LatLong> points=new ArrayList<>(track.points().size());
        for(FootRoute.Point p:track.points())points.add(new LatLong(p.lat(),p.lon()));
        line=new Polyline(paint(0xffe26b17,Style.STROKE,5),AndroidGraphicFactory.INSTANCE);
        line.setPoints(points);
        map.getLayerManager().getLayers().add(1,line,false);
        map.getLayerManager().redrawLayers();
        String distance=track.meters()<1000?Math.round(track.meters())+" m":String.format(Locale.GERMANY,"%.1f km",track.meters()/1000);
        message("Fußroute · "+distance+" · orange Linie · Keine Live-Wegführung");
    }
    private void clear(){
        if(pending!=null)release(pending);
        clearLine();remove(startMarker);remove(endMarker);startMarker=null;endMarker=null;start=null;end=null;
        map.getLayerManager().redrawLayers();status.setVisibility(android.view.View.GONE);
    }
    void resume(){paused=false;controls();}
    void pause(){
        paused=true;
        if(waitingFix){stopWaiting();message("GPS-Start beim Verlassen verworfen · Los erneut wählen");}
        dialogFlow.cancel();
        AlertDialog previous=dialog;dialog=null;
        if(previous!=null)previous.dismiss();
        if(pending!=null)cancel("Fußroute · Berechnung beim Verlassen verworfen");
    }
    void close(){
        if(closed)return;
        pause();clear();closed=true;remove(selector);worker.shutdownNow();
    }
}
