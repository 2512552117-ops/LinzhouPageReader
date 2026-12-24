
package com.linzou.pagereader;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.HashSet;

public class PageReaderService extends AccessibilityService {

    // 先只采集美团
    private static final String TARGET_PACKAGE = "com.sankuai.meituan";

    // 保存已经采集过的完整页面，避免重复写入
    private final HashSet<String> seenSnapshots = new HashSet<>();

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {

        if (event == null) return;

        // 排除美团以外的应用
        if (event.getPackageName() == null ||
            !TARGET_PACKAGE.equals(event.getPackageName().toString())) {
            return;
        }

        // 只处理页面变化、滑动和窗口切换事件
        int type = event.getEventType();

        if (type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            type != AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        StringBuilder out = new StringBuilder();
        HashSet<String> seen = new HashSet<>();

        collect(root, out, seen, 0);

        if (out.length() == 0) return;

        String content = out.toString();

        // 完全相同的页面不再重复保存
        if (!seenSnapshots.add(content)) return;

        // 防止长期运行时记录无限增长
        if (seenSnapshots.size() > 2000) {
            seenSnapshots.clear();
            seenSnapshots.add(content);
        }

        String stamp = new SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss", Locale.CHINA
        ).format(new Date());

        File dir = getExternalFilesDir(null);
        if (dir == null) return;

        File file = new File(dir, "page_capture.txt");

        try (FileWriter w = new FileWriter(file, true)) {
            w.write("\n========== " + stamp + " | 美团 ==========\n");
            w.write(content);
            w.write("\n");
        } catch (Exception ignored) {
        }
    }

    private void collect(
        AccessibilityNodeInfo node,
        StringBuilder out,
        HashSet<String> seen,
        int depth
    ) {
        if (node == null || depth > 40 || out.length() > 50000) return;

        append(node.getText(), out, seen);
        append(node.getContentDescription(), out, seen);

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                collect(child, out, seen, depth + 1);
            }
        }
    }

    private void append(
        CharSequence value,
        StringBuilder out,
        HashSet<String> seen
    ) {
        if (value == null) return;

        String s = value.toString().trim();

        if (!s.isEmpty() && seen.add(s)) {
            out.append(s).append("\n");
        }
    }

    @Override
    public void onInterrupt() {
    }
}
