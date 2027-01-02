package de.firetvstick2k2.rockysurvival;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Surface;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Magnetic north only; no network, location permission, background sensor use or recording. */
public final class CompassActivity extends Activity implements SensorEventListener {
    private static final int BG=0xff101d17,PANEL=0xff23362a,OLIVE=0xff4a603d,SAND=0xffeadcc0,
        MUTED=0xffbdc8b3,ORANGE=0xffffb46b,RED=0xffffb4a8;
    private SensorManager manager;
    private Sensor vector,accel,mag;
    private float[] gravity,field;
    private long gravityAt,fieldAt,lastValid;
    private int magneticAccuracy=SensorManager.SENSOR_STATUS_UNRELIABLE;
    private int lastRotation=-1;
    private boolean listening;
    private double smoothed=Double.NaN;
    private String source="";
    private final float[] matrix=new float[9],remapped=new float[9],orientation=new float[3];
    private TextView heading,status,sourceLabel;
    private CompassDial dial;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable staleCheck=new Runnable(){
        @Override public void run(){
            if(!listening)return;
            if(Double.isFinite(smoothed)&&!CompassMath.fresh(SystemClock.elapsedRealtimeNanos(),lastValid))
                unavailable("Kein aktueller Messwert. Handy ruhig und flach halten.");
            ui.postDelayed(this,500);
        }
    };
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView label(String t,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;
    }
    private void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);manager=getSystemService(SensorManager.class);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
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
        content.addView(label("Kompass",28,SAND,true));space(content,4);
        content.addView(label("Magnetischer Norden",17,MUTED,false));space(content,7);
        dial=new CompassDial(this);content.addView(dial,new LinearLayout.LayoutParams(-1,dp(300)));
        heading=label("–°",36,SAND,true);content.addView(heading);space(content,6);
        status=label("Sensoren werden geprüft …",16,ORANGE,true);content.addView(status);space(content,6);
        sourceLabel=label("",15,MUTED,false);content.addView(sourceLabel);space(content,12);
        TextView info=label("Halte das Handy flach, Bildschirm nach oben. Metall, Magnete, Lautsprecher und Fahrzeuge können die Richtung verfälschen. Bei ungenauen Werten bewege das Gerät in einer Acht fern von Störquellen. Magnetischer Norden ist nicht geografischer Norden. Im Zweifel Karte und echten Kompass nutzen; keine Navigation allein anhand dieser Anzeige.",16,MUTED,false);
        info.setGravity(Gravity.START);content.addView(info);space(content,16);
        Button back=new Button(this);back.setText("Zurück zu Rocky Survival");back.setAllCaps(false);back.setTextSize(16);back.setTextColor(SAND);
        GradientDrawable bg=new GradientDrawable();bg.setColor(PANEL);bg.setStroke(dp(1),OLIVE);bg.setCornerRadius(dp(12));back.setBackground(bg);
        back.setMinHeight(dp(52));back.setOnClickListener(v->finish());content.addView(back,new LinearLayout.LayoutParams(-1,-2));
        setContentView(root);root.requestApplyInsets();
    }
    private void unavailable(String message){
        smoothed=Double.NaN;lastValid=0;
        heading.setText("–°");dial.showHeading(Double.NaN);status.setText(message);status.setTextColor(ORANGE);
    }
    @Override protected void onResume(){
        super.onResume();startSensors();
    }
    private boolean register(Sensor sensor){
        if(sensor==null||manager==null)return false;
        try{return manager.registerListener(this,sensor,SensorManager.SENSOR_DELAY_UI);}
        catch(RuntimeException ignored){return false;}
    }
    private void startSensors(){
        stopSensors();lastRotation=-1;gravity=null;field=null;gravityAt=fieldAt=0;magneticAccuracy=SensorManager.SENSOR_STATUS_UNRELIABLE;
        unavailable("Warte auf einen verlässlichen Sensorwert …");
        if(manager==null){sourceLabel.setText("Keine Sensoren verfügbar.");unavailable("Kein Kompass verfügbar");return;}
        try{
            vector=manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            if(register(vector)){source="Drehvektor (Sensorfusion)";listening=true;}
            else{
                vector=manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR);
                if(register(vector)){source="Geomagnetischer Drehvektor";listening=true;}
                else{
                    vector=null;accel=manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);mag=manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
                    if(accel!=null&&mag!=null&&register(accel)&&register(mag)){source="Magnetfeld + Beschleunigung";listening=true;}
                }
            }
        }catch(RuntimeException ignored){listening=false;}
        if(!listening){stopSensors();sourceLabel.setText("Kein geeigneter Sensor verfügbar.");unavailable("Kompass auf diesem Gerät nicht verfügbar.");return;}
        sourceLabel.setText(source+" · keine Standortabfrage");ui.postDelayed(staleCheck,500);
    }
    private void stopSensors(){
        listening=false;ui.removeCallbacks(staleCheck);
        if(manager!=null)try{manager.unregisterListener(this);}catch(RuntimeException ignored){}
        vector=null;accel=null;mag=null;
    }
    @Override protected void onPause(){
        stopSensors();unavailable("Kompass pausiert.");super.onPause();
    }
    @Override protected void onDestroy(){stopSensors();super.onDestroy();}
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){
        if(!listening)return;
        if(sensor==mag)magneticAccuracy=accuracy;
        if((sensor==vector||sensor==mag)&&accuracy<SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM)
            unavailable("Sensorstatus niedrig. Störquellen meiden und kalibrieren.");
    }
    @Override public void onSensorChanged(SensorEvent event){
        if(!listening||event==null)return;
        long now=SystemClock.elapsedRealtimeNanos();
        if(!CompassMath.fresh(now,event.timestamp)){unavailable("Veralteter Messwert. Bitte warten.");return;}
        if(event.sensor==vector){
            if(event.accuracy<SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM||
                (event.values.length>=5&&!CompassMath.headingEstimateUsable(event.values[4]))){
                unavailable("Richtung unzuverlässig. Handy in einer Acht bewegen.");return;
            }
            if(event.values.length<3){unavailable("Kein gültiger Drehvektor.");return;}
            for(int i=0;i<Math.min(event.values.length,4);i++)if(!Float.isFinite(event.values[i])){unavailable("Kein gültiger Drehvektor.");return;}
            try{SensorManager.getRotationMatrixFromVector(matrix,event.values);}
            catch(RuntimeException ignored){unavailable("Sensorwert nicht nutzbar.");return;}
            updateCompass(event.accuracy,event.timestamp);return;
        }
        if(event.sensor==accel){gravity=event.values.clone();gravityAt=event.timestamp;}
        else if(event.sensor==mag){field=event.values.clone();fieldAt=event.timestamp;magneticAccuracy=event.accuracy;}
        else return;
        if(!CompassMath.paired(now,gravityAt,fieldAt))return;
        if(magneticAccuracy<SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM||!CompassMath.fieldPlausible(field)){
            unavailable("Magnetfeld unzuverlässig. Abstand von Metall und Magneten halten.");return;
        }
        if(!CompassMath.gravityPlausible(gravity)){unavailable("Handy ruhig und möglichst flach halten.");return;}
        if(!SensorManager.getRotationMatrix(matrix,null,gravity,field)){
            unavailable("Richtung momentan nicht bestimmbar.");return;
        }
        updateCompass(magneticAccuracy,Math.min(gravityAt,fieldAt));
    }
    private void updateCompass(int accuracy,long sample){
        int rotation=getWindowManager().getDefaultDisplay().getRotation();
        int x=SensorManager.AXIS_X,y=SensorManager.AXIS_Y;
        switch(rotation){
            case Surface.ROTATION_90 -> {x=SensorManager.AXIS_Y;y=SensorManager.AXIS_MINUS_X;}
            case Surface.ROTATION_180 -> {x=SensorManager.AXIS_MINUS_X;y=SensorManager.AXIS_MINUS_Y;}
            case Surface.ROTATION_270 -> {x=SensorManager.AXIS_MINUS_Y;y=SensorManager.AXIS_X;}
        }
        if(!SensorManager.remapCoordinateSystem(matrix,x,y,remapped)||!CompassMath.flat(remapped[8])){
            unavailable("Handy flach halten, Bildschirm nach oben.");return;
        }
        SensorManager.getOrientation(remapped,orientation);
        double degrees=CompassMath.normalize(Math.toDegrees(orientation[0]));
        if(!Double.isFinite(degrees)){unavailable("Kein gültiger Kurs.");return;}
        if(rotation!=lastRotation){smoothed=Double.NaN;lastRotation=rotation;}
        smoothed=CompassMath.smooth(smoothed,degrees,0.28);
        lastValid=sample;
        heading.setText(CompassMath.rounded(smoothed)+"°  "+CompassMath.direction(smoothed));
        status.setText("Sensorstatus laut Android: "+(accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_HIGH?"hoch":"mittel"));
        status.setTextColor(MUTED);dial.showHeading(smoothed);
    }
}
