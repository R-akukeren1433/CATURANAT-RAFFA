package com.raff.caturanatraff;

import android.app.Activity;
import android.content.*;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.graphics.BitmapFactory;
import android.view.*;
import android.widget.*;
import java.io.File;

public class MainActivity extends Activity {
    private static final int REQ_OVERLAY = 100;
    private static final int REQ_CAPTURE = 101;
    private ImageView preview;
    private TextView status;
    private BroadcastReceiver receiver;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        if (getIntent().getBooleanExtra("captureNow", false)) getWindow().getDecorView().postDelayed(this::requestCapture, 350);
        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                String path = i.getStringExtra("path");
                if (path != null) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = 2;
                    preview.setImageBitmap(BitmapFactory.decodeFile(path, options));
                    status.setText("Screenshot berhasil diambil. Tahap berikutnya: deteksi papan catur.");
                }
            }
        };
        IntentFilter filter = new IntentFilter(CaptureService.ACTION_CAPTURED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(20));
        page.setBackgroundColor(0xFFF7F3EB);

        TextView title = new TextView(this);
        title.setText("👀  Caturanat Raff");
        title.setTextColor(0xFF35291F);
        title.setTextSize(27);
        title.setTypeface(null, 1);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("FLOATING CHESS ASSISTANT");
        subtitle.setTextColor(0xFF8B6242);
        subtitle.setTextSize(11);
        subtitle.setLetterSpacing(0.16f);
        page.addView(subtitle);

        status = new TextView(this);
        status.setText("Aktifkan izin overlay untuk menampilkan tombol 👀 di atas aplikasi lain.");
        status.setTextColor(0xFF65594D);
        status.setTextSize(14);
        status.setPadding(0, dp(22), 0, dp(16));
        page.addView(status);

        Button overlay = makeButton("① Aktifkan izin tampil di atas aplikasi lain");
        overlay.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(i, REQ_OVERLAY);
            } else startFloating();
        });
        page.addView(overlay);

        Button capture = makeButton("② Ambil screenshot layar");
        capture.setOnClickListener(v -> requestCapture());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(52));
        cp.topMargin = dp(10);
        page.addView(capture, cp);

        TextView info = new TextView(this);
        info.setText("Cara pakai\\n1. Aktifkan izin overlay.\\n2. Tekan tombol 👀 untuk membuka panel kecil.\\n3. Tekan Screenshot dan setujui izin berbagi layar Android.\\n4. Screenshot akan tampil di bawah.\\n\\nCatatan: versi awal ini menguji tombol mengambang dan screenshot. Pembacaan posisi bidak, Stockfish, serta garis hijau/kuning/merah belum dipasang.");
        info.setTextColor(0xFF75695D);
        info.setTextSize(13);
        info.setLineSpacing(dp(4), 1f);
        info.setPadding(0, dp(18), 0, dp(16));
        page.addView(info);

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackgroundColor(0xFFE9E0D4);
        page.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(13);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF8B6242));
        return b;
    }

    private void startFloating() {
        Intent i = new Intent(this, FloatingService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        status.setText("Tombol 👀 aktif. Coba buka aplikasi lain.");
    }

    private void requestCapture() {
        MediaProjectionManager mpm = (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAPTURE);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == REQ_OVERLAY) {
            if (Settings.canDrawOverlays(this)) startFloating();
            else status.setText("Izin overlay belum diberikan.");
        } else if (request == REQ_CAPTURE) {
            if (result == RESULT_OK && data != null) {
                Intent i = new Intent(this, CaptureService.class);
                i.putExtra("resultCode", result);
                i.putExtra("data", data);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
                status.setText("Mengambil screenshot layar…");
            } else status.setText("Izin screenshot dibatalkan.");
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getBooleanExtra("captureNow", false)) {
            getWindow().getDecorView().postDelayed(this::requestCapture, 250);
        }
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override protected void onDestroy() {
        if (receiver != null) unregisterReceiver(receiver);
        super.onDestroy();
    }
}
