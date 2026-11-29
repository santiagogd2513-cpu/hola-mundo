package com.example.beautifuldecor.browser.js;

import com.example.beautifuldecor.browser.Css;
import com.example.beautifuldecor.browser.Node;
import com.example.beautifuldecor.browser.Url;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class DomHost {
   static final Set<String> HEAD_TAGS = new HashSet<>(Arrays.asList("title", "meta", "link", "style", "script", "base", "noscript", "template"));
   final JsEngine engine;
   final Realm r;
   final Node doc;
   final DomHost.Env env;
   final long startNanos = System.nanoTime();
   JsObject eventTargetProto;
   JsObject nodeProto;
   JsObject elementProto;
   JsObject htmlElementProto;
   JsObject svgElementProto;
   JsObject characterDataProto;
   JsObject textProto;
   JsObject commentProto;
   JsObject documentProto;
   JsObject fragmentProto;
   JsObject domExceptionProto;
   JsObject windowProto;
   final HashMap<String, JsObject> tagProtos = new HashMap<>();
   final HashMap<String, JsObject> protos = new HashMap<>();
   final IdentityHashMap<Object, ArrayList<DomEvents.Listener>> listeners = new IdentityHashMap<>();
   final DomTimers.State timers = new DomTimers.State();
   final DomObservers.State observers = new DomObservers.State();
   final Set<Runnable> netCancels = ConcurrentHashMap.newKeySet();
   private volatile long limitMs;
   Node currentScript;
   Node focused;
   Node writeFor;
   Node writeLast;
   JsObject locationObj;
   final HashMap<String, DomSelector.Sel[]> selCache = new HashMap<>();
   String readyState = "loading";
   public volatile boolean keyListeners;
   public volatile boolean moveListeners;
   final IdentityHashMap<Node, Boolean> scriptsDone = new IdentityHashMap<>();
   final IdentityHashMap<Node, String> focusValues = new IdentityHashMap<>();
   final IdentityHashMap<Node, String> customValidity = new IdentityHashMap<>();
   public static final int MOD_CTRL = 1;
   public static final int MOD_SHIFT = 2;
   public static final int MOD_ALT = 4;
   public static final int MOD_META = 8;
   private Node hover;

   public DomHost(Node doc, DomHost.Env env) {
      this.env = env;
      normalize(doc);
      this.doc = doc;
      doc.scripting = true;
      this.engine = new JsEngine();
      this.r = this.engine.realm();
      Realm.CUR.set(this.r);
      this.engine.setConsole(env::console);
      this.install();
   }

   private void install() {
      DomEvents.install(this);
      DomNodes.install(this);
      DomElements.install(this);
      DomForms.install(this);
      DomDocument.install(this);
      DomGeometry.install(this);
      DomStyle.install(this);
      DomWindow.install(this);
      DomUrl.install(this);
      DomTimers.install(this);
      DomNet.install(this);
      DomObservers.install(this);
      this.r.globalFallback = this::idLookup;
   }

   public Node document() {
      return this.doc;
   }

   public Node focusedNode() {
      return this.focused;
   }

   public JsEngine engine() {
      return this.engine;
   }

   public void setDeadline(long millis) {
      this.limitMs = millis;
      this.r.setDeadline(millis);
   }

   void rearmDeadline() {
      if (this.limitMs > 0L) {
         this.r.setDeadline(this.limitMs);
      }
   }

   public static List<Node> selectOptions(Node select) {
      return DomForms.optionsOf(select);
   }

   public static boolean optionSelected(Node option) {
      return DomForms.optionSelected(option);
   }

   public void runJobs() {
      this.engine.runJobs();
   }

   public List<Node> pendingScripts() {
      List<Node> out = new ArrayList<>();
      DomNodes.collect(this.doc, out, n -> n.is("script") && !this.scriptsDone.containsKey(n));
      return out;
   }

   public static boolean runnable(Node script) {
      String type = script.attr("type");
      if (type != null && !type.isBlank()) {
         String t = type.trim().toLowerCase(Locale.ROOT);
         return t.equals("text/javascript")
            || t.equals("application/javascript")
            || t.equals("text/ecmascript")
            || t.equals("application/ecmascript")
            || t.equals("text/jscript")
            || t.equals("application/x-javascript")
            || t.equals("text/x-javascript")
            || t.equals("text/livescript");
      } else {
         String lang = script.attr("language");
         return lang == null || lang.isBlank() || lang.toLowerCase(Locale.ROOT).contains("javascript");
      }
   }

   public void markDone(Node script) {
      this.scriptsDone.put(script, Boolean.TRUE);
   }

   public boolean runScript(Node script, String code) {
      Node prev = this.currentScript;
      if (script != null) {
         this.currentScript = script;
         this.scriptsDone.put(script, Boolean.TRUE);
      }

      boolean var5;
      try {
         this.engine.eval(code);
         return true;
      } catch (JsException var10) {
         this.reportError(var10);
         return false;
      } catch (JsSyntaxError var11) {
         this.env.console("error", "Uncaught SyntaxError: " + var11.getMessage());
         var5 = false;
      } finally {
         this.currentScript = prev;
         this.engine.runJobs();
      }

      return var5;
   }

   void reportError(JsException e) {
      this.env.console("error", "Uncaught " + Js.describeError(e.value));
   }

   public void setReadyState(String state) {
      this.readyState = state;
      DomEvents.fireSimple(this, this.doc, "readystatechange", false, false);
   }

   public void fire(boolean onWindow, String type) {
      if (onWindow) {
         DomEvents.fireSimple(this, this.r.global, type, false, false);
      } else {
         DomEvents.fireSimple(this, this.doc, type, true, false);
      }

      this.engine.runJobs();
   }

   public void click(Node target, int x, int y, int button, int mods) {
      DomForms.userClick(this, target, x, y, button, mods);
   }

   public void mouseMove(Node target, int x, int y, int mods) {
      if (this.moveListeners) {
         Node old = this.hover;
         if (old != target) {
            if (old != null) {
               DomEvents.dispatch(this, old, DomEvents.mouse(this, "mouseout", true, true, x, y, 0, 0, mods, target));
               DomEvents.dispatch(this, old, DomEvents.mouse(this, "mouseleave", false, false, x, y, 0, 0, mods, target));
            }

            this.hover = target;
            if (target != null) {
               DomEvents.dispatch(this, target, DomEvents.mouse(this, "mouseover", true, true, x, y, 0, 0, mods, old));
               DomEvents.dispatch(this, target, DomEvents.mouse(this, "mouseenter", false, false, x, y, 0, 0, mods, old));
            }
         }

         if (target != null) {
            DomEvents.dispatch(this, target, DomEvents.mouse(this, "pointermove", true, true, x, y, 0, 0, mods, null));
            DomEvents.dispatch(this, target, DomEvents.mouse(this, "mousemove", true, true, x, y, 0, 0, mods, null));
         }

         this.engine.runJobs();
      }
   }

   private Node keyTarget() {
      return this.focused != null ? this.focused : DomDocument.bodyOf(this);
   }

   public boolean keyDown(String key, String code, int keyCode, int mods, boolean repeat) {
      Node target = this.keyTarget();
      if (target == null) {
         return false;
      } else {
         DomEvents.DomEvent e = DomEvents.key(this, "keydown", key, code, keyCode, mods, repeat);
         boolean ok = DomEvents.dispatch(this, target, e);
         boolean used = !ok;
         if (ok) {
            if (key.equals("Tab")) {
               DomForms.focusNext(this, (mods & 2) != 0);
               used = this.focused != null;
            } else if (DomForms.isTextControl(this.focused)) {
               used = DomForms.editKey(this, key, mods);
            } else {
               used = DomForms.keyActivate(this, key);
            }
         }

         this.engine.runJobs();
         return used;
      }
   }

   public void keyUp(String key, String code, int keyCode, int mods) {
      Node target = this.keyTarget();
      if (target != null) {
         DomEvents.dispatch(this, target, DomEvents.key(this, "keyup", key, code, keyCode, mods, false));
         this.engine.runJobs();
      }
   }

   public boolean typeText(String text, int mods) {
      Node target = this.keyTarget();
      if (target != null && !text.isEmpty()) {
         DomEvents.DomEvent e = DomEvents.key(this, "keypress", text, "", text.codePointAt(0), mods, false);
         boolean ok = DomEvents.dispatch(this, target, e);
         boolean used = !ok;
         if (ok && DomForms.editable(this.focused)) {
            used = DomForms.typeText(this, text);
         }

         this.engine.runJobs();
         return used;
      } else {
         return false;
      }
   }

   public boolean paste(String text) {
      boolean ok = DomForms.paste(this, text);
      this.engine.runJobs();
      return ok;
   }

   public String selectedText() {
      return this.focused == null ? "" : DomForms.selectedText(this.focused);
   }

   public boolean textFocused() {
      return DomForms.isTextControl(this.focused);
   }

   public void chooseOption(Node select, int index) {
      DomForms.chooseOption(this, select, index);
   }

   public void blurFocus() {
      DomForms.blur(this);
      this.engine.runJobs();
   }

   public void firePopState(Object state) {
      DomEvents.DomEvent e = DomEvents.create(this, "PopStateEvent", "popstate", false, false);
      DomEvents.put(e, "state", state == null ? Js.NULL : state);
      DomEvents.dispatch(this, this.r.global, e);
      this.engine.runJobs();
   }

   public void viewportChanged(boolean scrolled, boolean resized) {
      if (resized) {
         DomEvents.fireSimple(this, this.r.global, "resize", false, false);
      }

      if (scrolled) {
         DomEvents.fireSimple(this, this.doc, "scroll", true, false);
      }

      this.engine.runJobs();
      DomObservers.check(this);
   }

   public void fireHashChange(String oldUrl, String newUrl) {
      DomEvents.DomEvent e = DomEvents.create(this, "HashChangeEvent", "hashchange", false, false);
      DomEvents.put(e, "oldURL", oldUrl);
      DomEvents.put(e, "newURL", newUrl);
      DomEvents.dispatch(this, this.r.global, e);
      this.engine.runJobs();
   }

   public void close() {
      for (Runnable c : new ArrayList<>(this.netCancels)) {
         try {
            c.run();
         } catch (RuntimeException var4) {
         }
      }

      this.netCancels.clear();
      this.engine.close();
   }

   JsObject protoFor(Node n) {
      if (n.isText()) {
         return this.textProto;
      } else {
         String var2 = n.tag;
         switch (var2) {
            case "#document":
               return this.documentProto;
            case "#fragment":
               return this.fragmentProto;
            case "#comment":
               return this.commentProto;
            default:
               JsObject p = this.tagProtos.get(n.tag);
               return p != null ? p : this.htmlElementProto;
         }
      }
   }

   JsObject wrap(Node n) {
      if (n.host instanceof JsObject o) {
         return o;
      } else {
         DomObj d = (DomObj)(n.is("form") ? new DomForms.FormObj(this, this.protoFor(n), n) : new DomObj(this.protoFor(n), n));
         n.host = d;
         return d;
      }
   }

   Object w(Node n) {
      return n == null ? Js.NULL : this.wrap(n);
   }

   static Node nodeOf(Object t) {
      if (t instanceof DomObj d && d.nat instanceof Node n) {
         return n;
      } else {
         throw Js.typeError("Illegal invocation");
      }
   }

   static Node asNode(Object v) {
      return v instanceof DomObj d && d.nat instanceof Node n ? n : null;
   }

   static Node nodeArg(Object[] a, int i, String method) {
      Node n = asNode(Js.arg(a, i));
      if (n == null) {
         throw Js.typeError("Failed to execute '" + method + "' on 'Node': parameter " + (i + 1) + " is not of type 'Node'.");
      } else {
         return n;
      }
   }

   static String str(Object[] a, int i) {
      return Js.toStr(Js.arg(a, i));
   }

   JsException domError(String name, String msg) {
      JsError e = new JsError(this.domExceptionProto);
      e.setHidden("message", msg);
      e.setHidden("name", name);
      e.setHidden("code", Js.num(domCode(name)));
      e.setHidden("stack", name + ": " + msg + "\n    at <anonymous>");
      return new JsException(e);
   }

   static int domCode(String name) {
      switch (name) {
         case "IndexSizeError":
            return 1;
         case "HierarchyRequestError":
            return 3;
         case "WrongDocumentError":
            return 4;
         case "InvalidCharacterError":
            return 5;
         case "NotFoundError":
            return 8;
         case "NotSupportedError":
            return 9;
         case "InvalidStateError":
            return 11;
         case "SyntaxError":
            return 12;
         case "SecurityError":
            return 18;
         case "NetworkError":
            return 19;
         case "AbortError":
            return 20;
         case "TimeoutError":
            return 23;
         case "DataCloneError":
            return 25;
         default:
            return 0;
      }
   }

   void method(JsObject proto, String name, int len, DomHost.NFn f) {
      Lib.method(this.r, proto, name, len, (t, a) -> f.call(nodeOf(t), a));
   }

   void getter(JsObject proto, String name, DomHost.NGet g) {
      Lib.getter(this.r, proto, name, (t, a) -> g.get(nodeOf(t)));
   }

   void accessor(JsObject proto, String name, DomHost.NGet g, DomHost.NSet s) {
      Lib.accessor(this.r, proto, name, (t, a) -> g.get(nodeOf(t)), (t, a) -> {
         s.set(nodeOf(t), Js.arg(a, 0));
         return Js.UNDEFINED;
      });
   }

   void attrStr(JsObject proto, String prop, String attr) {
      this.accessor(proto, prop, n -> {
         String v = n.attr(attr);
         return v == null ? "" : v;
      }, (n, v) -> {
         n.setAttr(attr, Js.toStr(v));
         Node.touch();
      });
   }

   void attrEnum(JsObject proto, String prop, String attr, String dflt, String... valid) {
      this.accessor(proto, prop, n -> {
         String v = n.attr(attr);
         if (v == null) {
            return dflt;
         } else {
            String l = v.trim().toLowerCase(Locale.ROOT);

            for (String s : valid) {
               if (s.equals(l)) {
                  return l;
               }
            }

            return dflt;
         }
      }, (n, v) -> {
         n.setAttr(attr, Js.toStr(v));
         Node.touch();
      });
   }

   void attrBool(JsObject proto, String prop, String attr) {
      this.accessor(proto, prop, n -> n.hasAttr(attr), (n, v) -> {
         if (Js.truthy(v)) {
            n.setAttr(attr, "");
         } else {
            n.removeAttr(attr);
         }

         Node.touch();
      });
   }

   void attrInt(JsObject proto, String prop, String attr, int dflt) {
      this.accessor(proto, prop, n -> {
         String v = n.attr(attr);
         if (v == null) {
            return Js.num(dflt);
         } else {
            try {
               return Js.num((int)Double.parseDouble(v.trim()));
            } catch (NumberFormatException var5) {
               return Js.num(dflt);
            }
         }
      }, (n, v) -> {
         n.setAttr(attr, Js.numToString(Js.toInteger(v)));
         Node.touch();
      });
   }

   void attrUrl(JsObject proto, String prop, String attr) {
      this.accessor(proto, prop, n -> {
         String v = n.attr(attr);
         return v == null ? "" : this.resolveUrl(v);
      }, (n, v) -> {
         n.setAttr(attr, Js.toStr(v));
         Node.touch();
      });
   }

   String resolveUrl(String ref) {
      String t = ref.trim();
      if (t.isEmpty()) {
         return Url.stripFragment(this.env.url());
      } else if (t.startsWith("#")) {
         return Url.stripFragment(this.env.url()) + t;
      } else {
         String abs = Url.resolve(this.env.baseUrl(), t);
         return abs == null ? ref : abs;
      }
   }

   JsObject iface(String name, JsObject parent) {
      JsObject proto = new JsObject(parent == null ? this.r.objectProto : parent);
      NativeFunction c = Lib.ctor(this.r, name, 0, proto, (t, a) -> {
         throw Js.typeError("Illegal constructor");
      }, (a, nt) -> {
         throw Js.typeError("Illegal constructor");
      });
      if (parent != null && parent.get("constructor") instanceof JsObject pc) {
         c.proto = pc;
      }

      Lib.tag(proto, name);
      this.protos.put(name, proto);
      return proto;
   }

   private Object idLookup(String name) {
      Node[] found = new Node[1];
      DomNodes.collect(this.doc, null, n -> {
         if (found[0] == null && n.isElement() && name.equals(n.attr("id"))) {
            found[0] = n;
         }

         return false;
      });
      return found[0] == null ? null : this.wrap(found[0]);
   }

   static void normalize(Node doc) {
      Node html = null;

      for (Node c : doc.children) {
         if (c.is("html")) {
            html = c;
            break;
         }
      }

      if (html == null) {
         html = Node.element("html", null);
         List<Node> kids = new ArrayList<>(doc.children);
         doc.children.clear();

         for (Node k : kids) {
            html.add(k);
         }

         doc.add(html);
      } else {
         Node keep = html;
         List<Node> others = new ArrayList<>();

         for (Node cx : doc.children) {
            if (cx != keep) {
               others.add(cx);
            }
         }

         doc.children.removeIf(cxx -> cxx != keep);

         for (Node o : others) {
            keep.add(o);
         }
      }

      Node head = null;
      Node body = null;

      for (Node cxx : html.children) {
         if (cxx.is("head") && head == null) {
            head = cxx;
         } else if ((cxx.is("body") || cxx.is("frameset")) && body == null) {
            body = cxx;
         }
      }

      if (head != null && body == null) {
         for (Node cxxx : new ArrayList<>(head.children)) {
            if (cxxx.is("body")) {
               head.removeChild(cxxx);
               body = cxxx;
               break;
            }
         }
      }

      List<Node> loose = new ArrayList<>();

      for (Node cxxxx : html.children) {
         if (cxxxx != head && cxxxx != body) {
            loose.add(cxxxx);
         }
      }

      html.children.clear();
      boolean inHead = head == null;
      if (head == null) {
         head = Node.element("head", null);
      }

      if (body == null) {
         body = Node.element("body", null);
      }

      html.add(head);
      html.add(body);

      for (Node cxxxxx : loose) {
         boolean blank = cxxxxx.isText() && cxxxxx.text.isBlank();
         if (!blank) {
            if (inHead && cxxxxx.isElement() && HEAD_TAGS.contains(cxxxxx.tag)) {
               head.add(cxxxxx);
            } else {
               inHead = false;
               body.add(cxxxxx);
            }
         }
      }
   }

   double now() {
      return (System.nanoTime() - this.startNanos) / 1000000.0;
   }

   public interface Env {
      default String url() {
         return "about:blank";
      }

      default String baseUrl() {
         return this.url();
      }

      default String referrer() {
         return "";
      }

      default Css.Sheet sheet() {
         return null;
      }

      default void navigate(String url, boolean replace) {
      }

      default void follow(String url, boolean download) {
         this.navigate(url, false);
      }

      default void reload() {
      }

      default void historyGo(int delta) {
      }

      default int historyLength() {
         return 1;
      }

      default void historyPush(String url, Object state, boolean replace) {
      }

      default Object historyState() {
         return Js.NULL;
      }

      default void submit(DomHost.Submission s) {
      }

      default void alert(String message) {
      }

      default boolean confirm(String message) {
         return true;
      }

      default String prompt(String message, String initial) {
         return initial;
      }

      default String cookie() {
         return "";
      }

      default void setCookie(String cookie) {
      }

      default void titleChanged(String title) {
      }

      default void console(String level, String text) {
      }

      default int[] viewport() {
         return new int[]{1024, 768, 0, 0};
      }

      default void scrollTo(int x, int y) {
      }

      default int[] rect(Node n) {
         return null;
      }

      default Node nodeAt(int x, int y) {
         return null;
      }

      default int[] pageSize() {
         return null;
      }

      default void loadScript(String url, Consumer<String> done) {
         done.accept(null);
      }

      default void post(Runnable task) {
         task.run();
      }

      default void status(String text) {
      }

      default boolean schedule(Runnable task, long delayMs) {
         return false;
      }

      default Runnable fetch(DomHost.NetRequest request, Consumer<DomHost.NetResult> done) {
         DomHost.NetResult r = new DomHost.NetResult();
         r.error = "sin red";
         done.accept(r);
         return () -> {};
      }

      default DomHost.NetResult fetchSync(DomHost.NetRequest request) {
         DomHost.NetResult r = new DomHost.NetResult();
         r.error = "sin red";
         return r;
      }
   }

   @FunctionalInterface
   interface NFn {
      Object call(Node var1, Object[] var2);
   }

   @FunctionalInterface
   interface NGet {
      Object get(Node var1);
   }

   @FunctionalInterface
   interface NSet {
      void set(Node var1, Object var2);
   }

   public static final class NetRequest {
      public String method = "GET";
      public String url = "";
      public final LinkedHashMap<String, String> headers = new LinkedHashMap<>();
      public byte[] body;
   }

   public static final class NetResult {
      public int status;
      public String statusText = "";
      public String url = "";
      public final LinkedHashMap<String, List<String>> headers = new LinkedHashMap<>();
      public byte[] body = new byte[0];
      public String error;
   }

   public static final class Submission {
      public String method = "GET";
      public String action = "";
      public String enctype = "application/x-www-form-urlencoded";
      public String target = "";
      public final List<String[]> fields = new ArrayList<>();

      public String encoded() {
         StringBuilder sb = new StringBuilder();

         for (String[] f : this.fields) {
            if (sb.length() > 0) {
               sb.append('&');
            }

            sb.append(Url.encode(f[0])).append('=').append(Url.encode(f[1]));
         }

         return sb.toString();
      }

      public byte[] multipart(String boundary) {
         StringBuilder sb = new StringBuilder();

         for (String[] f : this.fields) {
            sb.append("--")
               .append(boundary)
               .append("\r\nContent-Disposition: form-data; name=\"")
               .append(f[0].replace("\"", "%22").replace("\r", "").replace("\n", "%0A"))
               .append("\"\r\n\r\n")
               .append(f[1])
               .append("\r\n");
         }

         sb.append("--").append(boundary).append("--\r\n");
         return sb.toString().getBytes(StandardCharsets.UTF_8);
      }
   }
}
