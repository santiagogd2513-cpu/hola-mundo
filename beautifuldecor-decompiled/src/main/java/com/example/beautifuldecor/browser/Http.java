package com.example.beautifuldecor.browser;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

public final class Http {
   public static final String USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64; rv:115.0) Gecko/20100101 Firefox/115.0 HSBrowser/2.4.1";
   private static final int MAX_REDIRECTS = 10;
   private static final Map<String, Map<String, String>> COOKIES = new ConcurrentHashMap<>();
   private static final Pattern META_CHARSET = Pattern.compile("charset\\s*=\\s*[\"']?([A-Za-z0-9_.:-]+)", 2);

   private Http() {
   }

   public static Http.Response get(String url, String referer) throws IOException {
      return request("GET", url, referer, null, null);
   }

   public static Http.Response request(String method, String url, String referer, Map<String, String> headers, byte[] data) throws IOException {
      String current = url;
      String verb = method == null ? "GET" : method.toUpperCase(Locale.ROOT);
      byte[] payload = data;
      int hop = 0;

      while (hop <= 10) {
         HttpURLConnection conn = (HttpURLConnection)URI.create(current).toURL().openConnection();
         conn.setInstanceFollowRedirects(false);
         conn.setConnectTimeout(12000);
         conn.setReadTimeout(25000);
         boolean patch = verb.equals("PATCH");
         conn.setRequestMethod(patch ? "POST" : verb);
         conn.setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64; rv:115.0) Gecko/20100101 Firefox/115.0 HSBrowser/2.4.1");
         conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/*;q=0.8,audio/*;q=0.8,*/*;q=0.5");
         conn.setRequestProperty("Accept-Language", "es,en;q=0.8");
         conn.setRequestProperty("Accept-Encoding", "gzip");
         if (referer != null && Url.isWeb(referer)) {
            conn.setRequestProperty("Referer", referer);
         }

         String cookie = cookieHeader(Url.hostOf(current));
         if (!cookie.isEmpty()) {
            conn.setRequestProperty("Cookie", cookie);
         }

         if (patch) {
            conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
         }

         if (headers != null) {
            for (Entry<String, String> h : headers.entrySet()) {
               if (h.getKey() != null && h.getValue() != null && !h.getKey().equalsIgnoreCase("cookie")) {
                  conn.setRequestProperty(h.getKey(), h.getValue());
               }
            }
         }

         if (payload != null && !verb.equals("GET") && !verb.equals("HEAD")) {
            conn.setDoOutput(true);
            conn.setFixedLengthStreamingMode(payload.length);

            try (OutputStream out = conn.getOutputStream()) {
               out.write(payload);
            } catch (IOException var31) {
               conn.disconnect();
               throw var31;
            }
         }

         boolean plainHttp = current.regionMatches(true, 0, "http://", 0, 7);

         int status;
         try {
            status = conn.getResponseCode();
         } catch (IOException var29) {
            conn.disconnect();
            String m = var29.getMessage() == null ? "" : var29.getMessage();
            if (!plainHttp || !verb.equals("GET") || !m.contains("Invalid Http response") && !m.contains("Unexpected status line") && !m.contains("ICY")) {
               throw var29;
            }

            return rawGet(current, referer, 0);
         }

         if (status == -1 && plainHttp && verb.equals("GET")) {
            conn.disconnect();
            return rawGet(current, referer, 0);
         }

         storeCookies(Url.hostOf(current), headerValues(conn, "Set-Cookie"));
         if (status >= 300 && status < 400 && status != 304) {
            String location = conn.getHeaderField("Location");
            conn.disconnect();
            String next = location == null ? null : Url.resolve(current, location);
            if (next != null && Url.isWeb(next)) {
               current = Url.stripFragment(next);
               if (status != 307 && status != 308 && !verb.equals("GET") && !verb.equals("HEAD")) {
                  verb = "GET";
                  payload = null;
                  if (headers != null && headers.containsKey("Content-Type")) {
                     headers = new HashMap<>(headers);
                     headers.remove("Content-Type");
                  }
               }

               hop++;
               continue;
            }

            throw new IOException("Redirección no válida (" + location + ")");
         }

         InputStream raw;
         try {
            raw = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
         } catch (IOException var28) {
            conn.disconnect();
            throw var28;
         }

         if (raw == null) {
            raw = InputStream.nullInputStream();
         }

         String encoding = conn.getContentEncoding();
         long length = conn.getContentLengthLong();
         InputStream body = raw;
         if (encoding != null) {
            String e = encoding.toLowerCase(Locale.ROOT).trim();
            if (e.equals("gzip") || e.equals("x-gzip")) {
               body = new GZIPInputStream(raw, 8192);
               length = -1L;
            } else if (e.equals("deflate")) {
               body = new InflaterInputStream(raw);
               length = -1L;
            } else if (!e.equals("identity")) {
               conn.disconnect();
               throw new IOException("Compresión no admitida (" + encoding + ")");
            }
         }

         String type = conn.getContentType();
         String mime = "";
         String charset = null;
         if (type != null) {
            String[] parts = type.split(";");
            mime = parts[0].trim().toLowerCase(Locale.ROOT);

            for (int i = 1; i < parts.length; i++) {
               String p = parts[i].trim();
               if (p.toLowerCase(Locale.ROOT).startsWith("charset=")) {
                  charset = p.substring(8).replace("\"", "").trim();
               }
            }
         }

         boolean icy = false;

         for (String key : conn.getHeaderFields().keySet()) {
            if (key != null && key.toLowerCase(Locale.ROOT).startsWith("icy-")) {
               icy = true;
               break;
            }
         }

         Http.Response res = new Http.Response(
            current, status, mime, charset, length, conn.getHeaderField("Content-Disposition"), body, conn, null, icy, conn.getHeaderField("icy-name")
         );
         Map<String, List<String>> all = new LinkedHashMap<>();

         for (Entry<String, List<String>> e : conn.getHeaderFields().entrySet()) {
            if (e.getKey() != null) {
               all.put(e.getKey().toLowerCase(Locale.ROOT), e.getValue());
            }
         }

         res.headers = all;
         return res;
      }

      throw new IOException("Demasiadas redirecciones");
   }

   private static Http.Response rawGet(String url, String referer, int depth) throws IOException {
      if (depth > 5) {
         throw new IOException("Demasiadas redirecciones");
      } else {
         URI uri = URI.create(url);
         String host = uri.getHost();
         int port = uri.getPort() > 0 ? uri.getPort() : 80;
         String path = uri.getRawPath() != null && !uri.getRawPath().isEmpty() ? uri.getRawPath() : "/";
         if (uri.getRawQuery() != null) {
            path = path + "?" + uri.getRawQuery();
         }

         Socket socket = new Socket();

         try {
            socket.connect(new InetSocketAddress(host, port), 12000);
            socket.setSoTimeout(25000);
            StringBuilder req = new StringBuilder("GET ").append(path).append(" HTTP/1.0\r\nHost: ").append(host);
            if (port != 80) {
               req.append(':').append(port);
            }

            req.append("\r\nUser-Agent: ")
               .append("Mozilla/5.0 (X11; Linux x86_64; rv:115.0) Gecko/20100101 Firefox/115.0 HSBrowser/2.4.1")
               .append("\r\nAccept: */*\r\nConnection: close\r\n");
            if (referer != null && Url.isWeb(referer)) {
               req.append("Referer: ").append(referer).append("\r\n");
            }

            req.append("\r\n");
            socket.getOutputStream().write(req.toString().getBytes(StandardCharsets.ISO_8859_1));
            socket.getOutputStream().flush();
            InputStream in = new BufferedInputStream(socket.getInputStream(), 16384);
            String statusLine = readHeaderLine(in);
            String[] parts = statusLine.split("\\s+");
            if (parts.length >= 2 && (parts[0].startsWith("ICY") || parts[0].startsWith("HTTP/"))) {
               int status;
               try {
                  status = Integer.parseInt(parts[1]);
               } catch (NumberFormatException var22) {
                  throw new IOException("Respuesta no válida del servidor");
               }

               Map<String, String> headers = new HashMap<>();
               boolean icy = parts[0].startsWith("ICY");

               for (int i = 0; i < 100; i++) {
                  String line = readHeaderLine(in);
                  if (line.isEmpty()) {
                     break;
                  }

                  int colon = line.indexOf(58);
                  if (colon > 0) {
                     String name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                     headers.putIfAbsent(name, line.substring(colon + 1).trim());
                     icy |= name.startsWith("icy-");
                  }
               }

               if (status >= 300 && status < 400 && headers.containsKey("location")) {
                  socket.close();
                  String next = Url.resolve(url, headers.get("location"));
                  if (next != null && Url.isWeb(next)) {
                     return next.regionMatches(true, 0, "http://", 0, 7)
                        ? rawGet(Url.stripFragment(next), referer, depth + 1)
                        : get(Url.stripFragment(next), referer);
                  } else {
                     throw new IOException("Redirección no válida");
                  }
               } else {
                  String type = headers.getOrDefault("content-type", "");
                  String mime = type.split(";")[0].trim().toLowerCase(Locale.ROOT);
                  long length = -1L;

                  try {
                     if (headers.containsKey("content-length")) {
                        length = Long.parseLong(headers.get("content-length").trim());
                     }
                  } catch (NumberFormatException var21) {
                  }

                  return new Http.Response(url, status, mime, null, length, headers.get("content-disposition"), in, null, socket, icy, headers.get("icy-name"));
               }
            } else {
               throw new IOException("Respuesta no válida del servidor");
            }
         } catch (RuntimeException | IOException var23) {
            try {
               socket.close();
            } catch (IOException var20) {
            }

            throw var23 instanceof IOException io ? io : new IOException(var23);
         }
      }
   }

   private static String readHeaderLine(InputStream in) throws IOException {
      StringBuilder sb = new StringBuilder();

      int c;
      while ((c = in.read()) >= 0 && c != 10) {
         if (c != 13) {
            sb.append((char)c);
         }

         if (sb.length() > 8192) {
            throw new IOException("Cabecera demasiado larga");
         }
      }

      if (c < 0 && sb.length() == 0) {
         throw new IOException("El servidor cerró la conexión");
      } else {
         return sb.toString();
      }
   }

   private static List<String> headerValues(HttpURLConnection conn, String name) {
      List<String> out = new ArrayList<>();

      for (Entry<String, List<String>> e : conn.getHeaderFields().entrySet()) {
         if (e.getKey() != null && e.getKey().equalsIgnoreCase(name)) {
            out.addAll(e.getValue());
         }
      }

      return out;
   }

   public static String cookiesFor(String url) {
      return cookieHeader(Url.hostOf(url));
   }

   public static void setCookie(String url, String cookie) {
      storeCookies(Url.hostOf(url), List.of(cookie));
   }

   private static String cookieHeader(String host) {
      if (host.isEmpty()) {
         return "";
      } else {
         StringBuilder sb = new StringBuilder();

         for (Entry<String, Map<String, String>> e : COOKIES.entrySet()) {
            String domain = e.getKey();
            if (host.equals(domain) || host.endsWith("." + domain)) {
               for (Entry<String, String> c : e.getValue().entrySet()) {
                  if (sb.length() > 0) {
                     sb.append("; ");
                  }

                  sb.append(c.getKey()).append('=').append(c.getValue());
               }
            }
         }

         return sb.toString();
      }
   }

   private static void storeCookies(String host, List<String> headers) {
      if (headers != null && !host.isEmpty()) {
         for (String header : headers) {
            String[] parts = header.split(";");
            int eq = parts[0].indexOf(61);
            if (eq > 0) {
               String name = parts[0].substring(0, eq).trim();
               String value = parts[0].substring(eq + 1).trim();
               String domain = host;
               boolean expired = false;

               for (int i = 1; i < parts.length; i++) {
                  String p = parts[i].trim().toLowerCase(Locale.ROOT);
                  if (p.startsWith("domain=")) {
                     String d = p.substring(7);
                     if (d.startsWith(".")) {
                        d = d.substring(1);
                     }

                     if (!d.isEmpty() && (host.equals(d) || host.endsWith("." + d))) {
                        domain = d;
                     }
                  } else if (p.startsWith("expires=")) {
                     expired |= p.contains("1970") || p.contains("1969");
                  } else if (p.startsWith("max-age=")) {
                     try {
                        expired |= Long.parseLong(p.substring(8).trim()) <= 0L;
                     } catch (NumberFormatException var13) {
                     }
                  }
               }

               if (COOKIES.size() <= 200 || COOKIES.containsKey(domain)) {
                  Map<String, String> jar = COOKIES.computeIfAbsent(domain, k -> new ConcurrentHashMap<>());
                  if (!expired && !value.isEmpty()) {
                     if (jar.size() < 60) {
                        jar.put(name, value);
                     }
                  } else {
                     jar.remove(name);
                  }
               }
            }
         }
      }
   }

   public static byte[] readLimited(InputStream in, int max, boolean[] truncated) throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(max, 65536));
      byte[] buf = new byte[16384];
      int total = 0;

      while (true) {
         int n = in.read(buf);
         if (n < 0) {
            break;
         }

         if (total + n > max) {
            out.write(buf, 0, max - total);
            if (truncated != null) {
               truncated[0] = true;
            }
            break;
         }

         out.write(buf, 0, n);
         total += n;
      }

      return out.toByteArray();
   }

   public static String decode(byte[] data, String headerCharset, boolean sniffMeta) {
      int offset = 0;
      Charset cs = null;
      if (data.length >= 3 && (data[0] & 255) == 239 && (data[1] & 255) == 187 && (data[2] & 255) == 191) {
         offset = 3;
         cs = StandardCharsets.UTF_8;
      } else if (data.length >= 2 && (data[0] & 255) == 254 && (data[1] & 255) == 255) {
         offset = 2;
         cs = StandardCharsets.UTF_16BE;
      } else if (data.length >= 2 && (data[0] & 255) == 255 && (data[1] & 255) == 254) {
         offset = 2;
         cs = StandardCharsets.UTF_16LE;
      }

      if (cs == null && headerCharset != null) {
         cs = charset(headerCharset);
      }

      if (cs == null && sniffMeta) {
         String head = new String(data, 0, Math.min(data.length, 4096), StandardCharsets.ISO_8859_1);
         Matcher m = META_CHARSET.matcher(head);
         if (m.find()) {
            cs = charset(m.group(1));
         }
      }

      if (cs == null) {
         try {
            return StandardCharsets.UTF_8
               .newDecoder()
               .onMalformedInput(CodingErrorAction.REPORT)
               .onUnmappableCharacter(CodingErrorAction.REPORT)
               .decode(ByteBuffer.wrap(data, offset, data.length - offset))
               .toString();
         } catch (CharacterCodingException var7) {
            cs = charset("windows-1252");
            if (cs == null) {
               cs = StandardCharsets.ISO_8859_1;
            }
         }
      }

      return new String(data, offset, data.length - offset, cs);
   }

   private static Charset charset(String name) {
      try {
         return Charset.forName(name.trim());
      } catch (RuntimeException var2) {
         return null;
      }
   }

   public static String escapeHtml(String s) {
      StringBuilder sb = new StringBuilder(s.length() + 8);

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         switch (c) {
            case '"':
               sb.append("&quot;");
               break;
            case '&':
               sb.append("&amp;");
               break;
            case '<':
               sb.append("&lt;");
               break;
            case '>':
               sb.append("&gt;");
               break;
            default:
               sb.append(c);
         }
      }

      return sb.toString();
   }

   public static final class Response implements Closeable {
      public final String url;
      public final int status;
      public final String mime;
      public final String charset;
      public final long length;
      public final String disposition;
      public final InputStream body;
      public final boolean icy;
      public Map<String, List<String>> headers = Map.of();
      public final String icyName;
      private final HttpURLConnection conn;
      private final Closeable closer;

      Response(
         String url,
         int status,
         String mime,
         String charset,
         long length,
         String disposition,
         InputStream body,
         HttpURLConnection conn,
         Closeable closer,
         boolean icy,
         String icyName
      ) {
         this.url = url;
         this.status = status;
         this.mime = mime;
         this.charset = charset;
         this.length = length;
         this.disposition = disposition;
         this.body = body;
         this.conn = conn;
         this.closer = closer;
         this.icy = icy;
         this.icyName = icyName != null && !icyName.isBlank() ? icyName.trim() : null;
      }

      public boolean isLiveStream() {
         return this.length < 0L && (this.icy || !Url.isAudioName(Url.fileName(this.url, this.disposition, null)));
      }

      @Override
      public void close() {
         try {
            this.body.close();
         } catch (IOException var3) {
         }

         if (this.conn != null) {
            this.conn.disconnect();
         }

         if (this.closer != null) {
            try {
               this.closer.close();
            } catch (IOException var2) {
            }
         }
      }
   }
}
