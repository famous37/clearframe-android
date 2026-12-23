package ua.clearframe.local;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class Main extends Activity {
  boolean uk = Locale.getDefault().getLanguage().equals("uk"), busy, dark;
  SharedPreferences prefs;
  int bg, card, ink, soft, accent;
  LinearLayout root, reports;
  ScrollView scroll;
  TextView status;
  Button pick, clean, share;
  Switch auto;
  CheckBox[] checks = new CheckBox[4];
  ArrayList<Uri> items = new ArrayList<>(), saved = new ArrayList<>();
  String shareMime;

  String t(String a, String b) {
    return uk ? a : b;
  }

  int d(int n) {
    return Math.round(getResources().getDisplayMetrics().density * n);
  }

  GradientDrawable rounded(int color) {
    GradientDrawable s = new GradientDrawable();
    s.setColor(color);
    s.setCornerRadius(d(19));
    return s;
  }

  LinearLayout panel() {
    LinearLayout p = new LinearLayout(this);
    p.setOrientation(1);
    p.setBackground(rounded(card));
    p.setPadding(d(16), d(12), d(16), d(12));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = d(14);
    root.addView(p, lp);
    return p;
  }

  TextView line(LinearLayout box, String s, int size, int color) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextSize(size);
    v.setTextColor(color);
    v.setPadding(0, d(5), 0, d(5));
    v.setLineSpacing(d(2), 1);
    if (size >= 18) v.setTypeface(Typeface.DEFAULT_BOLD);
    box.addView(v);
    return v;
  }

  Button button(LinearLayout box, String text, boolean primary) {
    Button b = new Button(this);
    b.setText(text);
    b.setAllCaps(false);
    b.setTextSize(16);
    b.setTextColor(primary ? bg : accent);
    b.setBackground(rounded(primary ? accent : card));
    b.setMinHeight(d(52));
    b.setElevation(0);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = d(10);
    box.addView(b, lp);
    return b;
  }

  int mask() {
    int m = 0;
    for (int i = 0; i < 4; i++) if (checks[i].isChecked()) m |= 1 << i;
    return m;
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(getApplicationContext());
    prefs = getSharedPreferences("settings", 0);
    dark = prefs.getBoolean("night", (getResources().getConfiguration().uiMode & 48) == 32);
    bg = dark ? 0xff0f191c : 0xfff0f5f5;
    card = dark ? 0xff1b2b30 : Color.WHITE;
    ink = dark ? 0xffedf9fa : 0xff102f34;
    soft = dark ? 0xffb6cacf : 0xff466168;
    accent = dark ? 0xff8debc8 : 0xff076455;
    scroll = new ScrollView(this);
    scroll.setBackgroundColor(bg);
    scroll.setOnApplyWindowInsetsListener(
        (v, i) -> {
          v.setPadding(
              i.getSystemWindowInsetLeft(),
              i.getSystemWindowInsetTop(),
              i.getSystemWindowInsetRight(),
              i.getSystemWindowInsetBottom());
          return i;
        });
    getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : 8208);
    getWindow().setStatusBarColor(bg);
    getWindow().setNavigationBarColor(bg);
    root = new LinearLayout(this);
    root.setOrientation(1);
    root.setPadding(d(19), d(18), d(19), d(35));
    scroll.addView(root);
    setContentView(scroll);
    line(root, "ClearFrame", 31, ink);
    line(root, t("Локальна обробка  ·  1.1.0", "On-device processing  ·  1.1.0"), 14, accent);
    LinearLayout top = panel();
    status = line(top, t("Метадані файлів", "File metadata"), 21, ink);
    line(top, "JPEG   PNG   WebP   HEIC   PDF   MP4", 14, soft);
    line(
        top,
        t(
            "JPEG, PNG і WebP до 32 МБ. Motion Photo та MPF пропускаються.",
            "JPEG, PNG and WebP up to 32 MB. Motion Photo and MPF are skipped."),
        13,
        soft);
    pick = button(top, t("Вибрати файли", "Choose files"), true);
    pick.setOnClickListener(
        v -> {
          Intent i =
              new Intent(Intent.ACTION_OPEN_DOCUMENT)
                  .addCategory(Intent.CATEGORY_OPENABLE)
                  .setType("*/*")
                  .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                  .putExtra(
                      Intent.EXTRA_MIME_TYPES,
                      new String[] {
                        "image/jpeg",
                        "image/png",
                        "image/webp",
                        "image/heic",
                        "image/heif",
                        "application/pdf",
                        "video/mp4"
                      });
          startActivityForResult(i, 1);
        });
    clean = button(top, t("Очистити й зберегти копії", "Clean and save copies"), true);
    clean.setVisibility(8);
    clean.setOnClickListener(v -> process(true, false));
    share = button(top, t("Поділитися копіями", "Share copies"), false);
    share.setVisibility(8);
    share.setOnClickListener(v -> send());
    reports = new LinearLayout(this);
    reports.setOrientation(1);
    top.addView(reports);
    LinearLayout opts = panel();
    line(opts, t("Що видалити", "Remove"), 19, ink);
    String[] labels = {
      t("EXIF, GPS і дати MP4", "EXIF, GPS and MP4 dates"),
      "XMP",
      "C2PA / JUMBF",
      t("Коментарі, дані PDF і MP4", "Comments, PDF info and MP4 tags")
    };
    for (int j = 0; j < 4; j++) {
      CheckBox c = checks[j] = new CheckBox(this);
      c.setText(labels[j]);
      c.setTextColor(ink);
      c.setTextSize(16);
      c.setMinHeight(d(48));
      c.setButtonTintList(android.content.res.ColorStateList.valueOf(accent));
      opts.addView(c, -1, -2);
      c.setChecked((prefs.getInt("mask", 15) & 1 << j) != 0);
      c.setOnCheckedChangeListener(
          (v, on) -> {
            prefs.edit().putInt("mask", mask()).apply();
            clean.setEnabled(mask() != 0 && !busy);
          });
    }
    line(
        opts,
        t(
            "Геодані можуть бути в кількох блоках. C2PA засвідчує походження файлу. Згадки про ШІ в"
                + " метаданих не доводять генерації.",
            "Location can appear in several blocks. C2PA describes provenance. AI references alone"
                + " do not establish generation."),
        14,
        soft);
    LinearLayout settings = panel();
    auto = toggle(settings, t("Швидке очищення", "Quick clean"), prefs.getBoolean("auto", false));
    auto.setOnCheckedChangeListener((v, b) -> prefs.edit().putBoolean("auto", b).apply());
    line(
        settings,
        t(
            "Через «Поділитися → ClearFrame» одразу зберегти копії й показати вибір одержувача."
                + " Надсилання підтверджуєте ви.",
            "Share to ClearFrame to save copies and open the share sheet. You choose the"
                + " recipient."),
        14,
        soft);
    Switch night = toggle(settings, t("Темна тема", "Dark theme"), dark);
    night.setOnCheckedChangeListener(
        (v, b) -> {
          if (busy) {
            v.setChecked(dark);
            return;
          }
          prefs.edit().putBoolean("night", b).apply();
          recreate();
        });
    line(
        settings,
        t(
            "Ориґінали не змінюються. Перевірте поворот фото, написи й обличчя. Для PDF очищаються"
                + " лише властивості документа та XMP.",
            "Originals stay intact. Check rotation, visible text and faces. PDF cleaning covers"
                + " document properties and catalog XMP only."),
        14,
        soft);
    button(root, t("Оновлення на GitHub ↗", "Updates on GitHub ↗"), false)
        .setOnClickListener(
            v -> {
              try {
                startActivity(
                    new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/famous37/clearframe-android/releases")));
              } catch (Exception e) {
                toast("GitHub · famous37/clearframe-android");
              }
            });
    if (state == null
        && (Intent.ACTION_SEND.equals(getIntent().getAction())
            || Intent.ACTION_SEND_MULTIPLE.equals(getIntent().getAction())))
      receive(getIntent(), true);
    else if (state != null) {
      ArrayList<Uri> old = state.getParcelableArrayList("items");
      if (old != null && !old.isEmpty()) {
        items = old;
        process(false, false);
      }
    }
  }

  Switch toggle(LinearLayout p, String title, boolean value) {
    Switch s = new Switch(this);
    s.setText(title);
    s.setTextSize(16);
    s.setTextColor(ink);
    s.setMinHeight(d(52));
    s.setChecked(value);
    s.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
    s.setTrackTintList(android.content.res.ColorStateList.valueOf(soft));
    p.addView(s, -1, -2);
    return s;
  }

  public void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putParcelableArrayList("items", items);
  }

  void toast(String msg) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
  }

  protected void onActivityResult(int r, int c, Intent i) {
    super.onActivityResult(r, c, i);
    if (r == 1 && c == RESULT_OK && i != null) receive(i, false);
  }

  void receive(Intent i, boolean ask) {
    LinkedHashSet<Uri> set = new LinkedHashSet<>();
    ClipData clip = i.getClipData();
    if (clip != null)
      for (int j = 0; j < clip.getItemCount(); j++) set.add(clip.getItemAt(j).getUri());
    if (i.getData() != null) set.add(i.getData());
    if (Intent.ACTION_SEND.equals(i.getAction()))
      set.add((Uri) i.getParcelableExtra(Intent.EXTRA_STREAM));
    if (Intent.ACTION_SEND_MULTIPLE.equals(i.getAction())) {
      ArrayList<Uri> many = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
      if (many != null) set.addAll(many);
    }
    set.remove(null);
    if (set.isEmpty() || busy) return;
    items = new ArrayList<>(set);
    boolean quick = ask && auto.isChecked() && mask() != 0;
    process(quick, quick);
  }

  String preview(File file) {
    try (RandomAccessFile src = new RandomAccessFile(file, "r")) {
      int magic = src.readInt();
      if (magic == 0x25504446) return "";
      if (magic < 1024 && magic >= 0) {
        src.seek(8);
        int brand = src.readInt();
        if (brand != 0x68656963 && brand != 0x6d696631) return "";
      }
      android.media.ExifInterface ex = new android.media.ExifInterface(file.getAbsolutePath());
      StringBuilder b = new StringBuilder();
      for (String key :
          new String[] {
            "Make", "Model", "DateTimeOriginal", "Software", "Artist", "Copyright", "Orientation"
          }) {
        String val = ex.getAttribute(key);
        if (val != null && !val.trim().isEmpty()) {
          val = val.substring(0, Math.min(val.length(), 96));
          b.append("\n").append(key).append("   ").append(val);
        }
      }
      float[] latlon = new float[2];
      if (ex.getLatLong(latlon))
        b.append(String.format(Locale.US, "\nGPS   %.5f, %.5f", latlon[0], latlon[1]));
      return b.toString();
    } catch (Exception invalid) {
      return "";
    }
  }

  void process(boolean save, boolean quick) {
    if (busy) return;
    int flags = save ? mask() : 0;
    if (save && flags == 0) return;
    busy = true;
    pick.setEnabled(false);
    clean.setVisibility(8);
    share.setVisibility(8);
    saved.clear();
    reports.removeAllViews();
    for (CheckBox c : checks) c.setEnabled(false);
    new Thread(
            () -> {
              int j = 0;
              for (Uri u : items) {
                if (isDestroyed() || isFinishing()) return;
                final int ix = ++j;
                runOnUiThread(
                    () ->
                        status.setText(
                            (save ? t("Очищення ", "Cleaning ") : t("Перевірка ", "Scanning "))
                                + ix
                                + " / "
                                + items.size()));
                String name = "#" + ix, msg;
                File f = null, tmp = null;
                try {
                  if (!"content".equals(u.getScheme())) throw new IOException();
                  try (Cursor cur =
                      getContentResolver()
                          .query(u, new String[] {"_display_name"}, null, null, null)) {
                    if (cur != null && cur.moveToFirst() && cur.getString(0) != null)
                      name = cur.getString(0);
                  }
                  f = File.createTempFile("src", ".tmp", getCacheDir());
                  tmp = File.createTempFile("dst", ".tmp", getCacheDir());
                  try (InputStream in = getContentResolver().openInputStream(u);
                      OutputStream out = new FileOutputStream(f)) {
                    transfer(in, out);
                  }
                  String meta = preview(f);
                  Engine e = new Engine(f, tmp, flags);
                  if (save) {
                    store(e);
                    msg =
                        t("До   ", "Before   ")
                            + e.before
                            + meta
                            + "\n"
                            + t("Після   ", "After   ")
                            + e.after
                            + preview(e.result);
                  } else msg = e.before + meta;
                } catch (Exception | LinkageError err) {
                  msg =
                      t(
                          "Пропущено. Перевірте розмір, доступ або формат.",
                          "Skipped. Check size, access or format.");
                  if (err.getMessage() != null
                      && err.getMessage().matches(".*(MPF|Motion|Size|PDF).*"))
                    msg +=
                        "  "
                            + (err.getMessage().contains("PDF")
                                ? "PDF"
                                : err.getMessage().contains("Size") ? "32 MB" : "HDR / Motion");
                } finally {
                  if (f != null) f.delete();
                  if (tmp != null) tmp.delete();
                }
                final String title = name, details = msg;
                runOnUiThread(
                    () -> {
                      line(reports, title, 16, ink).setTypeface(Typeface.DEFAULT_BOLD);
                      line(reports, details, 14, soft).setTextIsSelectable(true);
                    });
              }
              runOnUiThread(
                  () -> {
                    if (isDestroyed()) return;
                    busy = false;
                    pick.setEnabled(true);
                    for (CheckBox c : checks) c.setEnabled(true);
                    status.setText(
                        save
                            ? t("Збережено ", "Saved ") + saved.size() + " / " + items.size()
                            : t("Вибрано файлів — ", "Files selected — ") + items.size());
                    if (!save || saved.isEmpty()) {
                      clean.setVisibility(0);
                      clean.setEnabled(mask() != 0);
                    }
                    if (!saved.isEmpty()) {
                      share.setVisibility(0);
                      line(
                          reports,
                          t(
                              "Папки ClearFrame у Pictures, Movies або Download.",
                              "ClearFrame folders in Pictures, Movies or Download."),
                          14,
                          accent);
                    }
                    line(
                        reports,
                        t(
                            "«—» означає, що відомих блоків не знайдено.",
                            "A dash means no recognized blocks were found."),
                        13,
                        soft);
                    scroll.smoothScrollTo(0, 0);
                    if (quick && !saved.isEmpty() && !isFinishing()) send();
                  });
            })
        .start();
  }

  void transfer(InputStream in, OutputStream out) throws IOException {
    byte[] b = new byte[65536];
    int n;
    while ((n = in.read(b)) != -1) {
      if (isDestroyed() || isFinishing()) throw new IOException();
      out.write(b, 0, n);
    }
  }

  void store(Engine e) throws IOException {
    boolean pdf = e.ext.equals("pdf"), video = e.ext.equals("mp4");
    ContentResolver cr = getContentResolver();
    ContentValues cv = new ContentValues();
    cv.put("_display_name", "CF_" + System.currentTimeMillis() + "." + e.ext);
    cv.put("mime_type", e.mime);
    cv.put("relative_path", (pdf ? "Download" : video ? "Movies" : "Pictures") + "/ClearFrame");
    cv.put("is_pending", 1);
    Uri dest =
        cr.insert(
            pdf
                ? MediaStore.Downloads.EXTERNAL_CONTENT_URI
                : video
                    ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    : MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            cv);
    if (dest == null) throw new IOException();
    try {
      try (InputStream in = new FileInputStream(e.result);
          OutputStream os = cr.openOutputStream(dest)) {
        transfer(in, os);
      }
      cv.clear();
      cv.put("is_pending", 0);
      if (cr.update(dest, cv, null, null) != 1) throw new IOException();
      if (saved.isEmpty()) shareMime = e.mime;
      else if (!shareMime.equals(e.mime))
        shareMime =
            shareMime.startsWith("image/") && e.mime.startsWith("image/") ? "image/*" : "*/*";
      saved.add(dest);
    } catch (Exception x) {
      cr.delete(dest, null, null);
      throw new IOException(x);
    }
  }

  void send() {
    boolean one = saved.size() == 1;
    Intent i =
        new Intent(one ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE)
            .setType(shareMime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    if (one) i.putExtra(Intent.EXTRA_STREAM, saved.get(0));
    else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, new ArrayList<>(saved));
    startActivity(Intent.createChooser(i, null));
  }
}
