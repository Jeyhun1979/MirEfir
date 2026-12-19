package com.mirefir.nativedev;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Короткий журнал для разбора зависаний: события плеера и гида, без ссылок и логинов.
 * Два файла по 200 КБ (journal.log и journal.1.log), старый перезаписывается; сохраняется в каталоге профиля.
 */
final class Jrnl {
  private static final long MAX = 200L * 1024L;
  private static File file;
  private static final SimpleDateFormat FMT = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);

  private Jrnl() {}

  static synchronized void init(File dir) {
    file = new File(dir, "journal.log");
    w("app", "start");
  }

  static synchronized void w(String tag, String msg) {
    File f = file;
    if (f == null) return;
    try {
      if (f.length() > MAX) {
        File old = new File(f.getParentFile(), "journal.1.log");
        if (old.exists()) old.delete();
        f.renameTo(old);
      }
      String line = FMT.format(new Date()) + " " + tag + " " + clean(msg) + "\n";
      try (FileOutputStream o = new FileOutputStream(f, true)) {
        o.write(line.getBytes("UTF-8"));
      }
    } catch (Exception ignored) {
    }
  }

  /** Ссылки в журнал не попадают, даже если пришли в тексте ошибки (IP сервера оставляем: по нему видно, какой узел не отвечает). */
  private static String clean(String s) {
    if (s == null) return "";
    String t = s.replaceAll("(?i)https?://[^\\s\"')]+", "<url>");
    return t.length() > 300 ? t.substring(0, 300) : t;
  }
}
