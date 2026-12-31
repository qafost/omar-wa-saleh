package com.omaran.saleh;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Checks the GitHub repo for a newer build, downloads it and opens the installer. */
public final class Upd {

    private static final String BASE = "https://raw.githubusercontent.com/qafost/omar-wa-saleh/main/";
    private static final String META = BASE + "version.txt";
    private static final String DEFAULT_DIR = "releases/";

    private Upd() {}

    // ---------- installed version ----------

    public static int installedCode(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return p.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    public static String installedName(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return p.versionName == null ? "1.1" : p.versionName;
        } catch (Exception e) {
            return "1.1";
        }
    }

    // ---------- sheet ----------

    public static void flow(final Activity a) {
        final LinearLayout box = T.col(a);
        T.pad(box, a, 20, 0, 20, 24);

        LinearLayout head = T.row(a);
        head.addView(T.semi(a, "التحديث", 15.5f, T.INK), T.wrap());
        head.addView(T.flex(a));
        head.addView(T.reg(a, "آخر نسخة: " + installedName(a), 11.5f, T.MUTED2), T.wrap());
        box.addView(head, T.fullWrap());

        final TextView status = T.reg(a, "بيدور على تحديث…", 13.5f, T.MUTED);
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(a, 14);
        box.addView(status, slp);

        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams blp = T.fullWrap();
        blp.topMargin = T.dp(a, 12);
        box.addView(bar, blp);

        final TextView action = T.capsule(a, "تحقق تاني", true, 54);
        action.setVisibility(View.GONE);
        LinearLayout.LayoutParams alp = T.fullWrap();
        alp.topMargin = T.dp(a, 16);
        box.addView(action, alp);

        final Dialog d = Dlg.bottom(a, box);
        final Handler ui = new Handler(Looper.getMainLooper());

        T.onClick(action, new Runnable() {
            @Override public void run() { d.dismiss(); flow(a); }
        });

        new Thread(new Runnable() {
            @Override public void run() {
                final String[] meta = fetchMeta();
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (meta == null) {
                            status.setText("مفيش نت دلوقتي. جرب تاني بعد شوية.");
                            action.setText("تحقق تاني");
                            action.setVisibility(View.VISIBLE);
                            return;
                        }
                        int code = parseCode(meta[0]);
                        final String name = meta[1];
                        final String path = meta[2] == null ? defaultPath(name) : meta[2];
                        int have = installedCode(a);
                        if (code <= have) {
                            status.setText("إنت على آخر نسخة (" + installedName(a) + ").");
                            action.setText("تمام");
                            action.setVisibility(View.VISIBLE);
                            return;
                        }
                        status.setText("فيه نسخة جديدة " + name + ". نزّلها وثبّتها.");
                        action.setText("نزّل التحديث");
                        action.setVisibility(View.VISIBLE);
                        T.onClick(action, new Runnable() {
                            @Override public void run() {
                                action.setVisibility(View.GONE);
                                bar.setVisibility(View.VISIBLE);
                                status.setText("بنزّل التحديث… 0%");
                                download(a, path, ui, bar, status, action, d);
                            }
                        });
                    }
                });
            }
        }).start();
    }

    private static void download(final Activity a, final String path, final Handler ui,
                                 final ProgressBar bar, final TextView status,
                                 final TextView action, final Dialog d) {
        new Thread(new Runnable() {
            @Override public void run() {
                File out = new File(a.getExternalFilesDir(null), "update.apk");
                String err = null;
                HttpURLConnection c = null;
                InputStream in = null;
                FileOutputStream fo = null;
                try {
                    URL u = new URL(path.startsWith("http") ? path : BASE + path);
                    c = (HttpURLConnection) u.openConnection();
                    c.setConnectTimeout(6000);
                    c.setReadTimeout(15000);
                    c.setInstanceFollowRedirects(true);
                    c.connect();
                    if (c.getResponseCode() != 200) throw new Exception("http " + c.getResponseCode());
                    final int total = c.getContentLength();
                    in = c.getInputStream();
                    fo = new FileOutputStream(out);
                    byte[] buf = new byte[16384];
                    int n;
                    long done = 0;
                    int last = -1;
                    while ((n = in.read(buf)) > 0) {
                        fo.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            final int pct = (int) (done * 100 / total);
                            if (pct != last) {
                                last = pct;
                                ui.post(new Runnable() {
                                    @Override public void run() {
                                        bar.setProgress(pct);
                                        status.setText("بنزّل التحديث… " + pct + "%");
                                    }
                                });
                            }
                        }
                    }
                    fo.flush();
                } catch (Exception e) {
                    err = e.getMessage();
                } finally {
                    try { if (in != null) in.close(); } catch (Exception ignored) {}
                    try { if (fo != null) fo.close(); } catch (Exception ignored) {}
                    if (c != null) c.disconnect();
                }

                final String error = err;
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (error != null) {
                            bar.setVisibility(View.GONE);
                            status.setText("التنزيل مكملش. جرب تاني.");
                            action.setText("جرب تاني");
                            action.setVisibility(View.VISIBLE);
                            T.onClick(action, new Runnable() {
                                @Override public void run() { d.dismiss(); flow(a); }
                            });
                            return;
                        }
                        // verify what actually landed on disk before installing
                        int code = apkCode(a, new File(a.getExternalFilesDir(null), "update.apk"));
                        if (code <= installedCode(a)) {
                            bar.setVisibility(View.GONE);
                            status.setText("الملف اللي نزل مش أحدث من اللي عندك.");
                            action.setText("تمام");
                            action.setVisibility(View.VISIBLE);
                            return;
                        }
                        bar.setProgress(100);
                        status.setText("خلص التنزيل. بنفتح المثبّت…");
                        d.dismiss();
                        install(a);
                    }
                });
            }
        }).start();
    }

    /** Reads versionCode straight out of the downloaded APK. */
    public static int apkCode(Context c, File apk) {
        try {
            PackageInfo p = c.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            return p == null ? -1 : p.versionCode;
        } catch (Exception e) {
            return -1;
        }
    }

    public static void install(Activity a) {
        if (Build.VERSION.SDK_INT >= 26) {
            if (!a.getPackageManager().canRequestPackageInstalls()) {
                Dlg.toast(a, "اسمح للتطبيق يثبّت، وبعدها دوس تحقق تاني");
                try {
                    Intent s = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + a.getPackageName()));
                    s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    a.startActivity(s);
                } catch (Exception ignored) {}
                return;
            }
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.parse("content://com.omaran.saleh.apk/update.apk"),
                    "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            Dlg.toast(a, "مش قادر يفتح المثبّت");
        }
    }

    // ---------- network ----------

    /** Returns {versionCode, versionName, apkPath} or null when offline / no file. */
    private static String[] fetchMeta() {
        HttpURLConnection c = null;
        InputStream in = null;
        try {
            URL u = new URL(META);
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(10000);
            c.setInstanceFollowRedirects(true);
            c.connect();
            if (c.getResponseCode() != 200) return null;
            in = c.getInputStream();
            StringBuilder sb = new StringBuilder();
            int ch;
            while ((ch = in.read()) >= 0 && sb.length() < 4096) sb.append((char) ch);
            String[] lines = sb.toString().split("\\r?\\n");
            String code = null, name = null, path = null;
            for (String raw : lines) {
                String s = raw.trim();
                if (s.isEmpty()) continue;
                if (code == null) { code = s; continue; }
                if (name == null) { name = s; continue; }
                if (path == null) { path = s; }
            }
            if (code == null) return null;
            if (name == null) name = "1.0";
            return new String[]{code, name, path};
        } catch (Exception e) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
            if (c != null) c.disconnect();
        }
    }

    private static int parseCode(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return -1;
        }
    }

    private static String defaultPath(String versionName) {
        return DEFAULT_DIR + "v" + versionName + "/omar-wa-saleh-" + versionName + ".apk";
    }
}
