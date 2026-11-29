package com.example.beautifuldecor.browser;

import com.example.beautifuldecor.browser.js.DomHost;
import com.example.beautifuldecor.browser.js.JsAbort;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

public final class PageRuntime {
   private static final AtomicInteger IDS = new AtomicInteger();
   private static final long STACK = 134217728L;
   private static final int SCRIPT_MS = 4000;
   private static final int EVENT_MS = 1500;
   private static final int BOOT_MS = 12000;
   private static final int MAX_SCRIPT = 2097152;
   private static final int MAX_SCRIPTS = 24;
   private static final int MAX_FETCH = 8388608;
   private final int id = IDS.incrementAndGet();
   private final BrowserSession session;
   private final Node doc;
   private final ReentrantLock lock = new ReentrantLock();
   private final Object qlock = new Object();
   private final PriorityQueue<PageRuntime.Task> queue = new PriorityQueue<>();
   private long seq;
   private Thread thread;
   private volatile boolean closed;
   private volatile DomHost host;
   private volatile String url;
   private volatile String base;
   private final String referer;
   private volatile Css.Sheet sheet;
   private final Map<String, String> scripts = new ConcurrentHashMap<>();
   final Map<String, String> cssCache;
   final AtomicInteger sheetGen = new AtomicInteger();
   private final CountDownLatch ready = new CountDownLatch(1);
   private boolean hasScripts;
   private int seenMutations = -1;
   private String styleSig = "";
   private volatile Node focus;
   private volatile boolean textFocus;
   private volatile boolean keyListeners;
   private volatile boolean moveListeners;
   private final AtomicBoolean movePending = new AtomicBoolean();
   private volatile boolean busy;
   private volatile boolean paused;
   private final AtomicBoolean geoQueued = new AtomicBoolean();
   private volatile boolean geoScrolled;
   private volatile boolean geoResized;

   private PageRuntime(BrowserSession session, Node doc, String url, String base, String referer, Css.Sheet sheet, Map<String, String> cssCache) {
      this.cssCache = cssCache;
      this.session = session;
      this.doc = doc;
      this.url = url;
      this.base = base;
      this.referer = referer;
      this.sheet = sheet;
   }

   public static boolean worthRunning(Node doc) {
      return scan(doc, 0);
   }

   private static boolean scan(Node n, int depth) {
      if (depth > 300) {
         return false;
      } else {
         for (Node c : n.children) {
            if (c.isElement()) {
               String t = c.tag;
               if (t.equals("script")
                  || t.equals("form")
                  || t.equals("input")
                  || t.equals("textarea")
                  || t.equals("select")
                  || t.equals("button")
                  || t.equals("details")) {
                  return true;
               }

               for (String a : c.attrs.keySet()) {
                  if (a.startsWith("on")) {
                     return true;
                  }
               }

               if (scan(c, depth + 1)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static boolean anyScript(Node n, int depth) {
      if (depth > 300) {
         return false;
      } else {
         for (Node c : n.children) {
            if (c.isElement()) {
               if (c.tag.equals("script") && DomHost.runnable(c)) {
                  return true;
               }

               for (String a : c.attrs.keySet()) {
                  if (a.startsWith("on")) {
                     return true;
                  }
               }

               if (anyScript(c, depth + 1)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static void scriptNodes(Node n, List<Node> out, int depth) {
      if (depth <= 300 && out.size() <= 400) {
         for (Node c : n.children) {
            if (c.isElement()) {
               if (c.tag.equals("script") && DomHost.runnable(c)) {
                  out.add(c);
               }

               scriptNodes(c, out, depth + 1);
            }
         }
      }
   }

   public static PageRuntime create(BrowserSession session, Node doc, String url, String base, String referer, Css.Sheet sheet, Map<String, String> cssCache) {
      PageRuntime rt = new PageRuntime(session, doc, url, base, referer, sheet, cssCache);
      rt.hasScripts = anyScript(doc, 0);
      rt.prefetch();
      Thread t = new Thread(null, rt::loop, "HS Page " + rt.id, 134217728L);
      t.setDaemon(true);
      rt.thread = t;
      t.start();

      try {
         if (rt.ready.await(15L, TimeUnit.SECONDS) && rt.host != null) {
            return rt;
         } else {
            rt.close();
            return null;
         }
      } catch (InterruptedException var10) {
         Thread.currentThread().interrupt();
         rt.close();
         return null;
      }
   }

   private void prefetch() {
      List<Node> nodes = new ArrayList<>();
      scriptNodes(this.doc, nodes, 0);
      List<String> urls = new ArrayList<>();
      List<Future<String>> jobs = new ArrayList<>();

      for (Node n : nodes) {
         String src = n.attr("src");
         if (src != null && !src.isBlank() && urls.size() < 24) {
            String abs = Url.resolve(this.base, src);
            if (abs != null && Url.isWeb(abs) && !urls.contains(abs)) {
               urls.add(abs);
               String ref = this.referer == null ? this.url : this.referer;
               jobs.add(BrowserSession.POOL.submit(() -> BrowserSession.fetchText(abs, ref, 2097152)));
            }
         }
      }

      long end = System.currentTimeMillis() + 10000L;

      for (int i = 0; i < urls.size(); i++) {
         try {
            String text = jobs.get(i).get(Math.max(100L, end - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
            if (text != null) {
               this.scripts.put(urls.get(i), text);
            }
         } catch (Exception var9) {
            jobs.get(i).cancel(true);
         }
      }
   }

   public int id() {
      return this.id;
   }

   public String url() {
      return this.url;
   }

   void setUrl(String u) {
      this.url = u;
   }

   public String base() {
      return this.base;
   }

   public Css.Sheet sheet() {
      return this.sheet;
   }

   void setSheet(Css.Sheet s) {
      this.sheet = s;
   }

   public Node doc() {
      return this.doc;
   }

   public Node focusedNode() {
      return this.focus;
   }

   public boolean textFocused() {
      return this.textFocus;
   }

   public boolean wantsKeys() {
      return this.textFocus || this.keyListeners;
   }

   public boolean wantsMoves() {
      return this.moveListeners;
   }

   public boolean busy() {
      return this.busy;
   }

   public boolean closed() {
      return this.closed;
   }

   public boolean tryLock() {
      return this.lock.tryLock();
   }

   public void unlock() {
      this.lock.unlock();
   }

   public void post(Runnable r) {
      this.enqueue(r, 0L, 1500);
   }

   void enqueue(Runnable r, long delayMs, int limitMs) {
      if (!this.closed) {
         synchronized (this.qlock) {
            this.queue.add(new PageRuntime.Task(System.nanoTime() / 1000000L + Math.max(0L, delayMs), ++this.seq, r, limitMs));
            this.qlock.notifyAll();
         }
      }
   }

   public void viewportChanged(boolean scrolled, boolean resized) {
      if (scrolled) {
         this.geoScrolled = true;
      }

      if (resized) {
         this.geoResized = true;
      }

      this.queueGeometry();
   }

   public void layoutChanged() {
      this.queueGeometry();
   }

   private void queueGeometry() {
      if (!this.closed && this.host != null) {
         if (this.geoQueued.compareAndSet(false, true)) {
            this.enqueue(() -> {
               this.geoQueued.set(false);
               boolean s = this.geoScrolled;
               boolean r = this.geoResized;
               this.geoScrolled = false;
               this.geoResized = false;
               DomHost h = this.host;
               if (h != null) {
                  h.viewportChanged(s, r);
               }
            }, 0L, 1500);
         }
      }
   }

   public void pause(boolean p) {
      synchronized (this.qlock) {
         this.paused = p;
         this.qlock.notifyAll();
      }
   }

   private <T> T call(Callable<T> c, T fallback, long timeoutMs) {
      if (this.closed) {
         return fallback;
      } else {
         CompletableFuture<T> f = new CompletableFuture<>();
         this.enqueue(() -> {
            try {
               f.complete(c.call());
            } catch (Exception var4) {
               f.complete(fallback);
            }
         }, 0L, 1500);

         try {
            return f.get(timeoutMs, TimeUnit.MILLISECONDS);
         } catch (Exception var7) {
            return fallback;
         }
      }
   }

   private void loop() {
      try {
         DomHost h = new DomHost(this.doc, new PageRuntime.RtEnv());
         this.doc.scripting = this.hasScripts;
         this.host = h;
         this.styleSig = this.styleSignature();
         this.seenMutations = Node.mutations();
      } catch (Throwable var10) {
         this.closed = true;
         this.ready.countDown();
         return;
      }

      this.ready.countDown();

      while (!this.closed) {
         PageRuntime.Task t;
         synchronized (this.qlock) {
            while (true) {
               if (this.closed) {
                  return;
               }

               if (this.paused) {
                  try {
                     this.qlock.wait();
                  } catch (InterruptedException var9) {
                     return;
                  }
               } else {
                  t = this.queue.peek();
                  long now = System.nanoTime() / 1000000L;
                  if (t == null) {
                     try {
                        this.qlock.wait();
                     } catch (InterruptedException var8) {
                        return;
                     }
                  } else if (t.due <= now) {
                     this.queue.poll();
                     break;
                  } else {
                     try {
                        this.qlock.wait(t.due - now);
                     } catch (InterruptedException var7) {
                        return;
                     }
                  }
               }
            }
         }

         this.runTask(t);
      }
   }

   private void runTask(PageRuntime.Task t) {
      this.lock.lock();
      this.busy = true;

      try {
         if (!this.closed) {
            if (t.limit > 0) {
               this.host.setDeadline(t.limit);
            }

            t.run.run();
            return;
         }
      } catch (JsAbort var14) {
         this.session.log("error", "Script stopped: " + var14.getMessage());
         return;
      } catch (Throwable var15) {
         this.session.log("error", "Internal error: " + var15);
         return;
      } finally {
         try {
            this.host.setDeadline(0L);
            this.afterTask();
         } catch (Throwable var13) {
         }

         this.busy = false;
         this.lock.unlock();
      }
   }

   private void afterTask() {
      DomHost h = this.host;
      this.focus = h.focusedNode();
      this.textFocus = h.textFocused();
      this.keyListeners = h.keyListeners;
      this.moveListeners = h.moveListeners;
      int m = Node.mutations();
      if (m != this.seenMutations) {
         this.seenMutations = m;
         String sig = this.styleSignature();
         if (!sig.equals(this.styleSig)) {
            this.styleSig = sig;
            this.session.styleChanged(this, BrowserSession.sheetSources(this.doc, this.base));
         }

         this.session.contentChanged(this);
      }
   }

   private String styleSignature() {
      List<Node> sources = new ArrayList<>();
      BrowserSession.collectStyles(this.doc, sources, 0);
      StringBuilder sb = new StringBuilder();

      for (Node n : sources) {
         if (n.is("style")) {
            String t = n.rawText();
            sb.append('s').append(t.length()).append(':').append(t.hashCode());
         } else {
            sb.append('l').append(n.attr("href"));
         }

         sb.append('|');
      }

      return sb.toString();
   }

   public void boot() {
      CountDownLatch done = new CountDownLatch(1);
      this.enqueue(() -> {
         try {
            this.runBoot();
         } finally {
            done.countDown();
         }
      }, 0L, 0);

      try {
         done.await(16000L, TimeUnit.MILLISECONDS);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      }
   }

   private void runBoot() {
      DomHost h = this.host;
      long end = System.currentTimeMillis() + 12000L;
      boolean moduleWarned = false;

      for (int guard = 0; guard < 600; guard++) {
         List<Node> pending = h.pendingScripts();
         if (pending.isEmpty()) {
            break;
         }

         Node s = pending.get(0);
         if (!DomHost.runnable(s)) {
            h.markDone(s);
            String type = s.attr("type");
            if (!moduleWarned && type != null && type.trim().equalsIgnoreCase("module")) {
               moduleWarned = true;
               this.session.log("warn", "Module scripts (type=module) are not supported.");
            }
         } else {
            String src = s.attr("src");
            String code;
            if (src != null && !src.isBlank()) {
               String abs = Url.resolve(this.base, src);
               code = abs == null ? null : this.scripts.get(abs);
               if (code == null) {
                  h.markDone(s);
                  this.session.log("error", "Failed to load script " + src);
                  continue;
               }
            } else {
               code = s.rawText();
            }

            if (System.currentTimeMillis() > end) {
               h.markDone(s);
            } else {
               h.setDeadline(4000L);

               try {
                  h.runScript(s, code);
               } catch (JsAbort var12) {
                  this.session.log("error", "Script stopped: " + var12.getMessage());
               }

               h.setDeadline(0L);
               this.afterTask();
            }
         }
      }

      h.setDeadline(1500L);

      try {
         h.setReadyState("interactive");
         h.fire(false, "DOMContentLoaded");
         h.setReadyState("complete");
         h.fire(true, "load");
      } catch (JsAbort var11) {
         this.session.log("error", "Script stopped: " + var11.getMessage());
      }

      h.setDeadline(0L);
   }

   public void close() {
      if (!this.closed) {
         this.closed = true;
         DomHost h = this.host;
         if (h != null) {
            try {
               h.close();
            } catch (RuntimeException var5) {
            }
         }

         synchronized (this.qlock) {
            this.queue.clear();
            this.qlock.notifyAll();
         }
      }
   }

   public void click(Node target, int x, int y, int button, int mods) {
      this.enqueue(() -> this.host.click(target, x, y, button, mods), 0L, 1500);
   }

   public void mouseMove(Node target, int x, int y, int mods) {
      if (this.moveListeners && this.movePending.compareAndSet(false, true)) {
         this.enqueue(() -> {
            this.movePending.set(false);
            this.host.mouseMove(target, x, y, mods);
         }, 0L, 1500);
      }
   }

   public boolean keyDown(String key, String code, int keyCode, int mods, boolean repeat) {
      return this.call(() -> this.host.keyDown(key, code, keyCode, mods, repeat), false, 150L);
   }

   public void keyUp(String key, String code, int keyCode, int mods) {
      this.enqueue(() -> this.host.keyUp(key, code, keyCode, mods), 0L, 1500);
   }

   public boolean typeText(String text, int mods) {
      return this.call(() -> this.host.typeText(text, mods), false, 150L);
   }

   public void paste(String text) {
      this.enqueue(() -> this.host.paste(text), 0L, 1500);
   }

   public String selectedText() {
      return this.call(() -> this.host.selectedText(), "", 120L);
   }

   public void chooseOption(Node select, int index) {
      this.enqueue(() -> this.host.chooseOption(select, index), 0L, 1500);
   }

   public void blurFocus() {
      this.enqueue(() -> this.host.blurFocus(), 0L, 1500);
   }

   public PageRuntime.SelectInfo selectInfo(Node select) {
      if (!this.lock.tryLock()) {
         return null;
      } else {
         PageRuntime.SelectInfo var11;
         try {
            List<Node> opts = DomHost.selectOptions(select);
            PageRuntime.SelectInfo info = new PageRuntime.SelectInfo(select, opts.size(), select.hasAttr("multiple"));

            for (int i = 0; i < opts.size(); i++) {
               Node o = opts.get(i);
               String label = o.attr("label");
               if (label == null || label.isBlank()) {
                  label = o.textContent().trim();
               }

               info.labels[i] = label;
               info.selected[i] = DomHost.optionSelected(o);
               boolean dis = o.hasAttr("disabled") || o.parent != null && o.parent.is("optgroup") && o.parent.hasAttr("disabled");
               info.disabled[i] = dis;
            }

            var11 = info;
         } finally {
            this.lock.unlock();
         }

         return var11;
      }
   }

   void sameDocument(String newUrl, String oldUrl, Object state, boolean popstate) {
      this.enqueue(() -> {
         this.url = newUrl;
         if (popstate) {
            this.host.firePopState(state);
         }

         if (oldUrl != null && !Objects.equals(Url.fragment(oldUrl), Url.fragment(newUrl))) {
            this.host.fireHashChange(oldUrl, newUrl);
         }
      }, 0L, 1500);
   }

   private static DomHost.NetResult request(DomHost.NetRequest q, String referer, boolean[] cancelled, Http.Response[] holder) {
      DomHost.NetResult out = new DomHost.NetResult();
      out.url = q.url;

      try {
         Http.Response resp = Http.request(q.method, q.url, referer, new LinkedHashMap<>(q.headers), q.body);
         synchronized (holder) {
            holder[0] = resp;
         }

         DomHost.NetResult cut;
         try {
            if (!cancelled[0]) {
               boolean[] cutx = new boolean[]{false};
               byte[] bytes = Http.readLimited(resp.body, 8388608, cutx);
               if (!cutx[0]) {
                  out.status = resp.status;
                  out.url = resp.url;
                  out.body = bytes;
                  out.headers.putAll(resp.headers);
                  return out;
               }

               out.error = "response too large (more than 8 MB)";
               return out;
            }

            out.error = "cancelled";
            cut = out;
         } finally {
            resp.close();
         }

         return cut;
      } catch (IOException var16) {
         out.error = var16.getMessage() == null ? var16.getClass().getSimpleName() : var16.getMessage();
      } catch (RuntimeException var17) {
         out.error = var17.toString();
      }

      return out;
   }

   private final class RtEnv implements DomHost.Env {
      @Override
      public String url() {
         return PageRuntime.this.url;
      }

      @Override
      public String baseUrl() {
         return PageRuntime.this.base;
      }

      @Override
      public String referrer() {
         return PageRuntime.this.referer == null ? "" : PageRuntime.this.referer;
      }

      @Override
      public Css.Sheet sheet() {
         return PageRuntime.this.sheet;
      }

      @Override
      public void navigate(String u, boolean replace) {
         PageRuntime.this.session.scriptNavigate(PageRuntime.this, u, replace);
      }

      @Override
      public void follow(String u, boolean download) {
         PageRuntime.this.session.scriptNavigate(PageRuntime.this, u, false);
      }

      @Override
      public void reload() {
         PageRuntime.this.session.scriptReload(PageRuntime.this);
      }

      @Override
      public void historyGo(int delta) {
         PageRuntime.this.session.scriptHistoryGo(PageRuntime.this, delta);
      }

      @Override
      public int historyLength() {
         return PageRuntime.this.session.historySize();
      }

      @Override
      public void historyPush(String u, Object state, boolean replace) {
         PageRuntime.this.session.scriptPush(PageRuntime.this, u, state, replace);
      }

      @Override
      public Object historyState() {
         return PageRuntime.this.session.scriptState(PageRuntime.this);
      }

      @Override
      public void submit(DomHost.Submission s) {
         PageRuntime.this.session.scriptSubmit(PageRuntime.this, s);
      }

      @Override
      public void alert(String message) {
         PageRuntime.this.session.scriptDialog(PageRuntime.this, "alert", message);
      }

      @Override
      public boolean confirm(String message) {
         PageRuntime.this.session.scriptDialog(PageRuntime.this, "confirm", message);
         return true;
      }

      @Override
      public String prompt(String message, String initial) {
         PageRuntime.this.session.scriptDialog(PageRuntime.this, "prompt", message);
         return initial;
      }

      @Override
      public String cookie() {
         return Http.cookiesFor(PageRuntime.this.url);
      }

      @Override
      public void setCookie(String cookie) {
         Http.setCookie(PageRuntime.this.url, cookie);
      }

      @Override
      public void titleChanged(String title) {
         PageRuntime.this.session.scriptTitle(PageRuntime.this, title);
      }

      @Override
      public void console(String level, String text) {
         PageRuntime.this.session.log(level, text);
      }

      @Override
      public int[] viewport() {
         return PageRuntime.this.session.viewport();
      }

      @Override
      public void scrollTo(int x, int y) {
         PageRuntime.this.session.scriptScroll(PageRuntime.this, y);
      }

      @Override
      public int[] rect(Node n) {
         Geometry g = PageRuntime.this.session.geometry();
         return g == null ? null : g.rect(n);
      }

      @Override
      public Node nodeAt(int x, int y) {
         Geometry g = PageRuntime.this.session.geometry();
         return g == null ? null : g.nodeAt(x, y);
      }

      @Override
      public int[] pageSize() {
         Geometry g = PageRuntime.this.session.geometry();
         return g == null ? null : new int[]{g.width(), g.height(), g.fresh() ? 1 : 0};
      }

      @Override
      public void loadScript(String u, Consumer<String> done) {
         String abs = Url.resolve(PageRuntime.this.base, u);
         if (abs != null && Url.isWeb(abs)) {
            String ref = PageRuntime.this.url;
            BrowserSession.POOL.execute(() -> {
               String text = BrowserSession.fetchText(abs, ref, 2097152);
               PageRuntime.this.enqueue(() -> done.accept(text), 0L, 4000);
            });
         } else {
            done.accept(null);
         }
      }

      @Override
      public void post(Runnable task) {
         PageRuntime.this.enqueue(task, 0L, 1500);
      }

      @Override
      public void status(String text) {
         PageRuntime.this.session.scriptStatus(PageRuntime.this, text);
      }

      @Override
      public boolean schedule(Runnable task, long delayMs) {
         if (PageRuntime.this.closed) {
            return false;
         } else {
            PageRuntime.this.enqueue(task, delayMs, 1500);
            return true;
         }
      }

      @Override
      public Runnable fetch(DomHost.NetRequest q, Consumer<DomHost.NetResult> done) {
         boolean[] cancelled = new boolean[]{false};
         Http.Response[] open = new Http.Response[1];
         String ref = PageRuntime.this.url;
         BrowserSession.POOL.execute(() -> {
            DomHost.NetResult res = PageRuntime.request(q, ref, cancelled, open);
            if (!cancelled[0]) {
               PageRuntime.this.enqueue(() -> done.accept(res), 0L, 1500);
            }
         });
         return () -> {
            cancelled[0] = true;
            Http.Response r;
            synchronized (open) {
               r = open[0];
            }

            if (r != null) {
               r.close();
            }
         };
      }

      @Override
      public DomHost.NetResult fetchSync(DomHost.NetRequest q) {
         return PageRuntime.request(q, PageRuntime.this.url, new boolean[1], new Http.Response[1]);
      }
   }

   public static final class SelectInfo {
      public final Node select;
      public final String[] labels;
      public final boolean[] selected;
      public final boolean[] disabled;
      public final boolean multiple;

      SelectInfo(Node select, int n, boolean multiple) {
         this.select = select;
         this.labels = new String[n];
         this.selected = new boolean[n];
         this.disabled = new boolean[n];
         this.multiple = multiple;
      }
   }

   private static final class Task implements Comparable<PageRuntime.Task> {
      final long due;
      final long seq;
      final Runnable run;
      final int limit;

      Task(long due, long seq, Runnable run, int limit) {
         this.due = due;
         this.seq = seq;
         this.run = run;
         this.limit = limit;
      }

      public int compareTo(PageRuntime.Task o) {
         int c = Long.compare(this.due, o.due);
         return c != 0 ? c : Long.compare(this.seq, o.seq);
      }
   }
}
