package id.raas.meetscore;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;

/** Panel MeetScore yang menempel di atas aplikasi lain. */
public class PanelService extends Service {
    private final Handler main = new Handler(Looper.getMainLooper());
    private WindowManager windows;
    private WindowManager.LayoutParams params;
    private LinearLayout panel;
    private WebView web;
    private Button size, move, close;
    private boolean small, top;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        showNotification();
        if (panel == null) createPanel();
        else setSmall(false);
        return START_NOT_STICKY;
    }

    private void showNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("panel", "Panel MeetScore",
                NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "panel")
                .setSmallIcon(android.R.drawable.ic_menu_edit)
                .setContentTitle("MeetScore aktif")
                .setContentIntent(open)
                .build());
    }

    private void createPanel() {
        windows = getSystemService(WindowManager.class);

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.WHITE);

        LinearLayout bar = new LinearLayout(this);
        size = button("Kecilkan", () -> setSmall(!small));
        move = button("Ke atas", () -> {
            top = !top;
            move.setText(top ? "Ke bawah" : "Ke atas");
            apply();
        });
        close = button("Tutup", () -> stopSelf());
        bar.addView(size);
        bar.addView(move);
        bar.addView(close);
        panel.addView(bar);

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        web.loadUrl("file:///android_asset/index.html");
        panel.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        params = new WindowManager.LayoutParams(0, 0,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, 0, PixelFormat.TRANSLUCENT);
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        layout();
        windows.addView(panel, params);
    }

    private Button button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void layout() {
        // FLAG_SECURE: isi panel tidak ikut tangkapan layar atau share screen
        int flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_SECURE;
        if (small) flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        params.flags = flags;
        params.width = small ? WindowManager.LayoutParams.WRAP_CONTENT : WindowManager.LayoutParams.MATCH_PARENT;
        params.height = small ? WindowManager.LayoutParams.WRAP_CONTENT
                : (int) (getResources().getDisplayMetrics().heightPixels * 0.55);
        params.gravity = (top ? Gravity.TOP : Gravity.BOTTOM) | Gravity.END;
    }

    private void apply() {
        layout();
        windows.updateViewLayout(panel, params);
    }

    private void setSmall(boolean value) {
        small = value;
        int visible = small ? View.GONE : View.VISIBLE;
        web.setVisibility(visible);
        move.setVisibility(visible);
        close.setVisibility(visible);
        size.setText(small ? "MeetScore" : "Kecilkan");
        apply();
    }

    @Override
    public void onDestroy() {
        if (panel != null) {
            windows.removeView(panel);
            web.destroy();
            panel = null;
        }
        super.onDestroy();
    }

    /** Dipanggil dari index.html (hanya halaman lokal di dalam APK yang dimuat). */
    private class Bridge {
        @JavascriptInterface
        public void copy(String text) {
            main.post(() -> getSystemService(ClipboardManager.class)
                    .setPrimaryClip(ClipData.newPlainText("MeetScore", text)));
        }

        @JavascriptInterface
        public void share(String text) {
            main.post(() -> {
                setSmall(true);
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(send, "Bagikan hasil").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            });
        }
    }
}
