package com.kustom.sb;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    public static final String PREFS = "kustom_sb";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences p = getSharedPreferences(PREFS, MODE_WORLD_READABLE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = 40;
        root.setPadding(pad, pad, pad, pad);

        addSlider(root, "Posisi X (px)", "x", -200, 200, 0, p);
        addSlider(root, "Posisi Y (px)", "y", -200, 200, 0, p);
        addSlider(root, "Ukuran teks (%)", "scale", 50, 200, 100, p);
        addSlider(root, "Ukuran ikon (%)", "icon", 50, 200, 100, p);
        addEdit(root, "Format jam (contoh HH.mm)", "clock_fmt", "HH.mm", p);
        addEdit(root, "Label 4G (kosong = asli)", "label_4g", "4.5G", p);

        Button restart = new Button(this);
        restart.setText("Terapkan (restart SystemUI)");
        restart.setOnClickListener(v -> {
            try {
                Runtime.getRuntime().exec(new String[]{"su", "-c", "killall com.android.systemui"});
            } catch (Exception ignored) {
            }
        });
        root.addView(restart);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    private void addSlider(LinearLayout root, String label, String key, int min, int max, int def, SharedPreferences p) {
        TextView t = new TextView(this);
        SeekBar s = new SeekBar(this);
        s.setMax(max - min);
        int cur = p.getInt(key, def);
        s.setProgress(cur - min);
        t.setText(label + ": " + cur);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int pr, boolean fromUser) {
                int v = pr + min;
                p.edit().putInt(key, v).apply();
                t.setText(label + ": " + v);
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        root.addView(t);
        root.addView(s);
    }

    private void addEdit(LinearLayout root, String label, String key, String def, SharedPreferences p) {
        TextView t = new TextView(this);
        t.setText(label);
        EditText e = new EditText(this);
        e.setText(p.getString(key, def));
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                p.edit().putString(key, s.toString()).apply();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        root.addView(t);
        root.addView(e);
    }
}
