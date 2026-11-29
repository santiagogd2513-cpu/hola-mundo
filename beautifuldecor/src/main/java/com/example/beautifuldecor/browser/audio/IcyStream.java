package com.example.beautifuldecor.browser.audio;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public final class IcyStream extends FilterInputStream {
   public static final int MAX_META = 4080;
   private final int metaint;
   private final Consumer<String> titles;
   private int untilMeta;
   private String last = "";

   public IcyStream(InputStream in, int metaint, Consumer<String> titles) {
      super(in);
      if (metaint <= 0) {
         throw new IllegalArgumentException("icy-metaint debe ser mayor que 0");
      } else {
         this.metaint = metaint;
         this.titles = titles;
         this.untilMeta = metaint;
      }
   }

   public String lastTitle() {
      return this.last;
   }

   @Override
   public int read() throws IOException {
      if (this.untilMeta == 0 && !this.skipMetadata()) {
         return -1;
      } else {
         int b = this.in.read();
         if (b >= 0) {
            this.untilMeta--;
         }

         return b;
      }
   }

   @Override
   public int read(byte[] buf, int off, int len) throws IOException {
      if (len == 0) {
         return 0;
      } else if (this.untilMeta == 0 && !this.skipMetadata()) {
         return -1;
      } else {
         int n = this.in.read(buf, off, Math.min(len, this.untilMeta));
         if (n > 0) {
            this.untilMeta -= n;
         }

         return n;
      }
   }

   @Override
   public long skip(long n) throws IOException {
      long done = 0L;
      byte[] tmp = new byte[4096];

      while (done < n) {
         int got = this.read(tmp, 0, (int)Math.min((long)tmp.length, n - done));
         if (got <= 0) {
            break;
         }

         done += got;
      }

      return done;
   }

   @Override
   public int available() throws IOException {
      return Math.min(this.in.available(), this.untilMeta);
   }

   @Override
   public boolean markSupported() {
      return false;
   }

   @Override
   public synchronized void mark(int readlimit) {
   }

   @Override
   public synchronized void reset() throws IOException {
      throw new IOException("mark/reset no se puede en una transmisión con metadatos");
   }

   private boolean skipMetadata() throws IOException {
      int size = this.in.read();
      if (size < 0) {
         return false;
      } else {
         int bytes = size * 16;
         if (bytes > 0) {
            byte[] meta = new byte[bytes];
            int got = 0;

            while (got < bytes) {
               int n = this.in.read(meta, got, bytes - got);
               if (n < 0) {
                  return false;
               }

               got += n;
            }

            String title = streamTitle(meta);
            if (title != null && !title.equals(this.last)) {
               this.last = title;
               if (this.titles != null) {
                  this.titles.accept(title);
               }
            }
         }

         this.untilMeta = this.metaint;
         return true;
      }
   }

   public static String streamTitle(byte[] meta) {
      int end = meta.length;

      while (end > 0 && meta[end - 1] == 0) {
         end--;
      }

      String text = decode(meta, end);
      String key = "StreamTitle='";
      int start = text.indexOf(key);
      if (start < 0) {
         return null;
      } else {
         start += key.length();
         int stop = text.indexOf("';", start);
         if (stop < 0) {
            stop = text.lastIndexOf(39);
            if (stop < start) {
               stop = text.length();
            }
         }

         StringBuilder clean = new StringBuilder();

         for (char c : text.substring(start, stop).toCharArray()) {
            clean.append(Character.isISOControl(c) ? ' ' : c);
         }

         String title = clean.toString().trim();
         return title.length() > 120 ? title.substring(0, 120) : title;
      }
   }

   private static String decode(byte[] data, int length) {
      try {
         return StandardCharsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(data, 0, length))
            .toString();
      } catch (CharacterCodingException ignored) {
         return new String(data, 0, length, StandardCharsets.ISO_8859_1);
      }
   }
}
