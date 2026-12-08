package com.feng.listmyapp;

import android.graphics.drawable.Drawable;

/** 单个已安装应用的信息。 */
public class AppInfo {
    public final String label;        // 应用名
    public final String packageName;  // 包名
    public final boolean system;      // 是否系统应用
    public final Drawable icon;       // 应用图标

    public AppInfo(String label, String packageName, boolean system, Drawable icon) {
        this.label = label;
        this.packageName = packageName;
        this.system = system;
        this.icon = icon;
    }
}