
package com.linzou.pagereader;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileWriter;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Arrays;
import java.util.List;

public class PageReaderService extends AccessibilityService {

    private static final String TARGET = "com.sankuai.meituan";

    private long lastWrite = 0;
    private int lastResetToken = -1;

    private final HashSet<String> snapshots = new HashSet<>();
    private final LinkedHashSet<String> basicInfo = new LinkedHashSet<>();
    private final LinkedHashMap<String, LinkedHashSet<String>> categories =
            new LinkedHashMap<>();
    private final LinkedHashSet<String> unknown = new LinkedHashSet<>();

    private String currentCategory = "未识别分类";

    private final List<String> categoryNames = Arrays.asList(
        "招牌必点", "新品尝鲜", "人气套餐", "现熬鲜粥",
        "五谷甜粥", "老面包子", "小笼蒸点", "香炸小吃",
        "锅贴馅饼", "米面主食", "豆浆饮品", "佐餐小菜",
        "热销推荐", "主食", "套餐", "饮品",
        "小吃", "粥品", "全部商品"
    );

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;

        if (!TARGET.equals(event.getPackageName().toString())) return;

        int type = event.getEventType();

        if (type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            type != AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastWrite < 900) return;
        lastWrite = now;

        checkReset();

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        LinkedHashSet<String> lines = new LinkedHashSet<>();
        collect(root, lines, 0);

        if (lines.isEmpty()) return;

        StringBuilder snapshot = new StringBuilder();
        for (String line : lines) {
            snapshot.append(line).append("\n");
        }

        String fingerprint = snapshot.toString();
        if (!snapshots.add(fingerprint)) return;

        // 先识别当前商品分类
        for (String line : lines) {
            for (String category : categoryNames) {
                if (line.equals(category) ||
                    line.contains(category + " ") ||
                    line.contains(category + "（")) {
                    currentCategory = category;
                    break;
                }
            }
        }

        LinkedHashSet<String> section =
            categories.get(currentCategory);

        if (section == null) {
            section = new LinkedHashSet<>();
            categories.put(currentCategory, section);
        }

        for (String line : lines) {
            if (isBasicInfo(line)) {
                basicInfo.add(line);
            } else if (isUseful(line)) {
                section.add(line);
            } else {
                unknown.add(line);
            }
        }

        saveReport();
    }

    private void checkReset() {
        SharedPreferences prefs =
            getSharedPreferences("reader_settings", MODE_PRIVATE);

        int token = prefs.getInt("reset_token", 0);

        if (token != lastResetToken) {
            lastResetToken = token;
            snapshots.clear();
            basicInfo.clear();
            categories.clear();
            unknown.clear();
            currentCategory = "未识别分类";
        }
    }

    private boolean isBasicInfo(String s) {
        return s.contains("评分") ||
               s.contains("月售") ||
               s.contains("起送") ||
               s.contains("配送费") ||
               s.contains("配送时间") ||
               s.contains("评价") ||
               s.contains("商家自配") ||
               s.contains("营业时间") ||
               s.contains("地址");
    }

    private boolean isUseful(String s) {
        return s.length() >= 2 &&
               !s.equals("返回") &&
               !s.equals("首页") &&
               !s.equals("购物车") &&
               !s.equals("搜索") &&
               !s.equals("我的");
    }

    private void collect(
        AccessibilityNodeInfo node,
        LinkedHashSet<String> lines,
        int depth
    ) {
        if (node == null || depth > 40 || lines.size() > 3000) return;

        append(node.getText(), lines);
        append(node.getContentDescription(), lines);

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                collect(child, lines, depth + 1);
            }
        }
    }

    private void append(
        CharSequence value,
        LinkedHashSet<String> lines
    ) {
        if (value == null) return;

        String s = value.toString().trim();

        if (s.length() > 1 && s.length() < 300) {
            lines.add(s);
        }
    }

    private void saveReport() {
        File dir = getExternalFilesDir(null);
        if (dir == null) return;

        File file = new File(dir, "page_capture.txt");

        try (FileWriter w = new FileWriter(file, false)) {
            w.write("林州外卖商家采集报告\n");
            w.write("采集时间：" +
                new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss", Locale.CHINA
                ).format(new Date()) + "\n");

            w.write("\n========== 商家基本信息候选 ==========\n");
            for (String s : basicInfo) {
                w.write(s + "\n");
            }

            w.write("\n========== 商品分类及页面文字 ==========\n");

            for (Map.Entry<String, LinkedHashSet<String>> entry :
                    categories.entrySet()) {

                w.write("\n【" + entry.getKey() + "】\n");

                int index = 1;
                for (String s : entry.getValue()) {
                    w.write(index++ + ". " + s + "\n");
                }
            }

            w.write("\n========== 其他未分类文字 ==========\n");
            for (String s : unknown) {
                w.write(s + "\n");
            }

            w.write("\n========== 采集说明 ==========\n");
            w.write("本报告由屏幕无障碍文字整理生成。\n");
            w.write("分类和字段识别属于初步整理，不代表完整商品清单。\n");
            w.write("价格、销量等字段应以美团页面原始展示为准。\n");

        } catch (Exception ignored) {
        }
    }

    @Override
    public void onInterrupt() {
    }
}
