package com.custom.syncdate;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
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

        // 1. Блокируем перезапись цвета и шрифта у даты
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

        // 2. Хук на экран блокировки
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

                for (TextView tv : visibleTexts) {
                    if (tv.getTextSize() > largeThresholdPx && tv.getTextSize() > maxTextSize) {
                        maxTextSize = tv.getTextSize();
                        clockTv = tv;
                    }
                }

                if (clockTv == null) return true;

                // Читаем реальный цвет отрисовки из Paint часов, а при необходимости — живой акцент Material You (обоев)
                int paintColor = (clockTv.getPaint() != null) ? clockTv.getPaint().getColor() : clockTv.getCurrentTextColor();
                int liveColor = resolveLiveClockColor(clockTv.getContext(), paintColor);
                Typeface liveFont = clockTv.getTypeface();

                currentClockColor = liveColor;
                if (liveFont != null) {
                    currentClockFont = liveFont;
                }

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
                        if (tv.getPaint() != null && tv.getPaint().getColor() != liveColor) {
                            tv.getPaint().setColor(liveColor);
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

    private int resolveLiveClockColor(Context ctx, int rawColor) {
        int r = Color.red(rawColor);
        int g = Color.green(rawColor);
        int b = Color.blue(rawColor);
        // Если в TextView/Paint часов хранится нейтрально-серый цвет (r == g == b и не чисто белый),
        // берём живой акцентный цвет часов из системной палитры обоев (system_accent1_100)
        if (Math.abs(r - g) < 6 && Math.abs(g - b) < 6 && r < 230) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    return ctx.getColor(android.R.color.system_accent1_100);
                } catch (Throwable ignored) {
                }
            }
            TypedArray ta = ctx.obtainStyledAttributes(new int[]{android.R.attr.colorPrimary});
            int accent = ta.getColor(0, Color.WHITE);
            ta.recycle();
            return accent;
        }
        return Color.argb(255, r, g, b);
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
