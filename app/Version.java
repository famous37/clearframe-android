package ua.clearframe.local;

final class Version {
  static final String CURRENT = "1.4.1";
  static final String ROOT = "https://github.com/famous37/clearframe-android/releases/";

  static String apk(String ver) {
    if (!valid(ver)) throw new IllegalArgumentException();
    return ROOT + "download/v" + ver + "/ClearFrame-" + ver + ".apk";
  }

  static boolean valid(String v) {
    return v != null && v.matches("[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}");
  }

  static boolean newer(String v) {
    if (!valid(v)) return false;
    String[] a = v.split("\\."), b = CURRENT.split("\\.");
    for (int i = 0; i < 3; i++) {
      int diff = Integer.parseInt(a[i]) - Integer.parseInt(b[i]);
      if (diff != 0) return diff > 0;
    }
    return false;
  }
}
