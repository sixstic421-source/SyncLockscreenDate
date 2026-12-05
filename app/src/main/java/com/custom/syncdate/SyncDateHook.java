package com.custom.syncdate;

import android.content.Context;
import android.graphics.Color;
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

    private static volatile int currentClockColor = Color.TRANSPARENT;
    private static volatile Typeface currentClockFont = null;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!lpparam.packageName.equals("com.android.systemui")) return;

        // 1. Перехватываем попытки системы вернуть дате старый серый цвет или другой шрифт
        XposedBridge.hookAllMethods(TextView.class, "setTextColor", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.thisObject instanceof TextView) {
                    TextView tv = (TextView) param.thisObject;
                    if ("ios8_synced_date".equals(tv.getTag()) && currentClockColor != Color.TRANSPARENT) {
                        if (param.args.length == 1 && param.args[0] instanceof Integer) {
                            param.args[0] = currentClockColor;
                        }
                    }
                }
            }
        });

        XposedBridge.hookAllMethods(TextView.class, "setTypeface", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.thisObject instanceof TextView) {
                    TextView tv = (TextView) param.thisObject;
                    if ("ios8_synced_date".equals(tv.getTag()) && currentClockFont != null) {
                        if (param.args.length >= 1) {
                            param.args[0] = currentClockFont;
                        }
                    }
                }
            }
        });

        // 2. Отслеживаем актуальный цвет и шрифт часов на экране блокировки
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
                            attachDynamicDateSync((ViewGroup) param.thisObject);
                        }
                    }
                });
            } catch (Throwable ignored) {
            }
        }
    }

    private void attachDynamicDateSync(final ViewGroup root) {
        if ("syncdate_attached".equals(root.getTag())) return;
        root.setTag("syncdate_attached");
        final Context context = root.getContext();

        final float largeThresholdPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 32f, context.getResources().getDisplayMetrics());
        final float statusBarLimitPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 42f, context.getResources().getDisplayMetrics());

        root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                int screenHeight = context.getResources().getDisplayMetrics().heightPixels;
                float bottomLimitPx = screenHeight * 0.85f;

                List<TextView> visibleTexts = new ArrayList<>();
                collectVisibleTextViews(root, visibleTexts);

                TextView clockTv = null;
                float maxTextSize = 0f;

                // Динамически находим текущие часы на экране блокировки
                for (TextView tv : visibleTexts) {
                    if (tv.getTextSize() > largeThresholdPx && tv.getTextSize() > maxTextSize) {
                        maxTextSize = tv.getTextSize();
                        clockTv = tv;
                    }
                }

                if (clockTv == null) return true;

                // Считываем живой цвет часов (адаптируется под любые обои, тему и циферблат)
                int rawColor = clockTv.getCurrentTextColor();
                int liveColor = Color.argb(255, Color.red(rawColor), Color.green(rawColor), Color.blue(rawColor));
                Typeface liveFont = clockTv.getTypeface();

                currentClockColor = liveColor;
                if (liveFont != null) {
                    currentClockFont = liveFont;
                }

                // Применяем актуальный цвет и шрифт часов к дате на её родном месте
                for (TextView tv : visibleTexts) {
                    if (tv == clockTv) continue;
                    if (tv.getTextSize() >= largeThresholdPx) continue;

                    int[] loc = new int[2];
                    tv.getLocationOnScreen(loc);
                    int topY = loc[1];

                    if (topY > statusBarLimitPx && topY < bottomLimitPx) {
                        if (!"ios8_synced_date".equals(tv.getTag())) {
                            tv.setTag("ios8_synced_date");
                        }
                        if (tv.getCurrentTextColor() != liveColor) {
                            tv.setTextColor(liveColor);
                        }
                        if (liveFont != null && tv.getTypeface() != liveFont) {
                            tv.setTypeface(liveFont);
                        }
                        tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
                        if (tv.getAlpha() < 0.95f && tv.getAlpha() > 0.2f) {
                            tv.setAlpha(1.0f);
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
}
