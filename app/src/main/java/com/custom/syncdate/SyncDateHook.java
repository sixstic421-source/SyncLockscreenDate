package com.custom.syncdate;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class SyncDateHook implements IXposedHookLoadPackage {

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

        final int clockId = context.getResources().getIdentifier("lockscreen_clock_view", "id", "com.android.systemui");
        final int dateSmartspaceId = context.getResources().getIdentifier("date_smartspace_view", "id", "com.android.systemui");
        final int sliceViewId = context.getResources().getIdentifier("keyguard_slice_view", "id", "com.android.systemui");

        root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                TextView clockTv = findFirstTextView(clockId != 0 ? root.findViewById(clockId) : null);
                if (clockTv == null) return true;

                int clockColor = clockTv.getCurrentTextColor();
                Typeface clockFont = clockTv.getTypeface();

                if (dateSmartspaceId != 0) {
                    applyStyleRecursive(root.findViewById(dateSmartspaceId), clockColor, clockFont);
                }
                if (sliceViewId != 0) {
                    applyStyleRecursive(root.findViewById(sliceViewId), clockColor, clockFont);
                }
                return true;
            }
        });
    }

    private TextView findFirstTextView(View v) {
        if (v == null || v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            if (tv.getText() != null && tv.getText().length() > 0) return tv;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                TextView found = findFirstTextView(vg.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void applyStyleRecursive(View v, int color, Typeface typeface) {
        if (v == null) return;
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            if (tv.getCurrentTextColor() != color) {
                tv.setTextColor(color);
            }
            if (typeface != null && tv.getTypeface() != typeface) {
                tv.setTypeface(typeface);
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                applyStyleRecursive(vg.getChildAt(i), color, typeface);
            }
        }
    }
}

