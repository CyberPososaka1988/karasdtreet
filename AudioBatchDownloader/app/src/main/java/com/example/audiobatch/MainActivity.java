package com.example.audiobatch;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.widget.*;
import java.net.URL;
import java.util.*;

public class MainActivity extends Activity {
    private EditText input;
    private LinearLayout list;
    private final List<String> urls = new ArrayList<>();
    private final Map<String, Long> downloads = new HashMap<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(32, 36, 32, 32);
        page.setBackgroundColor(0xFFF5F6FA);
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("MP3 Batch Downloader");
        title.setTextSize(25);
        title.setTextColor(0xFF172033);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Вставьте прямые HTTPS-ссылки на MP3 — по одной на строку. Загрузка из YouTube-плейлистов не поддерживается.");
        subtitle.setTextSize(15);
        subtitle.setTextColor(0xFF526071);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 12;
        page.addView(subtitle, sp);

        input = new EditText(this);
        input.setHint("https://site.example/track1.mp3\nhttps://site.example/track2.mp3");
        input.setMinLines(4);
        input.setGravity(Gravity.TOP);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = 18;
        page.addView(input, ep);

        Button add = new Button(this);
        add.setText("Добавить MP3");
        page.addView(add);
        add.setOnClickListener(v -> addLinks());

        Button all = new Button(this);
        all.setText("Скачать всё");
        page.addView(all);
        all.setOnClickListener(v -> {
            if (urls.isEmpty()) { toast("Сначала добавьте MP3-ссылки"); return; }
            for (int i = 0; i < urls.size(); i++) enqueue(urls.get(i), i);
        });

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 16;
        page.addView(list, lp);

        TextView note = new TextView(this);
        note.setText("Файлы сохраняются в Downloads. После завершения нажмите «Поделиться» и выберите Telegram. Используйте только аудио, которое разрешено скачивать.");
        note.setTextSize(12);
        note.setTextColor(0xFF667085);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = 20;
        page.addView(note, np);
        setContentView(scroll);
    }

    private void addLinks() {
        int count = 0;
        for (String line : input.getText().toString().split("\\r?\\n")) {
            String u = line.trim();
            if (u.isEmpty() || urls.contains(u)) continue;
            try {
                URL parsed = new URL(u);
                if (!"https".equalsIgnoreCase(parsed.getProtocol()) || !parsed.getPath().toLowerCase(Locale.ROOT).endsWith(".mp3")) continue;
                urls.add(u);
                addRow(u, urls.size() - 1);
                count++;
            } catch (Exception ignored) { }
        }
        input.setText("");
        toast(count == 0 ? "Не найдено новых HTTPS-ссылок на .mp3" : "Добавлено: " + count);
    }

    private String fileName(String url, int index) {
        String name = Uri.parse(url).getLastPathSegment();
        return name == null || name.isEmpty() ? "audio_" + (index + 1) + ".mp3" : name;
    }

    private void addRow(String url, int index) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14, 10, 14, 10);
        card.setBackgroundColor(0xFFFFFFFF);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.bottomMargin = 10;
        list.addView(card, cp);
        TextView name = new TextView(this);
        name.setText((index + 1) + ". " + fileName(url, index));
        name.setTextColor(0xFF172033);
        name.setTextSize(14);
        card.addView(name);
        LinearLayout buttons = new LinearLayout(this);
        card.addView(buttons);
        Button download = new Button(this);
        download.setText("Скачать");
        buttons.addView(download, new LinearLayout.LayoutParams(0, -2, 1));
        download.setOnClickListener(v -> enqueue(url, index));
        Button share = new Button(this);
        share.setText("В Telegram / ещё");
        buttons.addView(share, new LinearLayout.LayoutParams(0, -2, 1));
        share.setOnClickListener(v -> shareFile(fileName(url, index)));
    }

    private void enqueue(String url, int index) {
        try {
            String filename = fileName(url, index);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle(filename);
            request.setDescription("Загрузка MP3");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            long id = ((DownloadManager)getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(request);
            downloads.put(filename, id);
            toast("Загрузка началась: " + filename);
        } catch (Exception e) { toast("Ошибка загрузки: " + e.getMessage()); }
    }

    private void shareFile(String filename) {
        Long id = downloads.get(filename);
        if (id == null) { toast("Сначала скачайте файл в этой сессии"); return; }
        try {
            DownloadManager dm = (DownloadManager)getSystemService(Context.DOWNLOAD_SERVICE);
            Uri uri = dm.getUriForDownloadedFile(id);
            if (uri == null) { toast("Файл ещё загружается или загрузка не завершена"); return; }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("audio/mpeg");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, "Отправить MP3"));
        } catch (Exception e) { toast("Не удалось поделиться: " + e.getMessage()); }
    }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }
}
