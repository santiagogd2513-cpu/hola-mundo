package com.example.beautifuldecor.browser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

public final class Downloads {
   public static final String FOLDER = "HS Downloads";
   public static final long MAX_BYTES = 1073741824L;
   public static final int RUNNING = 0;
   public static final int DONE = 1;
   public static final int FAILED = 2;
   public static final int CANCELLED = 3;
   private static final AtomicInteger IDS = new AtomicInteger();
   private static final List<Downloads.Job> JOBS = new CopyOnWriteArrayList<>();
   private static final ExecutorService POOL = Executors.newFixedThreadPool(3, r -> {
      Thread t = new Thread(r, "HS Downloads");
      t.setDaemon(true);
      return t;
   });
   private static volatile Path dir = Paths.get("HS Downloads");

   private Downloads() {
   }

   public static void init(Path gameDir) {
      dir = gameDir.resolve("HS Downloads");

      try {
         Files.createDirectories(dir);
      } catch (IOException var2) {
      }
   }

   public static Path folder() {
      return dir;
   }

   public static List<Downloads.Job> jobs() {
      return JOBS;
   }

   public static boolean anyRunning() {
      for (Downloads.Job j : JOBS) {
         if (j.state == 0) {
            return true;
         }
      }

      return false;
   }

   public static Downloads.Job start(String url, String referer) {
      Downloads.Job job = newJob(url, Url.fileName(url, null, null));
      POOL.execute(() -> {
         try (Http.Response r = Http.get(url, referer)) {
            if (r.status >= 400) {
               throw new IOException("Error " + r.status);
            }

            job.name = Url.fileName(r.url, r.disposition, r.mime);
            copy(job, r);
         } catch (Throwable var8) {
            fail(job, var8);
         }
      });
      return job;
   }

   public static Downloads.Job adopt(Http.Response response) {
      Downloads.Job job = newJob(response.url, Url.fileName(response.url, response.disposition, response.mime));
      POOL.execute(() -> {
         try {
            Http.Response r = response;

            try {
               copy(job, r);
            } catch (Throwable var6) {
               if (response != null) {
                  try {
                     r.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (response != null) {
               response.close();
            }
         } catch (Throwable var7) {
            fail(job, var7);
         }
      });
      return job;
   }

   private static Downloads.Job newJob(String url, String name) {
      Downloads.Job job = new Downloads.Job(IDS.incrementAndGet(), url, name);
      JOBS.add(job);

      while (JOBS.size() > 40) {
         Downloads.Job old = JOBS.get(0);
         if (old.state == 0) {
            break;
         }

         JOBS.remove(old);
      }

      return job;
   }

   private static void fail(Downloads.Job job, Throwable e) {
      if (job.state == 0) {
         if (job.cancel) {
            job.state = 3;
         } else {
            String m = e.getMessage();
            job.error = m != null && !m.isBlank() ? m : e.getClass().getSimpleName();
            job.state = 2;
         }
      }
   }

   private static void copy(Downloads.Job job, Http.Response r) throws IOException {
      job.total = r.length;
      if (r.length > 1073741824L) {
         throw new IOException("Archivo demasiado grande");
      } else {
         Files.createDirectories(dir);
         if (r.length > 0L && Files.getFileStore(dir).getUsableSpace() < r.length + 67108864L) {
            throw new IOException("No hay espacio suficiente");
         } else {
            Path part = dir.resolve(Url.sanitizeFileName(job.name) + "." + job.id + ".part");
            boolean ok = false;

            try (
               InputStream in = r.body;
               OutputStream out = Files.newOutputStream(part, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            ) {
               byte[] buf = new byte[32768];

               int n;
               while ((n = in.read(buf)) >= 0) {
                  if (job.cancel) {
                     throw new IOException("Cancelada");
                  }

                  out.write(buf, 0, n);
                  job.done += n;
                  if (job.done > 1073741824L) {
                     throw new IOException("Archivo demasiado grande");
                  }
               }

               ok = true;
            } finally {
               if (!ok) {
                  try {
                     Files.deleteIfExists(part);
                  } catch (IOException var20) {
                  }
               }
            }

            Path target;
            synchronized (Downloads.class) {
               target = uniquePath(job.name);

               try {
                  Files.move(part, target, StandardCopyOption.ATOMIC_MOVE);
               } catch (AtomicMoveNotSupportedException var23) {
                  Files.move(part, target);
               }
            }

            job.name = target.getFileName().toString();
            job.state = 1;
         }
      }
   }

   static Path uniquePath(String wanted) {
      String name = Url.sanitizeFileName(wanted);
      String ext = Url.extension(name);
      String stem = ext.isEmpty() ? name : name.substring(0, name.length() - ext.length() - 1);
      Path p = dir.resolve(name);

      for (int i = 1; Files.exists(p) && i < 10000; i++) {
         p = dir.resolve(stem + " (" + i + ")" + (ext.isEmpty() ? "" : "." + ext));
      }

      return p;
   }

   public static List<Downloads.FileInfo> files() {
      List<Downloads.FileInfo> out = new ArrayList<>();
      if (!Files.isDirectory(dir)) {
         return out;
      } else {
         try (Stream<Path> s = Files.list(dir)) {
            s.filter(x$0 -> Files.isRegularFile(x$0)).limit(500L).forEach(p -> {
               String n = p.getFileName().toString();
               if (!n.toLowerCase(Locale.ROOT).endsWith(".part")) {
                  try {
                     out.add(new Downloads.FileInfo(n, Files.size(p), Files.getLastModifiedTime(p).toMillis()));
                  } catch (IOException var4) {
                  }
               }
            });
         } catch (IOException var6) {
         }

         out.sort(Comparator.<Downloads.FileInfo>comparingLong(f -> f.modified).reversed());
         return out;
      }
   }

   public static Path resolveFile(String name) {
      if (name != null && !name.isBlank() && !name.contains("/") && !name.contains("\\") && !name.equals("..") && !name.equals(".")) {
         Path p = dir.resolve(name).normalize();
         return p.startsWith(dir.normalize()) && Files.isRegularFile(p) ? p : null;
      } else {
         return null;
      }
   }

   public static Downloads.Job find(int id) {
      for (Downloads.Job j : JOBS) {
         if (j.id == id) {
            return j;
         }
      }

      return null;
   }

   public static final class FileInfo {
      public final String name;
      public final long size;
      public final long modified;

      FileInfo(String name, long size, long modified) {
         this.name = name;
         this.size = size;
         this.modified = modified;
      }
   }

   public static final class Job {
      public final int id;
      public final String url;
      public volatile String name;
      public volatile long done;
      public volatile long total = -1L;
      public volatile int state = 0;
      public volatile String error = "";
      private volatile boolean cancel;

      Job(int id, String url, String name) {
         this.id = id;
         this.url = url;
         this.name = name;
      }

      public void cancel() {
         this.cancel = true;
      }
   }
}
