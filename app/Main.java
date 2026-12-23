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
  Gallery gallery;
  TextView updateNote;
  ProgressBar updating;
  TextView status;
  Button pick, clean, share, erase, checkUpdate;
  Switch alerts;
  TextView formats;
  ArrayList<String> titles = new ArrayList<>(),
      before = new ArrayList<>(),
      after = new ArrayList<>(),
      paths = new ArrayList<>();
  boolean completed, checking;
  String downloadVersion;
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
    b.setStateListAnimator(null);
    b.setElevation(0);
    b.setTranslationZ(0);
    b.setPadding(d(12), d(10), d(12), d(10));
    b.setTypeface(Typeface.create("sans-serif-medium", 0));
    b.setForeground(
        new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x22099778), null, rounded(Color.WHITE)));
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
    formats = line(top, "JPEG  ·  PNG  ·  WebP  ·  HEIC  ·  PDF  ·  MP4", 13, 0xffd6ede8);
    gallery = new Gallery(this);
    LinearLayout.LayoutParams images = new LinearLayout.LayoutParams(-1, -2);
    images.topMargin = d(8);
    images.bottomMargin = d(4);
    top.addView(gallery, images);
    pick = button(top, t("＋   Вибрати файли", "＋   Choose files"), true);
    pick.setBackground(rounded(0xffabf6d2));
    pick.setTextColor(0xff103c40);
    pick.setTextSize(16);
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
    top.removeView(pick);
    top.addView(pick);
    erase = button(top, t("Очистити історію", "Clear history"), false);
    erase.setVisibility(8);
    erase.setOnClickListener(
        v -> {
          if (!busy) {
            gallery.reset();
            items.clear();
            saved.clear();
            resetReports();
            shareMime = null;
            completed = false;
            status.setText(t("Очищення метаданих", "Clean metadata"));
            formats.setVisibility(0);
            for (View x : new View[] {erase, share, clean}) x.setVisibility(8);
            pick.setText(t("＋   Вибрати файли", "＋   Choose files"));
            pick.setBackground(rounded(0xffabf6d2));
            pick.setTextColor(0xff103c40);
            pick.setTextSize(16);
            pick.setMinHeight(d(52));
            scroll.scrollTo(0, 0);
            toast(t("Історію очищено. Файли збережено.", "History cleared. Files kept."));
          }
        });
    reports = new LinearLayout(this);
    reports.setOrientation(1);
    clean.setBackground(rounded(Color.WHITE));
    clean.setTextColor(0xff07574f);
    share.setBackground(rounded(0xffabf6d2));
    share.setTextColor(0xff103c40);
    root.addView(reports, -1, -2);
    reports.setVisibility(8);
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
    LinearLayout updates = panel();
    LinearLayout updateRow = new LinearLayout(this);
    updateRow.setGravity(16);
    updates.addView(updateRow, -1, -2);
    TextView heading = line(updateRow, t("Оновлення", "Updates"), 18, ink);
    heading.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
    TextView versionBadge = line(updateRow, "v" + Version.CURRENT, 13, accent);
    versionBadge.setBackground(rounded(dark ? 0xff24423d : 0xffe3f4ed));
    versionBadge.setPadding(d(11), d(5), d(11), d(5));
    versionBadge.setTypeface(Typeface.DEFAULT_BOLD);
    alerts =
        toggle(
            updates,
            t("Сповіщати про нові версії", "Notify me about updates"),
            prefs.getBoolean("updates", false));
    alerts.setOnCheckedChangeListener(
        (v, on) -> {
          if (on
              && Build.VERSION.SDK_INT >= 33
              && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 51);
            return;
          }
          if (updateNote != null) {
            updateNote.setText(
                t("Автоматична перевірка раз на добу.", "Automatic checks once a day."));
            updateNote.setVisibility(on ? 0 : 8);
          }
          setAlerts(on);
        });
    updateNote =
        line(
            updates,
            t("Автоматична перевірка раз на добу.", "Automatic checks once a day."),
            13,
            soft);
    updateNote.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    updateNote.setVisibility(alerts.isChecked() ? 0 : 8);
    updates.setPadding(d(16), d(15), d(16), d(16));
    checkUpdate = button(updates, "", true);
    checkUpdate.setOnClickListener(v -> checkNow());
    updating = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    updating.setIndeterminate(true);
    updating.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));
    updates.addView(updating, -1, d(6));
    updating.setVisibility(8);
    updateAction(0);
    if (state == null
        && (Intent.ACTION_SEND.equals(getIntent().getAction())
            || Intent.ACTION_SEND_MULTIPLE.equals(getIntent().getAction())))
      receive(getIntent(), true);
    else if (state != null) {
      ArrayList<Uri> old = state.getParcelableArrayList("items");
      if (old != null && !old.isEmpty()) {
        items = old;
        if (state.getBoolean("ready")) {
          saved = state.getParcelableArrayList("saved");
          shareMime = state.getString("mime");
          titles = state.getStringArrayList("titles");
          before = state.getStringArrayList("before");
          after = state.getStringArrayList("after");
          paths = state.getStringArrayList("paths");
          finishList(state.getBoolean("completed"));
        } else process(false, false);
      }
    }
  }

  void setAlerts(boolean enabled) {
    try {
      if (enabled && !getSystemService(NotificationManager.class).areNotificationsEnabled()) {
        alerts.setChecked(false);
        startActivity(
            new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
        return;
      }
      Updates.schedule(this, enabled);
    } catch (Exception ex) {
      if (enabled) alerts.setChecked(false);
      toast(t("Не вдалося змінити розклад.", "Could not change schedule."));
    }
  }

  @Override
  public void onRequestPermissionsResult(int code, String[] names, int[] grants) {
    super.onRequestPermissionsResult(code, names, grants);
    if (code == 51) {
      if (grants.length > 0 && grants[0] == 0) setAlerts(true);
      else {
        alerts.setChecked(false);
        toast(t("Сповіщення вимкнено", "Notifications off"));
      }
    }
  }

  @Override
  protected void onDestroy() {
    if (gallery != null) gallery.stop();
    super.onDestroy();
  }

  void updateAction(int state) {
    boolean loading = state == 1, ready = state == 3;
    checkUpdate.setEnabled(!loading);
    updating.setVisibility(loading ? 0 : 8);
    int fg = ready ? bg : accent, fill = ready ? accent : dark ? 0xff243e3d : 0xffe2f4ec;
    GradientDrawable face = rounded(fill);
    face.setCornerRadius(d(15));
    checkUpdate.setBackground(face);
    checkUpdate.setTextColor(fg);
    String label =
        loading
            ? t("Перевіряю…", "Checking…")
            : ready
                ? t("Завантажити APK ", "Download APK ") + downloadVersion
                : state == 2
                    ? t("Перевірити ще раз", "Check again")
                    : state == 4
                        ? t("Повторити перевірку", "Retry")
                        : t("Перевірити оновлення", "Check for updates");
    checkUpdate.setText(label);
    checkUpdate.setCompoundDrawablesRelative(
        new UpdateIcon(d(21), fg, ready),
        null,
        new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT) {
          {
            setBounds(0, 0, d(21), d(21));
          }
        },
        null);
    checkUpdate.setCompoundDrawablePadding(d(4));
    if (loading) updateNote.setVisibility(8);
    if (state >= 2) {
      updateNote.setVisibility(0);
      updateNote.setTextColor(state == 4 ? soft : accent);
      updateNote.setText(
          state == 2
              ? t("Встановлено останню версію", "You’re up to date")
              : ready
                  ? t("Доступне оновлення з GitHub", "An update is available on GitHub")
                  : t(
                      "Немає зв’язку з GitHub. Відкрити релізи ↗",
                      "Cannot reach GitHub. Open releases ↗"));
      updateNote.setOnClickListener(state == 4 ? v -> open(Version.ROOT + "latest") : null);
    }
  }

  static final class UpdateIcon extends android.graphics.drawable.Drawable {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final boolean down;

    UpdateIcon(int size, int color, boolean download) {
      setBounds(0, 0, size, size);
      down = download;
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(2);
      p.setStrokeCap(Paint.Cap.ROUND);
      p.setStrokeJoin(Paint.Join.ROUND);
      p.setColor(color);
    }

    @Override
    public void draw(Canvas c) {
      Rect b = getBounds();
      int count = c.save();
      c.translate(b.left, b.top);
      c.scale(b.width() / 24f, b.height() / 24f);
      Path path = new Path();
      if (down) {
        path.moveTo(12, 3);
        path.lineTo(12, 15);
        path.moveTo(7, 10);
        path.lineTo(12, 15);
        path.lineTo(17, 10);
        path.moveTo(4, 16);
        path.lineTo(4, 20);
        path.lineTo(20, 20);
        path.lineTo(20, 16);
      } else {
        c.drawArc(3, 3, 21, 21, 30, 310, false, p);
        path.moveTo(20, 3);
        path.lineTo(20, 9);
        path.lineTo(14, 9);
      }
      c.drawPath(path, p);
      c.restoreToCount(count);
    }

    public void setAlpha(int a) {
      p.setAlpha(a);
    }

    public void setColorFilter(ColorFilter f) {
      p.setColorFilter(f);
    }

    public int getOpacity() {
      return PixelFormat.TRANSLUCENT;
    }
  }

  void checkNow() {
    if (checking) return;
    if (downloadVersion != null) {
      open(Version.apk(downloadVersion));
      return;
    }
    checking = true;
    updateAction(1);
    new Thread(
            () -> {
              String v = null;
              try {
                v = Updates.check();
              } catch (Exception ignored) {
              }
              final String version = v;
              runOnUiThread(
                  () -> {
                    if (isDestroyed()) return;
                    checking = false;
                    boolean newer = Version.newer(version);
                    if (newer) downloadVersion = version;
                    updateAction(version == null ? 4 : newer ? 3 : 2);
                  });
            })
        .start();
  }

  String local(String s) {
    if (!uk) return s;
    return s.replace("AI ·", "ШІ ·")
        .replace("Orientation", "Орієнтація")
        .replace("DateTimeOriginal", "Дата знімка")
        .replace("Software", "Програма")
        .replace("Make", "Виробник")
        .replace("Model", "Модель")
        .replace("MP4 · date", "MP4 · дата");
  }

  void resetReports() {
    reports.removeAllViews();
    reports.setVisibility(8);
    titles.clear();
    before.clear();
    after.clear();
    paths.clear();
    erase.setVisibility(8);
  }

  void report(int i) {
    LinearLayout cardView = new LinearLayout(this);
    cardView.setOrientation(1);
    cardView.setBackground(rounded(card));
    cardView.setPadding(d(16), d(10), d(16), d(12));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = d(12);
    reports.addView(cardView, lp);
    String path = paths.get(i), a = after.get(i), b = before.get(i);
    boolean failed = path.equals("!");
    TextView name = line(cardView, titles.get(i), 15, ink);
    name.setTypeface(Typeface.DEFAULT_BOLD);
    name.setSingleLine();
    name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
    String none = t("Відомих метаданих не знайдено", "No recognized metadata");
    if (failed) {
      line(
          cardView,
          t(
                  "Пропущено. Перевірте формат, доступ і вільне місце.",
                  "Skipped. Check format, access and storage.")
              + b,
          14,
          soft);
      return;
    }
    if (!path.isEmpty()) {
      line(
          cardView,
          a.equals("—")
              ? t("✓  Метадані видалено", "✓  Metadata removed")
              : t("Залишилося • ", "Remaining • ") + local(a),
          15,
          accent);
      line(cardView, path, 13, soft);
    } else line(cardView, b.equals("—") ? none : local(b), 14, soft);
    if (!path.isEmpty() || titles.get(i).length() > 28) {
      TextView more = line(cardView, t("Докладніше  ⌄", "Details  ⌄"), 14, accent);
      more.setMinHeight(d(42));
      more.setGravity(16);
      TextView body =
          line(
              cardView,
              titles.get(i)
                  + (path.isEmpty()
                      ? ""
                      : "\n"
                          + t("До очищення  ·  ", "Before  ·  ")
                          + (b.equals("—") ? none : local(b))),
              14,
              soft);
      body.setTextIsSelectable(true);
      body.setVisibility(8);
      more.setOnClickListener(
          v -> {
            boolean show = body.getVisibility() != 0;
            body.setVisibility(show ? 0 : 8);
            more.setText(show ? t("Згорнути  ⌃", "Hide  ⌃") : t("Докладніше  ⌄", "Details  ⌄"));
          });
    }
  }

  void finishList(boolean save) {
    gallery.show(items);
    completed = save;
    busy = false;
    formats.setVisibility(8);
    reports.removeAllViews();
    reports.setVisibility(0);
    erase.setVisibility(0);
    pick.setEnabled(true);
    pick.setVisibility(0);
    pick.setText(t("＋  Інші файли", "＋  Choose again"));
    for (Button b : new Button[] {pick, erase}) {
      b.setMinHeight(d(44));
      b.setTextSize(15);
      b.setTextColor(0xffe3fff4);
      b.setBackground(rounded(b == pick ? 0x22ffffff : 0x00000000));
      ((LinearLayout.LayoutParams) b.getLayoutParams()).topMargin = d(3);
    }
    for (CheckBox c : checks) c.setEnabled(true);
    status.setText(
        save
            ? t("Збережено ", "Saved ") + saved.size() + " / " + items.size()
            : t("Вибрано файлів · ", "Files selected · ") + items.size());
    boolean valid = paths.stream().anyMatch(x -> !x.equals("!"));
    clean.setVisibility(!save && valid ? 0 : 8);
    clean.setEnabled(mask() != 0);
    share.setVisibility(saved.isEmpty() ? 8 : 0);
    share.setText(
        saved.size() == 1
            ? t("Поділитися копією", "Share copy")
            : t("Поділитися копіями", "Share copies"));
    for (int i = 0; i < titles.size(); i++) report(i);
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
        .setTitle("ClearFrame  1.4.0")
        .setMessage(
            t(
                "Розробник — Василь Шлемко\n\n"
                    + "ClearFrame створює очищені копії світлин, відео й PDF на вашому пристрої."
                    + " Виберіть поглиблене очищення або позначте окремі групи даних. Перегляньте"
                    + " результат і поділіться копією.\n\n"
                    + "Очищення історії прибирає звіти з екрана. Збережені файли залишаються. Для"
                    + " великих зображень потрібне вільне місце. MPF, Motion Photo, підписані та"
                    + " зашифровані PDF пропускаються.\n\n"
                    + "Перевірка оновлень звертається до GitHub. Жоден обраний файл не"
                    + " надсилається.",
                "Developer — Vasyl Shlemko\n\n"
                    + "ClearFrame creates clean copies of photos, videos and PDFs on your device."
                    + " Choose Deep or select metadata groups. Review the results and share your"
                    + " copy.\n\n"
                    + "Clearing history removes reports and keeps saved files. Large images need"
                    + " enough free space. MPF, Motion Photos, signed and encrypted PDFs are"
                    + " skipped.\n\n"
                    + "Update checks contact GitHub. Your selected files stay on your device."))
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
    if (items.size() > 100) return;
    b.putParcelableArrayList("items", items);
    if (!busy
        && titles.size() == items.size()
        && before.toString().length() + after.toString().length() < 80000) {
      b.putBoolean("ready", true);
      b.putBoolean("completed", completed);
      b.putParcelableArrayList("saved", saved);
      b.putString("mime", shareMime);
      b.putStringArrayList("titles", titles);
      b.putStringArrayList("before", before);
      b.putStringArrayList("after", after);
      b.putStringArrayList("paths", paths);
    }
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
        if (val != null
            && !val.trim().isEmpty()
            && !(key.equals("Orientation") && (val.equals("0") || val.equals("1")))) {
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
    gallery.show(items);
    pick.setEnabled(false);
    pick.setVisibility(8);
    clean.setVisibility(8);
    share.setVisibility(8);
    saved.clear();
    resetReports();
    formats.setVisibility(8);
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
                String name = "#" + ix;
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
                  String meta = f.length() <= 16000000 ? preview(f) : "";
                  Engine e = new Engine(f, tmp, flags);
                  String folder = "";
                  String post = "";
                  if (save) {
                    post = e.after + (e.result.length() <= 16000000 ? preview(e.result) : "");
                    store(e);
                    folder =
                        (e.ext.equals("pdf")
                                ? "Download"
                                : e.ext.equals("mp4") ? "Movies" : "Pictures")
                            + "/ClearFrame";
                  }
                  titles.add(name);
                  before.add(e.before + meta);
                  after.add(post);
                  paths.add(folder);
                } catch (Exception | LinkageError err) {
                  titles.add(name);
                  before.add(
                      err.getMessage() != null && err.getMessage().matches(".*(MPF|Motion).*")
                          ? "  HDR / Motion"
                          : "");
                  after.add("");
                  paths.add("!");
                } finally {
                  if (f != null) f.delete();
                  if (tmp != null) tmp.delete();
                }
              }
              runOnUiThread(
                  () -> {
                    if (isDestroyed()) return;
                    finishList(save);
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
