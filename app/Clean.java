package ua.clearframe.local;

import java.io.*;
import java.util.*;

final class Clean {
  final byte[] a;
  final ByteArrayOutputStream out = new ByteArrayOutputStream();
  String ext, mime;
  final Report r;

  Clean(byte[] bytes, Report report) throws IOException {
    r = report;
    a = bytes;
    if (a.length < 12) throw new IOException();
    if (u(0) == 255 && u(1) == 216) {
      ext = "jpg";
      mime = "image/jpeg";
      jpeg();
    } else if (Arrays.equals(Arrays.copyOf(a, 8), new byte[] {-119, 80, 78, 71, 13, 10, 26, 10})) {
      ext = "png";
      mime = "image/png";
      png();
    } else if (tag(0).equals("RIFF") && tag(8).equals("WEBP")) {
      ext = "webp";
      mime = "image/webp";
      webp();
    } else throw new IOException();
  }

  int u(int i) {
    return a[i] & 255;
  }

  String tag(int i) {
    return new String(a, i, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
  }

  int num(int i, boolean le) {
    int n = 0;
    for (int k = 0; k < 4; k++) n = n * 256 + u(i + (le ? 3 - k : k));
    return n;
  }

  void copy(int i, int n) {
    out.write(a, i, n);
  }

  void png() throws IOException {
    copy(0, 8);
    boolean data = false;
    for (int p = 8; p <= a.length - 12; ) {
      int n = num(p, false);
      if (n < 0 || n > a.length - p - 12) throw new IOException();
      String t = tag(p + 4);
      if (p == 8 && !t.equals("IHDR")) throw new IOException();
      if (t.equals("IDAT")) data = true;
      if (Character.isUpperCase(t.charAt(0))
          || " tRNS cHRM gAMA iCCP sBIT sRGB bKGD pHYs acTL fcTL fdAT cICP mDCV cLLI "
              .contains(" " + t + " ")) copy(p, n + 12);
      else {
        boolean x = t.equals("iTXt") && n >= 17 && tag(p + 8).equals("XML:");
        int group = t.equals("eXIf") ? 1 : x ? 2 : t.equals("caBX") ? 4 : 8;
        if (!r.block(group, x ? "XMP" : group == 4 ? "C2PA" : t, a, p + 8, n)) copy(p, n + 12);
      }
      p += n + 12;
      if (t.equals("IEND") && data) {
        if (p < a.length && !r.block(16, "PNG · extra", a, p, a.length - p)) copy(p, a.length - p);
        return;
      }
    }
    throw new IOException();
  }

  void webp() throws IOException {
    copy(0, 12);
    boolean data = false;
    int end = num(4, true) + 8;
    if (end < 12 || end > a.length) throw new IOException();
    for (int p = 12; p < end; ) {
      if (end - p < 8) throw new IOException();
      int n = num(p + 4, true);
      if (n < 0 || n > end - p - 8) throw new IOException();
      int len = 8 + n + (n & 1);
      if (len > end - p) throw new IOException();
      String t = tag(p);
      if (t.equals("VP8 ") || t.equals("VP8L") || t.equals("ANMF")) data = true;
      if (" VP8X VP8  VP8L ICCP ALPH ANIM ANMF ".contains(" " + t + " ")) {
        if (t.equals("VP8X")) {
          if (n < 10) throw new IOException();
          out.write(a, p, 8);
          out.write(u(p + 8) & ~((r.selected(1) ? 8 : 0) | (r.selected(2) ? 4 : 0)));
          copy(p + 9, len - 9);
          p += len;
          continue;
        }
        copy(p, len);
      } else {
        int group = t.equals("EXIF") ? 1 : t.equals("XMP ") ? 2 : t.equals("C2PA") ? 4 : 8;
        if (!r.block(group, t.trim(), a, p + 8, n)) copy(p, len);
      }
      p += len;
    }
    if (!data) throw new IOException();
  }

  byte[] result() {
    byte[] b = out.toByteArray();
    if (ext.equals("webp"))
      for (int i = 0; i < 4; i++) b[4 + i] = (byte) ((b.length - 8) >>> (8 * i));
    return b;
  }

  int word(int p, boolean le) {
    return le ? u(p) + 256 * u(p + 1) : 256 * u(p) + u(p + 1);
  }

  void orientation(int start, int end) {
    if (end - start < 8) return;
    boolean le = u(start) == 73;
    if (word(start + 2, le) != 42) return;
    int off = num(start + 4, le);
    if (off < 8 || off > end - start - 2) return;
    int p = start + off, n = word(p, le);
    p += 2;
    for (int j = 0; j < n && p <= end - 12; j++, p += 12)
      if (word(p, le) == 274 && word(p + 2, le) == 3 && num(p + 4, le) == 1) {
        int v = word(p + 8, le);
        if (v >= 2 && v <= 8) {
          byte[] ex = {
            -1, -31, 0, 34, 69, 120, 105, 102, 0, 0, 77, 77, 0, 42, 0, 0, 0, 8, 0, 1, 1, 18, 0, 3,
            0, 0, 0, 1, 0, (byte) v, 0, 0, 0, 0, 0, 0
          };
          out.write(ex, 0, ex.length);
        }
        return;
      }
  }

  void jpeg() throws IOException {
    copy(0, 2);
    int p = 2;
    boolean data = false;
    while (p < a.length) {
      int s = p;
      if (u(p++) != 255) throw new IOException();
      while (p < a.length && u(p) == 255) p++;
      if (p == a.length) throw new IOException();
      int m = u(p++);
      if (m == 217 && data) {
        copy(s, p - s);
        if (p < a.length) {
          String tail =
              new String(
                  a,
                  p,
                  Math.min(a.length - p, 1048576),
                  java.nio.charset.StandardCharsets.ISO_8859_1);
          if (tail.contains("ftyp") || tail.contains("\u00ff\u00d8") || a.length - p > 1048576)
            throw new IOException("Motion / Multi Picture JPEG");
          if (!r.block(16, "JPEG · extra", a, p, a.length - p)) copy(p, a.length - p);
        }
        return;
      }
      if (p > a.length - 2) throw new IOException();
      int n = word(p, false);
      if (n < 2 || n > a.length - p) throw new IOException();
      if (m == 254
          || (m >= 224
              && m <= 239
              && !(m == 226 && n >= 16 && tag(p + 2).equals("ICC_"))
              && !(m == 238 && n == 14 && tag(p + 2).equals("Adob")))) {
        boolean ex = m == 225 && n >= 16 && tag(p + 2).equals("Exif");
        boolean jfif = m == 224 && n == 16 && tag(p + 2).equals("JFIF");
        int group = ex ? 1 : m == 225 ? 2 : m == 235 ? 4 : 8;
        if (m == 226 && n >= 6 && tag(p + 2).startsWith("MPF"))
          throw new IOException("MPF / Ultra HDR");
        if (ex && n == 34 && tag(p + 8).equals("MM\u0000*") && word(p + 18, false) == 274)
          r.tags.add("Orientation");
        if (jfif
            || !r.block(
                group,
                ex
                    ? "EXIF"
                    : group == 2
                        ? "XMP"
                        : group == 4 ? "JUMBF" : m == 254 ? "COM" : "APP" + (m - 224),
                a,
                p + 2,
                n - 2)) copy(s, p + n - s);
        else if (ex) orientation(p + 8, p + n);
      } else copy(s, p + n - s);
      p += n;
      if (m == 218) {
        data = true;
        int begin = p;
        while (p < a.length - 1) {
          if (u(p) != 255) {
            p++;
            continue;
          }
          int k = u(p + 1);
          if (k == 0 || k >= 208 && k <= 215) {
            p += 2;
            continue;
          }
          break;
        }
        copy(begin, p - begin);
      }
    }
    throw new IOException();
  }
}
