package com.raff.caturanatraff;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import java.io.*;

public class CaptureService extends Service {
    public static final String ACTION_CAPTURED = "com.raff.caturanatraff.CAPTURED";
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private Handler handler;
    private boolean saved=false;

    @Override public void onCreate() {
        super.onCreate();
        HandlerThread thread=new HandlerThread("screen-capture");
        thread.start(); handler=new Handler(thread.getLooper());
    }

    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if(intent==null){stopSelf();return START_NOT_STICKY;}
        Notification n;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel=new NotificationChannel("raff_capture","Screen capture",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
            n=new Notification.Builder(this,"raff_capture")
                    .setContentTitle("Caturanat Raff")
                    .setContentText("Mengambil screenshot yang Anda izinkan")
                    .setSmallIcon(android.R.drawable.ic_menu_camera).build();
        } else {
            n=new Notification.Builder(this)
                    .setContentTitle("Caturanat Raff")
                    .setContentText("Mengambil screenshot yang Anda izinkan")
                    .setSmallIcon(android.R.drawable.ic_menu_camera).build();
        }
        if(Build.VERSION.SDK_INT>=29) startForeground(22,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        else startForeground(22,n);

        int result=intent.getIntExtra("resultCode",0);
        Intent data=intent.getParcelableExtra("data");
        if(data==null){stopSelf();return START_NOT_STICKY;}
        MediaProjectionManager manager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        projection=manager.getMediaProjection(result,data);
        projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},handler);

        int width=getResources().getDisplayMetrics().widthPixels;
        int height=getResources().getDisplayMetrics().heightPixels;
        int density=getResources().getDisplayMetrics().densityDpi;
        reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,2);
        display=projection.createVirtualDisplay("CaturanatRaffCapture",width,height,density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
        reader.setOnImageAvailableListener(r->saveImage(),handler);
        handler.postDelayed(()->{if(!saved)stopSelf();},3500);
        return START_NOT_STICKY;
    }

    private void saveImage() {
        if(saved)return;
        Image image=null;
        try {
            image=reader.acquireLatestImage();
            if(image==null)return;
            Image.Plane plane=image.getPlanes()[0];
            android.graphics.Rect crop=image.getCropRect();
            int pixelStride=plane.getPixelStride(), rowStride=plane.getRowStride();
            int rowPadding=rowStride-pixelStride*image.getWidth();
            Bitmap full=Bitmap.createBitmap(image.getWidth()+rowPadding/pixelStride,image.getHeight(),Bitmap.Config.ARGB_8888);
            full.copyPixelsFromBuffer(plane.getBuffer());
            Bitmap bitmap=Bitmap.createBitmap(full,crop.left,crop.top,crop.width(),crop.height());
            full.recycle();
            File out=new File(getCacheDir(),"latest-screen.png");
            try(FileOutputStream stream=new FileOutputStream(out)){bitmap.compress(Bitmap.CompressFormat.PNG,90,stream);}
            bitmap.recycle(); saved=true;
            Intent done=new Intent(ACTION_CAPTURED);
            done.setPackage(getPackageName());
            done.putExtra("path",out.getAbsolutePath());
            sendBroadcast(done);
            stopSelf();
        } catch(Exception ignored) { stopSelf(); }
        finally { if(image!=null)image.close(); }
    }

    @Override public void onDestroy() {
        if(display!=null)display.release();
        if(reader!=null)reader.close();
        if(projection!=null)projection.stop();
        super.onDestroy();
    }
    @Override public android.os.IBinder onBind(Intent i){return null;}
}
