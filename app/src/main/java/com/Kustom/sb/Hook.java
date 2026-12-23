package com.kustom.sb;

import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookLoadPackage {
    private XSharedPreferences prefs;

    private void reload() {
        if (prefs == null) {
            prefs = new XSharedPreferences("com.kustom.sb", MainActivity.PREFS);
            prefs.makeWorldReadable();
        }
        prefs.reload();
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) throws Throwable {
        if (!lp.packageName.equals("com.android.systemui")) return;

        XposedHelpers.findAndHookMethod(View.class, "onLayout",
                boolean.class, int.class, int.class, int.class, int.class,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        View v = (View) param.thisObject;
                        String name = resName(v);
                        if (name == null || !isStatusItem(name)) return;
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
                        reload();

                        if ("clock".equals(name)) {
                            String fmt = prefs.getString("clock_fmt", "HH.mm");
                            try {
                                param.args[0] = new SimpleDateFormat(fmt).format(new Date());
                            } catch (Exception ignored) {
                            }
                        } else if ("mobile_type".equals(name)) {
                            String lbl = prefs.getString("label_4g", "");
                            CharSequence cur = (CharSequence) param.args[0];
                            if (!lbl.isEmpty() && cur != null && cur.toString().matches("4G|LTE|5G|3G|H\\+")) {
                                param.args[0] = lbl;
                            }
                        }
                    }
                });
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
