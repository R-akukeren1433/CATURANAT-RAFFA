package com.raff.caturanatraff;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class FloatingService extends Service {
    private WindowManager wm;
    private View bubble, panel;
    private WindowManager.LayoutParams bubbleParams, panelParams;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate() {
        super.onCreate();
        startForeground(21, notification());
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        addBubble();
    }

    private Notification notification() {
        String channel = "raff_float";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "Caturanat Raff", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        return new Notification.Builder(this, channel)
                .setContentTitle("Caturanat Raff aktif")
                .setContentText("Tombol 👀 siap digunakan")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private WindowManager.LayoutParams params(int w, int h, int gravity) {
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        return new WindowManager.LayoutParams(w, h, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
    }

    private void addBubble() {
        TextView b = new TextView(this);
        b.setText("👀"); b.setTextSize(27); b.setGravity(Gravity.CENTER);
        b.setBackground(shape(0xFF8B6242, 100));
        b.setElevation(dp(8));
        bubble = b;
        bubbleParams = params(dp(58), dp(58), Gravity.TOP | Gravity.START);
        bubbleParams.x = dp(12); bubbleParams.y = dp(180);
        b.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy; boolean moved;
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                if (e.getAction()==MotionEvent.ACTION_DOWN) {
                    sx=e.getRawX(); sy=e.getRawY(); ox=bubbleParams.x; oy=bubbleParams.y; moved=false; return true;
                }
                if (e.getAction()==MotionEvent.ACTION_MOVE) {
                    float dx=e.getRawX()-sx, dy=e.getRawY()-sy;
                    if (Math.abs(dx)>dp(4)||Math.abs(dy)>dp(4)) moved=true;
                    bubbleParams.x=ox+(int)dx; bubbleParams.y=oy+(int)dy;
                    wm.updateViewLayout(bubble,bubbleParams); return true;
                }
                if (e.getAction()==MotionEvent.ACTION_UP) { if (!moved) togglePanel(); return true; }
                return true;
            }
        });
        wm.addView(bubble, bubbleParams);
    }

    private void togglePanel() {
        if (panel != null) { wm.removeView(panel); panel=null; return; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14),dp(12),dp(14),dp(12));
        box.setBackground(shape(0xFFFFFDF8,18));
        box.setElevation(dp(12));
        TextView title = new TextView(this);
        title.setText("👀 Caturanat Raff");
        title.setTextColor(0xFF35291F); title.setTextSize(16); title.setTypeface(null,1);
        box.addView(title);
        TextView hint = new TextView(this);
        hint.setText("Ambil screenshot untuk meninjau posisi catur.");
        hint.setTextColor(0xFF76695B); hint.setTextSize(11);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.topMargin=dp(5); box.addView(hint,hp);
        Button snap = new Button(this); snap.setText("📷  Screenshot layar"); snap.setAllCaps(false);
        snap.setTextColor(Color.WHITE); snap.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF8B6242));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(48)); sp.topMargin=dp(9); box.addView(snap,sp);
        snap.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            i.putExtra("captureNow", true);
            startActivity(i);
            if(panel!=null){wm.removeView(panel);panel=null;}
        });
        Button close = new Button(this); close.setText("Tutup"); close.setAllCaps(false);
        box.addView(close); close.setOnClickListener(v->{if(panel!=null){wm.removeView(panel);panel=null;}});
        panel=box;
        panelParams=params(dp(250),-2,Gravity.TOP|Gravity.START);
        panelParams.x=Math.max(dp(8),bubbleParams.x-dp(180));
        panelParams.y=bubbleParams.y+dp(65);
        wm.addView(panel,panelParams);
    }

    @Override public int onStartCommand(Intent i,int flags,int id) { return START_STICKY; }
    @Override public void onDestroy() {
        if(wm!=null){try{if(panel!=null)wm.removeView(panel);if(bubble!=null)wm.removeView(bubble);}catch(Exception ignored){}}
        super.onDestroy();
    }
    @Override public android.os.IBinder onBind(Intent i){return null;}
}
