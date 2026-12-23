package com.kustom.sb;

import android.util.TypedValue;
import android.view.View;
import android.view.ViewParent;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookLoadPackage {
    private XSharedPreferences prefs;
    private final Set<String> logged = new HashSet<>();

    private void reload() {
        if (prefs == null) {
            prefs = new XSharedPreferences("com.kustom.sb", MainActivity.PREFS);
            XposedBridge.log("KSB prefs terbaca=" + prefs.getFile().canRead());
        }
        prefs.reload();
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) throws Throwable {
        if (!lp.packageName.equals("com.android.systemui")) return;
        XposedBridge.log("KSB aktif di SystemUI");

        // layout() dipanggil untuk semua view, termasuk wadah seperti baterai dan wifi
        XposedHelpers.findAndHookMethod(View.class, "layout",
                int.class, int.class, int.class, int.class,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        View v = (View) param.thisObject;
                        String name = resName(v);
                        if (name == null) return;
                        logStatusBarView(v, name);
                        if (!isStatusItem(name)) return;
                        reload();

                        v.setTranslationX(prefs.getInt("x", 0));
                        v.setTranslationY(prefs.getInt("y", 0));

                        if (isIcon(name)) {
                            float s = prefs.getInt("icon", 100) / 100f;
                            v.setScaleX(s);
                            v.setScaleY(s);
                        }
                        if (v instanceof TextView) {
                            float sc = prefs.getInt("scale", 100) / 100f;
                            ((TextView) v).setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f * sc);
                        }
                    }
                });

        XposedHelpers.findAndHookMethod(TextView.class, "setText", CharSequence.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        TextView tv = (TextView) param.thisObject;
                        String name = resName(tv);
                        if (name == null) return;

                        if ("clock".equals(name)) {
                            reload();
                            String fmt = prefs.getString("clock_fmt", "HH.mm");
                            try {
                                param.args[0] = new SimpleDateFormat(fmt).format(new Date());
                            } catch (Exception ignored) {
                            }
                        } else if ("mobile_type".equals(name)) {
                            reload();
                            String lbl = prefs.getString("label_4g", "");
                            CharSequence cur = (CharSequence) param.args[0];
                            if (!lbl.isEmpty() && cur != null && cur.toString().matches("4G|LTE|5G|3G|H\\+")) {
                                param.args[0] = lbl;
                            }
                        }
                    }
                });
    }

    // Catat nama view di status bar, sekali per nama, untuk dicek di log LSPosed
    private void logStatusBarView(View v, String name) {
        ViewParent p = v.getParent();
        while (p != null) {
            if (p.getClass().getName().contains("StatusBar")) {
                if (logged.add(name)) {
                    XposedBridge.log("KSB view: " + name + " | " + v.getClass().getName());
                }
                return;
            }
            p = p.getParent();
        }
    }

    private String resName(View v) {
        try {
            if (v.getId() == View.NO_ID) return null;
            return v.getResources().getResourceEntryName(v.getId());
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isStatusItem(String n) {
        return n.equals("clock") || n.equals("wifi_combo") || n.equals("mobile_signal")
                || n.equals("mobile_type") || n.equals("battery") || n.equals("network_speed");
    }

    private boolean isIcon(String n) {
        return n.equals("wifi_combo") || n.equals("mobile_signal") || n.equals("battery");
    }
}
