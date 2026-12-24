package com.linzou.pagereader;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Environment;
import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.HashSet;

public class PageReaderService extends AccessibilityService {
    private long lastWrite = 0;
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        long now = System.currentTimeMillis();
        if (now - lastWrite < 1200) return;
        lastWrite = now;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        StringBuilder out = new StringBuilder();
        HashSet<String> seen = new HashSet<>();
        collect(root, out, seen, 0);
        if (out.length() == 0) return;
        String pkg = event.getPackageName() == null ? "unknown" : event.getPackageName().toString();
        String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date());
        File dir = getExternalFilesDir(null);
        if (dir == null) return;
        File file = new File(dir, "page_capture.txt");
        try (FileWriter w = new FileWriter(file, true)) {
            w.write("\n========== " + stamp + " | " + pkg + " ==========\n");
            w.write(out.toString());
            w.write("\n");
        } catch (Exception ignored) {}
    }
    private void collect(AccessibilityNodeInfo node, StringBuilder out, HashSet<String> seen, int depth) {
        if (node == null || depth > 40 || out.length() > 50000) return;
        CharSequence t = node.getText();
        CharSequence d = node.getContentDescription();
        append(t, out, seen);
        append(d, out, seen);
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) collect(child, out, seen, depth + 1);
        }
    }
    private void append(CharSequence value, StringBuilder out, HashSet<String> seen) {
        if (value == null) return;
        String s = value.toString().trim();
        if (!s.isEmpty() && seen.add(s)) out.append(s).append("\n");
    }
    @Override public void onInterrupt() {}
}
