package com.example.beautifuldecor.browser;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Url {
   public static final String HOME = "hs:home";
   private static final Pattern DOMAIN = Pattern.compile("^(?:[a-z0-9-]+\\.)+[a-z]{2,}(?::\\d+)?(?:[/?#].*)?$", 2);
   private static final Pattern LOCAL = Pattern.compile("^(?:localhost|\\d{1,3}(?:\\.\\d{1,3}){3})(?::\\d+)?(?:[/?#].*)?$", 2);

   private Url() {
   }

   public static boolean isWeb(String u) {
      if (u == null) {
         return false;
      } else {
         String l = u.toLowerCase(Locale.ROOT);
         return l.startsWith("http://") || l.startsWith("https://");
      }
   }

   public static boolean isInternal(String u) {
      return u != null && u.toLowerCase(Locale.ROOT).startsWith("hs:");
   }

   public static String encode(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }

   public static String decode(String s) {
      try {
         return URLDecoder.decode(s, StandardCharsets.UTF_8);
      } catch (RuntimeException ignored) {
         return s;
      }
   }

   private static String escape(String s) {
      StringBuilder sb = new StringBuilder(s.length() + 16);
      byte[] bytes = s.getBytes(StandardCharsets.UTF_8);

      for (byte b : bytes) {
         int c = b & 255;
         if (c > 32 && c < 127 && "\"<>\\^`{|}".indexOf(c) < 0) {
            sb.append((char)c);
         } else {
            sb.append('%').append(String.format("%02X", c));
         }
      }

      return sb.toString();
   }

   public static String resolve(String base, String ref) {
      if (ref == null) {
         return null;
      } else {
         String r = ref.trim();
         if (r.isEmpty()) {
            return null;
         } else {
            String lower = r.toLowerCase(Locale.ROOT);
            if (lower.startsWith("hs:")) {
               return base != null && !isInternal(base) ? null : r;
            } else if (r.startsWith("#")) {
               return r;
            } else if (!lower.startsWith("javascript:")
               && !lower.startsWith("mailto:")
               && !lower.startsWith("tel:")
               && !lower.startsWith("data:")
               && !lower.startsWith("blob:")
               && !lower.startsWith("about:")
               && !lower.startsWith("file:")
               && !lower.startsWith("sms:")) {
               try {
                  URI target = new URI(escape(r));
                  URI result;
                  if (target.isAbsolute()) {
                     result = target;
                  } else {
                     if (base == null || !isWeb(base)) {
                        return null;
                     }

                     URI b = new URI(escape(stripFragment(base)));
                     if (b.getPath() == null || b.getPath().isEmpty()) {
                        b = new URI(b.getScheme(), b.getAuthority(), "/", b.getQuery(), null);
                     }

                     result = b.resolve(target);
                  }

                  String s = result.toString();
                  return isWeb(s) && result.getHost() != null ? unwrapRedirect(s) : null;
               } catch (RuntimeException | URISyntaxException ignored) {
                  return null;
               }
            } else {
               return null;
            }
         }
      }
   }

   public static String stripFragment(String u) {
      int i = u.indexOf(35);
      return i < 0 ? u : u.substring(0, i);
   }

   public static String fragment(String u) {
      int i = u.indexOf(35);
      return i < 0 ? null : decode(u.substring(i + 1));
   }

   public static String unwrapRedirect(String url) {
      String l = url.toLowerCase(Locale.ROOT);
      if (l.contains("duckduckgo.com/l/") && l.contains("uddg=")) {
         Matcher m = Pattern.compile("[?&]uddg=([^&#]+)").matcher(url);
         if (m.find()) {
            String target = decode(m.group(1));
            if (isWeb(target)) {
               return target;
            }
         }
      }

      return url;
   }

   public static String hostOf(String u) {
      try {
         String h = new URI(escape(u)).getHost();
         return h == null ? "" : h;
      } catch (RuntimeException | URISyntaxException ignored) {
         return "";
      }
   }

   public static String searchUrl(String query) {
      return "https://html.duckduckgo.com/html/?q=" + encode(query.trim());
   }

   public static String normalizeInput(String text) {
      String t = text == null ? "" : text.trim();
      if (t.isEmpty()) {
         return "hs:home";
      } else {
         String lower = t.toLowerCase(Locale.ROOT);
         if (lower.startsWith("hs:") || isWeb(t)) {
            return t;
         } else if (t.indexOf(32) < 0 && DOMAIN.matcher(t).matches()) {
            return "https://" + t;
         } else {
            return t.indexOf(32) < 0 && LOCAL.matcher(t).matches() ? "http://" + t : searchUrl(t);
         }
      }
   }

   public static String sanitizeFileName(String name) {
      String n = name == null ? "" : name;
      n = n.replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]", "_").trim();

      while (n.endsWith(".") || n.endsWith(" ")) {
         n = n.substring(0, n.length() - 1);
      }

      while (n.startsWith(".")) {
         n = n.substring(1);
      }

      if (n.isEmpty()) {
         n = "archivo";
      }

      if (n.length() > 100) {
         String ext = extension(n);
         n = n.substring(0, Math.max(1, 100 - (ext.isEmpty() ? 0 : ext.length() + 1))) + (ext.isEmpty() ? "" : "." + ext);
      }

      String stem = n.contains(".") ? n.substring(0, n.indexOf(46)) : n;
      if (stem.toUpperCase(Locale.ROOT).matches("CON|PRN|AUX|NUL|COM\\d|LPT\\d")) {
         n = "_" + n;
      }

      return n;
   }

   public static String extension(String name) {
      int dot = name.lastIndexOf(46);
      return dot >= 0 && dot != name.length() - 1 && name.length() - dot <= 8 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
   }

   private static String extensionForMime(String mime) {
      if (mime == null) {
         return "";
      } else {
         return switch (mime) {
            case "audio/mpeg", "audio/mp3" -> "mp3";
            case "audio/ogg", "application/ogg" -> "ogg";
            case "audio/wav", "audio/x-wav", "audio/wave" -> "wav";
            case "audio/mp4", "audio/aac", "audio/x-m4a" -> "m4a";
            case "video/mp4", "video/m4v", "video/x-m4v" -> "mp4";
            case "video/quicktime" -> "mov";
            case "audio/flac" -> "flac";
            case "image/png" -> "png";
            case "image/jpeg" -> "jpg";
            case "image/gif" -> "gif";
            case "image/webp" -> "webp";
            case "application/pdf" -> "pdf";
            case "application/zip" -> "zip";
            case "text/plain" -> "txt";
            case "text/html" -> "html";
            case "video/webm" -> "webm";
            default -> "";
         };
      }
   }

   public static String fileName(String url, String disposition, String mime) {
      String name = null;
      if (disposition != null) {
         Matcher star = Pattern.compile("filename\\*\\s*=\\s*[^']*'[^']*'([^;]+)", 2).matcher(disposition);
         Matcher plain = Pattern.compile("filename\\s*=\\s*\"?([^\";]+)\"?", 2).matcher(disposition);
         if (star.find()) {
            name = decode(star.group(1).trim());
         } else if (plain.find()) {
            name = plain.group(1).trim();
         }
      }

      if (name == null || name.isBlank()) {
         String path = url;
         int q = url.indexOf(63);
         if (q >= 0) {
            path = url.substring(0, q);
         }

         path = stripFragment(path);
         int slash = path.lastIndexOf(47);
         String last = slash >= 0 ? path.substring(slash + 1) : path;
         name = decode(last);
         if (name.isBlank() || slash >= 0 && path.endsWith("//") || name.contains("://")) {
            name = "descarga";
         }
      }

      name = sanitizeFileName(name);
      if (extension(name).isEmpty()) {
         String ext = extensionForMime(mime);
         if (!ext.isEmpty()) {
            name = name + "." + ext;
         }
      }

      return name;
   }

   public static boolean isAudioName(String name) {
      String e = extension(name == null ? "" : name);
      return e.equals("mp3") || e.equals("ogg") || e.equals("wav") || e.equals("oga");
   }

   public static boolean isAudioMime(String mime) {
      return mime != null
         && (
            mime.equals("audio/mpeg")
               || mime.equals("audio/mp3")
               || mime.equals("audio/ogg")
               || mime.equals("application/ogg")
               || mime.equals("audio/wav")
               || mime.equals("audio/x-wav")
               || mime.equals("audio/wave")
               || mime.equals("audio/vnd.wave")
               || mime.equals("audio/x-mpeg")
         );
   }

   public static boolean isVideoName(String name) {
      String e = extension(name == null ? "" : name);
      return e.equals("mp4") || e.equals("m4v") || e.equals("mov");
   }

   public static boolean isVideoMime(String mime) {
      return mime != null && (mime.equals("video/mp4") || mime.equals("video/x-m4v") || mime.equals("video/quicktime") || mime.equals("video/m4v"));
   }

   public static boolean isPlaylistMime(String mime) {
      return mime != null
         && (
            mime.equals("audio/x-mpegurl")
               || mime.equals("audio/mpegurl")
               || mime.equals("application/x-mpegurl")
               || mime.equals("application/vnd.apple.mpegurl")
               || mime.equals("audio/x-scpls")
               || mime.equals("application/pls+xml")
         );
   }

   public static boolean isPlaylistName(String name) {
      String e = extension(name == null ? "" : name);
      return e.equals("m3u") || e.equals("m3u8") || e.equals("pls");
   }

   public static boolean isAacMime(String mime) {
      return mime != null && (mime.equals("audio/aac") || mime.equals("audio/aacp") || mime.equals("audio/x-aac") || mime.equals("audio/mp4a-latm"));
   }
}
