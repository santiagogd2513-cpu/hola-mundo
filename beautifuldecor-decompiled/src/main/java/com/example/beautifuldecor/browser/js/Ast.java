package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

final class Ast {
   static final int NORMAL = 0;
   static final int BREAK = 1;
   static final int CONTINUE = 2;
   static final int RETURN = 3;
   static final int M_ASSIGN = 0;
   static final int M_VAR = 1;
   static final int M_LET = 2;
   static final int M_CONST = 3;
   static final int M_PARAM = 4;
   static final Object SHORT = new Object();
   static final String[] NO_NAMES = new String[0];
   static final Ast.Expr[] NO_EXPRS = new Ast.Expr[0];
   static final Ast.Stmt[] NO_STMTS = new Ast.Stmt[0];
   static final int OP_ADD = 1;
   static final int OP_SUB = 2;
   static final int OP_MUL = 3;
   static final int OP_DIV = 4;
   static final int OP_MOD = 5;
   static final int OP_EXP = 6;
   static final int OP_EQ = 7;
   static final int OP_NE = 8;
   static final int OP_SEQ = 9;
   static final int OP_SNE = 10;
   static final int OP_LT = 11;
   static final int OP_GT = 12;
   static final int OP_LE = 13;
   static final int OP_GE = 14;
   static final int OP_BAND = 15;
   static final int OP_BOR = 16;
   static final int OP_BXOR = 17;
   static final int OP_SHL = 18;
   static final int OP_SHR = 19;
   static final int OP_USHR = 20;
   static final int OP_IN = 21;
   static final int OP_INSTANCEOF = 22;
   static final int OP_AND = 23;
   static final int OP_OR = 24;
   static final int OP_NULLISH = 25;
   static final int U_NOT = 1;
   static final int U_NEG = 2;
   static final int U_POS = 3;
   static final int U_BNOT = 4;
   static final int U_TYPEOF = 5;
   static final int U_VOID = 6;
   static final int U_DELETE = 7;
   static final int P_INIT = 0;
   static final int P_GET = 1;
   static final int P_SET = 2;
   static final int P_SPREAD = 3;
   static final int P_PROTO = 4;
   static final int P_METHOD = 5;
   static final int C_METHOD = 0;
   static final int C_GETTER = 1;
   static final int C_SETTER = 2;
   static final int C_FIELD = 3;
   static final int C_STATIC_BLOCK = 4;

   private Ast() {
   }

   static String describe(Ast.Expr e) {
      if (e instanceof Ast.Ident id) {
         return id.name;
      } else if (e instanceof Ast.This) {
         return "this";
      } else if (e instanceof Ast.Lit l) {
         if (l.v instanceof String str) {
            return "\"" + str + "\"";
         } else {
            return !(l.v instanceof Double) && !(l.v instanceof Boolean) && l.v != Js.NULL && l.v != Js.UNDEFINED ? "(intermediate value)" : Js.toStr(l.v);
         }
      } else if (e instanceof Ast.OptChain oc) {
         return describe(oc.inner);
      } else if (e instanceof Ast.Member m) {
         String base = describe(m.obj);
         String q = m.optional ? "?." : ".";
         if (m.keyConst != null) {
            return base + q + m.keyConst;
         } else {
            return m.key instanceof Ast.Lit kl && kl.v instanceof String ks ? base + q + ks : base + (m.optional ? "?.[" : "[") + describe(m.key) + "]";
         }
      } else if (e instanceof Ast.Call c) {
         return describe(c.callee) + "(...)";
      } else if (e instanceof Ast.ObjectLit ol && ol.props.length == 0) {
         return "{}";
      } else {
         return e instanceof Ast.Unary u && u.op == 6 ? "(void " + describe(u.e) + ")" : "(intermediate value)";
      }
   }

   static Object[] evalArgs(Scope s, Ast.Expr[] args, boolean spread) {
      if (!spread) {
         if (args.length == 0) {
            return Js.EMPTY;
         } else {
            Object[] out = new Object[args.length];

            for (int i = 0; i < args.length; i++) {
               out[i] = args[i].eval(s);
            }

            return out;
         }
      } else {
         ArrayList<Object> l = new ArrayList<>();

         for (Ast.Expr a : args) {
            if (a instanceof Ast.Spread sp) {
               IterRec it = Js.iterate(sp.e.eval(s), describe(sp.e));

               for (Object v = it.next(); v != IterRec.DONE; v = it.next()) {
                  l.add(v);
               }
            } else {
               l.add(a.eval(s));
            }
         }

         return l.toArray();
      }
   }

   static Object binary(int op, Object a, Object b) {
      switch (op) {
         case 1:
            if (a instanceof Double x && b instanceof Double y) {
               return x + y;
            }

            return Js.add(a, b);
         case 2:
            if (a instanceof Double x && b instanceof Double y) {
               return x - y;
            }

            return Js.toNumber(a) - Js.toNumber(b);
         case 3:
            if (a instanceof Double x && b instanceof Double y) {
               return x * y;
            }

            return Js.toNumber(a) * Js.toNumber(b);
         case 4:
            return Js.toNumber(a) / Js.toNumber(b);
         case 5:
            return Js.toNumber(a) % Js.toNumber(b);
         case 6:
            return pow(Js.toNumber(a), Js.toNumber(b));
         case 7:
            return Js.looseEquals(a, b);
         case 8:
            return !Js.looseEquals(a, b);
         case 9:
            return Js.strictEquals(a, b);
         case 10:
            return !Js.strictEquals(a, b);
         case 11:
            return Js.lt(a, b);
         case 12:
            return Js.gt(a, b);
         case 13:
            return Js.le(a, b);
         case 14:
            return Js.ge(a, b);
         case 15:
            return (double)(Js.toInt32(a) & Js.toInt32(b));
         case 16:
            return (double)(Js.toInt32(a) | Js.toInt32(b));
         case 17:
            return (double)(Js.toInt32(a) ^ Js.toInt32(b));
         case 18:
            return (double)(Js.toInt32(a) << (Js.toInt32(b) & 31));
         case 19:
            return (double)(Js.toInt32(a) >> (Js.toInt32(b) & 31));
         case 20:
            return (double)((Js.toInt32(a) & 4294967295L) >>> (Js.toInt32(b) & 31));
         case 21:
            return Js.hasProperty(b, a);
         case 22:
            return Js.instanceOf(a, b);
         default:
            throw new IllegalStateException("operador " + op);
      }
   }

   static double pow(double a, double b) {
      if (b != b) {
         return 0.0 / 0.0;
      } else {
         return (a == 1.0 || a == -1.0) && Double.isInfinite(b) ? 0.0 / 0.0 : V8Math.pow(a, b);
      }
   }

   static Object awaitValue(Scope s, Object v) {
      Coroutine co = s.frame.co;
      if (co == null) {
         throw Js.syntaxError("await is only valid in async functions");
      } else {
         return co.yield(s.frame.asyncGen ? new AwaitMarker(v) : v);
      }
   }

   static int run(Ast.Stmt[] body, Scope s) {
      for (Ast.Stmt st : body) {
         int c = st.exec(s);
         if (c != 0) {
            return c;
         }
      }

      return 0;
   }

   static void hoistBlock(Scope sc, String[] lexNames, boolean[] lexConst, Ast.FuncDecl[] funcs) {
      for (int i = 0; i < lexNames.length; i++) {
         sc.declareLex(lexNames[i], lexConst[i]);
      }

      for (Ast.FuncDecl f : funcs) {
         sc.declare(f.fn.name, new Closure(sc.realm, f.fn, sc));
      }
   }

   static final class ArrayLit extends Ast.Expr {
      final Ast.Expr[] elems;
      final boolean spread;

      ArrayLit(Ast.Expr[] elems, boolean spread) {
         this.elems = elems;
         this.spread = spread;
      }

      @Override
      Object eval(Scope s) {
         ArrayList<Object> l = new ArrayList<>(this.elems.length);

         for (Ast.Expr e : this.elems) {
            if (e == null) {
               l.add(null);
            } else if (e instanceof Ast.Spread sp) {
               IterRec it = Js.iterate(sp.e.eval(s), Ast.describe(sp.e));

               for (Object v = it.next(); v != IterRec.DONE; v = it.next()) {
                  l.add(v);
               }
            } else {
               l.add(e.eval(s));
            }
         }

         return new JsArray(s.realm.arrayProto, l);
      }
   }

   static final class ArrayPattern implements Ast.Target {
      final Ast.Target[] elems;
      final Ast.Expr[] defaults;
      final Ast.Target rest;

      ArrayPattern(Ast.Target[] elems, Ast.Expr[] defaults, Ast.Target rest) {
         this.elems = elems;
         this.defaults = defaults;
         this.rest = rest;
      }

      @Override
      public void assign(Scope s, Object v, int mode) {
         IterRec it = Js.iterate(v, Js.display(v));
         boolean done = false;

         try {
            for (int i = 0; i < this.elems.length; i++) {
               Object x = Js.UNDEFINED;
               if (!done) {
                  Object n = it.next();
                  if (n == IterRec.DONE) {
                     done = true;
                  } else {
                     x = n;
                  }
               }

               if (this.elems[i] != null) {
                  if (x == Js.UNDEFINED && this.defaults[i] != null) {
                     x = this.defaults[i].eval(s);
                  }

                  this.elems[i].assign(s, x, mode);
               }
            }

            if (this.rest != null) {
               ArrayList<Object> l = new ArrayList<>();

               while (!done) {
                  Object n = it.next();
                  if (n == IterRec.DONE) {
                     done = true;
                  } else {
                     l.add(n);
                  }
               }

               this.rest.assign(s, new JsArray(s.realm.arrayProto, l), mode);
            }
         } catch (Error | RuntimeException var10) {
            if (!done) {
               try {
                  it.close();
               } catch (RuntimeException var9) {
               }
            }

            throw var10;
         }

         if (!done) {
            it.close();
         }
      }

      @Override
      public void names(List<String> out) {
         for (Ast.Target t : this.elems) {
            if (t != null) {
               t.names(out);
            }
         }

         if (this.rest != null) {
            this.rest.names(out);
         }
      }
   }

   static final class Assign extends Ast.Expr {
      final int op;
      final Ast.Target target;
      final Ast.Expr value;

      Assign(int op, Ast.Target target, Ast.Expr value) {
         this.op = op;
         this.target = target;
         this.value = value;
      }

      @Override
      Object eval(Scope s) {
         Ast.Target t = this.target;
         if (this.op == 0) {
            if (t instanceof Ast.Ident id) {
               Object v = this.value.eval(s);
               id.set(s, v);
               return v;
            } else if (t instanceof Ast.Member m) {
               Object o = m.obj.eval(s);
               Object k = m.keyConst != null ? m.keyConst : m.key.eval(s);
               Object v = this.value.eval(s);
               Js.setMember(s.realm, o, k, v, m.strict);
               return v;
            } else {
               Object v = this.value.eval(s);
               t.assign(s, v, 0);
               return v;
            }
         } else if (t instanceof Ast.Ident id) {
            Object old = id.eval(s);
            if (this.op >= 23) {
               if (!this.shouldAssign(old)) {
                  return old;
               } else {
                  Object v = this.value.eval(s);
                  id.set(s, v);
                  return v;
               }
            } else {
               Object v = Ast.binary(this.op, old, this.value.eval(s));
               id.set(s, v);
               return v;
            }
         } else if (t instanceof Ast.Member m) {
            Object o = m.obj.eval(s);
            Object k = m.keyConst != null ? m.keyConst : m.key.eval(s);
            Object old = Js.getMember(s.realm, o, k);
            Object v;
            if (this.op >= 23) {
               if (!this.shouldAssign(old)) {
                  return old;
               }

               v = this.value.eval(s);
            } else {
               v = Ast.binary(this.op, old, this.value.eval(s));
            }

            Js.setMember(s.realm, o, k, v, m.strict);
            return v;
         } else {
            Ast.SuperMember sm = (Ast.SuperMember)t;
            Object old = sm.eval(s);
            Object v;
            if (this.op >= 23) {
               if (!this.shouldAssign(old)) {
                  return old;
               }

               v = this.value.eval(s);
            } else {
               v = Ast.binary(this.op, old, this.value.eval(s));
            }

            sm.assign(s, v, 0);
            return v;
         }
      }

      private boolean shouldAssign(Object old) {
         switch (this.op) {
            case 23:
               return Js.truthy(old);
            case 24:
               return !Js.truthy(old);
            default:
               return old == Js.UNDEFINED || old == Js.NULL;
         }
      }
   }

   static final class AsyncIter {
      private final Scope scope;
      private Object iterObj;
      private Object nextFn;
      private IterRec sync;

      AsyncIter(Scope scope, Object iterable) {
         this.scope = scope;
         if (Js.getMember(scope.realm, iterable, JsSymbol.ASYNC_ITERATOR) instanceof JsFunction mf) {
            this.iterObj = mf.call(iterable, Js.EMPTY);
            this.nextFn = Js.getMember(scope.realm, this.iterObj, "next");
         } else {
            this.sync = Js.iterate(iterable);
         }
      }

      Object next() {
         if (this.sync != null) {
            Object v = this.sync.next();
            if (v == IterRec.DONE) {
               Ast.awaitValue(this.scope, Js.UNDEFINED);
               Ast.awaitValue(this.scope, Js.UNDEFINED);
               return v;
            } else {
               Object got = Ast.awaitValue(this.scope, v);
               Ast.awaitValue(this.scope, Js.UNDEFINED);
               return got;
            }
         } else {
            Object res = Ast.awaitValue(this.scope, Js.call(this.nextFn, this.iterObj));
            if (res instanceof JsObject ro) {
               return Js.truthy(ro.get("done")) ? IterRec.DONE : ro.get("value");
            } else {
               throw Js.typeError("Iterator result " + Js.display(res) + " is not an object");
            }
         }
      }

      void close() {
         if (this.sync != null) {
            this.sync.close();
         } else {
            if (Js.getMember(this.scope.realm, this.iterObj, "return") instanceof JsFunction rf) {
               Ast.awaitValue(this.scope, rf.call(this.iterObj, Js.EMPTY));
            }
         }
      }
   }

   static final class Await extends Ast.Expr {
      final Ast.Expr arg;

      Await(Ast.Expr arg) {
         this.arg = arg;
      }

      @Override
      Object eval(Scope s) {
         return Ast.awaitValue(s, this.arg.eval(s));
      }
   }

   static final class Binary extends Ast.Expr {
      final int op;
      final Ast.Expr left;
      final Ast.Expr right;

      Binary(int op, Ast.Expr left, Ast.Expr right) {
         this.op = op;
         this.left = left;
         this.right = right;
      }

      @Override
      Object eval(Scope s) {
         Object a = this.left.eval(s);
         Object b = this.right.eval(s);
         return Ast.binary(this.op, a, b);
      }
   }

   static final class Block extends Ast.Stmt {
      final Ast.Stmt[] body;
      final String[] lexNames;
      final boolean[] lexConst;
      final Ast.FuncDecl[] funcs;

      Block(Ast.Stmt[] body, String[] lexNames, boolean[] lexConst, Ast.FuncDecl[] funcs) {
         this.body = body;
         this.lexNames = lexNames;
         this.lexConst = lexConst;
         this.funcs = funcs;
      }

      @Override
      int exec(Scope s) {
         if (this.lexNames.length == 0 && this.funcs.length == 0) {
            return Ast.run(this.body, s);
         } else {
            Scope bs = new Scope(s, s.frame, s.realm);
            Ast.hoistBlock(bs, this.lexNames, this.lexConst, this.funcs);
            return Ast.run(this.body, bs);
         }
      }
   }

   static final class Break extends Ast.Stmt {
      final String label;

      Break(String label) {
         this.label = label;
      }

      @Override
      int exec(Scope s) {
         s.frame.label = this.label;
         return 1;
      }
   }

   static final class Call extends Ast.Expr {
      final Ast.Expr callee;
      final Ast.Expr[] args;
      final boolean spread;
      final boolean optional;
      final String text;
      boolean strict;
      final boolean maybeEval;

      Call(Ast.Expr callee, Ast.Expr[] args, boolean spread, boolean optional, String text) {
         this.callee = callee;
         this.args = args;
         this.spread = spread;
         this.optional = optional;
         this.text = text;
         this.maybeEval = callee instanceof Ast.Ident id && id.name.equals("eval");
      }

      @Override
      Object eval(Scope s) {
         Object thiz = Js.UNDEFINED;
         Ast.Expr c = this.callee;
         Object f;
         if (c instanceof Ast.Member m) {
            Object o = m.obj.eval(s);
            if (o == Ast.SHORT) {
               return Ast.SHORT;
            }

            if (m.optional && (o == Js.UNDEFINED || o == Js.NULL)) {
               return Ast.SHORT;
            }

            if (m.keyConst == null) {
               f = Js.getMember(s.realm, o, m.key.eval(s));
            } else {
               f = o instanceof JsObject jo && !(m.keyConst instanceof PrivateName) ? jo.get(m.keyConst, jo) : Js.getMember(s.realm, o, m.keyConst);
            }

            thiz = o;
         } else if (c instanceof Ast.SuperMember sm) {
            f = sm.eval(s);
            thiz = s.frame.thisFrame.thisVal;
         } else {
            f = c.eval(s);
            if (f == Ast.SHORT) {
               return Ast.SHORT;
            }
         }

         if (!this.optional || f != Js.UNDEFINED && f != Js.NULL) {
            Object[] a = Ast.evalArgs(s, this.args, this.spread);
            if (!(f instanceof JsFunction fn)) {
               throw Js.typeError(this.text + " is not a function");
            } else {
               return this.maybeEval && fn == s.realm.evalFn ? s.realm.directEval(a.length > 0 ? a[0] : Js.UNDEFINED, s, this.strict) : fn.call(thiz, a);
            }
         } else {
            return Ast.SHORT;
         }
      }
   }

   static final class ClassDecl extends Ast.Stmt {
      final Ast.ClassExpr cls;
      final String name;

      ClassDecl(Ast.ClassExpr cls, String name) {
         this.cls = cls;
         this.name = name;
      }

      @Override
      int exec(Scope s) {
         Object c = this.cls.eval(s);
         Scope.Binding b = s.vars == null ? null : s.vars.get(this.name);
         if (b == null) {
            b = s.declare(this.name, c);
         }

         b.value = c;
         b.init = true;
         return 0;
      }
   }

   static final class ClassExpr extends Ast.Expr {
      final Ast.ClassNode node;

      ClassExpr(Ast.ClassNode node) {
         this.node = node;
      }

      @Override
      Object eval(Scope s) {
         Realm r = s.realm;
         Ast.ClassNode n = this.node;
         Scope cs = new Scope(s, s.frame, r);
         if (n.name != null) {
            cs.declareLex(n.name, true);
         }

         JsObject protoParent = r.objectProto;
         JsObject ctorParent = r.functionProto;
         if (n.superClass != null) {
            Object sc = n.superClass.eval(cs);
            if (sc == Js.NULL) {
               protoParent = null;
            } else {
               if (!(sc instanceof JsFunction sf) || !sf.isConstructor()) {
                  throw Js.typeError("Class extends value " + Js.display(sc) + " is not a constructor or null");
               }

               Object pp = sf.get("prototype");
               if (pp == Js.NULL) {
                  protoParent = null;
               } else {
                  if (!(pp instanceof JsObject ppo)) {
                     throw Js.typeError("Class extends value does not have valid prototype property " + Js.display(pp));
                  }

                  protoParent = ppo;
               }

               ctorParent = sf;
            }
         }

         JsObject proto = new JsObject(protoParent);
         Closure ctor = new Closure(r, n.ctor, cs);
         ctor.proto = ctorParent;
         ctor.home = proto;
         ctor.fname = n.name != null ? n.name : (n.inferred != null ? n.inferred : "");
         ctor.classSource = n.source == null ? null : n.source.substring(n.start, n.end);
         ctor.setConst("prototype", proto);
         ctor.protoDone = true;
         proto.setHidden("constructor", ctor);
         ArrayList<Object[]> statics = new ArrayList<>();

         for (Ast.ClassMember m : n.members) {
            Object key = m.keyConst != null ? m.keyConst : (m.keyExpr != null ? Js.toKey(m.keyExpr.eval(cs)) : null);
            JsObject target = (JsObject)(m.isStatic ? ctor : proto);
            switch (m.kind) {
               case 0: {
                  Closure c = new Closure(r, m.fn, cs);
                  c.home = target;
                  c.fname = Closure.keyName(key);
                  target.setHidden(key, c);
                  break;
               }
               case 1:
               case 2: {
                  Closure c = new Closure(r, m.fn, cs);
                  c.home = target;
                  c.fname = Closure.keyName(key);
                  Closure.mergeAccessor(target, key, m.kind == 1 ? c : null, m.kind == 2 ? c : null, 4);
                  break;
               }
               case 3:
                  if (m.isStatic) {
                     statics.add(new Object[]{key, m.value});
                  } else {
                     ctor.addField(key, m.value, cs, proto);
                  }
                  break;
               default: {
                  Closure c = new Closure(r, m.fn, cs);
                  c.home = ctor;
                  statics.add(new Object[]{null, c});
               }
            }
         }

         if (n.name != null) {
            Scope.Binding b = cs.vars.get(n.name);
            b.value = ctor;
            b.init = true;
         }

         for (Object[] st : statics) {
            if (st[0] == null && st[1] instanceof Closure blk) {
               blk.call(ctor, Js.EMPTY);
            } else {
               Frame ff = new Frame();
               ff.thisVal = ctor;
               ff.home = ctor;
               Scope fs = new Scope(cs, ff, r);
               Object v = st[1] == null ? Js.UNDEFINED : ((Ast.Expr)st[1]).eval(fs);
               ctor.defineOwn(st[0], new Prop(v, 7));
            }
         }

         return ctor;
      }
   }

   static final class ClassMember {
      int kind;
      boolean isStatic;
      Object keyConst;
      Ast.Expr keyExpr;
      Ast.FuncNode fn;
      Ast.Expr value;
   }

   static final class ClassNode {
      String name;
      String inferred;
      Ast.Expr superClass;
      Ast.FuncNode ctor;
      Ast.ClassMember[] members = new Ast.ClassMember[0];
      String source;
      int start;
      int end;
   }

   static final class Cond extends Ast.Expr {
      final Ast.Expr test;
      final Ast.Expr yes;
      final Ast.Expr no;

      Cond(Ast.Expr test, Ast.Expr yes, Ast.Expr no) {
         this.test = test;
         this.yes = yes;
         this.no = no;
      }

      @Override
      Object eval(Scope s) {
         return Js.truthy(this.test.eval(s)) ? this.yes.eval(s) : this.no.eval(s);
      }
   }

   static final class Continue extends Ast.Stmt {
      final String label;

      Continue(String label) {
         this.label = label;
      }

      @Override
      int exec(Scope s) {
         s.frame.label = this.label;
         return 2;
      }
   }

   static final class DoWhile extends Ast.Loop {
      final Ast.Expr test;
      final Ast.Stmt body;

      DoWhile(Ast.Expr test, Ast.Stmt body) {
         this.test = test;
         this.body = body;
      }

      @Override
      int exec(Scope s) {
         Frame f = s.frame;
         Realm r = s.realm;

         do {
            int c = this.after(this.body.exec(s), f);
            if (c >= 0) {
               return c;
            }

            r.tick();
         } while (Js.truthy(this.test.eval(s)));

         return 0;
      }
   }

   static final class Empty extends Ast.Stmt {
      @Override
      int exec(Scope s) {
         return 0;
      }
   }

   abstract static class Expr {
      int line;

      abstract Object eval(Scope var1);
   }

   static final class ExprStmt extends Ast.Stmt {
      final Ast.Expr e;

      ExprStmt(Ast.Expr e) {
         this.e = e;
      }

      @Override
      int exec(Scope s) {
         s.frame.last = this.e.eval(s);
         return 0;
      }
   }

   static final class For extends Ast.Loop {
      Ast.Stmt init;
      Ast.Expr test;
      Ast.Expr update;
      Ast.Stmt body;
      String[] letNames = Ast.NO_NAMES;
      boolean letConst;
      boolean perIteration;

      @Override
      int exec(Scope s) {
         Frame f = s.frame;
         Realm r = s.realm;
         Scope ls = s;
         if (this.letNames.length > 0) {
            ls = new Scope(s, f, r);

            for (String n : this.letNames) {
               ls.declareLex(n, this.letConst);
            }
         }

         if (this.init != null) {
            this.init.exec(ls);
         }

         if (this.perIteration) {
            ls = this.copyScope(ls, s);
         }

         while (this.test == null || Js.truthy(this.test.eval(ls))) {
            int c = this.after(this.body.exec(ls), f);
            if (c >= 0) {
               return c;
            }

            r.tick();
            if (this.perIteration) {
               ls = this.copyScope(ls, s);
            }

            if (this.update != null) {
               this.update.eval(ls);
            }
         }

         return 0;
      }

      private Scope copyScope(Scope from, Scope parent) {
         Scope n = new Scope(parent, from.frame, from.realm);

         for (String name : this.letNames) {
            Scope.Binding b = from.vars.get(name);
            Scope.Binding c = n.declare(name, b.value);
            c.mutable = b.mutable;
            c.init = b.init;
         }

         return n;
      }
   }

   abstract static class ForEach extends Ast.Loop {
      int kind;
      Ast.Target target;
      String[] names = Ast.NO_NAMES;
      Ast.Expr obj;
      Ast.Stmt body;
      boolean closures;

      final Scope newIterScope(Scope s) {
         Scope is = new Scope(s, s.frame, s.realm);

         for (String n : this.names) {
            is.declareLex(n, this.kind == 3);
         }

         return is;
      }

      final void bind(Scope is, Object v) {
         this.target.assign(is, v, this.kind == 0 ? 0 : this.kind);
      }
   }

   static final class ForIn extends Ast.ForEach {
      @Override
      int exec(Scope s) {
         Object o = this.obj.eval(s);
         if (o != Js.UNDEFINED && o != Js.NULL) {
            JsObject jo = Js.toObject(s.realm, o);
            List<String> keys = Js.forInKeys(jo);
            Frame f = s.frame;
            Realm r = s.realm;
            boolean lex = this.kind == 2 || this.kind == 3;
            Scope shared = lex && !this.closures ? this.newIterScope(s) : null;

            for (String k : keys) {
               if (jo.hasProperty(k)) {
                  Scope is = s;
                  if (lex) {
                     is = shared != null ? shared : this.newIterScope(s);
                  }

                  this.bind(is, k);
                  int c = this.after(this.body.exec(is), f);
                  if (c >= 0) {
                     return c;
                  }

                  r.tick();
               }
            }

            return 0;
         } else {
            return 0;
         }
      }
   }

   static final class ForOf extends Ast.ForEach {
      boolean isAwait;

      private int execAwait(Scope s) {
         Ast.AsyncIter it = new Ast.AsyncIter(s, this.obj.eval(s));
         Frame f = s.frame;
         Realm r = s.realm;
         boolean lex = this.kind == 2 || this.kind == 3;
         Scope shared = lex && !this.closures ? this.newIterScope(s) : null;

         while (true) {
            Object v = it.next();
            if (v == IterRec.DONE) {
               return 0;
            }

            int c;
            try {
               Scope is = s;
               if (lex) {
                  is = shared != null ? shared : this.newIterScope(s);
               }

               this.bind(is, v);
               c = this.after(this.body.exec(is), f);
            } catch (Error | RuntimeException var12) {
               try {
                  it.close();
               } catch (RuntimeException var11) {
               }

               throw var12;
            }

            if (c >= 0) {
               it.close();
               return c;
            }

            r.tick();
         }
      }

      @Override
      int exec(Scope s) {
         if (this.isAwait) {
            return this.execAwait(s);
         } else {
            IterRec it = Js.iterate(this.obj.eval(s), Ast.describe(this.obj));
            Frame f = s.frame;
            Realm r = s.realm;
            boolean lex = this.kind == 2 || this.kind == 3;
            Scope shared = lex && !this.closures ? this.newIterScope(s) : null;

            while (true) {
               Object v = it.next();
               if (v == IterRec.DONE) {
                  return 0;
               }

               int c;
               try {
                  Scope is = s;
                  if (lex) {
                     is = shared != null ? shared : this.newIterScope(s);
                  }

                  this.bind(is, v);
                  c = this.after(this.body.exec(is), f);
               } catch (Error | RuntimeException var12) {
                  try {
                     it.close();
                  } catch (RuntimeException var11) {
                  }

                  throw var12;
               }

               if (c >= 0) {
                  it.close();
                  return c;
               }

               r.tick();
            }
         }
      }
   }

   static final class FuncDecl extends Ast.Stmt {
      final Ast.FuncNode fn;
      boolean annexB;

      FuncDecl(Ast.FuncNode fn) {
         this.fn = fn;
      }

      @Override
      int exec(Scope s) {
         if (this.annexB) {
            Scope inner = s.findScope(this.fn.name);
            if (inner != null) {
               Object v = inner.vars.get(this.fn.name).value;
               Scope outer = inner.parent == null ? null : inner.parent.findScope(this.fn.name);
               if (outer != null) {
                  outer.vars.get(this.fn.name).value = v;
               } else {
                  s.realm.global.put(this.fn.name, v);
               }
            }
         }

         return 0;
      }
   }

   static final class FuncExpr extends Ast.Expr {
      final Ast.FuncNode fn;
      final boolean selfBind;

      FuncExpr(Ast.FuncNode fn, boolean selfBind) {
         this.fn = fn;
         this.selfBind = selfBind;
      }

      @Override
      Object eval(Scope s) {
         if (this.selfBind) {
            Scope inner = new Scope(s, s.frame, s.realm);
            Closure c = new Closure(s.realm, this.fn, inner);
            inner.declare(this.fn.name, c);
            return c;
         } else {
            return new Closure(s.realm, this.fn, s);
         }
      }
   }

   static final class FuncNode {
      String name = "";
      boolean named;
      Ast.Target[] params = new Ast.Target[0];
      Ast.Expr[] defaults = Ast.NO_EXPRS;
      String[] simpleParams;
      int restIndex = -1;
      int length;
      Ast.Stmt[] body = Ast.NO_STMTS;
      Ast.Expr exprBody;
      String[] varNames = Ast.NO_NAMES;
      Ast.FuncDecl[] funcs = new Ast.FuncDecl[0];
      String[] lexNames = Ast.NO_NAMES;
      boolean[] lexConst = new boolean[0];
      boolean isArrow;
      boolean isAsync;
      boolean isGen;
      boolean isMethod;
      boolean isClassCtor;
      boolean isDerived;
      boolean strict;
      boolean usesArgs;
      boolean hasAwait;
      String source;
      int start;
      int end;
   }

   static final class Ident extends Ast.Expr implements Ast.Target {
      final String name;
      boolean strict;

      Ident(String name) {
         this.name = name;
      }

      @Override
      Object eval(Scope s) {
         Scope.Binding b = s.find(this.name);
         if (b != null) {
            if (!b.init) {
               throw Js.referenceError("Cannot access '" + this.name + "' before initialization");
            } else {
               return b.value;
            }
         } else {
            return s.realm.globalGet(this.name);
         }
      }

      Object evalTypeof(Scope s) {
         Scope.Binding b = s.find(this.name);
         if (b != null) {
            if (!b.init) {
               throw Js.referenceError("Cannot access '" + this.name + "' before initialization");
            } else {
               return b.value;
            }
         } else {
            Prop p = s.realm.global.findProp(this.name);
            if (p == null) {
               return Js.UNDEFINED;
            } else {
               return p.accessor ? (p.getter == null ? Js.UNDEFINED : p.getter.call(s.realm.global, Js.EMPTY)) : p.value;
            }
         }
      }

      @Override
      public void assign(Scope s, Object v, int mode) {
         switch (mode) {
            case 2:
            case 3:
               Scope.Binding b = s.vars == null ? null : s.vars.get(this.name);
               if (b == null) {
                  b = s.declare(this.name, v);
                  b.mutable = mode == 2;
               } else {
                  b.value = v;
                  b.init = true;
               }

               return;
            case 4:
               s.declare(this.name, v);
               return;
            default:
               this.set(s, v);
         }
      }

      void set(Scope s, Object v) {
         Scope.Binding b = s.find(this.name);
         if (b != null) {
            if (!b.init) {
               throw Js.referenceError("Cannot access '" + this.name + "' before initialization");
            } else if (!b.mutable) {
               throw Js.typeError("Assignment to constant variable.");
            } else {
               b.value = v;
            }
         } else {
            Realm r = s.realm;
            if (this.strict && !r.global.hasProperty(this.name)) {
               throw Js.referenceError(this.name + " is not defined");
            } else if (!r.global.set(this.name, v, r.global) && this.strict) {
               throw Js.typeError("Cannot assign to read only property '" + this.name + "' of object '#<Window>'");
            }
         }
      }

      @Override
      public void names(List<String> out) {
         out.add(this.name);
      }
   }

   static final class If extends Ast.Stmt {
      final Ast.Expr test;
      final Ast.Stmt yes;
      final Ast.Stmt no;

      If(Ast.Expr test, Ast.Stmt yes, Ast.Stmt no) {
         this.test = test;
         this.yes = yes;
         this.no = no;
      }

      @Override
      int exec(Scope s) {
         if (Js.truthy(this.test.eval(s))) {
            return this.yes.exec(s);
         } else {
            return this.no == null ? 0 : this.no.exec(s);
         }
      }
   }

   static final class Labeled extends Ast.Stmt {
      final String label;
      final Ast.Stmt body;

      Labeled(String label, Ast.Stmt body) {
         this.label = label;
         this.body = body;
      }

      @Override
      int exec(Scope s) {
         int c = this.body.exec(s);
         if (c == 1 && this.label.equals(s.frame.label)) {
            s.frame.label = null;
            return 0;
         } else {
            return c;
         }
      }
   }

   static final class Lit extends Ast.Expr {
      final Object v;

      Lit(Object v) {
         this.v = v;
      }

      @Override
      Object eval(Scope s) {
         return this.v;
      }
   }

   static final class Logical extends Ast.Expr {
      final int op;
      final Ast.Expr left;
      final Ast.Expr right;

      Logical(int op, Ast.Expr left, Ast.Expr right) {
         this.op = op;
         this.left = left;
         this.right = right;
      }

      @Override
      Object eval(Scope s) {
         Object a = this.left.eval(s);
         switch (this.op) {
            case 23:
               return Js.truthy(a) ? this.right.eval(s) : a;
            case 24:
               return Js.truthy(a) ? a : this.right.eval(s);
            default:
               return a != Js.UNDEFINED && a != Js.NULL ? a : this.right.eval(s);
         }
      }
   }

   abstract static class Loop extends Ast.Stmt {
      String[] labels = Ast.NO_NAMES;

      private boolean hasLabel(String l) {
         for (String x : this.labels) {
            if (x.equals(l)) {
               return true;
            }
         }

         return false;
      }

      final int after(int c, Frame f) {
         if (c == 0) {
            return -1;
         } else if (c == 1) {
            if (f.label == null) {
               return 0;
            } else if (this.hasLabel(f.label)) {
               f.label = null;
               return 0;
            } else {
               return 1;
            }
         } else if (c == 2) {
            if (f.label == null) {
               return -1;
            } else if (this.hasLabel(f.label)) {
               f.label = null;
               return -1;
            } else {
               return 2;
            }
         } else {
            return c;
         }
      }
   }

   static final class Member extends Ast.Expr implements Ast.Target {
      final Ast.Expr obj;
      final Object keyConst;
      final Ast.Expr key;
      final boolean optional;
      boolean strict;

      Member(Ast.Expr obj, Object keyConst, Ast.Expr key, boolean optional) {
         this.obj = obj;
         this.keyConst = keyConst;
         this.key = key;
         this.optional = optional;
      }

      @Override
      Object eval(Scope s) {
         Object o = this.obj.eval(s);
         if (o == Ast.SHORT) {
            return Ast.SHORT;
         } else if (!this.optional || o != Js.UNDEFINED && o != Js.NULL) {
            if (this.keyConst != null) {
               return o instanceof JsObject jo && !(this.keyConst instanceof PrivateName) ? jo.get(this.keyConst, jo) : Js.getMember(s.realm, o, this.keyConst);
            } else {
               Object k = this.key.eval(s);
               return Js.getMember(s.realm, o, k);
            }
         } else {
            return Ast.SHORT;
         }
      }

      @Override
      public void assign(Scope s, Object v, int mode) {
         Object o = this.obj.eval(s);
         Js.setMember(s.realm, o, this.keyConst != null ? this.keyConst : this.key.eval(s), v, this.strict);
      }

      @Override
      public void names(List<String> out) {
      }
   }

   static final class New extends Ast.Expr {
      final Ast.Expr callee;
      final Ast.Expr[] args;
      final boolean spread;
      final String text;

      New(Ast.Expr callee, Ast.Expr[] args, boolean spread, String text) {
         this.callee = callee;
         this.args = args;
         this.spread = spread;
         this.text = text;
      }

      @Override
      Object eval(Scope s) {
         Object f = this.callee.eval(s);
         Object[] a = Ast.evalArgs(s, this.args, this.spread);
         if (f instanceof JsFunction fn && fn.isConstructor()) {
            return fn.construct(a, fn);
         } else {
            throw Js.typeError(this.text + " is not a constructor");
         }
      }
   }

   static final class NewTarget extends Ast.Expr {
      @Override
      Object eval(Scope s) {
         return s.frame.thisFrame.newTarget;
      }
   }

   static final class ObjectLit extends Ast.Expr {
      final Ast.PropDef[] props;

      ObjectLit(Ast.PropDef[] props) {
         this.props = props;
      }

      @Override
      Object eval(Scope s) {
         Realm r = s.realm;
         JsObject o = new JsObject(r.objectProto);

         for (Ast.PropDef p : this.props) {
            if (p.kind == 3) {
               Js.copyDataProps(r, o, p.value.eval(s), null);
            } else if (p.kind == 4) {
               Object v = p.value.eval(s);
               if (v instanceof JsObject po) {
                  o.proto = po;
               } else if (v == Js.NULL) {
                  o.proto = null;
               }
            } else {
               Object key = p.keyConst != null ? p.keyConst : Js.toKey(p.keyExpr.eval(s));
               switch (p.kind) {
                  case 0:
                     o.defineOwn(key, new Prop(p.value.eval(s), 7));
                     break;
                  case 5: {
                     Closure c = new Closure(r, p.fn, s);
                     c.home = o;
                     if (p.keyConst == null) {
                        c.fname = Closure.keyName(key);
                     }

                     o.defineOwn(key, new Prop(c, 7));
                     break;
                  }
                  default: {
                     Closure c = new Closure(r, p.fn, s);
                     c.home = o;
                     c.fname = Closure.keyName(key);
                     Closure.mergeAccessor(o, key, p.kind == 1 ? c : null, p.kind == 2 ? c : null, 6);
                  }
               }
            }
         }

         return o;
      }
   }

   static final class ObjectPattern implements Ast.Target {
      final Ast.PatProp[] props;
      final Ast.Target rest;

      ObjectPattern(Ast.PatProp[] props, Ast.Target rest) {
         this.props = props;
         this.rest = rest;
      }

      @Override
      public void assign(Scope s, Object v, int mode) {
         if (v != Js.UNDEFINED && v != Js.NULL) {
            HashSet<Object> used = this.rest != null ? new HashSet<>() : null;

            for (Ast.PatProp p : this.props) {
               Object key = p.keyConst != null ? p.keyConst : Js.toKey(p.keyExpr.eval(s));
               if (used != null) {
                  used.add(key);
               }

               Object x = Js.getMember(s.realm, v, key);
               if (x == Js.UNDEFINED && p.dflt != null) {
                  x = p.dflt.eval(s);
               }

               p.target.assign(s, x, mode);
            }

            if (this.rest != null) {
               JsObject o = new JsObject(s.realm.objectProto);
               Js.copyDataProps(s.realm, o, v, used);
               this.rest.assign(s, o, mode);
            }
         } else {
            String first = this.props.length > 0 && this.props[0].keyConst instanceof String k ? "property '" + k + "' of " : "";
            throw Js.typeError("Cannot destructure " + first + "'" + v + "' as it is " + v + ".");
         }
      }

      @Override
      public void names(List<String> out) {
         for (Ast.PatProp p : this.props) {
            p.target.names(out);
         }

         if (this.rest != null) {
            this.rest.names(out);
         }
      }
   }

   static final class OptChain extends Ast.Expr {
      final Ast.Expr inner;

      OptChain(Ast.Expr inner) {
         this.inner = inner;
      }

      @Override
      Object eval(Scope s) {
         Object r = this.inner.eval(s);
         return r == Ast.SHORT ? Js.UNDEFINED : r;
      }
   }

   static final class PatProp {
      Object keyConst;
      Ast.Expr keyExpr;
      Ast.Target target;
      Ast.Expr dflt;
   }

   static final class PrivateIn extends Ast.Expr {
      final PrivateName name;
      final Ast.Expr right;

      PrivateIn(PrivateName name, Ast.Expr right) {
         this.name = name;
         this.right = right;
      }

      @Override
      Object eval(Scope s) {
         Object o = this.right.eval(s);
         if (o instanceof JsObject jo) {
            return jo.findProp(this.name) != null;
         } else {
            throw Js.typeError("Cannot use 'in' operator to search for '" + this.name + "' in " + Js.display(o));
         }
      }
   }

   static final class Program {
      Ast.Stmt[] body = Ast.NO_STMTS;
      String[] varNames = Ast.NO_NAMES;
      Ast.FuncDecl[] funcs = new Ast.FuncDecl[0];
      String[] lexNames = Ast.NO_NAMES;
      boolean[] lexConst = new boolean[0];
      boolean strict;
   }

   static final class PropDef {
      int kind;
      Object keyConst;
      Ast.Expr keyExpr;
      Ast.Expr value;
      Ast.FuncNode fn;
   }

   static final class RegexLit extends Ast.Expr {
      final String pattern;
      final String flags;

      RegexLit(String pattern, String flags) {
         this.pattern = pattern;
         this.flags = flags;
      }

      @Override
      Object eval(Scope s) {
         return LibRegExp.create(s.realm, this.pattern, this.flags);
      }
   }

   static final class Return extends Ast.Stmt {
      final Ast.Expr e;

      Return(Ast.Expr e) {
         this.e = e;
      }

      @Override
      int exec(Scope s) {
         Object rv = this.e == null ? Js.UNDEFINED : this.e.eval(s);
         if (s.frame.asyncGen && this.e != null) {
            rv = Ast.awaitValue(s, rv);
         }

         s.frame.ret = rv;
         return 3;
      }
   }

   static final class Seq extends Ast.Expr {
      final Ast.Expr[] items;

      Seq(Ast.Expr[] items) {
         this.items = items;
      }

      @Override
      Object eval(Scope s) {
         Object v = Js.UNDEFINED;

         for (Ast.Expr e : this.items) {
            v = e.eval(s);
         }

         return v;
      }
   }

   static final class Spread extends Ast.Expr {
      final Ast.Expr e;

      Spread(Ast.Expr e) {
         this.e = e;
      }

      @Override
      Object eval(Scope s) {
         throw Js.syntaxError("Unexpected token '...'");
      }
   }

   abstract static class Stmt {
      int line;

      abstract int exec(Scope var1);
   }

   static final class SuperCall extends Ast.Expr {
      final Ast.Expr[] args;
      final boolean spread;

      SuperCall(Ast.Expr[] args, boolean spread) {
         this.args = args;
         this.spread = spread;
      }

      @Override
      Object eval(Scope s) {
         Frame tf = s.frame.thisFrame;
         Closure fn = tf.func;
         if (fn == null) {
            throw Js.syntaxError("'super' keyword unexpected here");
         } else if (tf.thisInit) {
            throw Js.referenceError("Super constructor may only be called once");
         } else {
            JsObject parent = fn.proto;
            if (parent instanceof JsFunction pf && pf.isConstructor()) {
               Object[] a = Ast.evalArgs(s, this.args, this.spread);
               Object res = pf.construct(a, (JsObject)(tf.newTarget instanceof JsObject nt ? nt : fn));
               tf.thisVal = res;
               tf.thisInit = true;
               if (fn.fields != null && res instanceof JsObject ro) {
                  fn.initFields(ro);
               }

               return res;
            } else {
               throw Js.typeError("Super constructor " + Js.display(parent) + " of anonymous class is not a constructor");
            }
         }
      }
   }

   static final class SuperMember extends Ast.Expr implements Ast.Target {
      final Object keyConst;
      final Ast.Expr key;
      boolean strict;

      SuperMember(Object keyConst, Ast.Expr key) {
         this.keyConst = keyConst;
         this.key = key;
      }

      JsObject base(Scope s) {
         JsObject home = s.frame.thisFrame.home;
         if (home == null) {
            throw Js.syntaxError("'super' keyword unexpected here");
         } else {
            return home.proto;
         }
      }

      Object keyOf(Scope s) {
         return this.keyConst != null ? this.keyConst : Js.toKey(this.key.eval(s));
      }

      @Override
      Object eval(Scope s) {
         JsObject b = this.base(s);
         Object k = this.keyOf(s);
         return b == null ? Js.UNDEFINED : b.get(k, s.frame.thisFrame.thisVal);
      }

      @Override
      public void assign(Scope s, Object v, int mode) {
         Js.setMember(s.realm, s.frame.thisFrame.thisVal, this.keyOf(s), v, this.strict);
      }

      @Override
      public void names(List<String> out) {
      }
   }

   static final class Switch extends Ast.Stmt {
      final Ast.Expr disc;
      final Ast.Expr[] tests;
      final Ast.Stmt[][] bodies;
      final String[] lexNames;
      final boolean[] lexConst;
      final Ast.FuncDecl[] funcs;

      Switch(Ast.Expr disc, Ast.Expr[] tests, Ast.Stmt[][] bodies, String[] lexNames, boolean[] lexConst, Ast.FuncDecl[] funcs) {
         this.disc = disc;
         this.tests = tests;
         this.bodies = bodies;
         this.lexNames = lexNames;
         this.lexConst = lexConst;
         this.funcs = funcs;
      }

      @Override
      int exec(Scope s) {
         Object d = this.disc.eval(s);
         Scope ss = s;
         if (this.lexNames.length > 0 || this.funcs.length > 0) {
            ss = new Scope(s, s.frame, s.realm);
            Ast.hoistBlock(ss, this.lexNames, this.lexConst, this.funcs);
         }

         int start = -1;
         int dflt = -1;

         for (int i = 0; i < this.tests.length; i++) {
            if (this.tests[i] == null) {
               dflt = i;
            } else if (Js.strictEquals(d, this.tests[i].eval(ss))) {
               start = i;
               break;
            }
         }

         if (start < 0) {
            start = dflt;
         }

         if (start < 0) {
            return 0;
         } else {
            for (int ix = start; ix < this.bodies.length; ix++) {
               int c = Ast.run(this.bodies[ix], ss);
               if (c == 1) {
                  return s.frame.label == null ? 0 : 1;
               }

               if (c != 0) {
                  return c;
               }
            }

            return 0;
         }
      }
   }

   static final class TaggedTemplate extends Ast.Expr {
      final Ast.Expr tag;
      final String[] cooked;
      final String[] raws;
      final Ast.Expr[] exprs;
      private JsArray cache;

      TaggedTemplate(Ast.Expr tag, String[] cooked, String[] raws, Ast.Expr[] exprs) {
         this.tag = tag;
         this.cooked = cooked;
         this.raws = raws;
         this.exprs = exprs;
      }

      @Override
      Object eval(Scope s) {
         Object thiz = Js.UNDEFINED;
         Object f;
         if (this.tag instanceof Ast.Member m) {
            Object o = m.obj.eval(s);
            f = Js.getMember(s.realm, o, m.keyConst != null ? m.keyConst : m.key.eval(s));
            thiz = o;
         } else {
            f = this.tag.eval(s);
         }

         if (this.cache == null) {
            JsArray strs = new JsArray(s.realm.arrayProto);
            JsArray raw = new JsArray(s.realm.arrayProto);

            for (int i = 0; i < this.cooked.length; i++) {
               strs.add(this.cooked[i] == null ? Js.UNDEFINED : this.cooked[i]);
               raw.add(this.raws[i]);
            }

            raw.frozen = true;
            raw.extensible = false;
            strs.setConst("raw", raw);
            strs.frozen = true;
            strs.extensible = false;
            this.cache = strs;
         }

         Object[] args = new Object[this.exprs.length + 1];
         args[0] = this.cache;

         for (int i = 0; i < this.exprs.length; i++) {
            args[i + 1] = this.exprs[i].eval(s);
         }

         if (f instanceof JsFunction fn) {
            return fn.call(thiz, args);
         } else {
            throw Js.typeError("tag is not a function");
         }
      }
   }

   interface Target {
      void assign(Scope var1, Object var2, int var3);

      void names(List<String> var1);
   }

   static final class TemplateLit extends Ast.Expr {
      final String[] strs;
      final Ast.Expr[] exprs;

      TemplateLit(String[] strs, Ast.Expr[] exprs) {
         this.strs = strs;
         this.exprs = exprs;
      }

      @Override
      Object eval(Scope s) {
         StringBuilder sb = new StringBuilder(this.strs[0]);

         for (int i = 0; i < this.exprs.length; i++) {
            sb.append(Js.toStr(this.exprs[i].eval(s)));
            sb.append(this.strs[i + 1]);
         }

         return sb.toString();
      }
   }

   static final class This extends Ast.Expr {
      @Override
      Object eval(Scope s) {
         Frame tf = s.frame.thisFrame;
         if (!tf.thisInit) {
            throw Js.referenceError("Must call super constructor in derived class before accessing 'this' or returning from derived constructor");
         } else {
            return tf.thisVal;
         }
      }
   }

   static final class Throw extends Ast.Stmt {
      final Ast.Expr e;

      Throw(Ast.Expr e) {
         this.e = e;
      }

      @Override
      int exec(Scope s) {
         throw new JsException(this.e.eval(s));
      }
   }

   static final class Try extends Ast.Stmt {
      final Ast.Block block;
      final Ast.Target param;
      final Ast.Block handler;
      final Ast.Block fin;

      Try(Ast.Block block, Ast.Target param, Ast.Block handler, Ast.Block fin) {
         this.block = block;
         this.param = param;
         this.handler = handler;
         this.fin = fin;
      }

      @Override
      int exec(Scope s) {
         if (this.fin == null) {
            return this.tryCatch(s);
         } else {
            Throwable pending = null;

            int code;
            try {
               code = this.tryCatch(s);
            } catch (Error | RuntimeException var6) {
               pending = var6;
               code = 0;
            }

            int fc = this.fin.exec(s);
            if (fc != 0) {
               return fc;
            } else if (pending instanceof RuntimeException re) {
               throw re;
            } else if (pending != null) {
               throw (Error)pending;
            } else {
               return code;
            }
         }
      }

      private int tryCatch(Scope s) {
         if (this.handler == null) {
            return this.block.exec(s);
         } else {
            Object thrown;
            try {
               return this.block.exec(s);
            } catch (JsException var4) {
               thrown = var4.value;
            } catch (StackOverflowError var5) {
               thrown = Js.rangeError("Maximum call stack size exceeded").value;
            }

            Scope cs = new Scope(s, s.frame, s.realm);
            if (this.param != null) {
               this.param.assign(cs, thrown, 2);
            }

            return this.handler.exec(cs);
         }
      }
   }

   static final class Unary extends Ast.Expr {
      final int op;
      final Ast.Expr e;
      boolean strict;

      Unary(int op, Ast.Expr e) {
         this.op = op;
         this.e = e;
      }

      @Override
      Object eval(Scope s) {
         switch (this.op) {
            case 1:
               return !Js.truthy(this.e.eval(s));
            case 2: {
               Object v = this.e.eval(s);
               return v instanceof Double d ? -d : -Js.toNumber(v);
            }
            case 3:
               return Js.toNumber(this.e.eval(s));
            case 4:
               return (double)(~Js.toInt32(this.e.eval(s)));
            case 5: {
               Object v = this.e instanceof Ast.Ident id ? id.evalTypeof(s) : this.e.eval(s);
               return Js.typeOf(v);
            }
            case 6:
               this.e.eval(s);
               return Js.UNDEFINED;
            default:
               Ast.Expr t = this.e instanceof Ast.OptChain oc ? oc.inner : this.e;
               if (!(t instanceof Ast.Member m)) {
                  if (t instanceof Ast.Ident) {
                     return false;
                  } else {
                     t.eval(s);
                     return true;
                  }
               } else {
                  Object o = m.obj.eval(s);
                  return o != Ast.SHORT && (!m.optional || o != Js.UNDEFINED && o != Js.NULL)
                     ? Js.deleteMember(s.realm, o, m.keyConst != null ? m.keyConst : m.key.eval(s), this.strict)
                     : true;
               }
         }
      }
   }

   static final class Update extends Ast.Expr {
      final Ast.Target target;
      final boolean prefix;
      final double delta;

      Update(Ast.Target target, boolean prefix, double delta) {
         this.target = target;
         this.prefix = prefix;
         this.delta = delta;
      }

      @Override
      Object eval(Scope s) {
         if (this.target instanceof Ast.Ident id) {
            Object old = id.eval(s);
            double o = old instanceof Double d ? d : Js.toNumber(old);
            double n = o + this.delta;
            id.set(s, n);
            return this.prefix ? n : o;
         } else {
            Ast.Member m = (Ast.Member)this.target;
            Object obj = m.obj.eval(s);
            Object key = m.keyConst != null ? m.keyConst : m.key.eval(s);
            Object old = Js.getMember(s.realm, obj, key);
            double o = Js.toNumber(old);
            double n = o + this.delta;
            Js.setMember(s.realm, obj, key, n, m.strict);
            return this.prefix ? n : o;
         }
      }
   }

   static final class VarDecl extends Ast.Stmt {
      final int kind;
      final Ast.Target[] targets;
      final Ast.Expr[] inits;

      VarDecl(int kind, Ast.Target[] targets, Ast.Expr[] inits) {
         this.kind = kind;
         this.targets = targets;
         this.inits = inits;
      }

      @Override
      int exec(Scope s) {
         for (int i = 0; i < this.targets.length; i++) {
            Ast.Expr init = this.inits[i];
            if (init == null) {
               if (this.kind == 2) {
                  this.targets[i].assign(s, Js.UNDEFINED, 2);
               }
            } else {
               this.targets[i].assign(s, init.eval(s), this.kind);
            }
         }

         return 0;
      }
   }

   static final class While extends Ast.Loop {
      final Ast.Expr test;
      final Ast.Stmt body;

      While(Ast.Expr test, Ast.Stmt body) {
         this.test = test;
         this.body = body;
      }

      @Override
      int exec(Scope s) {
         Frame f = s.frame;
         Realm r = s.realm;

         while (Js.truthy(this.test.eval(s))) {
            int c = this.after(this.body.exec(s), f);
            if (c >= 0) {
               return c;
            }

            r.tick();
         }

         return 0;
      }
   }

   static final class Yield extends Ast.Expr {
      final Ast.Expr arg;
      final boolean delegate;

      Yield(Ast.Expr arg, boolean delegate) {
         this.arg = arg;
         this.delegate = delegate;
      }

      @Override
      Object eval(Scope s) {
         Coroutine co = s.frame.co;
         Object v = this.arg == null ? Js.UNDEFINED : this.arg.eval(s);
         if (co == null) {
            throw Js.syntaxError("Unexpected yield");
         } else if (!s.frame.asyncGen) {
            return !this.delegate ? co.yield(v) : delegateSync(s, co, v);
         } else if (!this.delegate) {
            Object av = Ast.awaitValue(s, v);

            try {
               return co.yield(av);
            } catch (Coroutine.Return var7) {
               throw new Coroutine.Return(Ast.awaitValue(s, var7.value));
            }
         } else {
            Ast.AsyncIter ai = new Ast.AsyncIter(s, v);

            for (Object x = ai.next(); x != IterRec.DONE; x = ai.next()) {
               try {
                  co.yield(x);
               } catch (Error | RuntimeException var8) {
                  ai.close();
                  throw var8;
               }
            }

            return Js.UNDEFINED;
         }
      }

      private static Object delegateSync(Scope s, Coroutine co, Object v) {
         Realm r = s.realm;
         if (Js.getMember(r, v, JsSymbol.ITERATOR) instanceof JsFunction imf) {
            Object iterObj = imf.call(v, Js.EMPTY);
            if (!(iterObj instanceof JsObject)) {
               throw Js.typeError("Result of the Symbol.iterator method is not an object");
            } else {
               Object nextFn = Js.getMember(r, iterObj, "next");
               Object received = Js.UNDEFINED;
               int mode = 0;

               while (true) {
                  Object res;
                  if (mode == 0) {
                     res = Js.call(nextFn, iterObj, received);
                  } else if (mode == 1) {
                     if (!(Js.getMember(r, iterObj, "throw") instanceof JsFunction tf)) {
                        if (Js.getMember(r, iterObj, "return") instanceof JsFunction rf) {
                           rf.call(iterObj, Js.EMPTY);
                        }

                        throw Js.typeError("The iterator does not provide a 'throw' method");
                     }

                     res = tf.call(iterObj, new Object[]{received});
                  } else {
                     if (!(Js.getMember(r, iterObj, "return") instanceof JsFunction rf)) {
                        throw new Coroutine.Return(received);
                     }

                     res = rf.call(iterObj, new Object[]{received});
                  }

                  if (!(res instanceof JsObject ro)) {
                     throw Js.typeError("Iterator result " + Js.display(res) + " is not an object");
                  }

                  if (Js.truthy(ro.get("done"))) {
                     Object val = ro.get("value");
                     if (mode == 2) {
                        throw new Coroutine.Return(val);
                     }

                     return val;
                  }

                  try {
                     received = co.yield(ro.get("value"));
                     mode = 0;
                  } catch (JsException var15) {
                     received = var15.value;
                     mode = 1;
                  } catch (Coroutine.Return var16) {
                     received = var16.value;
                     mode = 2;
                  }
               }
            }
         } else {
            throw Js.typeError(Js.display(v) + " is not iterable");
         }
      }
   }
}
