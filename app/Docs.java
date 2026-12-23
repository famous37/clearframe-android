package ua.clearframe.local;

import com.tom_roush.pdfbox.cos.*;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.*;
import java.io.*;

final class Docs {
  static void process(File input, File output, Report r) throws IOException {
    try (PDDocument doc =
        PDDocument.load(
            input, MemoryUsageSetting.setupMixed(12000000L).setTempDir(input.getParentFile()))) {
      if (doc.isEncrypted()
          || !doc.getSignatureDictionaries().isEmpty()
          || doc.getNumberOfPages() < 1) throw new IOException("PDF");
      COSDictionary trailer = doc.getDocument().getTrailer();
      if (trailer.containsKey(COSName.INFO)) {
        PDDocumentInformation info = doc.getDocumentInformation();
        for (String key : info.getMetadataKeys()) {

          String val = info.getCustomMetadataValue(key);
          r.tags.add(
              "PDF · "
                  + key
                  + (val == null ? "" : "   " + val.substring(0, Math.min(96, val.length()))));
          if (val != null) r.signals(val);
        }
        if (r.selected(8)) trailer.removeItem(COSName.INFO);
      }
      if (doc.getDocumentCatalog().getMetadata() != null) {
        r.tags.add("XMP");
        try (InputStream in = doc.getDocumentCatalog().getMetadata().exportXMPMetadata()) {
          byte[] buf = new byte[131072];
          int n = in.read(buf);
          if (n > 0) r.block(2, "XMP", buf, 0, n);
        }
        if (r.selected(2)) doc.getDocumentCatalog().setMetadata(null);
      }
      for (PDPage page : doc.getPages()) {
        if (page.getCOSObject().containsKey(COSName.METADATA)) {
          r.tags.add("XMP · page");
          if (r.selected(16)) page.getCOSObject().removeItem(COSName.METADATA);
        }
      }
      if (output != null) doc.save(output);
    }
  }
}
