package de.firetvstick2k2.rockysurvival;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.TextView;
import org.mapsforge.core.graphics.Paint;
import org.mapsforge.core.graphics.Style;
import org.mapsforge.core.model.BoundingBox;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.view.MapView;
import org.mapsforge.map.layer.overlay.Circle;
import org.mapsforge.map.layer.overlay.FixedPixelCircle;

/** Foreground-only location session. All callbacks and view changes on the UI looper. */
final class MapGpsOverlay {
    private final Activity host;
    private final MapView mapView;
    private final BoundingBox bounds;
    private final TextView status;
    private final Button toggle,center;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LocationManager manager;
    private LocationListener listener;
    private GpsFixPolicy.Fix fix,drawn;
    private long started;
    private boolean centered;
    private Circle accuracyCircle;
    private FixedPixelCircle point;
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            if(!active())return;
            if(!permission()){stop("GPS aus · Standortfreigabe entzogen");return;}
            try{
                if(manager==null||!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){stop("GPS aus · Standort am Gerät deaktiviert");return;}
                refresh();
            }catch(RuntimeException e){stop("GPS aus · Standortdienst nicht verfügbar");return;}
            if(active())handler.postDelayed(this,1000);
        }
    };
    MapGpsOverlay(Activity host,MapView mapView,BoundingBox bounds,TextView status,Button toggle,Button center){
        this.host=host;this.mapView=mapView;this.bounds=bounds;this.status=status;this.toggle=toggle;this.center=center;
    }
    boolean active(){return listener!=null;}
    private boolean permission(){return host.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    void start(){start(true);}
    void start(boolean centerOnFirstFix){
        if(active()||host.isFinishing()||host.isDestroyed()||!permission())return;
        manager=host.getSystemService(LocationManager.class);
        if(manager==null){stop("GPS aus · Kein Standortdienst verfügbar");return;}
        try{
            if(!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){
                stop("GPS aus · Bitte Standort am Gerät einschalten und GPS erneut starten");return;
            }
            started=SystemClock.elapsedRealtimeNanos();centered=!centerOnFirstFix;fix=null;drawn=null;
            LocationListener current=new LocationListener(){
                @Override public void onLocationChanged(Location location){
                    if(listener!=this||!permission())return;
                    if(location==null||!LocationManager.GPS_PROVIDER.equals(location.getProvider()))return;
                    var next=new GpsFixPolicy.Fix(location.getLatitude(),location.getLongitude(),
                            location.hasAccuracy()?location.getAccuracy():Float.NaN,location.getElapsedRealtimeNanos(),location.isFromMockProvider());
                    if(next.elapsedNanos()<started||(fix!=null&&next.elapsedNanos()<fix.elapsedNanos()))return;
                    fix=next;
                    try{refresh();}catch(RuntimeException e){stop("GPS aus · Standortanzeige nicht verfügbar");}
                }
                @Override public void onProviderDisabled(String provider){
                    if(listener==this&&LocationManager.GPS_PROVIDER.equals(provider))stop("GPS aus · Standort am Gerät deaktiviert");
                }
                @Override public void onProviderEnabled(String provider){}
                @Override public void onStatusChanged(String provider,int value,Bundle extras){}
            };
            listener=current;
            toggle.setText("GPS ausschalten");center.setEnabled(false);
            status.setText("GPS sucht Satelliten …");
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,current,Looper.getMainLooper());
            handler.postDelayed(tick,1000);
        }catch(RuntimeException e){stop("GPS aus · Standort nicht verfügbar oder Freigabe fehlt");}
    }
    private void refresh(){
        if(!active())return;
        if(fix==null){status.setText("GPS sucht Satelliten …");return;}
        GpsFixPolicy.State state=GpsFixPolicy.state(fix,started,SystemClock.elapsedRealtimeNanos());
        if(state!=GpsFixPolicy.State.VALID){
            clearMarker();
            status.setText(switch(state){
                case OLD -> "GPS · Kein aktueller Fix (älter als 20 s)";
                case IMPRECISE -> "GPS · Zu ungenau für Kartenpunkt";
                case MOCK -> "GPS · Testposition wird nicht angezeigt";
                default -> "GPS · Keine verlässliche Position";
            });return;
        }
        if(!GpsFixPolicy.inside(fix,bounds.minLatitude,bounds.minLongitude,bounds.maxLatitude,bounds.maxLongitude)){
            clearMarker();status.setText("GPS · Position außerhalb der Kartengrenze");return;
        }
        if(drawn!=fix)draw(fix);
        long age=Math.max(0,(SystemClock.elapsedRealtimeNanos()-fix.elapsedNanos())/1_000_000_000L);
        status.setText("GPS · ca. ±"+Math.max(1,Math.round(fix.accuracy()))+" m · "+age+" s alt");
        center.setEnabled(true);
        if(!centered){centered=true;mapView.setCenter(new LatLong(fix.lat(),fix.lon()));}
    }
    private Paint fill(int color){
        Paint p=AndroidGraphicFactory.INSTANCE.createPaint();p.setColor(color);p.setStyle(Style.FILL);return p;
    }
    private Paint stroke(int color,float width){
        Paint p=AndroidGraphicFactory.INSTANCE.createPaint();p.setColor(color);p.setStyle(Style.STROKE);p.setStrokeWidth(width);return p;
    }
    private float dp(float value){return value*host.getResources().getDisplayMetrics().density;}
    private void draw(GpsFixPolicy.Fix fix){
        LatLong position=new LatLong(fix.lat(),fix.lon());
        if(accuracyCircle==null){
            accuracyCircle=new Circle(position,fix.accuracy(),fill(0x302b83ff),stroke(0x902b83ff,dp(1.5f)));
            point=new FixedPixelCircle(position,dp(7),fill(0xff2589ff),stroke(0xffffffff,dp(2)));
            point.setScaleRadius(false);
            mapView.getLayerManager().getLayers().add(accuracyCircle,false);
            mapView.getLayerManager().getLayers().add(point,false);
        }else{
            accuracyCircle.setLatLong(position);accuracyCircle.setRadius(fix.accuracy());point.setLatLong(position);
        }
        drawn=fix;mapView.getLayerManager().redrawLayers();
    }
    private void clearMarker(){
        center.setEnabled(false);drawn=null;
        if(accuracyCircle==null&&point==null)return;
        if(point!=null){mapView.getLayerManager().getLayers().remove(point,false);point=null;}
        if(accuracyCircle!=null){mapView.getLayerManager().getLayers().remove(accuracyCircle,false);accuracyCircle=null;}
        mapView.getLayerManager().redrawLayers();
    }
    FootRoute.Point routeStartPoint(){
        if(!active()||!permission())return null;
        return NavigationStartPolicy.point(fix,started,SystemClock.elapsedRealtimeNanos(),
                new FootRoute.Bounds(bounds.minLatitude,bounds.minLongitude,bounds.maxLatitude,bounds.maxLongitude));
    }
    void center(){
        if(!active()||!permission())return;
        if(GpsFixPolicy.state(fix,started,SystemClock.elapsedRealtimeNanos())!=GpsFixPolicy.State.VALID){refresh();return;}
        if(GpsFixPolicy.inside(fix,bounds.minLatitude,bounds.minLongitude,bounds.maxLatitude,bounds.maxLongitude))
            mapView.setCenter(new LatLong(fix.lat(),fix.lon()));
    }
    void stop(String reason){
        LocationListener previous=listener;listener=null;
        handler.removeCallbacks(tick);
        if(manager!=null&&previous!=null)try{manager.removeUpdates(previous);}catch(RuntimeException ignored){}
        manager=null;fix=null;started=0;centered=false;
        clearMarker();toggle.setText("GPS einschalten");status.setText(reason);
    }
}
