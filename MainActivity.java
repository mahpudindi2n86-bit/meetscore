package id.raas.meetscore;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private EditText link;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        TextView info = new TextView(this);
        info.setText("Tempel link atau kode Google Meet, lalu ketuk Mulai Wawancara.");
        info.setTextSize(16);
        box.addView(info);

        link = new EditText(this);
        link.setHint("abc-defg-hij");
        link.setSingleLine(true);
        box.addView(link);

        box.addView(button("Mulai Wawancara", () -> {
            String url = meetUrl(link.getText().toString());
            if (url == null) toast("Link atau kode Meet tidak dikenali.");
            else start(url);
        }));
        box.addView(button("Buat Meet Baru", () -> start("https://meet.google.com/new")));
        box.addView(button("Buka Panel Saja", () -> start(null)));
        setContentView(box);
    }

    private Button button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private static String meetUrl(String text) {
        Matcher m = Pattern.compile("(?:meet\\.google\\.com/|^\\s*)([a-z]{3})-?([a-z]{4})-?([a-z]{3})(?![a-z-])",
                Pattern.CASE_INSENSITIVE).matcher(text);
        if (!m.find()) return null;
        return ("https://meet.google.com/" + m.group(1) + "-" + m.group(2) + "-" + m.group(3)).toLowerCase();
    }

    private void start(String url) {
        if (!Settings.canDrawOverlays(this)) {
            toast("Izinkan MeetScore tampil di atas aplikasi lain, lalu kembali ke sini.");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        startForegroundService(new Intent(this, PanelService.class));
        if (url == null) {
            moveTaskToBack(true);
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            toast("Aplikasi Google Meet atau browser tidak ditemukan.");
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
