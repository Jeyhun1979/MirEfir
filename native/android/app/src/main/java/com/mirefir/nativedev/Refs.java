package com.mirefir.nativedev;

import java.util.HashMap;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Ссылка на канал для избранного и «недавних»: строка {@code хеш(url+имя)|хеш(url)|имя|группа}.
 * Номера канала в плейлисте в ней нет, поэтому вставка каналов у провайдера её не ломает.
 * Поиск: хеш url+имя → хеш url → имя+группа → имя. Старый идентификатор {@code N-хеш} читается по хешу;
 * просто строка без «|» — это имя канала. Тот же формат и порядок поиска на Windows (profile.c).
 */
final class Refs {
  private static final int NAME_MAX = 64;
  private static final int GROUP_MAX = 32;
  private static final Pattern LEGACY_ID = Pattern.compile("\\d+-[0-9a-z]+");

  private Refs() {}

  /** Без «|» и управляющих символов, обрезка по длине. */
  static String clean(String s, int max) {
    if (s == null) return "";
    int n = Math.min(s.length(), max);
    StringBuilder b = new StringBuilder(n);
    for (int i = 0; i < n; i++) {
      char c = s.charAt(i);
      if (c == '|') c = '/';
      else if (c < 32) c = ' ';
      b.append(c);
    }
    return b.toString();
  }

  static String make(Channel c) {
    return c.key + "|" + c.ukey + "|" + clean(c.name, NAME_MAX) + "|" + clean(c.group, GROUP_MAX);
  }

  /** Запись только с именем: канал не найден в плейлисте, но пользователь его выбирал. */
  static String ofName(String name) {
    return "||" + clean(name, NAME_MAX) + "|";
  }

  static boolean isLegacyId(String s) {
    return s != null && LEGACY_ID.matcher(s).matches();
  }

  static final class Ref {
    String h = "", u = "", n = "", g = "";
  }

  static Ref parse(String e) {
    Ref r = new Ref();
    if (e == null || e.isEmpty()) return r;
    if (e.indexOf('|') < 0) {
      if (isLegacyId(e)) r.h = e.substring(e.indexOf('-') + 1);
      else r.n = clean(e, NAME_MAX);
      return r;
    }
    String[] p = e.split("\\|", -1);
    if (p.length > 0) r.h = p[0];
    if (p.length > 1) r.u = p[1];
    if (p.length > 2) r.n = p[2];
    if (p.length > 3) r.g = p[3];
    return r;
  }

  static String nameOf(String entry) {
    return parse(entry).n;
  }

  /** Поиск каналов по хешам и именам без перебора всего плейлиста на каждую запись. */
  static final class Index {
    private final HashMap<String, Integer> byKey = new HashMap<>();
    private final HashMap<String, Integer> byUkey = new HashMap<>();
    private final HashMap<String, Integer> byNameGroup = new HashMap<>();
    private final HashMap<String, Integer> byName = new HashMap<>();

    Index(List<Channel> pl) {
      if (pl == null) return;
      for (int i = 0; i < pl.size(); i++) {
        Channel c = pl.get(i);
        if (!c.key.isEmpty() && !byKey.containsKey(c.key)) byKey.put(c.key, i);
        if (!c.ukey.isEmpty() && !byUkey.containsKey(c.ukey)) byUkey.put(c.ukey, i);
        String n = clean(c.name, NAME_MAX);
        String g = clean(c.group, GROUP_MAX);
        String ng = n + "\u0001" + g;
        if (!byNameGroup.containsKey(ng)) byNameGroup.put(ng, i);
        if (!byName.containsKey(n)) byName.put(n, i);
      }
    }

    int find(String entry) {
      Ref r = parse(entry);
      Integer i;
      if (!r.h.isEmpty() && (i = byKey.get(r.h)) != null) return i;
      if (!r.u.isEmpty() && (i = byUkey.get(r.u)) != null) return i;
      if (!r.n.isEmpty()) {
        if (!r.g.isEmpty() && (i = byNameGroup.get(r.n + "\u0001" + r.g)) != null) return i;
        if ((i = byName.get(r.n)) != null) return i;
      }
      return -1;
    }

    int findName(String name) {
      Integer i = byName.get(clean(name, NAME_MAX));
      return i == null ? -1 : i;
    }
  }
}
