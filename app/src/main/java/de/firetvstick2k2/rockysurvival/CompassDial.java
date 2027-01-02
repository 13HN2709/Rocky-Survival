package de.firetvstick2k2.rockysurvival;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;

/** Offline compass rose: fixed direction marker, rotating cardinal bearings. */
final class CompassDial extends View {
    private static final int PANEL=0xff23362a,OLIVE=0xff4a603d,SAND=0xffeadcc0,MUTED=0xffbdc8b3,
        ORANGE=0xffffb46b,RED=0xffffb4a8;
    private static final String[] DIRECTIONS={"N","NO","O","SO","S","SW","W","NW"};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private double heading=Double.NaN;
    private final float density;
    CompassDial(Context context){
        super(context);density=getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription("Kompass ohne gültigen Messwert");
    }
    void showHeading(double value){
        int previous=CompassMath.rounded(heading);heading=value;
        int now=CompassMath.rounded(heading);
        if(previous!=now)setContentDescription(now<0?"Kompass ohne gültigen Messwert":"Magnetischer Kurs "+now+" Grad "+CompassMath.direction(value));
        invalidate();
    }
    private void color(int c,Paint.Style style,float stroke){
        p.setColor(c);p.setStyle(style);p.setStrokeWidth(stroke);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)-12*density;
        if(r<=15*density)return;
        color(PANEL,Paint.Style.FILL,1);canvas.drawCircle(cx,cy,r,p);
        color(OLIVE,Paint.Style.STROKE,2*density);canvas.drawCircle(cx,cy,r,p);
        boolean valid=Double.isFinite(heading);
        if(!valid){
            p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(20*density);
            color(MUTED,Paint.Style.FILL,1);canvas.drawText("Kein Messwert",cx,cy,p);return;
        }
        // Draw bearing ticks and labels in screen coordinates so the letters remain upright.
        for(int bearing=0;bearing<360;bearing+=5){
            double angle=Math.toRadians(bearing-heading);
            float sin=(float)Math.sin(angle),cos=(float)Math.cos(angle);
            float outer=r-5*density,inner=outer-(bearing%45==0?14:bearing%10==0?9:5)*density;
            color(bearing==0?RED: bearing%45==0?SAND:MUTED,Paint.Style.STROKE,bearing%45==0?2*density:density);
            canvas.drawLine(cx+inner*sin,cy-inner*cos,cx+outer*sin,cy-outer*cos,p);
        }
        float labelR=r-34*density;
        p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(Math.max(12*density,Math.min(18*density,r/6.5f)));
        for(int i=0;i<8;i++){
            double angle=Math.toRadians(i*45-heading);
            color(i==0?RED:SAND,Paint.Style.FILL,1);
            canvas.drawText(DIRECTIONS[i],cx+labelR*(float)Math.sin(angle),cy-labelR*(float)Math.cos(angle)-(p.ascent()+p.descent())/2,p);
        }
        // Fixed mark at handset top; the central number is redundant for accessibility.
        color(ORANGE,Paint.Style.FILL,1);
        Path path=new Path();path.moveTo(cx,cy-r+3*density);path.lineTo(cx-7*density,cy-r+19*density);
        path.lineTo(cx+7*density,cy-r+19*density);path.close();canvas.drawPath(path,p);
        color(ORANGE,Paint.Style.FILL,1);canvas.drawCircle(cx,cy,4*density,p);
        color(SAND,Paint.Style.STROKE,density);canvas.drawCircle(cx,cy,r*.43f,p);
    }
}
