package com.example.beautifuldecor.radio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RadioStations {
   public static final int MAX_NAME = 32;
   public static final int MAX_URL = 400;
   public static final int MAX_CUSTOM = 30;
   public static final int DEFAULT_VOLUME = 70;
   public static final int VOLUME_STEP = 10;
   public static final List<RadioStations.Station> BUILT_IN = List.of(
      new RadioStations.Station("Radio Paradise", "https://stream.radioparadise.com/mp3-128", "Rock / Pop"),
      new RadioStations.Station("Radio Paradise Mellow", "https://stream.radioparadise.com/mellow-128", "Chill"),
      new RadioStations.Station("Radio Paradise Rock", "https://stream.radioparadise.com/rock-128", "Rock"),
      new RadioStations.Station("Radio Paradise Global", "https://stream.radioparadise.com/global-128", "World"),
      new RadioStations.Station("SomaFM Groove Salad", "https://ice1.somafm.com/groovesalad-128-mp3", "Chill / Electronic"),
      new RadioStations.Station("SomaFM Underground 80s", "https://ice1.somafm.com/u80s-128-mp3", "80s"),
      new RadioStations.Station("SomaFM Indie Pop Rocks", "https://ice1.somafm.com/indiepop-128-mp3", "Indie"),
      new RadioStations.Station("SomaFM Beat Blender", "https://ice1.somafm.com/beatblender-128-mp3", "House"),
      new RadioStations.Station("SomaFM PopTron", "https://ice1.somafm.com/poptron-128-mp3", "Electropop"),
      new RadioStations.Station("SomaFM DEF CON Radio", "https://ice1.somafm.com/defcon-128-mp3", "Electronic"),
      new RadioStations.Station("SomaFM Lush", "https://ice1.somafm.com/lush-128-mp3", "Vocal chill"),
      new RadioStations.Station("SomaFM Secret Agent", "https://ice1.somafm.com/secretagent-128-mp3", "Lounge")
   );

   private RadioStations() {
   }

   public static String cleanName(String name) {
      if (name == null) {
         return "";
      } else {
         StringBuilder b = new StringBuilder();
         boolean space = false;

         for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!Character.isISOControl(c) && !Character.isWhitespace(c)) {
               if (space) {
                  b.append(' ');
                  space = false;
               }

               b.append(c);
            } else {
               space = b.length() > 0;
            }
         }

         String s = b.toString();
         return s.length() > 32 ? s.substring(0, 32).trim() : s;
      }
   }

   public static String cleanUrl(String url) {
      if (url == null) {
         return null;
      } else {
         String s = url.trim();
         if (!s.isEmpty() && s.length() <= 400) {
            String lower = s.toLowerCase(Locale.ROOT);
            int hostStart;
            if (lower.startsWith("https://")) {
               hostStart = 8;
            } else {
               if (!lower.startsWith("http://")) {
                  return null;
               }

               hostStart = 7;
            }

            for (int i = 0; i < s.length(); i++) {
               char c = s.charAt(i);
               if (c <= ' ' || c == 127 || c == '"' || c == '<' || c == '>' || c == '\\' || c == '^' || c == '`' || c == '{' || c == '}' || c == '|') {
                  return null;
               }
            }

            String host = hostOf(s, hostStart);
            return !host.isEmpty() && !host.startsWith(".") && !host.startsWith("-") ? s : null;
         } else {
            return null;
         }
      }
   }

   public static String nameFromUrl(String url) {
      String clean = cleanUrl(url);
      if (clean == null) {
         return "";
      } else {
         int start = clean.toLowerCase(Locale.ROOT).startsWith("https://") ? 8 : 7;
         return cleanName(hostOf(clean, start));
      }
   }

   private static String hostOf(String url, int start) {
      int end = url.length();

      for (int i = start; i < url.length(); i++) {
         char c = url.charAt(i);
         if (c == '/' || c == '?' || c == '#') {
            end = i;
            break;
         }
      }

      String host = url.substring(start, end);
      int at = host.lastIndexOf(64);
      if (at >= 0) {
         host = host.substring(at + 1);
      }

      if (host.startsWith("[")) {
         int close = host.indexOf(93);
         return close > 0 ? host.substring(0, close + 1) : "";
      } else {
         int colon = host.indexOf(58);
         return colon >= 0 ? host.substring(0, colon) : host;
      }
   }

   public static int clampVolume(int volume) {
      return Math.max(0, Math.min(100, volume));
   }

   public static List<RadioStations.Station> parseCustom(List<String> lines) {
      List<RadioStations.Station> out = new ArrayList<>();
      if (lines == null) {
         return out;
      } else {
         for (String line : lines) {
            if (line != null && !line.isBlank() && !line.startsWith("#")) {
               int tab = line.indexOf(9);
               String name = tab >= 0 ? line.substring(0, tab) : "";
               String url = cleanUrl(tab >= 0 ? line.substring(tab + 1) : line);
               if (url != null && !containsUrl(out, url)) {
                  String cleanName = cleanName(name);
                  out.add(new RadioStations.Station(cleanName.isEmpty() ? nameFromUrl(url) : cleanName, url, ""));
                  if (out.size() >= 30) {
                     break;
                  }
               }
            }
         }

         return out;
      }
   }

   public static List<String> formatCustom(List<RadioStations.Station> stations) {
      List<String> out = new ArrayList<>();
      out.add("# BeautifulDecor - emisoras propias de la radio de los vehiculos (nombre<TAB>direccion)");

      for (RadioStations.Station s : stations) {
         String url = cleanUrl(s.url());
         if (url != null) {
            out.add(cleanName(s.name()) + "\t" + url);
         }
      }

      return out;
   }

   public static boolean containsUrl(List<RadioStations.Station> stations, String url) {
      for (RadioStations.Station s : stations) {
         if (s.url().equalsIgnoreCase(url)) {
            return true;
         }
      }

      return false;
   }

   public record Station(String name, String url, String genre) {
   }
}
