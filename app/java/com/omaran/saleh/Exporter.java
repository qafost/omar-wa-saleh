package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;

/** Writes the whole ledger as a CSV file and hands it to the share sheet. */
public final class Exporter {

    public static final String AUTHORITY = "com.omaran.saleh.files";
    public static final String NAME = "hesab-omar-wa-saleh.csv";

    private Exporter() {}

    public static File write(Activity a) throws Exception {
        String csv = Db.get(a).csv();
        File f = new File(a.getCacheDir(), NAME);
        FileOutputStream out = new FileOutputStream(f);
        OutputStreamWriter w = new OutputStreamWriter(out, "UTF-8");
        w.write('\uFEFF');           // so Excel opens the Arabic correctly
        w.write(csv);
        w.flush();
        w.close();
        out.close();
        return f;
    }

    public static void share(Activity a) {
        try {
            File f = write(a);
            Uri uri = Uri.parse("content://" + AUTHORITY + "/" + f.getName());
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/csv");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_SUBJECT, "حساب " + Prefs.shop(a));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "ابعت الحساب"));
        } catch (Exception e) {
            Dlg.toast(a, "مش عارف أعمل الملف دلوقتي");
        }
    }
}
