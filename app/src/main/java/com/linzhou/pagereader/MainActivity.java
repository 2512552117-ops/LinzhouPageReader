
package com.linzou.pagereader;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.widget.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;

public class MainActivity extends Activity {

    TextView status;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(36, 48, 36, 36);

        TextView title = new TextView(this);
        title.setText("林州外卖商家采集器");
        title.setTextSize(24);
        layout.addView(title);

        TextView intro = new TextView(this);
        intro.setText(
            "使用方法：\n" +
            "1. 开启无障碍服务。\n" +
            "2. 打开美团，进入一家商家的详情页。\n" +
            "3. 浏览商品分类并上下滑动。\n" +
            "4. 返回本软件，导出整理后的记录。\n\n" +
            "建议一次只采集一家商家。"
        );
        intro.setTextSize(16);
        intro.setPadding(0, 24, 0, 24);
        layout.addView(intro);

        Button settings = new Button(this);
        settings.setText("1. 打开无障碍设置");
        settings.setOnClickListener(v ->
            startActivity(
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            )
        );
        layout.addView(settings);

        Button export = new Button(this);
        export.setText("2. 导出整理后的记录");
        export.setOnClickListener(v -> shareFile());
        layout.addView(export);

        Button clear = new Button(this);
        clear.setText("3. 清空记录，开始下一家商家");
        clear.setOnClickListener(v -> clearFile());
        layout.addView(clear);

        status = new TextView(this);
        status.setText(
            "提示：请在浏览完一家商家后再导出。"
        );
        status.setTextSize(14);
        status.setPadding(0, 28, 0, 0);
        layout.addView(status);

        setContentView(layout);
    }

    void clearFile() {
        File f = new File(
            getExternalFilesDir(null),
            "page_capture.txt"
        );

        if (f.exists()) f.delete();

        SharedPreferences prefs =
            getSharedPreferences("reader_settings", MODE_PRIVATE);

        int token = prefs.getInt("reset_token", 0);

        prefs.edit().putInt("reset_token", token + 1).apply();

        status.setText("记录已清空，可以开始采集下一家商家。");

        Toast.makeText(
            this,
            "已清空本次记录",
            Toast.LENGTH_SHORT
        ).show();
    }

    void shareFile() {
        File f = new File(
            getExternalFilesDir(null),
            "page_capture.txt"
        );

        if (!f.exists() || f.length() == 0) {
            Toast.makeText(
                this,
                "还没有采集到记录，请先浏览美团页面。",
                Toast.LENGTH_LONG
            ).show();
            return;
        }

        try {
            FileInputStream input = new FileInputStream(f);
            ByteArrayOutputStream output =
                new ByteArrayOutputStream();

            byte[] buffer = new byte[4096];
            int count;

            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }

            input.close();

            String content = output.toString("UTF-8");

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(
                Intent.EXTRA_SUBJECT,
                "林州外卖商家采集报告"
            );
            intent.putExtra(Intent.EXTRA_TEXT, content);

            startActivity(
                Intent.createChooser(intent, "导出采集记录")
            );

        } catch (Exception e) {
            Toast.makeText(
                this,
                "导出失败：" + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }
}
