package com.feng.listmyapp;

import java.util.List;

/**
 * 把所选应用列表格式化为分享文本。
 *
 * 两种格式 × 两种详略：
 * 1. 纯文本 + 基本：每行一个应用名
 * 2. 纯文本 + 详细：每行「应用名 (包名)」
 * 3. Java + 基本：String[] apps = { "应用名", ... };
 * 4. Java + 详细：每个元素后跟包名注释 "应用名", // 包名
 */
public final class ShareFormatter {

    private ShareFormatter() {
    }

    public static String format(List<AppInfo> apps, boolean javaMode, boolean detailed) {
        if (apps == null || apps.isEmpty()) {
            return "";
        }
        if (!javaMode) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < apps.size(); i++) {
                AppInfo app = apps.get(i);
                sb.append(app.label);
                if (detailed) {
                    sb.append(" (").append(app.packageName).append(")");
                }
                if (i < apps.size() - 1) {
                    sb.append('\n');
                }
            }
            return sb.toString();
        }

        StringBuilder sb = new StringBuilder("String[] apps = {\n");
        for (int i = 0; i < apps.size(); i++) {
            AppInfo app = apps.get(i);
            boolean last = i == apps.size() - 1;
            sb.append("    \"").append(escapeJava(app.label)).append('"');
            if (!last) {
                sb.append(',');
            }
            if (detailed) {
                sb.append(" // ").append(app.packageName);
            }
            sb.append('\n');
        }
        sb.append("};");
        return sb.toString();
    }

    /** 转义应用名中可能出现的反斜杠、双引号及换行，保证生成的 Java 代码合法。 */
    private static String escapeJava(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", " ")
                .replace("\n", " ");
    }
}