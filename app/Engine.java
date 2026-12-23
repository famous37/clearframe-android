package ua.clearframe.local;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

final class Engine {
  String mime, ext;
  String before, after;
  File result;

  Engine(File in, File tmp, int mask) throws IOException {
    byte[] h = new byte[16];
    try (DataInputStream d = new DataInputStream(new FileInputStream(in))) {
      d.readFully(h);
    }
    String head = new String(h, java.nio.charset.StandardCharsets.ISO_8859_1);
    Report first = new Report(mask), last = new Report(0);
    result = in;
    if (head.startsWith("%PDF-")) {
      mime = "application/pdf";
      ext = "pdf";
      Docs.process(in, mask == 0 ? null : tmp, first);
      if (mask != 0) {
        result = tmp;
        Docs.process(tmp, null, last);
      }
    } else if (head.startsWith("ftyp", 4)) {
      String brand = head.substring(8, 12);
      boolean image = Arrays.asList("heic", "heix", "mif1", "hevc", "hevx").contains(brand);
      if (!image
          && !Arrays.asList("isom", "iso2", "mp41", "mp42", "avc1", "iso5", "iso6", "M4V ")
              .contains(brand)) throw new IOException();
      mime = image ? "image/heic" : "video/mp4";
      ext = image ? "heic" : "mp4";
      new Boxes(in, first, image);
      if (mask != 0) new Boxes(in, last, image);
    } else {
      long cap = Math.min(32000000L, Runtime.getRuntime().maxMemory() / 9);
      if (in.length() > cap) throw new IOException("Size");
      byte[] data = Files.readAllBytes(in.toPath());
      Clean c = new Clean(data, first);
      mime = c.mime;
      ext = c.ext;
      if (mask != 0) {
        byte[] b = c.result();
        Files.write(tmp.toPath(), b);
        result = tmp;
        new Clean(b, last);
      }
    }
    before = first.describe();
    after = last.describe();
  }
}
