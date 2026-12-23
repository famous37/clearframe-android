package ua.clearframe.local;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

final class Gallery extends HorizontalScrollView {
  final Main a;
  final LinearLayout rail;
  final ExecutorService loader = Executors.newSingleThreadExecutor();
  final ExecutorService viewer = Executors.newSingleThreadExecutor();
  final List<Uri> photos = new ArrayList<>();
  final List<Uri> selection = new ArrayList<>();
  volatile int generation, slide;
  Dialog dialog;
  int current;

  Gallery(Main context) {
    super(context);
    a = context;
    rail = new LinearLayout(a);
    addView(rail, new FrameLayout.LayoutParams(-2, -2));
    setFillViewport(true);
    setHorizontalScrollBarEnabled(false);
    setClipToPadding(false);
    setVisibility(GONE);
    setOnScrollChangeListener((v, x, y, px, py) -> visibleTiles());
  }

  void reset() {
    generation++;
    slide++;
    if (dialog != null) dialog.dismiss();
    photos.clear();
    selection.clear();
    rail.removeAllViews();
    scrollTo(0, 0);
    setVisibility(GONE);
  }

  void stop() {
    reset();
    loader.shutdownNow();
    viewer.shutdownNow();
  }

  void show(ArrayList<Uri> items) {
    if (items.equals(selection)) return;
    reset();
    int token = generation;
    selection.addAll(items);
    ArrayList<Uri> copy = new ArrayList<>(items);
    loader.execute(
        () -> {
          ArrayList<Uri> images = new ArrayList<>();
          for (Uri uri : copy) {
            if (token != generation) return;
            try {
              if (!"content".equals(uri.getScheme())) continue;
              String mime = a.getContentResolver().getType(uri);
              if (mime == null
                  || mime.startsWith("image/")
                  || mime.equals("application/octet-stream")) images.add(uri);
            } catch (Exception ignored) {
            }
          }
          a.runOnUiThread(
              () -> {
                if (token != generation || images.isEmpty()) return;
                photos.addAll(images);
                boolean single = photos.size() == 1;
                for (int i = 0; i < photos.size(); i++) {
                  final int pos = i;
                  FrameLayout tile = new FrameLayout(a);
                  GradientDrawable frame = a.rounded(0x44061e22);
                  frame.setCornerRadius(a.d(14));
                  frame.setStroke(a.d(1), 0x48ffffff);
                  tile.setBackground(frame);
                  tile.setClipToOutline(true);
                  tile.setFocusable(true);
                  tile.setContentDescription(
                      a.t("Відкрити фото ", "Open photo ") + (i + 1) + " / " + photos.size());
                  tile.setOnClickListener(v -> open(pos));
                  TextView label = caption(single ? a.t("Перегляд", "Preview") : "" + (i + 1));
                  tile.addView(label, new FrameLayout.LayoutParams(-1, -1));
                  ImageView pic = new ImageView(a);
                  pic.setScaleType(
                      single ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
                  tile.addView(pic, new FrameLayout.LayoutParams(-1, -1));
                  tile.setTag(pic);
                  TextView badge = caption(single ? "⤢" : "" + (i + 1));
                  badge.setTextSize(single ? 19 : 12);
                  badge.setBackground(a.rounded(0xaa0c292a));
                  badge.setPadding(a.d(6), 0, a.d(6), 0);
                  badge.setMinWidth(a.d(24));
                  badge.setMinHeight(a.d(24));
                  FrameLayout.LayoutParams corner =
                      new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
                  corner.setMargins(0, 0, a.d(6), a.d(6));
                  tile.addView(badge, corner);
                  LinearLayout.LayoutParams lp =
                      new LinearLayout.LayoutParams(
                          single ? 0 : a.d(106), a.d(single ? 166 : 106), single ? 1 : 0);
                  if (i > 0) lp.leftMargin = a.d(8);
                  rail.addView(tile, lp);
                }
                setVisibility(VISIBLE);
                post(this::visibleTiles);
              });
        });
  }

  TextView caption(String s) {
    TextView v = new TextView(a);
    v.setGravity(Gravity.CENTER);
    v.setText(s);
    v.setTextColor(Color.WHITE);
    v.setTextSize(14);
    return v;
  }

  @Override
  protected void onMeasure(int widthSpec, int heightSpec) {
    super.onMeasure(widthSpec, heightSpec);
    // HorizontalScrollView normally allows the child to grow to the bitmap width.
    if (rail.getChildCount() == 1) {
      int width = getMeasuredWidth() - getPaddingLeft() - getPaddingRight();
      if (width > 0) {
        rail.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(rail.getMeasuredHeight(), MeasureSpec.EXACTLY));
      }
    }
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    post(this::visibleTiles);
  }

  void visibleTiles() {
    if (getWidth() == 0 || loader.isShutdown()) return;
    int left = getScrollX() - a.d(160),
        right = getScrollX() + getWidth() + a.d(160),
        token = generation;
    for (int i = 0; i < rail.getChildCount(); i++) {
      View tile = rail.getChildAt(i);
      ImageView pic = (ImageView) tile.getTag();
      if (tile.getRight() < left || tile.getLeft() > right) {
        pic.setImageDrawable(null);
        pic.setBackgroundColor(Color.TRANSPARENT);
        pic.setTag(null);
        continue;
      }
      if (pic.getTag() != null) continue;
      Uri uri = photos.get(i);
      pic.setTag(uri);
      int side = photos.size() == 1 ? 1080 : 360;
      loader.execute(
          () -> {
            if (token != generation) return;
            Bitmap b = decode(uri, side);
            a.runOnUiThread(
                () -> {
                  if (token == generation && uri.equals(pic.getTag())) {
                    if (b != null) {
                      pic.setImageBitmap(b);
                      pic.setBackgroundColor(0xff103539);
                      // ImageView.setAlpha(int) changes the drawable, independent of View alpha.
                      pic.setImageAlpha(255);
                    } else
                      ((TextView) ((FrameLayout) tile).getChildAt(0))
                          .setText(a.t("Без прев’ю", "No preview"));
                  }
                });
          });
    }
  }

  Bitmap decode(Uri uri, int limit) {
    try {
      return ImageDecoder.decodeBitmap(
          ImageDecoder.createSource(a.getContentResolver(), uri),
          (decoder, info, src) -> {
            int w = info.getSize().getWidth(), h = info.getSize().getHeight();
            float scale = Math.min(1f, (float) limit / Math.max(w, h));
            decoder.setTargetSize(
                Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
          });
    } catch (Exception | OutOfMemoryError failure) {
      return null;
    }
  }

  TextView counter, loading;
  Zoom photo;

  void open(int i) {
    if (dialog != null || photos.isEmpty()) return;
    Dialog box = dialog = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
    LinearLayout page = new LinearLayout(a);
    page.setOrientation(1);
    page.setBackgroundColor(0xff071317);
    page.setPadding(a.d(12), 0, a.d(12), 0);
    page.setOnApplyWindowInsetsListener(
        (v, in) -> {
          v.setPadding(
              a.d(12) + in.getSystemWindowInsetLeft(),
              in.getSystemWindowInsetTop(),
              a.d(12) + in.getSystemWindowInsetRight(),
              in.getSystemWindowInsetBottom());
          return in;
        });
    LinearLayout head = new LinearLayout(a);
    page.addView(head, -1, a.d(56));
    counter = caption("");
    counter.setGravity(19);
    head.addView(counter, new LinearLayout.LayoutParams(0, -1, 1));
    control(head, "×", a.t("Закрити", "Close"), box::dismiss);
    FrameLayout screen = new FrameLayout(a);
    page.addView(screen, new LinearLayout.LayoutParams(-1, 0, 1));
    photo = new Zoom();
    screen.addView(photo, -1, -1);
    loading = caption("");
    screen.addView(loading, -1, -1);
    LinearLayout nav = new LinearLayout(a);
    nav.setGravity(17);
    page.addView(nav, -1, a.d(66));
    if (photos.size() > 1)
      control(nav, "‹", a.t("Попереднє", "Previous"), () -> select(current - 1));
    nav.addView(
        caption(a.t("Двічі торкніться для масштабу", "Double tap to zoom")),
        new LinearLayout.LayoutParams(0, -1, 1));
    if (photos.size() > 1) control(nav, "›", a.t("Наступне", "Next"), () -> select(current + 1));
    box.setContentView(page);
    box.setOnDismissListener(
        x -> {
          slide++;
          photo.setImageDrawable(null);
          photo = null;
          loading = null;
          counter = null;
          dialog = null;
        });
    box.show();
    box.getWindow().setLayout(-1, -1);
    select(i);
  }

  void control(LinearLayout row, String text, String desc, Runnable action) {
    TextView b = caption(text);
    b.setTextSize(30);
    b.setContentDescription(desc);
    b.setFocusable(true);
    b.setOnClickListener(x -> action.run());
    row.addView(b, a.d(52), -1);
  }

  void select(int i) {
    if (photos.isEmpty()) return;
    current = (i + photos.size()) % photos.size();
    Uri u = photos.get(current);
    int id = ++slide;
    counter.setText(a.t("Фото  ", "Photo  ") + (current + 1) + " / " + photos.size());
    photo.resetZoom();
    photo.setImageDrawable(null);
    loading.setText(a.t("Завантаження…", "Loading…"));
    viewer.execute(
        () -> {
          if (slide != id) return;
          Bitmap b = decode(u, 2048);
          a.runOnUiThread(
              () -> {
                if (id != slide || photo == null) return;
                loading.setText(b == null ? a.t("Прев’ю недоступне", "Preview unavailable") : "");
                photo.setImageBitmap(b);
              });
        });
  }

  final class Zoom extends ImageView {
    float zoom = 1, dx, dy;
    boolean pinched;
    final GestureDetector gestures;
    final ScaleGestureDetector pinch;

    Zoom() {
      super(a);
      setScaleType(ScaleType.FIT_CENTER);
      gestures =
          new GestureDetector(
              a,
              new GestureDetector.SimpleOnGestureListener() {
                public boolean onDown(MotionEvent e) {
                  return true;
                }

                public boolean onDoubleTap(MotionEvent e) {
                  if (zoom > 1) resetZoom();
                  else {
                    zoom = 2.5f;
                    dx = (getWidth() / 2f - e.getX()) * 1.5f;
                    dy = (getHeight() / 2f - e.getY()) * 1.5f;
                    apply();
                  }
                  return true;
                }

                public boolean onScroll(MotionEvent s, MotionEvent e, float x, float y) {
                  if (zoom > 1 && !pinched) {
                    dx -= x;
                    dy -= y;
                    apply();
                  }
                  return true;
                }

                public boolean onFling(MotionEvent s, MotionEvent e, float x, float y) {
                  if (s != null
                      && !pinched
                      && zoom == 1
                      && photos.size() > 1
                      && Math.abs(x) > Math.abs(y)
                      && Math.abs(e.getX() - s.getX()) > a.d(40))
                    select(current + (x < 0 ? 1 : -1));
                  return true;
                }
              });
      pinch =
          new ScaleGestureDetector(
              a,
              new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                public boolean onScale(ScaleGestureDetector g) {
                  pinched = true;
                  zoom = Math.min(5, Math.max(1, zoom * g.getScaleFactor()));
                  apply();
                  return true;
                }
              });
      pinch.setQuickScaleEnabled(false);
    }

    void resetZoom() {
      zoom = 1;
      dx = dy = 0;
      apply();
    }

    void apply() {
      float maxX = getWidth() * (zoom - 1) / 2, maxY = getHeight() * (zoom - 1) / 2;
      dx = Math.max(-maxX, Math.min(maxX, dx));
      dy = Math.max(-maxY, Math.min(maxY, dy));
      invalidate();
    }

    protected void onDraw(Canvas c) {
      int n = c.save();
      c.translate(dx, dy);
      c.scale(zoom, zoom, getWidth() / 2f, getHeight() / 2f);
      super.onDraw(c);
      c.restoreToCount(n);
    }

    public boolean onTouchEvent(MotionEvent e) {
      if (e.getActionMasked() == MotionEvent.ACTION_DOWN) pinched = false;
      pinch.onTouchEvent(e);
      gestures.onTouchEvent(e);
      return true;
    }
  }
}
