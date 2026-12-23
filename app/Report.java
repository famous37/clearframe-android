package ua.clearframe.local;

import java.nio.charset.StandardCharsets;
import java.util.*;

final class Report {
  static final int EXIF = 1, XMP = 2, CREDENTIAL = 4, INFO = 8;
  final int mask;
  final LinkedHashSet<String> tags = new LinkedHashSet<>();

  Report(int choices) {
    mask = choices;
  }

  boolean selected(int group) {
    return (mask & group) != 0;
  }

  boolean block(int group, String name, byte[] a, int p, int n) {
    tags.add(name);
    String s =
        new String(a, p, Math.min(1048576, n), StandardCharsets.ISO_8859_1)
            .toLowerCase(Locale.ROOT);
    signals(s.replace("\u0000", ""));
    if (name.equals("zTXt") || name.equals("iTXt")) {
      try {
        int end = p + n, k = p;
        while (k < end && a[k] != 0) k++;
        k++;
        if (name.equals("iTXt")) {
          if (k >= end || a[k] != 1) return selected(group);
          k += 2;
          for (int j = 0; j < 2; j++) {
            while (k < end && a[k] != 0) k++;
            k++;
          }
        } else k++;
        if (k < end)
          try (java.io.InputStream in =
              new java.util.zip.InflaterInputStream(
                  new java.io.ByteArrayInputStream(a, k, end - k))) {
            byte[] chunk = new byte[8192];
            int left = 1048576, m;
            String carry = "";
            while (left > 0 && (m = in.read(chunk)) > 0) {
              String t = carry + new String(chunk, 0, m, StandardCharsets.UTF_8);
              signals(t);
              carry = t.substring(Math.max(0, t.length() - 64));
              left -= m;
            }
          }
      } catch (java.io.IOException ignored) {
      }
    }
    return selected(group);
  }

  void signals(String s) {
    s = s.toLowerCase(Locale.ROOT);
    if (s.contains("dall") && s.contains("e 3")) tags.add("AI · DALL·E");
    if (s.contains("c2pa") || s.contains("jumbf")) tags.add("C2PA");
    if (s.contains("trainedalgorithmicmedia")
        || s.contains("compositesynthetic")
        || s.contains("generative ai")) tags.add("AI · IPTC");
    for (String token :
        new String[] {
          "dall-e",
          "dall·e",
          "openai",
          "midjourney",
          "stable diffusion",
          "firefly",
          "comfyui",
          "chatgpt",
          "imagen 3",
          "gemini",
          "dall-e",
          "dall.e",
          "dall\u00b7e",
          "flux.1",
          "stable-diffusion",
          "automatic1111",
          "ai_generated",
          "aigenerated",
          "ai-generated",
          "synthid",
          "leonardo.ai",
          "gpt-image",
          "adobe firefly",
          "generativefill",
          "ideogram",
          "digitalcreation",
          "open ai",
          "stability.ai",
          "invokeai",
          "a1111"
        }) if (s.contains(token)) tags.add("AI · " + token);
  }

  String describe() {
    return tags.isEmpty() ? "—" : String.join("  ·  ", tags);
  }
}
