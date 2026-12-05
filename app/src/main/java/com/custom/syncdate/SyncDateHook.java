package com.custom.syncdate;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class SyncDateHook implements IXposedHookLoadPackage {

    private static boolean loggedOnce = false;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!lpparam.packageName.equals("com.android.systemui")) return;

        String[] rootClasses = {
                "com.android.systemui.keyguard.ui.view.KeyguardRootView",
                "com.android.systemui.shade.NotificationShadeWindowView"
        };

        for (String clsName : rootClasses) {
            try {
                Class<?> clazz = XposedHelpers.findClass(clsName, lpparam.classLoader);
                XposedBridge.hookAllMethods(clazz, "onAttachedToWindow", new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (param.thisObject instanceof ViewGroup) {
                            attachDateSync((ViewGroup) param.thisObject);
                        }
                    }
                });
            } catch (Throwable ignored) {
            }
        }
    }

    private void attachDateSync(final ViewGroup root) {
        if ("syncdate_attached".equals(root.getTag())) return;
        root.setTag("syncdate_attached");
        final Context context = root.getContext();
        final float largeThresholdPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 32f, context.getResources().getDisplayMetrics());
        final float statusBarLimitPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 45f, context.getResources().getDisplayMetrics());

        root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                List<TextView> visibleTexts = new ArrayList<>();
                collectVisibleTextViews(root, visibleTexts);

                TextView clockTv = null;
                float maxTextSize = 0f;

                // 1. Ищем крупные часы на экране блокировки (самый крупный шрифт > 32sp)
                for (TextView tv : visibleTexts) {
                    if (tv.getTextSize() > largeThresholdPx && tv.getTextSize() > maxTextSize) {
                        maxTextSize = tv.getTextSize();
                        clockTv = tv;
                    }
                }

                if (clockTv == null) return true;

                int clockColor = clockTv.getCurrentTextColor();
                Typeface clockFont = clockTv.getTypeface();

                int[] clockLoc = new int[2];
                clockTv.getLocationOnScreen(clockLoc);
                int clockBottom = clockLoc[1] + clockTv.getHeight();

                if (!loggedOnce) {
                    loggedOnce = true;
                    XposedBridge.log("SyncDate: Найден clock=" + getEntryName(clockTv)
                            + " (" + clockTv.getClass().getSimpleName() + "), color=" + Integer.toHexString(clockColor));
                }

                // 2. Применяем цвет и шрифт часов ко всем текстовым элементам даты/погоды сразу под часами
                for (TextView tv : visibleTexts) {
                    if (tv == clockTv) continue;
                    if (tv.getTextSize() >= largeThresholdPx) continue;

                    int[] loc = new int[2];
                    tv.getLocationOnScreen(loc);
                    int topY = loc[1];

                    // Исключаем верхний статус-бар и ищем дату/smartspace рядом с часами (в пределах 160dp от низа часов)
                    if (topY > statusBarLimitPx && Math.abs(topY - clockBottom) < TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_DIP, 180f, context.getResources().getDisplayMetrics())) {

                        if (tv.getCurrentTextColor() != clockColor) {
                            tv.setTextColor(clockColor);
                        }
                        if (clockFont != null && tv.getTypeface() != clockFont) {
                            tv.setTypeface(clockFont);
                        }
                    }
                }
                return true;
            }
        });
    }

    private void collectVisibleTextViews(View v, List<TextView> out) {
        if (v == null || v.getVisibility() != View.VISIBLE || v.getAlpha() <= 0.05f) return;
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            if (tv.getText() != null && tv.getText().toString().trim().length() > 0 && tv.getWidth() > 0) {
                out.add(tv);
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                collectVisibleTextViews(vg.getChildAt(i), out);
            }
        }
    }

    private String getEntryName(View v) {
        if (v.getId() == View.NO_ID) return "no_id";
        try {
            return v.getResources().getResourceEntryName(v.getId());
        } catch (Exception e) {
            return "unknown";
        }
    }
}
