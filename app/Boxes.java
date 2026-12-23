package ua.clearframe.local;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Change only metadata extents. Keep every media offset and every sample table intact.
final class Boxes {
  final RandomAccessFile f;
  final Report r;
  final boolean heic;
  long info = -1, loc = -1, infoEnd, locEnd;
  int count;
  final List<long[]> media = new ArrayList<>(),
      protectedRanges = new ArrayList<>(),
      changes = new ArrayList<>();
  final Map<Long, Integer> kinds = new HashMap<>();

  Boxes(File file, Report report, boolean image) throws IOException {
    r = report;
    heic = image;
    try (RandomAccessFile io = new RandomAccessFile(file, r.mask == 0 ? "r" : "rw")) {
      f = io;
      walk(0, f.length(), 0);
      check(!media.isEmpty());
      if (image) {
        check(info >= 0 && loc >= 0);
        items();
        locations();
      }
    }
  }

  void check(boolean ok) throws IOException {
    if (!ok) throw new IOException("Unsupported ISO BMFF layout");
  }

  long read(int n) throws IOException {
    check(n >= 0 && n <= 8);
    long x = 0;
    while (n-- > 0) x = x * 256 + f.readUnsignedByte();
    check(x >= 0);
    return x;
  }

  String type() throws IOException {
    byte[] a = new byte[4];
    f.readFully(a);
    return new String(a, StandardCharsets.ISO_8859_1);
  }

  void zero(long p, long n) throws IOException {
    f.seek(p);
    byte[] a = new byte[8192];
    while (n > 0) {
      int k = (int) Math.min(n, a.length);
      f.write(a, 0, k);
      n -= k;
    }
  }

  byte[] sample(long p, long n) throws IOException {
    byte[] a = new byte[(int) Math.min(n, 131072)];
    f.seek(p);
    f.readFully(a);
    return a;
  }

  void walk(long start, long end, int depth) throws IOException {
    check(depth < 9);
    for (long p = start; p < end; ) {
      check(end - p >= 8 && ++count <= 100000);
      f.seek(p);
      long len = read(4);
      String t = type();
      if (len == 1) len = read(8);
      else if (len == 0) len = end - p;
      long b = f.getFilePointer();
      check(len >= b - p && len <= end - p);
      long e = p + len;
      if (t.equals("mdat")) media.add(new long[] {b, e});
      else if (t.equals("moov")
          || t.equals("trak")
          || t.equals("mdia")
          || (heic && t.equals("meta"))) walk(b + (t.equals("meta") ? 4 : 0), e, depth + 1);
      else if (heic && t.equals("iinf")) {
        info = b;
        infoEnd = e;
      } else if (heic && t.equals("iloc")) {
        loc = b;
        locEnd = e;
      } else if (!heic && (t.equals("mvhd") || t.equals("tkhd") || t.equals("mdhd"))) {
        int v = f.readUnsignedByte();
        check(v <= 1);
        int bytes = v == 1 ? 16 : 8;
        check(e - b >= bytes + 4);
        f.seek(b + 4);
        boolean dated = false;
        for (int i = 0; i < bytes; i++) if (f.readByte() != 0) dated = true;
        if (dated) {
          r.tags.add("MP4 · date");
          if (r.selected(1)) zero(b + 4, bytes);
        }
      } else if ((t.equals("free") || t.equals("skip")) && e > b) {
        byte[] bytes = sample(b, e - b);
        String s = new String(bytes, StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
        if (s.contains("xmp")
            || s.contains("c2pa")
            || s.contains("jumb")
            || s.contains("openai")
            || s.contains("trainedalgorithmicmedia")) {
          r.block(16, "MP4 · " + t, bytes, 0, bytes.length);
          if (r.selected(16)) zero(b, e - b);
        }
      } else if (t.equals("uuid")
          || t.equals("XMP_")
          || (!heic && (t.equals("udta") || t.equals("meta")))) {
        byte[] a = sample(b, e - b);
        String prefix = new String(a, StandardCharsets.ISO_8859_1);
        int group =
            t.equals("uuid")
                ? (prefix.startsWith("\u00d8\u00fe\u00c3\u00d6")
                    ? 4
                    : prefix.contains("xmpmeta")
                        ? 2
                        : prefix.contains("c2pa") || prefix.contains("jumb") ? 4 : 0)
                : t.equals("XMP_") ? 2 : 8;
        if (group != 0
            && r.block(
                group, group == 4 ? "C2PA" : group == 2 ? "XMP" : "MP4 · " + t, a, 0, a.length)) {
          f.seek(p + 4);
          f.writeBytes("free");
          zero(b, e - b);
        }
      }
      p = e;
    }
  }

  void items() throws IOException {
    f.seek(info);
    long v = read(1);
    read(3);
    long n = read(v == 0 ? 2 : 4);
    check(n < 20000);
    for (int j = 0; j < n; j++) {
      long p = f.getFilePointer(), len = read(4);
      check(len >= 20 && len <= infoEnd - p && type().equals("infe"));
      int ver = (int) read(1);
      check(ver == 2 || ver == 3);
      read(3);
      long id = read(ver == 2 ? 2 : 4);
      read(2);
      String t = type();
      if (t.equals("Exif")) kinds.put(id, 1);
      if (t.equals("mime")) {
        long q = f.getFilePointer();
        check(q <= p + len);
        String s = new String(sample(q, p + len - q), StandardCharsets.ISO_8859_1);
        if (s.contains("rdf+xml") || s.contains("application/xml")) kinds.put(id, 2);
      }
      f.seek(p + len);
    }
  }

  void locations() throws IOException {
    f.seek(loc);
    int v = (int) read(1);
    check(v <= 2);
    read(3);
    int sizes = (int) read(1), more = (int) read(1);
    long n = read(v == 2 ? 4 : 2);
    check(n < 20000);
    for (int i = 0; i < n; i++) {
      long id = read(v == 2 ? 4 : 2);
      long method = v == 0 ? 0 : read(2);
      check(read(2) == 0);
      long base = read(more >> 4), parts = read(2);
      check(parts < 5000);
      int k = kinds.getOrDefault(id, 0);
      if (k != 0) check(parts == 1 && method == 0);
      for (int j = 0; j < parts; j++) {
        if (v != 0) read(more & 15);
        long p = base + read(sizes >> 4), len = read(sizes & 15);
        check(
            method <= 1
                && len > 0
                && p >= 0
                && p <= f.length() - len
                && changes.size() + protectedRanges.size() < 50000);
        if (method == 1) continue;
        if (k == 0) protectedRanges.add(new long[] {p, p + len});
        else changes.add(new long[] {p, p + len, k});
      }
    }
    check(f.getFilePointer() <= locEnd && changes.size() == kinds.size() && changes.size() < 64);
    for (long[] x : changes) {
      long p = x[0], nbytes = x[1] - p;
      int k = (int) x[2];
      boolean valid = false;
      for (long[] m : media) if (p >= m[0] && x[1] <= m[1]) valid = true;
      check(valid);
      for (long[] other : protectedRanges) check(x[1] <= other[0] || p >= other[1]);
      byte[] a = sample(p, nbytes);
      byte[] blank =
          k == 1
              ? new byte[] {0, 0, 0, 0, 77, 77, 0, 42, 0, 0, 0, 8, 0, 0, 0, 0, 0, 0}
              : "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"/>".getBytes(StandardCharsets.US_ASCII);
      check(nbytes >= blank.length);
      boolean empty = true;
      for (int j = 0; j < a.length; j++)
        if (a[j] != (j < blank.length ? blank[j] : (byte) (k == 1 ? 0 : 32))) empty = false;
      if (!empty && r.block(k, k == 1 ? "EXIF" : "XMP", a, 0, a.length)) {
        zero(p, nbytes);
        f.seek(p);
        f.write(blank);
        if (k == 2) {
          byte[] spaces = new byte[4096];
          Arrays.fill(spaces, (byte) 32);
          for (long z = nbytes - blank.length; z > 0; z -= 4096)
            f.write(spaces, 0, (int) Math.min(z, 4096));
        }
      }
    }
  }
}
