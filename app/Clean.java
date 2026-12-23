package ua.clearframe.local;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Only small metadata samples and a fixed copy buffer are kept in memory.
final class Clean {
  final RandomAccessFile in, out;
  final Report r;
  final long length;
  final byte[] buffer = new byte[131072];
  String ext, mime;

  Clean(File source, File target, Report report) throws IOException {
    r = report;
    try (RandomAccessFile src = new RandomAccessFile(source, "r");
        RandomAccessFile dst = target == null ? null : new RandomAccessFile(target, "rw")) {
      in = src;
      out = dst;
      length = in.length();
      check(length >= 12);
      if (out != null) out.setLength(0);
      if (in.readUnsignedShort() == 0xffd8) {
        ext = "jpg";
        jpeg();
      } else if (id(0).equals("RIFF") && id(8).equals("WEBP")) {
        ext = "webp";
        chunks(false);
      } else {
        in.seek(0);
        check(in.readLong() == 0x89504e470d0a1a0aL);
        ext = "png";
        chunks(true);
      }
      mime = "image/" + (ext.equals("jpg") ? "jpeg" : ext);
    }
  }

  void check(boolean v) throws IOException {
    if (!v) throw new IOException("Invalid image");
  }

  String id(long p) throws IOException {
    in.seek(p);
    byte[] b = new byte[4];
    in.readFully(b);
    return new String(b, StandardCharsets.ISO_8859_1);
  }

  void copy(long p, long end) throws IOException {
    if (out == null) return;
    in.seek(p);
    while (p < end) {
      int n = (int) Math.min(buffer.length, end - p);
      in.readFully(buffer, 0, n);
      out.write(buffer, 0, n);
      p += n;
    }
  }

  byte[] sample(long p, long n) throws IOException {
    byte[] b = new byte[(int) Math.min(1048576, n)];
    in.seek(p);
    in.readFully(b);
    return b;
  }

  boolean remove(int k, String tag, long p, long n) throws IOException {
    byte[] b = sample(p, n);
    return r.block(k, tag, b, 0, b.length);
  }

  void chunks(boolean png) throws IOException {
    long p = png ? 8 : 12;
    boolean pixels = false;
    if (!png) {
      in.seek(4);
      check(Integer.toUnsignedLong(Integer.reverseBytes(in.readInt())) + 8 == length);
    }
    copy(0, p);
    while (p < length) {
      check(length - p >= 8);
      in.seek(p);
      int word = in.readInt();
      long n = Integer.toUnsignedLong(png ? word : Integer.reverseBytes(in.readInt()));
      String t = id(p + (png ? 4 : 0));
      long end = p + 8 + n + (png ? 4 : (n & 1));
      check(end <= length);
      if (png) {
        check(p != 8 || t.equals("IHDR"));
        if (t.equals("IDAT")) pixels = true;
        if (Character.isUpperCase(t.charAt(0))
            || " tRNS cHRM gAMA iCCP sBIT sRGB bKGD pHYs acTL fcTL fdAT cICP mDCV cLLI "
                .contains(" " + t + " ")) copy(p, end);
        else {
          int k =
              t.equals("eXIf")
                  ? 1
                  : t.equals("iTXt") && n >= 17 && id(p + 8).equals("XML:")
                      ? 2
                      : t.equals("caBX") ? 4 : 8;
          if (!remove(k, k == 2 ? "XMP" : k == 4 ? "C2PA" : t, p + 8, n)) copy(p, end);
        }
        if (t.equals("IEND")) {
          check(pixels && n == 0);
          if (end < length && !remove(16, "PNG · extra", end, length - end)) copy(end, length);
          return;
        }
      } else {
        if (t.equals("VP8 ") || t.equals("VP8L") || t.equals("ANMF")) pixels = true;
        if (t.equals("VP8X")) {
          check(n >= 10);
          copy(p, p + 8);
          in.seek(p + 8);
          if (out != null)
            out.write(in.readUnsignedByte() & ~((r.selected(1) ? 8 : 0) | (r.selected(2) ? 4 : 0)));
          copy(p + 9, end);
        } else if (Arrays.asList("VP8 ", "VP8L", "ICCP", "ALPH", "ANIM", "ANMF").contains(t))
          copy(p, end);
        else if (!remove(
            t.equals("EXIF") ? 1 : t.equals("XMP ") ? 2 : t.equals("C2PA") ? 4 : 8,
            t.trim(),
            p + 8,
            n)) copy(p, end);
      }
      p = end;
    }
    check(!png && pixels);
    if (out != null) {
      out.seek(4);
      out.writeInt(Integer.reverseBytes((int) (out.length() - 8)));
    }
  }

  long scan(long p) throws IOException {
    boolean ff = false;
    while (p < length) {
      in.seek(p);
      int n = in.read(buffer);
      check(n > 0);
      for (int j = 0; j < n; j++) {
        int v = buffer[j] & 255;
        if (ff && v != 0 && !(v >= 208 && v <= 215)) return p + j - 1;
        ff = v == 255;
      }
      p += n;
    }
    throw new EOFException();
  }

  void jpeg() throws IOException {
    copy(0, 2);
    long p = 2;
    boolean data = false;
    while (p < length) {
      long start = p;
      in.seek(p);
      check(in.readUnsignedByte() == 255);
      int m;
      do {
        m = in.readUnsignedByte();
      } while (m == 255);
      p = in.getFilePointer();
      if (m == 217 && data) {
        copy(start, p);
        if (p < length) {
          if (length - p > 1048576) throw new IOException("Motion");
          String tail = new String(sample(p, length - p), StandardCharsets.ISO_8859_1);
          if (tail.contains("ftyp") || tail.contains("\u00ff\u00d8"))
            throw new IOException("Motion");
          if (!remove(16, "JPEG · extra", p, length - p)) copy(p, length);
        }
        return;
      }
      int n = in.readUnsignedShort();
      check(n >= 2 && p + n <= length);
      String tag = n >= 6 ? id(p + 2) : "";
      if (m == 226 && tag.startsWith("MPF")) throw new IOException("MPF");
      if ((m == 254 || m >= 224 && m <= 239)
          && !(m == 224 && n == 16 && tag.equals("JFIF")
              || m == 226 && tag.equals("ICC_")
              || m == 238 && tag.equals("Adob"))) {
        boolean ex = m == 225 && n >= 16 && tag.equals("Exif");
        int k = ex ? 1 : m == 225 ? 2 : m == 235 ? 4 : 8;
        if (!remove(
            k,
            ex ? "EXIF" : k == 2 ? "XMP" : k == 4 ? "JUMBF" : m == 254 ? "COM" : "APP" + (m - 224),
            p + 2,
            n - 2)) copy(start, p + n);
        else if (ex && out != null) {
          a = sample(p + 8, n - 8);
          orientation(0, a.length);
        }
      } else copy(start, p + n);
      p += n;
      if (m == 218) {
        data = true;
        long next = scan(p);
        copy(p, next);
        p = next;
      }
    }
    throw new EOFException();
  }

  byte[] a;

  int u(int i) {
    return a[i] & 255;
  }

  int num(int i, boolean le) {
    int n = 0;
    for (int k = 0; k < 4; k++) n = n * 256 + u(i + (le ? 3 - k : k));
    return n;
  }

  int word(int p, boolean le) {
    return le ? u(p) + 256 * u(p + 1) : 256 * u(p) + u(p + 1);
  }

  void orientation(int start, int end) throws IOException {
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
}
