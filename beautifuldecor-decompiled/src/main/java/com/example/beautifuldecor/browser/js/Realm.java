package com.example.beautifuldecor.browser.js;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

public final class Realm {
   static final ThreadLocal<Realm> CUR = new ThreadLocal<>();
   public JsObject objectProto;
   public JsFunction functionProto;
   public JsObject arrayProto;
   public JsObject stringProto;
   public JsObject numberProto;
   public JsObject booleanProto;
   public JsObject symbolProto;
   public JsObject errorProto;
   public JsObject iteratorProto;
   public JsObject arrayIteratorProto;
   public JsObject generatorProto;
   public JsObject asyncIteratorProto;
   public JsObject asyncFunctionProto;
   public JsObject generatorFunctionProto;
   public JsObject asyncGeneratorFunctionProto;
   public JsObject asyncGeneratorProto;
   public JsObject promiseProto;
   public JsObject regexpProto;
   public JsObject dateProto;
   public JsObject mapProto;
   public JsObject setProto;
   public JsObject weakMapProto;
   public JsObject weakSetProto;
   public JsObject global;
   final HashMap<String, JsObject> errorProtos = new HashMap<>();
   final HashMap<String, JsSymbol> symbolRegistry = new HashMap<>();
   JsFunction arrayValues;
   JsFunction evalFn;
   JsFunction promiseCtor;
   Scope globalScope;
   Frame globalFrame;
   public Realm.Console console = (level, text) -> {};
   int depth;
   int maxDepth = 4000;
   private long ticks;
   private long deadlineNanos;
   volatile boolean dead;
   final HashSet<Coroutine> coroutines = new HashSet<>();
   final ArrayList<Object> joinStack = new ArrayList<>();
   private final ArrayDeque<Runnable> jobs = new ArrayDeque<>();
   private final ArrayList<JsPromise> rejections = new ArrayList<>();
   final HashMap<String, JsObject> collectionIterProtos = new HashMap<>();
   String reInput = "";
   String[] reGroups = new String[0];
   int reStart;
   int reEnd;
   private JsObject regexpStringIter;
   public Realm.GlobalFallback globalFallback;

   Realm() {
      Realm prev = CUR.get();
      CUR.set(this);

      try {
         this.setup();
      } finally {
         CUR.set(prev);
      }
   }

   private void setup() {
      this.objectProto = new JsObject(null);
      this.functionProto = new JsFunction(this.objectProto) {
         @Override
         public Object call(Object thiz, Object[] args) {
            return Js.UNDEFINED;
         }
      };
      this.arrayProto = new JsArray(this.objectProto);
      this.stringProto = new JsWrapper(this.objectProto, "");
      this.numberProto = new JsWrapper(this.objectProto, 0.0);
      this.booleanProto = new JsWrapper(this.objectProto, Boolean.FALSE);
      this.symbolProto = new JsObject(this.objectProto);
      this.errorProto = new JsObject(this.objectProto);
      this.iteratorProto = new JsObject(this.objectProto);
      this.arrayIteratorProto = new JsObject(this.iteratorProto);
      this.generatorProto = new JsObject(this.iteratorProto);
      this.asyncFunctionProto = new JsObject(this.functionProto);
      this.generatorFunctionProto = new JsObject(this.functionProto);
      this.asyncGeneratorFunctionProto = new JsObject(this.functionProto);
      this.asyncIteratorProto = new JsObject(this.objectProto);
      this.asyncGeneratorProto = new JsObject(this.asyncIteratorProto);
      this.promiseProto = new JsObject(this.objectProto);
      this.regexpProto = new JsObject(this.objectProto);
      this.dateProto = new JsObject(this.objectProto);
      this.mapProto = new JsObject(this.objectProto);
      this.setProto = new JsObject(this.objectProto);
      this.weakMapProto = new JsObject(this.objectProto);
      this.weakSetProto = new JsObject(this.objectProto);
      this.global = new JsObject(this.objectProto);
      this.globalFrame = new Frame();
      this.globalFrame.thisVal = this.global;
      this.globalScope = new Scope(null, this.globalFrame, this);
      LibObject.install(this);
      LibError.install(this);
      LibIter.install(this);
      LibArray.install(this);
      LibString.install(this);
      LibNumber.install(this);
      LibJson.install(this);
      LibRegExp.install(this);
      LibDate.install(this);
      LibCollections.install(this);
      LibPromise.install(this);
      LibGlobal.install(this);
   }

   JsObject regexpStringIteratorProto() {
      if (this.regexpStringIter == null) {
         this.regexpStringIter = LibIter.makeProto(this, "RegExp String Iterator");
      }

      return this.regexpStringIter;
   }

   static Realm cur() {
      Realm r = CUR.get();
      if (r == null) {
         throw new IllegalStateException("No hay un motor de JavaScript activo en este hilo");
      } else {
         return r;
      }
   }

   JsObject makeError(String type, String msg) {
      JsObject proto = this.errorProtos.getOrDefault(type, this.errorProto);
      JsError e = new JsError(proto);
      e.setHidden("message", msg);
      e.setHidden("stack", type + ": " + msg + "\n    at <anonymous>");
      return e;
   }

   JsException error(String type, String msg) {
      return new JsException(this.makeError(type, msg));
   }

   Object globalGet(String name) {
      Prop p = this.global.findProp(name);
      if (p == null) {
         if (this.globalFallback != null) {
            Object v = this.globalFallback.lookup(name);
            if (v != null) {
               return v;
            }
         }

         throw Js.referenceError(name + " is not defined");
      } else if (p.accessor) {
         return p.getter == null ? Js.UNDEFINED : p.getter.call(this.global, Js.EMPTY);
      } else {
         return p.value;
      }
   }

   Ast.Program parse(String src, boolean strict) {
      try {
         return Parser.parseProgram(src, strict);
      } catch (JsSyntaxError var4) {
         throw this.error("SyntaxError", var4.getMessage());
      }
   }

   Object runProgram(Ast.Program p) {
      for (String v : p.varNames) {
         if (this.global.getOwn(v) == null) {
            this.global.defineOwn(v, new Prop(Js.UNDEFINED, 3));
         }
      }

      for (int i = 0; i < p.lexNames.length; i++) {
         this.globalScope.declareLex(p.lexNames[i], p.lexConst[i]);
      }

      for (Ast.FuncDecl f : p.funcs) {
         this.global.defineOwn(f.fn.name, new Prop(new Closure(this, f.fn, this.globalScope), 3));
      }

      Frame f = this.globalFrame;
      Object saved = f.last;
      f.last = Js.UNDEFINED;

      Object var15;
      try {
         Ast.run(p.body, this.globalScope);
         var15 = f.last;
      } finally {
         f.last = saved;
      }

      return var15;
   }

   Object directEval(Object code, Scope s, boolean strict) {
      if (!(code instanceof String src)) {
         return code;
      } else {
         Ast.Program p = this.parse(src, strict);
         Scope es = new Scope(s, s.frame, this);

         for (String v : p.varNames) {
            es.declareVar(v);
         }

         Ast.hoistBlock(es, p.lexNames, p.lexConst, p.funcs);
         Object saved = s.frame.last;
         s.frame.last = Js.UNDEFINED;

         Object var15;
         try {
            Ast.run(p.body, es);
            var15 = s.frame.last;
         } finally {
            s.frame.last = saved;
         }

         return var15;
      }
   }

   Object indirectEval(Object code) {
      return code instanceof String src ? this.runProgram(this.parse(src, false)) : code;
   }

   void enqueue(Runnable job) {
      this.jobs.add(job);
   }

   void noteRejection(JsPromise p) {
      this.rejections.add(p);
   }

   public void runJobs() {
      Runnable r;
      while ((r = this.jobs.poll()) != null) {
         try {
            r.run();
         } catch (JsException var5) {
            this.console.print("error", "Uncaught " + Js.describeError(var5.value));
         }
      }

      if (!this.rejections.isEmpty()) {
         ArrayList<JsPromise> list = new ArrayList<>(this.rejections);
         this.rejections.clear();

         for (JsPromise p : list) {
            if (!p.handled) {
               this.console.print("error", "Uncaught (in promise) " + Js.describeError(p.value));
            }
         }
      }
   }

   public boolean hasJobs() {
      return !this.jobs.isEmpty();
   }

   void tick() {
      if ((++this.ticks & 1023L) == 0L) {
         this.checkLimits();
      }
   }

   void checkLimits() {
      if (this.dead) {
         throw new JsAbort("motor cerrado");
      } else if (this.deadlineNanos != 0L && System.nanoTime() - this.deadlineNanos > 0L) {
         throw new JsAbort("tiempo agotado");
      }
   }

   public void setDeadline(long millis) {
      this.deadlineNanos = millis <= 0L ? 0L : System.nanoTime() + millis * 1000000L;
      if (millis > 0L && this.deadlineNanos == 0L) {
         this.deadlineNanos = 1L;
      }
   }

   public void setMaxDepth(int d) {
      this.maxDepth = d;
   }

   void close() {
      this.dead = true;
      ArrayList<Coroutine> list;
      synchronized (this.coroutines) {
         list = new ArrayList<>(this.coroutines);
      }

      for (Coroutine c : list) {
         c.kill();
      }
   }

   public interface Console {
      void print(String var1, String var2);
   }

   public interface GlobalFallback {
      Object lookup(String var1);
   }
}
