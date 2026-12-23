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
  boolean deep;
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
    if (deep) return 31;
    int m = 0;
    for (int i = 0; i < 4; i++) if (checks[i].isChecked()) m |= 1 << i;
    return m;
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(getApplicationContext());
    prefs = getSharedPreferences("settings", 0);
    dark = prefs.getBoolean("night", (getResources().getConfiguration().uiMode & 48) == 32);
    bg = dark ? 0xff0f191c : 0xfff2f6f5;
    card = dark ? 0xff1b2b30 : Color.WHITE;
    ink = dark ? 0xffedf9fa : 0xff102f34;
    soft = dark ? 0xffb6cacf : 0xff466168;
    accent = dark ? 0xff8debc8 : 0xff076455;
    scroll = new ScrollView(this);
    scroll.setBackgroundColor(bg);
    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(1);
    shell.setBackgroundColor(bg);
    shell.setOnApplyWindowInsetsListener(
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
    root.setPadding(d(16), d(0), d(16), d(28));
    scroll.addView(root);
    uk = prefs.getBoolean("uk", uk);
    deep = prefs.getBoolean("deep", prefs.getInt("mask", 15) == 15);
    LinearLayout header = new LinearLayout(this);
    header.setGravity(16);
    header.setPadding(d(16), d(8), d(12), d(4));
    shell.addView(header, -1, -2);
    ImageView logo = new ImageView(this);
    logo.setImageResource(getApplicationInfo().icon);
    logo.setClipToOutline(true);
    logo.setBackground(rounded(card));
    header.addView(logo, d(34), d(34));
    TextView brand = line(header, "  ClearFrame", 20, ink);
    brand.setSingleLine();
    brand.setAutoSizeTextTypeUniformWithConfiguration(12, 20, 1, 2);
    brand.setLayoutParams(new LinearLayout.LayoutParams(0, d(46), 1));
    brand.setGravity(16);
    TextView lang = chip(header, uk ? "UA / EN" : "EN / UA", 80);
    lang.setContentDescription(t("Перемкнути на англійську", "Switch to Ukrainian"));
    lang.setOnClickListener(
        v -> {
          if (!busy) {
            prefs.edit().putBoolean("uk", !uk).apply();
            recreate();
          }
        });
    TextView info = chip(header, "ⓘ", 44);
    info.setTextSize(23);
    info.setContentDescription(t("Про застосунок", "About ClearFrame"));
    info.setOnClickListener(v -> about());
    shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(shell);
    LinearLayout top = panel();
    top.setPadding(d(19), d(16), d(19), d(18));
    GradientDrawable hero =
        new GradientDrawable(
            GradientDrawable.Orientation.TL_BR, new int[] {0xff103c40, 0xff07574f, 0xff08735b});
    hero.setCornerRadius(d(24));
    top.setBackground(hero);
    line(top, t("●   НА ПРИСТРОЇ", "●   ON DEVICE"), 12, 0xffa7f2ce).setLetterSpacing(.09f);
    status = line(top, t("Очищення метаданих", "Clean metadata"), 23, Color.WHITE);
    line(top, "JPEG  ·  PNG  ·  WebP  ·  HEIC  ·  PDF  ·  MP4", 13, 0xffd6ede8);
    pick = button(top, t("＋   Вибрати файли", "＋   Choose files"), true);
    pick.setBackground(rounded(0xffabf6d2));
    pick.setTextColor(0xff103c40);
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
    clean.setBackground(rounded(Color.WHITE));
    clean.setTextColor(0xff07574f);
    share.setBackground(rounded(0xffabf6d2));
    share.setTextColor(0xff103c40);
    root.addView(reports, -1, -2);
    reports.setPadding(d(12), 0, d(12), 0);
    LinearLayout opts = panel();
    line(opts, t("Режим очищення", "Cleaning mode"), 18, ink);
    LinearLayout bar = new LinearLayout(this);
    bar.setBackground(rounded(bg));
    bar.setPadding(d(4), d(4), d(4), d(4));
    opts.addView(bar, -1, -2);
    TextView strong = chip(bar, t("Поглиблений", "Deep"), 0),
        custom = chip(bar, t("Вибірковий", "Custom"), 0);
    TextView note =
        line(
            opts,
            t(
                "Видалити всі відомі групи метаданих і перевірити копію на згадки про ШІ.",
                "Remove all recognized metadata groups and check the copy for AI references."),
            14,
            soft);
    LinearLayout fields = new LinearLayout(this);
    fields.setOrientation(1);
    opts.addView(fields, -1, -2);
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
      fields.addView(c, -1, -2);
      c.setChecked((prefs.getInt("mask", 15) & 1 << j) != 0);
      c.setOnCheckedChangeListener(
          (v, on) -> {
            prefs.edit().putInt("mask", mask() & 15).apply();
            clean.setEnabled(mask() != 0 && !busy);
          });
    }
    Runnable render =
        () -> {
          strong.setBackground(rounded(deep ? accent : bg));
          strong.setTextColor(deep ? bg : ink);
          custom.setBackground(rounded(!deep ? accent : bg));
          custom.setTextColor(!deep ? bg : ink);
          strong.setSelected(deep);
          custom.setSelected(!deep);
          fields.setVisibility(deep ? 8 : 0);
          note.setVisibility(deep ? 0 : 8);
          clean.setEnabled(mask() != 0 && !busy);
        };
    strong.setOnClickListener(
        v -> {
          if (!busy) {
            deep = true;
            prefs.edit().putBoolean("deep", true).apply();
            render.run();
          }
        });
    custom.setOnClickListener(
        v -> {
          if (!busy) {
            deep = false;
            prefs.edit().putBoolean("deep", false).apply();
            render.run();
          }
        });
    render.run();
    LinearLayout settings = panel();
    auto = toggle(settings, t("Швидке очищення", "Quick clean"), prefs.getBoolean("auto", false));
    auto.setOnCheckedChangeListener((v, b) -> prefs.edit().putBoolean("auto", b).apply());
    line(
        settings,
        t(
            "Після «Поділитися → ClearFrame» відразу підготувати копії до надсилання.",
            "Share to ClearFrame to prepare copies for sending immediately."),
        13,
        soft);
    View rule = new View(this);
    rule.setBackgroundColor(bg);
    settings.addView(rule, -1, d(1));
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
    TextView foot = line(root, t("Оновлення на GitHub  ↗", "Updates on GitHub  ↗"), 14, accent);
    foot.setGravity(17);
    foot.setMinHeight(d(52));
    foot.setOnClickListener(
        v -> open("https://github.com/famous37/clearframe-android/releases/latest"));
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

  TextView chip(LinearLayout row, String label, int width) {
    TextView x = line(row, label, 14, accent);
    x.setGravity(17);
    x.setTypeface(Typeface.DEFAULT_BOLD);
    x.setClickable(true);
    x.setFocusable(true);
    x.setBackground(rounded(card));
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(d(width), d(44), width == 0 ? 1 : 0);
    if (width > 0) lp.leftMargin = d(5);
    x.setLayoutParams(lp);
    return x;
  }

  void open(String url) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (Exception missing) {
      toast(url);
    }
  }

  void about() {
    new AlertDialog.Builder(
            this,
            dark
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert)
        .setTitle("ClearFrame  1.2.0")
        .setMessage(
            t(
                "Розробник — д-р Василь Шлемко\n"
                    + "Хірург-ортопед і травматолог\n\n"
                    + "Перед публікацією перевірте, що файл повідомляє про його автора, місце"
                    + " зйомки й редактор. ClearFrame очищає копії на пристрої. Ориґінали"
                    + " залишаються без змін.\n\n"
                    + "Виберіть файли й режим. Поглиблений режим прибирає доступні EXIF, GPS, XMP,"
                    + " C2PA та інші службові записи. У вибірковому позначте потрібні групи."
                    + " Порівняйте звіти й поділіться копіями.\n\n"
                    + "JPEG, PNG і WebP до 32 МБ. Motion Photo, MPF, підписані й зашифровані PDF"
                    + " пропускаються. Видимі написи й водяні знаки можуть залишитися. C2PA саме по"
                    + " собі не доводить використання ШІ.",
                "Developer — Dr. Vasyl Shlemko, MD, MMed\n"
                    + "Orthopaedic & Trauma Surgeon\n\n"
                    + "Check what a file reveals about its author, location and editing tools"
                    + " before sharing. ClearFrame cleans copies on your device and keeps originals"
                    + " intact.\n\n"
                    + "Choose files and a mode. Deep removes supported EXIF, GPS, XMP, C2PA and"
                    + " other metadata. Custom lets you select groups. Compare the reports and"
                    + " share your copies.\n\n"
                    + "JPEG, PNG and WebP up to 32 MB. Motion Photos, MPF, signed and encrypted"
                    + " PDFs are skipped. Visible text and watermarks may remain. C2PA alone does"
                    + " not indicate AI generation."))
        .setPositiveButton(t("Закрити", "Close"), null)
        .setNeutralButton(
            t("Вебверсія", "Web app"),
            (v, w) -> open("https://famous37.github.io/clearframe-android/"))
        .show();
  }

  Switch toggle(LinearLayout p, String title, boolean value) {
    Switch s = new Switch(this);
    s.setText(title);
    s.setTextSize(16);
    s.setTextColor(ink);
    s.setMinHeight(d(52));
    s.setChecked(value);
    s.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
    s.setTrackTintList(
        new android.content.res.ColorStateList(
            new int[][] {{android.R.attr.state_checked}, {}}, new int[] {accent, 0xff869998}));
    s.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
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
    pick.setVisibility(8);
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
                final String title = name,
                    details =
                        uk
                            ? msg.replace("AI ·", "ШІ ·")
                                .replace("Orientation", "Орієнтація")
                                .replace("DateTimeOriginal", "Дата знімка")
                                .replace("Software", "Програма")
                                .replace("Model", "Модель")
                                .replace("Make", "Виробник")
                                .replace("MP4 · date", "MP4 · дата")
                            : msg;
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
                    pick.setVisibility(0);
                    pick.setText(t("＋  Інші файли", "＋  Choose again"));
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
