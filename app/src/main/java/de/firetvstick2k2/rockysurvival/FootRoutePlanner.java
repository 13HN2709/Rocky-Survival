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

/** Opt-in, foreground local IPC to the separately installed BRouter app.
 *  No network fallback, no automatic GPS requests or route recalculation. */
final class FootRoutePlanner {
    private static final String PKG="btools.routingapp";
    private static final ComponentName SERVICE=new ComponentName(PKG,PKG+".BRouterService");
    private final Activity host;
    private final MapView map;
    private final FootRoute.Bounds bounds;
    private final TextView status;
    private final Button button;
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

    FootRoutePlanner(Activity host,MapView map,BoundingBox bounds,TextView status,Button button){
        this.host=host;this.map=map;this.status=status;this.button=button;
        this.bounds=new FootRoute.Bounds(bounds.minLatitude,bounds.minLongitude,bounds.maxLatitude,bounds.maxLongitude);
        selector=new Layer(){
            @Override public void draw(BoundingBox b,byte z,Canvas c,Point p,Rotation r){}
            @Override public boolean onLongPress(LatLong point,Point layerXY,Point tapXY){
                if(closed||paused||pending!=null||dialog!=null)return false;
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
    private void setPoint(FootRoute.Point p,boolean isStart){
        if(closed||paused||pending!=null)return;
        clearLine();
        if(isStart){start=p;remove(startMarker);startMarker=marker(p,0xff38ae62);}
        else{end=p;remove(endMarker);endMarker=marker(p,0xffef785d);}
        map.getLayerManager().redrawLayers();
        message(start==null?"Ziel gesetzt · Start fehlt":end==null?"Start gesetzt · Ziel fehlt":"Start (grün) und Ziel (rot) gesetzt · Fußroute öffnen");
    }
    void open(){
        if(closed||paused||dialog!=null)return;
        if(pending!=null){show(new AlertDialog.Builder(host).setTitle("Berechnung läuft")
                .setMessage("Anzeige abbrechen? BRouter kann seine bereits begonnene Berechnung noch beenden.")
                .setPositiveButton("Abbrechen",(d,w)->cancel("Fußroute · Berechnung verworfen")).setNegativeButton("Weiter warten",null));return;}
        show(new AlertDialog.Builder(host).setTitle("Offline-Fußroute · Test")
                .setMessage("Halte einen Punkt auf der Karte länger gedrückt und wähle Start (grün) oder Ziel (rot). Maximal 25 km Luftlinie. BRouter und dessen lokale Routendaten werden einmalig separat eingerichtet. Noch keine Abbiegehinweise.")
                .setPositiveButton("Berechnen",(d,w)->dialogFlow.choose(d,this::confirm))
                .setNeutralButton("BRouter einrichten",(d,w)->dialogFlow.choose(d,this::setup))
                .setNegativeButton("Punkte löschen",(d,w)->clear()));
    }
    private void setup(){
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
        if(closed||paused||pending!=null)return;
        if(callRunning){message("Vorherige Berechnung endet noch. Bitte kurz warten.");return;}
        if(!FootRoute.canRoute(start,end,bounds)){message("Start und Ziel wählen (20 m bis 25 km Luftlinie).");return;}
        show(new AlertDialog.Builder(host).setTitle("Fußroute lokal berechnen?")
                .setMessage("Nur die zwei gewählten Kartenpunkte werden an die installierte BRouter-App übergeben. BRouter kann diese lokal zwischenspeichern. Kein Live-Standort und kein Online-Routing durch Survival. Für den Offline-Test WLAN und mobile Daten ausschalten. Wege können gesperrt oder ungeeignet sein.")
                .setPositiveButton("Lokal berechnen",(d,w)->begin()).setNegativeButton("Abbrechen",null));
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
                    callRunning=false;
                    if(pending!=this||closed||paused)return;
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
        if(closed||paused||pending!=null||callRunning||!FootRoute.canRoute(start,end,bounds))return;
        clearLine();map.getLayerManager().redrawLayers();
        Request request=new Request(start,end);pending=request;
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
    void resume(){paused=false;}
    void pause(){
        paused=true;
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
