package com.linzou.pagereader;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.io.File;
import android.net.Uri;
import androidx.core.content.FileProvider;

public class MainActivity extends Activity {
    TextView status;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(36, 48, 36, 36);
        TextView title = new TextView(this);
        title.setText("林州页面文字采集器");
        title.setTextSize(24);
        layout.addView(title);
        TextView intro = new TextView(this);
        intro.setText("使用方法：开启无障碍服务后，切换到外卖 App。工具会尝试记录屏幕中可访问的文字。采集仅保存在本机。");
        intro.setTextSize(16);
        intro.setPadding(0, 24, 0, 24);
        layout.addView(intro);
        Button settings = new Button(this);
        settings.setText("1. 打开无障碍设置");
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        layout.addView(settings);
        Button export = new Button(this);
        export.setText("2. 导出采集记录");
        export.setOnClickListener(v -> shareFile());
        layout.addView(export);
        status = new TextView(this);
        status.setText("提示：开启服务后，打开目标 App 并滑动页面。然后回到这里导出记录。");
        status.setTextSize(14);
        status.setPadding(0, 28, 0, 0);
        layout.addView(status);
        setContentView(layout);
    }
    void shareFile() {
        File f = new File(getExternalFilesDir(null), "page_capture.txt");
        if (!f.exists() || f.length() == 0) {
            Toast.makeText(this, "还没有采集到文字。请先开启服务并浏览目标页面。", Toast.LENGTH_LONG).show();
            return;
        }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "页面文字采集记录");
        i.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(f));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(Intent.createChooser(i, "导出采集记录")); }
        catch (Exception e) { Toast.makeText(this, "导出失败：" + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }
}
