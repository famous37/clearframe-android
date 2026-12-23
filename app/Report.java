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
        new String(a, p, Math.min(262144, n), StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
    signals(s);
    return selected(group);
  }

  void signals(String s) {
    s = s.toLowerCase(Locale.ROOT);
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
          "gemini"
        }) if (s.contains(token)) tags.add("AI · " + token);
  }

  String describe() {
    return tags.isEmpty() ? "—" : String.join("  ·  ", tags);
  }
}
