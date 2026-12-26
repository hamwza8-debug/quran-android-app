package com.quran.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {

    private static final int GREEN = Color.parseColor("#0B6B4F");
    private static final int DARK  = Color.parseColor("#12281F");
    private static final int LIGHT = Color.parseColor("#F6F4EF");
    private static final int GOLD = Color.parseColor("#C9A227");

    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());

    private List<Surah> surahs = new ArrayList<Surah>();
    private MediaPlayer player;
    private int currentSurah = 0;

    private TextView statusView;
    private TextView titleView;
    private TextView bodyView;
    private LinearLayout playerBar;
    private TextView nowPlaying;
    private Button playBtn, stopBtn;
    private ListView listView;
    private LinearLayout rootLayout;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(buildRoot());
        loadSurahs();
    }

    // ---------- UI ----------

    private View buildRoot() {
        LinearLayout root = new LinearLayout(this);
        rootLayout = root;
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(LIGHT);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // top bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(24, 28, 24, 28);
        bar.setBackgroundColor(GREEN);
        TextView t = new TextView(this);
        t.setText("القرآن الكريم");
        t.setTextColor(Color.WHITE);
        t.setTextSize(24);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        bar.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView bism = new TextView(this);
        bism.setText("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ");
        bism.setTextColor(GOLD);
        bism.setTextSize(14);
        bar.addView(bism);
        root.addView(bar);

        statusView = new TextView(this);
        statusView.setText("جارٍ تحميل فهرس السور…");
        statusView.setTextColor(DARK);
        statusView.setTextSize(15);
        statusView.setPadding(24, 20, 24, 20);
        root.addView(statusView);

        listView = new ListView(this);
        listView.setBackgroundColor(LIGHT);
        listView.setDivider(null);
        listView.setDividerHeight(2);
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        return root;
    }

    // ---------- data ----------

    private void loadSurahs() {
        pool.execute(new Runnable() {
            public void run() {
                try {
                    final String json = Api.get("https://api.alquran.cloud/v1/surah");
                    final List<String> labels = new ArrayList<String>();

                    JSONArray data = new JSONObject(json).getJSONArray("data");
                    for (int i = 0; i < data.length(); i++) {
                        JSONObject o = data.getJSONObject(i);
                        Surah s = new Surah();
                        s.number = o.getInt("number");
                        s.name = o.getString("name");
                        s.englishName = o.getString("englishName");
                        s.revelationType = o.getString("revelationType");
                        s.ayahCount = o.getInt("numberOfAyahs");
                        surahs.add(s);
                        labels.add(s.number + ". " + s.name + "  (" + s.englishName + ") — " + s.ayahCount + " آية");

                    }
                    main.post(new Runnable() {
                        public void run() {
                            statusView.setText("اختر سورة للقراءة والتلاوة");
                            listView.setAdapter(new SurahAdapter(labels));
                        }
                    });
                } catch (final Exception e) {
                    main.post(new Runnable() {
                        public void run() {
                            statusView.setText("تعذّر تحميل السور: " + e.getMessage()
                                    + "\nتحقق من اتصال الإنترنت ثم أعد المحاولة.");
                        }
                    });
                }
            }
        });
    }

    private void openSurah(final int number) {
        currentSurah = number;
        statusView.setText("جارٍ تحميل السورة…");
        pool.execute(new Runnable() {
            public void run() {
                try {
                    final String json = Api.get(
                            "https://api.alquran.cloud/v1/surah/" + number + "/quran-uthmani");
                    JSONArray data = new JSONObject(json).getJSONArray("data");
                    JSONObject surah = data.getJSONObject(0);
                    final String name = surah.getString("name");
                    final String english = surah.getString("englishName");
                    JSONArray ayahs = surah.getJSONArray("ayahs");
                    final StringBuilder sb = new StringBuilder();
                    final int count = ayahs.length();
                    for (int i = 0; i < count; i++) {
                        JSONObject a = ayahs.getJSONObject(i);
                        sb.append(a.getString("text")).append("\n\n");
                    }
                    main.post(new Runnable() {
                        public void run() {
                            showSurah(number, name, english, sb.toString(), count);
                        }
                    });
                } catch (final Exception e) {
                    main.post(new Runnable() {
                        public void run() {
                            statusView.setText("تعذّر تحميل السورة: " + e.getMessage());
                        }
                    });
                }
            }
        });
    }

    private void showSurah(int number, String name, String english, String text, int ayahCount) {
        statusView.setText(name + " — " + english + " (" + ayahCount + " آية)");

        LinearLayout root = rootLayout;

        ScrollView sc = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(28, 24, 28, 24);
        col.setBackgroundColor(LIGHT);

        TextView head = new TextView(this);
        head.setText(name);
        head.setTextColor(GREEN);
        head.setTextSize(26);
        head.setGravity(Gravity.CENTER);
        head.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(head);

        TextView sub = new TextView(this);
        sub.setText(english + " • " + ayahCount + " آية • " + number);
        sub.setTextColor(Color.parseColor("#6B7C72"));
        sub.setTextSize(13);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 8, 0, 20);
        col.addView(sub);

        TextView body = new TextView(this);
        body.setText(text);
        body.setTextColor(DARK);
        body.setTextSize(22);
        body.setLineSpacing(10f, 1.6f);
        body.setTextIsSelectable(true);
        col.addView(body);

        sc.addView(col);

        // player bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(24, 20, 24, 24);
        bar.setBackgroundColor(GREEN);

        nowPlaying = new TextView(this);
        nowPlaying.setTextColor(Color.WHITE);
        nowPlaying.setTextSize(14);
        bar.addView(nowPlaying, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        playBtn = new Button(this);
        playBtn.setText("تشغيل");
        playBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { togglePlay(); }
        });
        bar.addView(playBtn);

        stopBtn = new Button(this);
        stopBtn.setText("إيقاف");
        stopBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { stopAudio(); }
        });
        bar.addView(stopBtn);

        root.removeAllViews();
        root.addView(barTop());
        root.addView(sc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(bar);

        playerBar = bar;
    }

    private View barTop() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(24, 28, 24, 28);
        bar.setBackgroundColor(GREEN);
        TextView t = new TextView(this);
        t.setText("←  رجوع لفهرس السور");
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { stopAudio(); rebuildIndex(); }
        });
        bar.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView bism = new TextView(this);
        bism.setText("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ");
        bism.setTextColor(GOLD);
        bism.setTextSize(13);
        bar.addView(bism);
        return bar;
    }

    private void rebuildIndex() {
        LinearLayout root = rootLayout;
        root.removeAllViews();
        root.addView(barTop());
        statusView = new TextView(this);
        statusView.setText("اختر سورة للقراءة والتلاوة");
        statusView.setTextColor(DARK);
        statusView.setTextSize(15);
        statusView.setPadding(24, 20, 24, 20);
        root.addView(statusView);

        final List<String> labels = new ArrayList<String>();
        for (Surah s : surahs) {
            labels.add(s.number + ". " + s.name + "  (" + s.englishName + ") — " + s.ayahCount + " آية");
        }
        listView = new ListView(this);
        listView.setBackgroundColor(LIGHT);
        listView.setDivider(null);
        listView.setDividerHeight(2);
        listView.setAdapter(new SurahAdapter(labels));
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private class SurahAdapter extends ArrayAdapter<String> {
        SurahAdapter(List<String> items) {
            super(MainActivity.this, R.layout.row_surah, items);
        }

        @Override
        public View getView(int pos, View conv, ViewGroup parent) {
            View v = conv;
            if (v == null) {
                v = LayoutInflater.from(MainActivity.this).inflate(R.layout.row_surah, parent, false);
            }
            TextView num = (TextView) v.findViewById(R.id.num);
            TextView label = (TextView) v.findViewById(R.id.label);
            final int number = surahs.get(pos).number;
            num.setText(String.valueOf(number));
            label.setText(surahs.get(pos).name + "  —  " + surahs.get(pos).ayahCount + " آية");
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) { openSurah(number); }
            });
            return v;
        }
    }

    // ---------- audio ----------

    private void togglePlay() {
        if (player != null && player.isPlaying()) {
            stopAudio();
            return;
        }
        if (currentSurah == 0) return;
        final int surah = currentSurah;
        nowPlaying.setText("جارٍ تحميل التلاوة…");
        pool.execute(new Runnable() {
            public void run() {
                try {
                    final String json = Api.get(
                            "https://api.alquran.cloud/v1/surah/" + surah + "/ar.alafasy");
                    JSONArray data = new JSONObject(json).getJSONArray("data");
                    JSONArray ayahs = data.getJSONObject(0).getJSONArray("ayahs");
                    final String url = ayahs.getJSONObject(0).getString("audio");
                    main.post(new Runnable() {
                        public void run() {
                            playUrl(url);
                        }
                    });
                } catch (final Exception e) {
                    main.post(new Runnable() {
                        public void run() {
                            nowPlaying.setText("تعذّر تحميل الصوت: " + e.getMessage());
                        }
                    });
                }
            }
        });
    }

    private void playUrl(String url) {
        try {
            if (player != null) player.release();
            player = new MediaPlayer();
            player.setDataSource(url);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer mp) {
                    mp.start();
                    nowPlaying.setText("يتلو الآن — السورة " + currentSurah);
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer mp) {
                    nowPlaying.setText("انتهت التلاوة");
                }
            });
            player.prepareAsync();
        } catch (Exception e) {
            nowPlaying.setText("تعذّر التشغيل: " + e.getMessage());
        }
    }

    private void stopAudio() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
        if (nowPlaying != null) nowPlaying.setText("");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAudio();
        pool.shutdownNow();
    }
}
