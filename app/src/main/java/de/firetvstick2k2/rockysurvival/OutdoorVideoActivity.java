package de.firetvstick2k2.rockysurvival;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.FileDataSource;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.PlayerView;
import java.io.File;
import java.util.List;

/** Local-only version of the RMC DivX playback flow. An internal UUID, not an external URI,
 * selects a previously imported private copy. No network media sources or background service. */
@UnstableApi
public final class OutdoorVideoActivity extends Activity {
    static final String EXTRA_ID="video_id";
    private static final int PANEL=0xff23362a,SAND=0xffeadcc0;
    private static final float[] SPEED={.75f,1f,1.25f,1.5f,2f};
    private static final String[] ASPECT={"Anpassen","Füllen","Zoom"};
    private static final int[] RESIZE={AspectRatioFrameLayout.RESIZE_MODE_FIT,AspectRatioFrameLayout.RESIZE_MODE_FILL,AspectRatioFrameLayout.RESIZE_MODE_ZOOM};
    private final Handler main=new Handler(Looper.getMainLooper());
    private VideoStore store;
    private SharedPreferences resume;
    private List<VideoCatalog.Entry> queue;
    private int index,aspect=0,speed=1;
    private boolean texture=true,fullscreen,visible,firstFrame,hasVideo,selectedVideo,tracksKnown,failed,ended,firstStart=true,muted;
    private long position=-1,readySince=0;
    private float scale=1,panX=0,panY=0,lastX,lastY;
    private boolean touchingMulti;
    private int previousOrientation;
    private float previousBrightness;
    private PlayerView output;
    private ExoPlayer player;
    private FrameLayout root;
    private LinearLayout overlay;
    private TextView title,diagnosis;
    private Button aspectButton,speedButton,outputButton,fullscreenButton,muteButton,previousButton,nextButton;
    private final Runnable monitor=new Runnable(){
        @Override public void run(){
            if(!visible||player==null)return;
            if(player.isPlaying()&&tracksKnown&&!selectedVideo){
                diagnosis.setText("Keine unterstützte Videospur ausgewählt. Anderes Format prüfen.");diagnosis.setVisibility(View.VISIBLE);
            }else if(player.isPlaying()&&selectedVideo&&!firstFrame){
                if(readySince==0)readySince=android.os.SystemClock.elapsedRealtime();
                if(android.os.SystemClock.elapsedRealtime()-readySince>=7000){
                    diagnosis.setText("Ton läuft, aber noch kein Videobild gemeldet. Bildausgabe wechseln.");diagnosis.setVisibility(View.VISIBLE);
                    output.showController();
                }
            }else if(!failed){readySince=0;diagnosis.setVisibility(View.GONE);}
            updateWake();
            main.postDelayed(this,500);
        }
    };
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        store=new VideoStore(this);resume=getSharedPreferences("video_resume_v1",MODE_PRIVATE);
        previousOrientation=getRequestedOrientation();previousBrightness=getWindow().getAttributes().screenBrightness;
        String id=state==null?getIntent().getStringExtra(EXTRA_ID):state.getString(EXTRA_ID);
        try{
            queue=store.queueFor(id);index=-1;
            for(int i=0;i<queue.size();i++)if(queue.get(i).id().equals(id)){index=i;break;}
            if(index<0)throw new IllegalArgumentException("Video unavailable");
        }catch(Exception e){Toast.makeText(this,"Videokopie nicht gefunden.",Toast.LENGTH_LONG).show();finish();return;}
        if(state!=null){
            position=Math.max(0,state.getLong("position",0));texture=state.getBoolean("texture",true);
            fullscreen=state.getBoolean("fullscreen",false);aspect=Math.max(0,Math.min(2,state.getInt("aspect",0)));
            speed=Math.max(0,Math.min(SPEED.length-1,state.getInt("speed",1)));muted=state.getBoolean("muted",false);
            firstStart=false;
            previousOrientation=state.getInt("previousOrientation",ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            previousBrightness=state.getFloat("previousBrightness",-1f);
        }
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets a=insets.getInsets(WindowInsets.Type.displayCutout()|(fullscreen?0:WindowInsets.Type.systemBars()));
                v.setPadding(a.left,a.top,a.right,a.bottom);
            }else v.setPadding(insets.getSystemWindowInsetLeft(),fullscreen?0:insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),fullscreen?0:insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
        createOutput();
        createOverlay();
        applyFullscreen();
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Button button(String label,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(SAND);b.setMinHeight(dp(48));b.setTextSize(15);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(PANEL));b.setOnClickListener(v->{action.run();if(output!=null)output.showController();});return b;
    }
    private void createOutput(){
        PlayerView next=(PlayerView)getLayoutInflater().inflate(texture?R.layout.local_video_texture:R.layout.local_video_surface,root,false);
        if(output!=null){output.setPlayer(null);root.removeView(output);}
        output=next;root.addView(output,0,new FrameLayout.LayoutParams(-1,-1));
        output.setResizeMode(RESIZE[aspect]);output.setShowNextButton(false);output.setShowPreviousButton(false);
        output.setControllerVisibilityListener((PlayerView.ControllerVisibilityListener) visibility->{if(overlay!=null)overlay.setVisibility(visibility);});
        output.setPlayer(player);
        installGestures();
    }
    private void createOverlay(){
        overlay=new LinearLayout(this);overlay.setOrientation(LinearLayout.VERTICAL);overlay.setPadding(dp(6),dp(3),dp(6),dp(3));
        overlay.setBackgroundColor(0xa0132119);
        title=new TextView(this);title.setTextColor(SAND);title.setTextSize(16);title.setMaxLines(2);overlay.addView(title);
        HorizontalScrollView horizontal=new HorizontalScrollView(this);horizontal.setFillViewport(false);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setOrientation(LinearLayout.HORIZONTAL);
        fullscreenButton=button("Vollbild",()->{fullscreen=!fullscreen;applyFullscreen();});row.addView(fullscreenButton);
        previousButton=button("◀",()->change(-1));previousButton.setContentDescription("Vorheriges Video");row.addView(previousButton);
        nextButton=button("▶",()->change(1));nextButton.setContentDescription("Nächstes Video");row.addView(nextButton);
        aspectButton=button(ASPECT[aspect],()->{aspect=(aspect+1)%ASPECT.length;resetZoom();output.setResizeMode(RESIZE[aspect]);aspectButton.setText(ASPECT[aspect]);});row.addView(aspectButton);
        row.addView(button("Zoom +",()->{if(texture){scale=VideoPlaybackPolicy.zoom(scale,1.25f);transform();}else showHint("Für stufenlosen Zoom Texture-Bildausgabe wählen.");}));
        row.addView(button("Zoom −",()->{scale=VideoPlaybackPolicy.zoom(scale,.8f);transform();}));
        row.addView(button("Reset",()->resetZoom()));
        speedButton=button(SPEED[speed]+"×",()->{speed=(speed+1)%SPEED.length;if(player!=null)player.setPlaybackSpeed(SPEED[speed]);speedButton.setText(SPEED[speed]+"×");});row.addView(speedButton);
        muteButton=button(muted?"Ton an":"Stumm",()->{muted=!muted;if(player!=null)player.setVolume(muted?0f:1f);muteButton.setText(muted?"Ton an":"Stumm");});row.addView(muteButton);
        outputButton=button(texture?"Bild: Texture":"Bild: Surface",()->switchSurface());row.addView(outputButton);
        row.addView(button("Schließen",()->finish()));
        horizontal.addView(row);overlay.addView(horizontal);
        diagnosis=new TextView(this);diagnosis.setTextColor(0xffffb4a8);diagnosis.setTextSize(15);diagnosis.setVisibility(View.GONE);overlay.addView(diagnosis);
        root.addView(overlay,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        refreshTitle();
    }
    private void refreshTitle(){
        title.setText(queue.get(index).name()+"  ·  "+(index+1)+"/"+queue.size());
        previousButton.setEnabled(index>0);nextButton.setEnabled(index+1<queue.size());
    }
    private void showHint(String value){Toast.makeText(this,value,Toast.LENGTH_SHORT).show();}
    private void switchSurface(){
        texture=!texture;firstFrame=false;readySince=0;resetZoom();createOutput();
        outputButton.setText(texture?"Bild: Texture":"Bild: Surface");output.showController();
    }
    private void applyFullscreen(){
        if(fullscreen){
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        }else setRequestedOrientation(previousOrientation);
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c=getWindow().getInsetsController();
            if(c!=null){c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);if(fullscreen)c.hide(WindowInsets.Type.systemBars());else c.show(WindowInsets.Type.systemBars());}
        }else getWindow().getDecorView().setSystemUiVisibility(fullscreen?
            View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY:0);
        if(fullscreenButton!=null)fullscreenButton.setText(fullscreen?"Vollbild aus":"Vollbild");
        if(root!=null)root.requestApplyInsets();
    }
    @Override public void onConfigurationChanged(Configuration configuration){super.onConfigurationChanged(configuration);resetZoom();if(root!=null)root.requestApplyInsets();}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus&&fullscreen)applyFullscreen();}
    @Override public void onBackPressed(){if(fullscreen){fullscreen=false;applyFullscreen();}else super.onBackPressed();}
    @Override protected void onStart(){
        super.onStart();if(isFinishing()||root==null)return;
        visible=true;openCurrent(firstStart);firstStart=false;
        main.removeCallbacks(monitor);main.post(monitor);
    }
    private void openCurrent(boolean autoplay){
        releasePlayer();
        failed=false;ended=false;firstFrame=false;hasVideo=false;selectedVideo=false;tracksKnown=false;readySince=0;
        diagnosis.setVisibility(View.GONE);output.setCustomErrorMessage(null);resetZoom();
        try{
            VideoCatalog.Entry entry=queue.get(index);
            File file=store.file(entry).getCanonicalFile();
            File allowed=new File(getFilesDir(),"own_videos").getCanonicalFile();
            if(!allowed.equals(file.getParentFile())||!file.isFile()||file.length()!=entry.bytes())
                throw new java.io.IOException("Private copy unavailable");
            ExoPlayer next=new ExoPlayer.Builder(this,new DefaultRenderersFactory(this).setEnableDecoderFallback(true)).build();
            player=next;
            next.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true);
            next.setHandleAudioBecomingNoisy(true);next.setWakeMode(C.WAKE_MODE_NONE);
            next.setVolume(muted?0f:1f);next.setPlaybackSpeed(SPEED[speed]);
            next.addListener(new Player.Listener(){
                @Override public void onTracksChanged(Tracks tracks){
                    if(player!=next)return;tracksKnown=!tracks.getGroups().isEmpty();hasVideo=false;selectedVideo=false;
                    for(Tracks.Group g:tracks.getGroups())if(g.getType()==C.TRACK_TYPE_VIDEO){
                        hasVideo=true;selectedVideo|=g.isSelected();
                    }
                    updateWake();
                }
                @Override public void onRenderedFirstFrame(){
                    if(player!=next)return;firstFrame=true;diagnosis.setVisibility(View.GONE);updateWake();
                }
                @Override public void onIsPlayingChanged(boolean playing){if(player==next)updateWake();}
                @Override public void onPlaybackStateChanged(int state){
                    if(player!=next)return;
                    if(state==Player.STATE_ENDED){ended=true;savePosition();}
                    else if(state==Player.STATE_READY&&next.getCurrentPosition()<next.getDuration()-2000)ended=false;
                    updateWake();
                }
                @Override public void onPlayerError(PlaybackException error){
                    if(player!=next)return;failed=true;diagnosis.setText("Wiedergabefehler: "+error.getErrorCodeName());diagnosis.setVisibility(View.VISIBLE);
                    output.showController();updateWake();
                }
            });
            output.setPlayer(next);
            // Progressive extractors and a local FileDataSource, not a network-aware factory.
            next.setMediaSource(new ProgressiveMediaSource.Factory(new FileDataSource.Factory()).createMediaSource(MediaItem.fromUri(Uri.fromFile(file))));
            long target=position>=0?position:resume.getLong(entry.id(),0L);
            if(target>0)next.seekTo(target);
            next.prepare();next.setPlayWhenReady(autoplay);
            output.showController();
        }catch(Exception|LinkageError e){
            releasePlayer();failed=true;diagnosis.setText("Lokales Video konnte nicht geöffnet werden.");diagnosis.setVisibility(View.VISIBLE);output.showController();
        }
    }
    private void change(int delta){
        int next=index+delta;if(next<0||next>=queue.size())return;
        savePosition();releasePlayer();index=next;position=-1;refreshTitle();openCurrent(true);
    }
    private void savePosition(){
        if(player==null||queue==null)return;
        long duration=player.getDuration(),current=player.getCurrentPosition();
        // Preserve a prior valid checkpoint if loading/initialization failed before duration was known.
        if(duration>0){
            position=VideoPlaybackPolicy.checkpoint(current,duration,ended);
            resume.edit().putLong(queue.get(index).id(),position).apply();
        }
    }
    private void updateWake(){
        boolean keep=player!=null&&VideoPlaybackPolicy.keepAwake(visible,hasVideo&&selectedVideo,failed,player.isPlaying(),
            player.getPlayWhenReady(),player.getPlaybackState()==Player.STATE_BUFFERING);
        if(keep)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    @Override protected void onPause(){
        visible=false;savePosition();if(player!=null)player.pause();updateWake();super.onPause();
    }
    @Override protected void onResume(){super.onResume();if(root!=null){visible=true;main.removeCallbacks(monitor);main.post(monitor);updateWake();}}
    @Override protected void onStop(){visible=false;main.removeCallbacks(monitor);savePosition();releasePlayer();super.onStop();}
    private void releasePlayer(){
        ExoPlayer old=player;player=null;
        if(output!=null)output.setPlayer(null);
        if(old!=null)old.release();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    @Override protected void onDestroy(){
        main.removeCallbacksAndMessages(null);releasePlayer();
        WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=previousBrightness;getWindow().setAttributes(p);
        super.onDestroy();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        savePosition();super.onSaveInstanceState(state);
        if(queue!=null&&index>=0){state.putString(EXTRA_ID,queue.get(index).id());state.putLong("position",Math.max(0,position));}
        state.putBoolean("texture",texture);state.putBoolean("fullscreen",fullscreen);state.putBoolean("muted",muted);
        state.putInt("aspect",aspect);state.putInt("speed",speed);
        state.putInt("previousOrientation",previousOrientation);state.putFloat("previousBrightness",previousBrightness);
    }
    private void resetZoom(){scale=1;panX=panY=0;transform();}
    private void transform(){
        if(output==null||!texture)return;
        View surface=output.getVideoSurfaceView();if(surface==null)return;
        panX=VideoPlaybackPolicy.pan(panX,surface.getWidth(),scale);panY=VideoPlaybackPolicy.pan(panY,surface.getHeight(),scale);
        surface.setScaleX(scale);surface.setScaleY(scale);surface.setTranslationX(panX);surface.setTranslationY(panY);
    }
    private void installGestures(){
        // Native controller buttons receive touch separately; gestures are on the picture only.
        View surface=output.getVideoSurfaceView();if(surface==null)return;
        ScaleGestureDetector pinch=new ScaleGestureDetector(this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){
                if(!texture)return false;scale=VideoPlaybackPolicy.zoom(scale,d.getScaleFactor());transform();return true;
            }
        });
        GestureDetector gestures=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
            @Override public boolean onDown(MotionEvent e){return true;}
            @Override public boolean onSingleTapConfirmed(MotionEvent e){
                if(output.isControllerFullyVisible())output.hideController();else output.showController();return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e){
                if(player!=null&&player.isCurrentMediaItemSeekable()&&player.getDuration()>0){
                    player.seekTo(VideoPlaybackPolicy.seek(player.getCurrentPosition(),e.getX()<surface.getWidth()/2f?-10000:10000,player.getDuration()));
                    output.showController();return true;
                }return false;
            }
            @Override public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
                if(a==null||touchingMulti||pinch.isInProgress()||Math.abs(dy)<Math.abs(dx))return false;
                if(a.getX()<surface.getWidth()*.18f){
                    WindowManager.LayoutParams p=getWindow().getAttributes();
                    float current=p.screenBrightness<0?.5f:p.screenBrightness;
                    p.screenBrightness=Math.max(.05f,Math.min(1,current-dy/Math.max(1,surface.getHeight())));
                    getWindow().setAttributes(p);return true;
                }
                if(a.getX()>surface.getWidth()*.82f){
                    AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
                    if(am!=null&&Math.abs(dy)>dp(12)){
                        int n=am.getStreamVolume(AudioManager.STREAM_MUSIC)+(dy<0?1:-1);
                        am.setStreamVolume(AudioManager.STREAM_MUSIC,Math.max(0,Math.min(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC),n)),0);
                    }return true;
                }
                return false;
            }
        });
        surface.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();touchingMulti=false;}
            if(e.getPointerCount()>1)touchingMulti=true;
            pinch.onTouchEvent(e);
            if(texture&&scale>1f&&e.getActionMasked()==MotionEvent.ACTION_MOVE&&e.getPointerCount()==1&&!pinch.isInProgress()&&!touchingMulti){
                panX+=e.getX()-lastX;panY+=e.getY()-lastY;transform();
            }else if(!touchingMulti&&scale<=1f)gestures.onTouchEvent(e);
            lastX=e.getX();lastY=e.getY();
            if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){
                if(texture&&scale>1f&&!touchingMulti&&e.getActionMasked()==MotionEvent.ACTION_UP)output.showController();
                touchingMulti=false;
            }
            return true;
        });
    }
}
