package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class Parser {
   private static final Set<String> RESERVED = Set.of(
      "break",
      "case",
      "catch",
      "class",
      "const",
      "continue",
      "debugger",
      "default",
      "delete",
      "do",
      "else",
      "enum",
      "export",
      "extends",
      "false",
      "finally",
      "for",
      "function",
      "if",
      "import",
      "in",
      "instanceof",
      "new",
      "null",
      "return",
      "super",
      "switch",
      "this",
      "throw",
      "true",
      "try",
      "typeof",
      "var",
      "void",
      "while",
      "with"
   );
   private final String src;
   private List<Token> toks;
   private int i;
   private Token t;
   private int prevEnd;
   private Parser.FnCtx fn;
   private Parser.BlockCtx blk;
   private int funcCounter;
   private Object pkConst;
   private Ast.Expr pkExpr;
   private boolean pkIdent;

   private Parser(String src, List<Token> toks) {
      this.src = src;
      this.toks = toks;
      this.i = 0;
      this.t = toks.get(0);
   }

   static Ast.Program parseProgram(String source, boolean strict) {
      Parser p = new Parser(source, new Lexer(source).tokenize());
      return p.program(strict);
   }

   static Ast.FuncNode parseFunctionCtor(String params, String body) {
      return parseFunctionCtor(params, body, "function");
   }

   static Ast.FuncNode parseFunctionCtor(String params, String body, String kind) {
      String text = "(" + kind + " anonymous(" + params + "\n) {\n" + body + "\n})";
      Ast.Program prog = parseProgram(text, false);
      if (prog.body.length == 1 && prog.body[0] instanceof Ast.ExprStmt es && es.e instanceof Ast.FuncExpr fe) {
         fe.fn.start = 1;
         fe.fn.end = text.length() - 1;
         return fe.fn;
      } else {
         throw new JsSyntaxError("Unexpected token", 1);
      }
   }

   private Ast.Program program(boolean strict) {
      this.fn = new Parser.FnCtx(null, false, false, false, false, strict);
      this.blk = new Parser.BlockCtx(true);
      this.directives();
      ArrayList<Ast.Stmt> body = new ArrayList<>();

      while (this.t.type != 0) {
         body.add(this.statement());
      }

      Ast.Program p = new Ast.Program();
      p.body = body.toArray(new Ast.Stmt[0]);
      p.varNames = this.fn.vars.toArray(new String[0]);
      p.funcs = this.blk.funcArray();
      p.lexNames = this.blk.nameArray();
      p.lexConst = this.blk.constArray();
      p.strict = this.fn.strict;
      return p;
   }

   private JsSyntaxError err(String msg) {
      return new JsSyntaxError(msg, this.t.line);
   }

   private JsSyntaxError unexpected() {
      Token k = this.t;
      switch (k.type) {
         case 0:
            return this.err("Unexpected end of input");
         case 1:
            return this.err("Unexpected number");
         case 2:
            return this.err("Unexpected string");
         case 3:
            return this.err("Unexpected template string");
         case 4:
         default:
            return this.err("Unexpected token '" + k.text + "'");
         case 5:
            return this.err(RESERVED.contains(k.text) ? "Unexpected token '" + k.text + "'" : "Unexpected identifier '" + k.text + "'");
      }
   }

   private void advance() {
      this.prevEnd = this.t.end;
      if (this.i < this.toks.size() - 1) {
         this.i++;
      }

      this.t = this.toks.get(this.i);
   }

   private Token peek(int n) {
      int k = this.i + n;
      return k < this.toks.size() ? this.toks.get(k) : this.toks.get(this.toks.size() - 1);
   }

   private boolean isP(String p) {
      return this.t.type == 6 && this.t.text.equals(p);
   }

   private boolean eatP(String p) {
      if (this.isP(p)) {
         this.advance();
         return true;
      } else {
         return false;
      }
   }

   private void expectP(String p) {
      if (!this.eatP(p)) {
         throw this.unexpected();
      }
   }

   private boolean isKw(String k) {
      return this.t.type == 5 && !this.t.escaped && this.t.text.equals(k);
   }

   private boolean eatKw(String k) {
      if (this.isKw(k)) {
         this.advance();
         return true;
      } else {
         return false;
      }
   }

   private void expectKw(String k) {
      if (!this.eatKw(k)) {
         throw this.unexpected();
      }
   }

   private void semicolon() {
      if (!this.eatP(";")) {
         if (!this.isP("}") && this.t.type != 0 && !this.t.nl) {
            throw this.unexpected();
         }
      }
   }

   private static boolean tokIs(Token k, String... ps) {
      if (k.type != 6) {
         return false;
      } else {
         for (String p : ps) {
            if (k.text.equals(p)) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean isIdentifier(Token k) {
      if (k.type != 5) {
         return false;
      } else if (k.escaped) {
         return true;
      } else if (RESERVED.contains(k.text)) {
         return false;
      } else {
         return !k.text.equals("yield") || !this.fn.isGen && !this.fn.strict ? !k.text.equals("await") || !this.fn.isAsync : false;
      }
   }

   private String identifier() {
      if (!this.isIdentifier(this.t)) {
         throw this.unexpected();
      } else {
         String n = this.t.text;
         this.advance();
         return n;
      }
   }

   private void markArguments() {
      for (Parser.FnCtx c = this.fn; c != null; c = c.parent) {
         c.usesArgs = true;
         if (!c.isArrow) {
            break;
         }
      }
   }

   private Ast.Ident ident(String name) {
      Ast.Ident id = new Ast.Ident(name);
      id.strict = this.fn.strict;
      id.line = this.t.line;
      if (name.equals("arguments")) {
         this.markArguments();
      }

      return id;
   }

   private void directives() {
      if (this.t.type == 2) {
         Token nx = this.peek(1);
         boolean end = tokIs(nx, ";", "}") || nx.type == 0 || nx.nl;
         if (end) {
            if (!this.t.escaped && this.t.text.equals("use strict")) {
               this.fn.strict = true;
            }
         }
      }
   }

   private void nameAnon(Ast.Expr e, String name) {
      if (e instanceof Ast.FuncExpr fe && fe.fn.name.isEmpty()) {
         fe.fn.name = name;
      } else if (e instanceof Ast.ClassExpr ce && ce.node.name == null && ce.node.inferred == null) {
         ce.node.inferred = name;
      }
   }

   private Ast.Stmt statement() {
      int line = this.t.line;
      Ast.Stmt s = this.statement0();
      s.line = line;
      return s;
   }

   private Ast.Stmt statement0() {
      Token k = this.t;
      if (k.type == 6) {
         if (k.text.equals("{")) {
            return this.block();
         }

         if (k.text.equals(";")) {
            this.advance();
            return new Ast.Empty();
         }
      }

      if (k.type == 5 && !k.escaped) {
         String e = k.text;
         switch (e) {
            case "var":
               return this.varStatement(1);
            case "const":
               return this.varStatement(3);
            case "let":
               Token nx = this.peek(1);
               if (nx.type == 5 && !nx.text.equals("in") && !nx.text.equals("instanceof") && !nx.text.equals("of") || tokIs(nx, "[", "{")) {
                  return this.varStatement(2);
               }
               break;
            case "function":
               return this.functionDeclaration(false);
            case "async":
               if (this.peek(1).isName("function") && !this.peek(1).nl) {
                  return this.functionDeclaration(true);
               }
               break;
            case "class":
               return this.classDeclaration();
            case "if":
               return this.ifStatement();
            case "for":
               return this.forStatement();
            case "while": {
               this.advance();
               this.expectP("(");
               Ast.Expr test = this.expression(false);
               this.expectP(")");
               return new Ast.While(test, this.loopBody());
            }
            case "do": {
               this.advance();
               Ast.Stmt body = this.loopBody();
               this.expectKw("while");
               this.expectP("(");
               Ast.Expr test = this.expression(false);
               this.expectP(")");
               this.eatP(";");
               return new Ast.DoWhile(test, body);
            }
            case "return":
               if (!this.fn.isFunction) {
                  throw this.err("Illegal return statement");
               }

               this.advance();
               Ast.Expr ex = null;
               if (!this.isP(";") && !this.isP("}") && this.t.type != 0 && !this.t.nl) {
                  ex = this.expression(false);
               }

               this.semicolon();
               return new Ast.Return(ex);
            case "break":
            case "continue":
               boolean isBreak = k.text.equals("break");
               this.advance();
               String label = null;
               if (this.t.type == 5 && !this.t.nl && !RESERVED.contains(this.t.text)) {
                  label = this.t.text;
                  if (!this.fn.labels.contains(label)) {
                     throw this.err("Undefined label '" + label + "'");
                  }

                  this.advance();
               } else if (isBreak ? this.fn.loops == 0 && this.fn.switches == 0 : this.fn.loops == 0) {
                  throw this.err(isBreak ? "Illegal break statement" : "Illegal continue statement: no surrounding iteration statement");
               }

               this.semicolon();
               return (Ast.Stmt)(isBreak ? new Ast.Break(label) : new Ast.Continue(label));
            case "throw":
               this.advance();
               if (this.t.nl) {
                  throw this.err("Illegal newline after throw");
               }

               Ast.Expr thrown = this.expression(false);
               this.semicolon();
               return new Ast.Throw(thrown);
            case "try":
               return this.tryStatement();
            case "switch":
               return this.switchStatement();
            case "debugger":
               this.advance();
               this.semicolon();
               return new Ast.Empty();
            case "import":
               if (!tokIs(this.peek(1), "(", ".")) {
                  throw this.err("Cannot use import statement outside a module");
               }
               break;
            case "export":
               throw this.err("Unexpected token 'export'");
            case "with":
               throw this.err("Strict mode code may not include a with statement");
         }

         if (this.isIdentifier(k) && tokIs(this.peek(1), ":")) {
            return this.labeled();
         }
      }

      Ast.Expr e = this.expression(false);
      this.semicolon();
      return new Ast.ExprStmt(e);
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private Ast.Stmt labeled() {
      ArrayList<String> labels = new ArrayList<>();

      while (this.t.type == 5 && !RESERVED.contains(this.t.text) && tokIs(this.peek(1), ":")) {
         labels.add(this.t.text);
         this.advance();
         this.advance();
      }

      this.fn.labels.addAll(labels);
      boolean var7 = false /* VF: Semaphore variable */;

      Object body;
      try {
         var7 = true;
         body = this.statement();
         var7 = false;
      } finally {
         if (var7) {
            for (int k = 0; k < labels.size(); k++) {
               this.fn.labels.remove(this.fn.labels.size() - 1);
            }
         }
      }

      for (int k = 0; k < labels.size(); k++) {
         this.fn.labels.remove(this.fn.labels.size() - 1);
      }

      if (body instanceof Ast.Loop lp) {
         ArrayList<String> all = new ArrayList<>(List.of(lp.labels));
         all.addAll(labels);
         lp.labels = all.toArray(new String[0]);
      }

      for (int k = labels.size() - 1; k >= 0; k--) {
         body = new Ast.Labeled(labels.get(k), (Ast.Stmt)body);
      }

      return (Ast.Stmt)body;
   }

   private Ast.Stmt loopBody() {
      this.fn.loops++;

      Ast.Stmt var1;
      try {
         var1 = this.statement();
      } finally {
         this.fn.loops--;
      }

      return var1;
   }

   private Ast.Block block() {
      this.expectP("{");
      Parser.BlockCtx saved = this.blk;
      this.blk = new Parser.BlockCtx(false);
      ArrayList<Ast.Stmt> body = new ArrayList<>();

      while (!this.isP("}")) {
         if (this.t.type == 0) {
            throw this.unexpected();
         }

         body.add(this.statement());
      }

      this.advance();
      Ast.Block b = new Ast.Block(body.toArray(new Ast.Stmt[0]), this.blk.nameArray(), this.blk.constArray(), this.blk.funcArray());
      this.blk = saved;
      return b;
   }

   private Ast.Stmt ifStatement() {
      this.advance();
      this.expectP("(");
      Ast.Expr test = this.expression(false);
      this.expectP(")");
      Ast.Stmt yes = this.statement();
      Ast.Stmt no = null;
      if (this.eatKw("else")) {
         no = this.statement();
      }

      return new Ast.If(test, yes, no);
   }

   private Ast.Stmt tryStatement() {
      this.advance();
      Ast.Block block = this.block();
      Ast.Target param = null;
      Ast.Block handler = null;
      Ast.Block fin = null;
      if (this.eatKw("catch")) {
         if (this.eatP("(")) {
            param = this.bindingTarget();
            this.expectP(")");
         }

         handler = this.block();
      }

      if (this.eatKw("finally")) {
         fin = this.block();
      }

      if (handler == null && fin == null) {
         throw this.err("Missing catch or finally after try");
      } else {
         return new Ast.Try(block, param, handler, fin);
      }
   }

   private Ast.Stmt switchStatement() {
      this.advance();
      this.expectP("(");
      Ast.Expr disc = this.expression(false);
      this.expectP(")");
      this.expectP("{");
      Parser.BlockCtx saved = this.blk;
      this.blk = new Parser.BlockCtx(false);
      ArrayList<Ast.Expr> tests = new ArrayList<>();
      ArrayList<Ast.Stmt[]> bodies = new ArrayList<>();
      this.fn.switches++;

      while (!this.isP("}")) {
         if (this.eatKw("case")) {
            tests.add(this.expression(false));
         } else {
            if (!this.eatKw("default")) {
               throw this.unexpected();
            }

            tests.add(null);
         }

         this.expectP(":");
         ArrayList<Ast.Stmt> body = new ArrayList<>();

         while (!this.isP("}") && !this.isKw("case") && !this.isKw("default")) {
            if (this.t.type == 0) {
               throw this.unexpected();
            }

            body.add(this.statement());
         }

         bodies.add(body.toArray(new Ast.Stmt[0]));
      }

      this.fn.switches--;
      this.advance();
      Ast.Switch sw = new Ast.Switch(
         disc, tests.toArray(new Ast.Expr[0]), bodies.toArray(new Ast.Stmt[0][]), this.blk.nameArray(), this.blk.constArray(), this.blk.funcArray()
      );
      this.blk = saved;
      return sw;
   }

   private Ast.Stmt forStatement() {
      this.advance();
      boolean isAwaitLoop = false;
      if (this.isKw("await")) {
         if (!this.fn.isAsync) {
            throw this.err("Unexpected reserved word");
         }

         this.fn.hasAwait = true;
         isAwaitLoop = true;
         this.advance();
      }

      this.expectP("(");
      int closuresBefore = this.funcCounter;
      Parser.BlockCtx saved = this.blk;
      this.blk = new Parser.BlockCtx(false);

      try {
         Ast.Stmt init = null;
         if (this.isP(";")) {
            return this.plainFor(null, closuresBefore);
         } else {
            boolean decl = this.isKw("var")
               || this.isKw("const")
               || this.isKw("let")
                  && (this.peek(1).type == 5 && !this.peek(1).text.equals("in") && !this.peek(1).text.equals("of") || tokIs(this.peek(1), "[", "{"));
            if (!decl) {
               Ast.Expr e = this.expression(true);
               if (!this.isKw("of") && !this.isKw("in")) {
                  return this.plainFor(new Ast.ExprStmt(e), closuresBefore);
               } else {
                  boolean isOf = this.isKw("of");
                  this.advance();
                  Ast.ForEach fe = (Ast.ForEach)(isOf ? new Ast.ForOf() : new Ast.ForIn());
                  if (isAwaitLoop && fe instanceof Ast.ForOf fo) {
                     fo.isAwait = true;
                  }

                  fe.kind = 0;
                  fe.target = this.toTarget(e, true);
                  fe.obj = isOf ? this.assign(false) : this.expression(false);
                  this.expectP(")");
                  fe.body = this.loopBody();
                  fe.closures = this.funcCounter != closuresBefore;
                  return fe;
               }
            } else {
               int kind = this.isKw("var") ? 1 : (this.isKw("const") ? 3 : 2);
               this.advance();
               ArrayList<Ast.Target> targets = new ArrayList<>();
               ArrayList<Ast.Expr> inits = new ArrayList<>();

               do {
                  Ast.Target tg = this.bindingTarget();
                  this.registerBinding(tg, kind);
                  Ast.Expr in = null;
                  if (this.eatP("=")) {
                     in = this.assign(true);
                     if (tg instanceof Ast.Ident id) {
                        this.nameAnon(in, id.name);
                     }
                  }

                  targets.add(tg);
                  inits.add(in);
                  if (targets.size() == 1 && (this.isKw("of") || this.isKw("in"))) {
                     boolean isOf = this.isKw("of");
                     this.advance();
                     Ast.ForEach fe = (Ast.ForEach)(isOf ? new Ast.ForOf() : new Ast.ForIn());
                     if (isAwaitLoop && fe instanceof Ast.ForOf fo) {
                        fo.isAwait = true;
                     }

                     fe.kind = kind;
                     fe.target = tg;
                     ArrayList<String> names = new ArrayList<>();
                     tg.names(names);
                     fe.names = kind == 1 ? Ast.NO_NAMES : names.toArray(new String[0]);
                     fe.obj = isOf ? this.assign(false) : this.expression(false);
                     this.expectP(")");
                     fe.body = this.loopBody();
                     fe.closures = this.funcCounter != closuresBefore;
                     return fe;
                  }
               } while (this.eatP(","));

               Ast.Stmt var18 = new Ast.VarDecl(kind, targets.toArray(new Ast.Target[0]), inits.toArray(new Ast.Expr[0]));
               Ast.For f = (Ast.For)this.plainFor(var18, closuresBefore);
               f.letNames = kind == 1 ? Ast.NO_NAMES : this.blk.nameArray();
               f.letConst = kind == 3;
               f.perIteration = f.letNames.length > 0 && !f.letConst && this.funcCounter != closuresBefore;
               return f;
            }
         }
      } finally {
         this.blk = saved;
      }
   }

   private Ast.Stmt plainFor(Ast.Stmt init, int closuresBefore) {
      Ast.For f = new Ast.For();
      f.init = init;
      this.expectP(";");
      if (!this.isP(";")) {
         f.test = this.expression(false);
      }

      this.expectP(";");
      if (!this.isP(")")) {
         f.update = this.expression(false);
      }

      this.expectP(")");
      f.body = this.loopBody();
      f.perIteration = false;
      return f;
   }

   private void registerBinding(Ast.Target tg, int kind) {
      ArrayList<String> names = new ArrayList<>();
      tg.names(names);

      for (String n : names) {
         if (kind == 1) {
            this.fn.vars.add(n);
         } else {
            this.blk.addLex(n, kind == 3, this.t.line);
         }
      }
   }

   private Ast.Stmt varStatement(int kind) {
      this.advance();
      Ast.VarDecl d = this.varDeclarations(kind, false);
      this.semicolon();
      return d;
   }

   private Ast.VarDecl varDeclarations(int kind, boolean noIn) {
      ArrayList<Ast.Target> targets = new ArrayList<>();
      ArrayList<Ast.Expr> inits = new ArrayList<>();

      do {
         Ast.Target tg = this.bindingTarget();
         this.registerBinding(tg, kind);
         Ast.Expr in = null;
         if (this.eatP("=")) {
            in = this.assign(noIn);
            if (tg instanceof Ast.Ident id) {
               this.nameAnon(in, id.name);
            }
         } else {
            if (kind == 3) {
               throw this.err("Missing initializer in const declaration");
            }

            if (!(tg instanceof Ast.Ident)) {
               throw this.err("Missing initializer in destructuring declaration");
            }
         }

         targets.add(tg);
         inits.add(in);
      } while (this.eatP(","));

      return new Ast.VarDecl(kind, targets.toArray(new Ast.Target[0]), inits.toArray(new Ast.Expr[0]));
   }

   private Ast.Target bindingTarget() {
      if (this.isP("[")) {
         return this.arrayPattern();
      } else {
         return (Ast.Target)(this.isP("{") ? this.objectPattern() : this.ident(this.identifier()));
      }
   }

   private Ast.Target arrayPattern() {
      this.expectP("[");
      ArrayList<Ast.Target> elems = new ArrayList<>();
      ArrayList<Ast.Expr> defaults = new ArrayList<>();
      Ast.Target rest = null;

      while (!this.isP("]")) {
         if (this.isP(",")) {
            this.advance();
            elems.add(null);
            defaults.add(null);
         } else {
            if (this.eatP("...")) {
               rest = this.bindingTarget();
               break;
            }

            Ast.Target tg = this.bindingTarget();
            Ast.Expr d = null;
            if (this.eatP("=")) {
               d = this.assign(false);
               if (tg instanceof Ast.Ident id) {
                  this.nameAnon(d, id.name);
               }
            }

            elems.add(tg);
            defaults.add(d);
            if (!this.isP("]")) {
               this.expectP(",");
            }
         }
      }

      this.expectP("]");
      return new Ast.ArrayPattern(elems.toArray(new Ast.Target[0]), defaults.toArray(new Ast.Expr[0]), rest);
   }

   private Ast.Target objectPattern() {
      this.expectP("{");
      ArrayList<Ast.PatProp> props = new ArrayList<>();
      Ast.Target rest = null;

      while (!this.isP("}")) {
         if (this.eatP("...")) {
            rest = this.bindingTarget();
            break;
         }

         Ast.PatProp p = new Ast.PatProp();
         Token keyTok = this.t;
         this.propertyKey();
         p.keyConst = this.pkConst;
         p.keyExpr = this.pkExpr;
         if (this.eatP(":")) {
            p.target = this.bindingTarget();
         } else {
            if (!this.pkIdent || !this.isIdentifier(keyTok)) {
               throw this.unexpected();
            }

            p.target = this.ident(keyTok.text);
         }

         if (this.eatP("=")) {
            p.dflt = this.assign(false);
            if (p.target instanceof Ast.Ident id) {
               this.nameAnon(p.dflt, id.name);
            }
         }

         props.add(p);
         if (!this.isP("}")) {
            this.expectP(",");
         }
      }

      this.expectP("}");
      return new Ast.ObjectPattern(props.toArray(new Ast.PatProp[0]), rest);
   }

   private Ast.Stmt functionDeclaration(boolean isAsync) {
      int start = this.t.pos;
      if (isAsync) {
         this.advance();
      }

      this.advance();
      boolean gen = this.eatP("*");
      String name = this.identifier();
      Ast.FuncNode f = this.functionRest(name, start, false, isAsync, gen, false);
      Ast.FuncDecl d = new Ast.FuncDecl(f);
      this.blk.funcs.add(d);
      if (!this.blk.fnTop && !this.fn.strict) {
         d.annexB = true;
         this.fn.vars.add(name);
      }

      return d;
   }

   private Ast.Stmt classDeclaration() {
      Ast.ClassExpr c = this.classExpr();
      this.blk.addLex(c.node.name, false, this.t.line);
      return new Ast.ClassDecl(c, c.node.name);
   }

   private Ast.FuncNode functionRest(String name, int start, boolean isMethod, boolean isAsync, boolean isGen, boolean isCtor) {
      Parser.FnCtx ctx = new Parser.FnCtx(this.fn, false, isAsync, isGen, true, this.fn.strict);
      Parser.FnCtx savedFn = this.fn;
      Parser.BlockCtx savedBlk = this.blk;
      this.fn = ctx;
      this.blk = new Parser.BlockCtx(true);
      this.funcCounter++;
      Ast.FuncNode f = new Ast.FuncNode();
      f.name = name == null ? "" : name;
      f.isMethod = isMethod;
      f.isAsync = isAsync;
      f.isGen = isGen;
      this.parseParams(f);
      this.expectP("{");
      this.directives();
      ArrayList<Ast.Stmt> body = new ArrayList<>();

      while (!this.isP("}")) {
         if (this.t.type == 0) {
            throw this.unexpected();
         }

         body.add(this.statement());
      }

      int end = this.t.end;
      this.advance();
      f.body = body.toArray(new Ast.Stmt[0]);
      this.finishFunc(f, ctx, start, end);
      this.fn = savedFn;
      this.blk = savedBlk;
      return f;
   }

   private void finishFunc(Ast.FuncNode f, Parser.FnCtx ctx, int start, int end) {
      f.varNames = ctx.vars.toArray(new String[0]);
      f.lexNames = this.blk.nameArray();
      f.lexConst = this.blk.constArray();
      f.funcs = this.blk.funcArray();
      f.usesArgs = ctx.usesArgs;
      f.hasAwait = ctx.hasAwait;
      f.strict = ctx.strict;
      f.source = this.src;
      f.start = start;
      f.end = end;
   }

   private void parseParams(Ast.FuncNode f) {
      this.expectP("(");
      ArrayList<Ast.Target> params = new ArrayList<>();
      ArrayList<Ast.Expr> defaults = new ArrayList<>();
      boolean simple = true;
      int length = 0;
      boolean sawDefault = false;

      while (!this.isP(")")) {
         if (this.eatP("...")) {
            params.add(this.bindingTarget());
            defaults.add(null);
            f.restIndex = params.size() - 1;
            simple = false;
            sawDefault = true;
            break;
         }

         Ast.Target tg = this.bindingTarget();
         Ast.Expr d = null;
         if (this.eatP("=")) {
            d = this.assign(false);
            if (tg instanceof Ast.Ident id) {
               this.nameAnon(d, id.name);
            }

            simple = false;
            sawDefault = true;
         } else if (!(tg instanceof Ast.Ident)) {
            simple = false;
         }

         if (!sawDefault) {
            length++;
         }

         params.add(tg);
         defaults.add(d);
         if (!this.isP(")")) {
            this.expectP(",");
         }
      }

      this.expectP(")");
      f.params = params.toArray(new Ast.Target[0]);
      f.defaults = defaults.toArray(new Ast.Expr[0]);
      f.length = length;
      if (simple) {
         String[] names = new String[params.size()];

         for (int k = 0; k < names.length; k++) {
            names[k] = ((Ast.Ident)params.get(k)).name;
         }

         f.simpleParams = names;
      }
   }

   private Ast.Expr arrowFunction(boolean isAsync, int start) {
      Parser.FnCtx ctx = new Parser.FnCtx(this.fn, true, isAsync, false, true, this.fn.strict);
      Parser.FnCtx savedFn = this.fn;
      Parser.BlockCtx savedBlk = this.blk;
      this.fn = ctx;
      this.blk = new Parser.BlockCtx(true);
      this.funcCounter++;
      Ast.FuncNode f = new Ast.FuncNode();
      f.isArrow = true;
      f.isAsync = isAsync;
      if (this.isP("(")) {
         this.parseParams(f);
      } else {
         Ast.Ident id = this.ident(this.identifier());
         f.params = new Ast.Target[]{id};
         f.defaults = new Ast.Expr[]{null};
         f.simpleParams = new String[]{id.name};
         f.length = 1;
      }

      if (this.isP("=>") && !this.t.nl) {
         this.advance();
         int end;
         if (this.isP("{")) {
            this.advance();
            this.directives();
            ArrayList<Ast.Stmt> body = new ArrayList<>();

            while (!this.isP("}")) {
               if (this.t.type == 0) {
                  throw this.unexpected();
               }

               body.add(this.statement());
            }

            end = this.t.end;
            this.advance();
            f.body = body.toArray(new Ast.Stmt[0]);
         } else {
            f.exprBody = this.assign(false);
            end = this.prevEnd;
         }

         this.finishFunc(f, ctx, start, end);
         this.fn = savedFn;
         this.blk = savedBlk;
         return new Ast.FuncExpr(f, false);
      } else {
         throw this.unexpected();
      }
   }

   private Ast.Expr expression(boolean noIn) {
      Ast.Expr e = this.assign(noIn);
      if (!this.isP(",")) {
         return e;
      } else {
         ArrayList<Ast.Expr> items = new ArrayList<>();
         items.add(e);

         while (this.eatP(",")) {
            items.add(this.assign(noIn));
         }

         return new Ast.Seq(items.toArray(new Ast.Expr[0]));
      }
   }

   private static int assignOp(String s) {
      switch (s) {
         case "=":
            return 0;
         case "+=":
            return 1;
         case "-=":
            return 2;
         case "*=":
            return 3;
         case "/=":
            return 4;
         case "%=":
            return 5;
         case "**=":
            return 6;
         case "<<=":
            return 18;
         case ">>=":
            return 19;
         case ">>>=":
            return 20;
         case "&=":
            return 15;
         case "|=":
            return 16;
         case "^=":
            return 17;
         case "&&=":
            return 23;
         case "||=":
            return 24;
         case "??=":
            return 25;
         default:
            return -1;
      }
   }

   private boolean arrowAhead(int off) {
      int depth = 0;

      for (int j = this.i + off; j < this.toks.size(); j++) {
         Token k = this.toks.get(j);
         if (k.type == 0) {
            return false;
         }

         if (k.type == 6) {
            String s = k.text;
            if (s.equals("(") || s.equals("[") || s.equals("{")) {
               depth++;
            } else if (s.equals(")") || s.equals("]") || s.equals("}")) {
               if (--depth == 0) {
                  Token nx = j + 1 < this.toks.size() ? this.toks.get(j + 1) : null;
                  return nx != null && nx.is("=>") && !nx.nl;
               }
            }
         }
      }

      return false;
   }

   private Ast.Expr assign(boolean noIn) {
      Token k = this.t;
      if (k.type == 5 && !k.escaped) {
         if (k.text.equals("yield") && this.fn.isGen) {
            return this.yieldExpr(noIn);
         }

         if (k.text.equals("async")) {
            Token n1 = this.peek(1);
            if (!n1.nl) {
               if (n1.type == 5 && this.isIdentifier(n1) && tokIs(this.peek(2), "=>")) {
                  this.advance();
                  return this.arrowFunction(true, k.pos);
               }

               if (tokIs(n1, "(") && this.arrowAhead(1)) {
                  this.advance();
                  return this.arrowFunction(true, k.pos);
               }
            }
         }

         if (this.isIdentifier(k) && tokIs(this.peek(1), "=>") && !this.peek(1).nl) {
            return this.arrowFunction(false, k.pos);
         }
      } else if (k.type == 6 && k.text.equals("(") && this.arrowAhead(0)) {
         return this.arrowFunction(false, k.pos);
      }

      Ast.Expr left = this.conditional(noIn);
      if (this.t.type == 6) {
         int op = assignOp(this.t.text);
         if (op >= 0) {
            Ast.Target tg = this.toTarget(left, op == 0);
            this.advance();
            Ast.Expr right = this.assign(noIn);
            if (tg instanceof Ast.Ident id) {
               this.nameAnon(right, id.name);
            }

            Ast.Assign a = new Ast.Assign(op, tg, right);
            a.line = k.line;
            return a;
         }
      }

      return left;
   }

   private Ast.Expr yieldExpr(boolean noIn) {
      this.advance();
      boolean delegate = false;
      Ast.Expr arg = null;
      if (!this.t.nl && !tokIs(this.t, ")", "]", "}", ",", ";", ":") && this.t.type != 0 && !this.isKw("in") && !this.isKw("of")) {
         if (this.eatP("*")) {
            delegate = true;
         }

         arg = this.assign(noIn);
      }

      return new Ast.Yield(arg, delegate);
   }

   private Ast.Expr conditional(boolean noIn) {
      Ast.Expr c = this.binary(1, noIn);
      if (this.isP("?")) {
         this.advance();
         Ast.Expr a = this.assign(false);
         this.expectP(":");
         Ast.Expr b = this.assign(noIn);
         return new Ast.Cond(c, a, b);
      } else {
         return c;
      }
   }

   private int binPrec(Token k, boolean noIn) {
      if (k.type == 6) {
         String var3 = k.text;
         switch (var3) {
            case "??":
               return 1;
            case "||":
               return 2;
            case "&&":
               return 3;
            case "|":
               return 4;
            case "^":
               return 5;
            case "&":
               return 6;
            case "==":
            case "!=":
            case "===":
            case "!==":
               return 7;
            case "<":
            case ">":
            case "<=":
            case ">=":
               return 8;
            case "<<":
            case ">>":
            case ">>>":
               return 9;
            case "+":
            case "-":
               return 10;
            case "*":
            case "/":
            case "%":
               return 11;
            case "**":
               return 12;
            default:
               return -1;
         }
      } else {
         if (k.type == 5 && !k.escaped) {
            if (k.text.equals("instanceof")) {
               return 8;
            }

            if (k.text.equals("in") && !noIn) {
               return 8;
            }
         }

         return -1;
      }
   }

   private static int binOp(String s) {
      switch (s) {
         case "+":
            return 1;
         case "-":
            return 2;
         case "*":
            return 3;
         case "/":
            return 4;
         case "%":
            return 5;
         case "**":
            return 6;
         case "==":
            return 7;
         case "!=":
            return 8;
         case "===":
            return 9;
         case "!==":
            return 10;
         case "<":
            return 11;
         case ">":
            return 12;
         case "<=":
            return 13;
         case ">=":
            return 14;
         case "&":
            return 15;
         case "|":
            return 16;
         case "^":
            return 17;
         case "<<":
            return 18;
         case ">>":
            return 19;
         case ">>>":
            return 20;
         case "in":
            return 21;
         case "instanceof":
            return 22;
         case "&&":
            return 23;
         case "||":
            return 24;
         default:
            return 25;
      }
   }

   private Ast.Expr binary(int minPrec, boolean noIn) {
      Ast.Expr left;
      if (this.t.type == 7 && this.peek(1).type == 5 && this.peek(1).text.equals("in") && !noIn) {
         PrivateName pn = PrivateName.of(this.t.text);
         int line = this.t.line;
         this.advance();
         int prec = this.binPrec(this.t, noIn);
         this.advance();
         Ast.Expr right = this.binary(prec + 1, noIn);
         left = new Ast.PrivateIn(pn, right);
         left.line = line;
      } else {
         left = this.unary();
      }

      while (true) {
         int prec = this.binPrec(this.t, noIn);
         if (prec < 0 || prec < minPrec) {
            return left;
         }

         String op = this.t.text;
         int line = this.t.line;
         this.advance();
         Ast.Expr right = this.binary(op.equals("**") ? prec : prec + 1, noIn);
         int code = binOp(op);
         Ast.Expr e = (Ast.Expr)(code >= 23 ? new Ast.Logical(code, left, right) : new Ast.Binary(code, left, right));
         e.line = line;
         left = e;
      }
   }

   private Ast.Expr unary() {
      Token k = this.t;
      if (k.type == 6) {
         String var2 = k.text;
         switch (var2) {
            case "!":
               this.advance();
               return new Ast.Unary(1, this.unary());
            case "-": {
               this.advance();
               Ast.Expr e = this.unary();
               if (e instanceof Ast.Lit l && l.v instanceof Double d) {
                  return new Ast.Lit(-d);
               }

               return new Ast.Unary(2, e);
            }
            case "+":
               this.advance();
               return new Ast.Unary(3, this.unary());
            case "~":
               this.advance();
               return new Ast.Unary(4, this.unary());
            case "++":
            case "--": {
               this.advance();
               Ast.Expr e = this.unary();
               Ast.Update u = new Ast.Update(this.toTarget(e, false), true, k.text.equals("++") ? 1.0 : -1.0);
               u.line = k.line;
               return u;
            }
         }
      } else if (k.type == 5 && !k.escaped) {
         String var8 = k.text;
         switch (var8) {
            case "typeof":
               this.advance();
               return new Ast.Unary(5, this.unary());
            case "void":
               this.advance();
               return new Ast.Unary(6, this.unary());
            case "delete":
               this.advance();
               Ast.Unary u = new Ast.Unary(7, this.unary());
               u.strict = this.fn.strict;
               return u;
            case "await":
               if (this.fn.isAsync) {
                  this.advance();
                  this.fn.hasAwait = true;
                  return new Ast.Await(this.unary());
               }
         }
      }

      return this.postfix();
   }

   private Ast.Expr postfix() {
      Ast.Expr e = this.leftHandSide();
      if (this.t.type == 6 && (this.t.text.equals("++") || this.t.text.equals("--")) && !this.t.nl) {
         int line = this.t.line;
         Ast.Target tg = this.toTarget(e, false);
         boolean inc = this.t.text.equals("++");
         this.advance();
         Ast.Update u = new Ast.Update(tg, false, inc ? 1.0 : -1.0);
         u.line = line;
         return u;
      } else {
         return e;
      }
   }

   private String sourceText(int start, int end) {
      String s = this.src.substring(Math.max(0, Math.min(start, this.src.length())), Math.max(0, Math.min(end, this.src.length())));
      s = s.replaceAll("\\s+", " ");
      return s.length() > 60 ? s.substring(0, 57) + "..." : s;
   }

   private Ast.Expr leftHandSide() {
      int start = this.t.pos;
      Ast.Expr e;
      if (this.isKw("new")) {
         e = this.newExpr();
      } else {
         e = this.primary();
      }

      return this.callTail(e, true, start);
   }

   private Ast.Expr newExpr() {
      int start = this.t.pos;
      int line = this.t.line;
      this.advance();
      if (this.isP(".")) {
         this.advance();
         if (!this.t.isName("target")) {
            throw this.unexpected();
         } else {
            this.advance();
            return new Ast.NewTarget();
         }
      } else {
         int calleeStart = this.t.pos;
         Ast.Expr callee = this.isKw("new") ? this.newExpr() : this.primary();
         callee = this.callTail(callee, false, calleeStart);
         String text = Ast.describe(callee);
         Ast.Expr[] args = Ast.NO_EXPRS;
         boolean spread = false;
         if (this.isP("(")) {
            ArrayList<Ast.Expr> list = new ArrayList<>();
            spread = this.arguments(list);
            args = list.toArray(new Ast.Expr[0]);
         }

         Ast.New n = new Ast.New(callee, args, spread, text);
         n.line = line;
         if (start < 0) {
            throw this.unexpected();
         } else {
            return n;
         }
      }
   }

   private boolean arguments(List<Ast.Expr> out) {
      this.expectP("(");
      boolean spread = false;

      while (!this.isP(")")) {
         if (this.eatP("...")) {
            out.add(new Ast.Spread(this.assign(false)));
            spread = true;
         } else {
            out.add(this.assign(false));
         }

         if (!this.isP(")")) {
            this.expectP(",");
         }
      }

      this.expectP(")");
      return spread;
   }

   private Ast.Expr callTail(Ast.Expr e, boolean allowCall, int start) {
      boolean chain = false;

      while (true) {
         Token k = this.t;
         if (k.type == 6) {
            if (k.text.equals(".")) {
               this.advance();
               e = this.dotMember(e, false);
            } else if (k.text.equals("?.")) {
               if (!allowCall) {
                  throw this.err("Invalid optional chain from new expression");
               }

               chain = true;
               this.advance();
               if (this.isP("(")) {
                  ArrayList<Ast.Expr> list = new ArrayList<>();
                  boolean spread = this.arguments(list);
                  Ast.Call c = new Ast.Call(e, list.toArray(new Ast.Expr[0]), spread, true, Ast.describe(e));
                  c.strict = this.fn.strict;
                  c.line = k.line;
                  e = c;
               } else if (this.isP("[")) {
                  this.advance();
                  Ast.Expr key = this.expression(false);
                  this.expectP("]");
                  e = this.member(e, key, true);
               } else {
                  e = this.dotMember(e, true);
               }
            } else if (k.text.equals("[")) {
               this.advance();
               Ast.Expr key = this.expression(false);
               this.expectP("]");
               e = this.member(e, key, false);
            } else {
               if (!k.text.equals("(") || !allowCall) {
                  break;
               }

               String text = Ast.describe(e);
               ArrayList<Ast.Expr> list = new ArrayList<>();
               boolean spread = this.arguments(list);
               Ast.Call c = new Ast.Call(e, list.toArray(new Ast.Expr[0]), spread, false, text);
               c.strict = this.fn.strict;
               c.line = k.line;
               e = c;
            }
         } else {
            if (k.type != 3) {
               break;
            }

            this.advance();
            String[] cooked = k.cooked.toArray(new String[0]);
            String[] raws = k.raws.toArray(new String[0]);
            Ast.Expr[] exprs = new Ast.Expr[k.exprs.size()];

            for (int j = 0; j < exprs.length; j++) {
               exprs[j] = this.subExpression(k.exprs.get(j));
            }

            e = new Ast.TaggedTemplate(e, cooked, raws, exprs);
         }
      }

      return (Ast.Expr)(chain ? new Ast.OptChain(e) : e);
   }

   private Ast.Expr dotMember(Ast.Expr obj, boolean optional) {
      Token k = this.t;
      Object key;
      if (k.type == 5) {
         key = k.text;
      } else {
         if (k.type != 7) {
            throw this.unexpected();
         }

         key = PrivateName.of(k.text);
      }

      this.advance();
      Ast.Member m = new Ast.Member(obj, key, null, optional);
      m.strict = this.fn.strict;
      m.line = k.line;
      return m;
   }

   private Ast.Expr member(Ast.Expr obj, Ast.Expr key, boolean optional) {
      Ast.Member m;
      if (key instanceof Ast.Lit l && l.v instanceof String s && Js.arrayIndex(s) < 0) {
         m = new Ast.Member(obj, s, null, optional);
      } else {
         m = new Ast.Member(obj, null, key, optional);
      }

      m.strict = this.fn.strict;
      m.line = this.t.line;
      return m;
   }

   private Ast.Expr subExpression(List<Token> sub) {
      List<Token> savedToks = this.toks;
      int savedI = this.i;
      Token savedT = this.t;
      int savedPrev = this.prevEnd;
      this.toks = sub;
      this.i = 0;
      this.t = sub.get(0);

      Ast.Expr var7;
      try {
         Ast.Expr e = this.expression(false);
         if (this.t.type != 0) {
            throw this.unexpected();
         }

         var7 = e;
      } finally {
         this.toks = savedToks;
         this.i = savedI;
         this.t = savedT;
         this.prevEnd = savedPrev;
      }

      return var7;
   }

   private Ast.Expr primary() {
      Token k = this.t;
      int line = k.line;
      switch (k.type) {
         case 1:
            this.advance();
            return new Ast.Lit(k.num);
         case 2:
            this.advance();
            return new Ast.Lit(k.text);
         case 3:
            this.advance();
            String[] strs = new String[k.cooked.size()];

            for (int j = 0; j < strs.length; j++) {
               String c = k.cooked.get(j);
               if (c == null) {
                  throw this.err("Invalid escape sequence in template");
               }

               strs[j] = c;
            }

            Ast.Expr[] exprs = new Ast.Expr[k.exprs.size()];

            for (int j = 0; j < exprs.length; j++) {
               exprs[j] = this.subExpression(k.exprs.get(j));
            }

            return new Ast.TemplateLit(strs, exprs);
         case 4:
            this.advance();
            return new Ast.RegexLit(k.text, k.flags);
         case 5:
            if (!k.escaped) {
               String var8 = k.text;
               switch (var8) {
                  case "this":
                     this.advance();
                     return new Ast.This();
                  case "null":
                     this.advance();
                     return new Ast.Lit(Js.NULL);
                  case "true":
                     this.advance();
                     return new Ast.Lit(Boolean.TRUE);
                  case "false":
                     this.advance();
                     return new Ast.Lit(Boolean.FALSE);
                  case "function":
                     int start = k.pos;
                     this.advance();
                     return this.functionExpr(false, start);
                  case "async":
                     if (this.peek(1).isName("function") && !this.peek(1).nl) {
                        int startx = k.pos;
                        this.advance();
                        this.advance();
                        return this.functionExpr(true, startx);
                     }
                     break;
                  case "class":
                     return this.classExpr();
                  case "super":
                     this.advance();
                     if (this.isP("(")) {
                        ArrayList<Ast.Expr> list = new ArrayList<>();
                        boolean spread = this.arguments(list);
                        Ast.SuperCall sc = new Ast.SuperCall(list.toArray(new Ast.Expr[0]), spread);
                        sc.line = line;
                        return sc;
                     }

                     Ast.SuperMember sm;
                     if (this.eatP(".")) {
                        if (this.t.type != 5) {
                           throw this.unexpected();
                        }

                        sm = new Ast.SuperMember(this.t.text, null);
                        this.advance();
                     } else {
                        if (!this.eatP("[")) {
                           throw this.err("'super' keyword unexpected here");
                        }

                        Ast.Expr key = this.expression(false);
                        this.expectP("]");
                        sm = new Ast.SuperMember(null, key);
                     }

                     sm.strict = this.fn.strict;
                     return sm;
                  case "import":
                     throw this.err("Cannot use import outside a module");
                  case "undefined":
                     this.advance();
                     return new Ast.Lit(Js.UNDEFINED);
               }
            }

            if (!this.isIdentifier(k)) {
               throw this.unexpected();
            }

            this.advance();
            return this.ident(k.text);
         case 6:
            if (k.text.equals("(")) {
               this.advance();
               Ast.Expr e = this.expression(false);
               this.expectP(")");
               return e;
            } else if (k.text.equals("[")) {
               return this.arrayLiteral();
            } else {
               if (k.text.equals("{")) {
                  return this.objectLiteral();
               }

               throw this.unexpected();
            }
         default:
            throw this.unexpected();
      }
   }

   private Ast.Expr functionExpr(boolean isAsync, int start) {
      boolean gen = this.eatP("*");
      String name = null;
      if (!this.isP("(")) {
         Parser.FnCtx tmp = new Parser.FnCtx(this.fn, false, isAsync, gen, true, this.fn.strict);
         Parser.FnCtx saved = this.fn;
         this.fn = tmp;

         try {
            name = this.identifier();
         } finally {
            this.fn = saved;
         }
      }

      Ast.FuncNode f = this.functionRest(name, start, false, isAsync, gen, false);
      return new Ast.FuncExpr(f, name != null);
   }

   private Ast.Expr arrayLiteral() {
      this.expectP("[");
      ArrayList<Ast.Expr> elems = new ArrayList<>();
      boolean spread = false;

      while (!this.isP("]")) {
         if (this.isP(",")) {
            this.advance();
            elems.add(null);
         } else {
            if (this.eatP("...")) {
               elems.add(new Ast.Spread(this.assign(false)));
               spread = true;
            } else {
               elems.add(this.assign(false));
            }

            if (!this.isP("]")) {
               this.expectP(",");
            }
         }
      }

      this.expectP("]");
      return new Ast.ArrayLit(elems.toArray(new Ast.Expr[0]), spread);
   }

   private boolean nextStartsKey(Token n1) {
      return !tokIs(n1, "(", ":", ",", "}", "=", ";") && n1.type != 0;
   }

   private void propertyKey() {
      this.pkConst = null;
      this.pkExpr = null;
      this.pkIdent = false;
      Token k = this.t;
      switch (k.type) {
         case 1:
            this.pkConst = NumFmt.toString(k.num);
            this.advance();
            return;
         case 2:
            this.pkConst = k.text;
            this.advance();
            return;
         case 3:
         case 4:
         case 6:
         default:
            if (this.isP("[")) {
               this.advance();
               this.pkExpr = this.assign(false);
               this.expectP("]");
               return;
            }

            throw this.unexpected();
         case 5:
            this.pkConst = k.text;
            this.pkIdent = true;
            this.advance();
            return;
         case 7:
            this.pkConst = PrivateName.of(k.text);
            this.advance();
      }
   }

   private Ast.Expr objectLiteral() {
      this.expectP("{");
      ArrayList<Ast.PropDef> props = new ArrayList<>();

      while (!this.isP("}")) {
         Ast.PropDef p = new Ast.PropDef();
         if (this.eatP("...")) {
            p.kind = 3;
            p.value = this.assign(false);
         } else {
            int mstart = this.t.pos;
            boolean isAsync = false;
            boolean isGen = false;
            int kind = 0;
            if (this.isKw("async") && this.nextStartsKey(this.peek(1)) && !this.peek(1).nl) {
               isAsync = true;
               this.advance();
            }

            if (this.isP("*")) {
               isGen = true;
               this.advance();
            }

            if (!isAsync && !isGen && (this.isKw("get") || this.isKw("set")) && this.nextStartsKey(this.peek(1))) {
               kind = this.isKw("get") ? 1 : 2;
               this.advance();
            }

            Token keyTok = this.t;
            this.propertyKey();
            p.keyConst = this.pkConst;
            p.keyExpr = this.pkExpr;
            boolean ident = this.pkIdent;
            if (kind == 1 || kind == 2) {
               p.kind = kind;
               p.fn = this.functionRest(p.keyConst == null ? "" : String.valueOf(p.keyConst), mstart, true, false, false, false);
            } else if (this.isP("(")) {
               p.kind = 5;
               p.fn = this.functionRest(p.keyConst == null ? "" : String.valueOf(p.keyConst), mstart, true, isAsync, isGen, false);
            } else {
               if (isAsync || isGen) {
                  throw this.unexpected();
               }

               if (this.eatP(":")) {
                  p.value = this.assign(false);
                  if (p.keyConst instanceof String ks) {
                     this.nameAnon(p.value, ks);
                     if (ks.equals("__proto__")) {
                        p.kind = 4;
                     }
                  }
               } else {
                  if (!ident || !this.isIdentifier(keyTok)) {
                     throw this.unexpected();
                  }

                  Ast.Ident id = this.ident(keyTok.text);
                  if (this.isP("=")) {
                     this.advance();
                     Ast.Expr d = this.assign(false);
                     this.nameAnon(d, id.name);
                     p.value = new Parser.CoverInit(id, d);
                  } else {
                     p.value = id;
                  }
               }
            }
         }

         props.add(p);
         if (!this.isP("}")) {
            this.expectP(",");
         }
      }

      this.expectP("}");
      return new Ast.ObjectLit(props.toArray(new Ast.PropDef[0]));
   }

   private Ast.ClassExpr classExpr() {
      int start = this.t.pos;
      this.advance();
      String name = null;
      if (this.t.type == 5 && !this.isKw("extends") && this.isIdentifier(this.t)) {
         name = this.t.text;
         this.advance();
      }

      Ast.ClassNode cn = new Ast.ClassNode();
      cn.name = name;
      cn.source = this.src;
      cn.start = start;
      boolean savedStrict = this.fn.strict;
      this.fn.strict = true;
      this.funcCounter++;
      if (this.eatKw("extends")) {
         cn.superClass = this.leftHandSide();
      }

      this.expectP("{");
      ArrayList<Ast.ClassMember> members = new ArrayList<>();
      Ast.FuncNode ctor = null;

      while (!this.isP("}")) {
         if (!this.eatP(";")) {
            Ast.ClassMember m = new Ast.ClassMember();
            int mstart = this.t.pos;
            boolean isStatic = false;
            if (this.isKw("static") && !tokIs(this.peek(1), "(", "=", ";", "}")) {
               this.advance();
               isStatic = true;
               if (this.isP("{")) {
                  m.kind = 4;
                  m.isStatic = true;
                  m.fn = this.staticBlock(mstart);
                  members.add(m);
                  continue;
               }
            }

            m.isStatic = isStatic;
            boolean isAsync = false;
            boolean isGen = false;
            int kind = 0;
            if (this.isKw("async") && this.nextStartsKey(this.peek(1)) && !this.peek(1).nl) {
               isAsync = true;
               this.advance();
            }

            if (this.isP("*")) {
               isGen = true;
               this.advance();
            }

            if (!isAsync && !isGen && (this.isKw("get") || this.isKw("set")) && this.nextStartsKey(this.peek(1))) {
               kind = this.isKw("get") ? 1 : 2;
               this.advance();
            }

            this.propertyKey();
            m.keyConst = this.pkConst;
            m.keyExpr = this.pkExpr;
            if (this.isP("(")) {
               boolean isCtor = !isStatic && kind == 0 && "constructor".equals(m.keyConst) && !isAsync && !isGen;
               m.kind = kind;
               Ast.FuncNode f = this.functionRest(m.keyConst == null ? "" : String.valueOf(m.keyConst), mstart, !isCtor, isAsync, isGen, isCtor);
               if (isCtor) {
                  f.isClassCtor = true;
                  f.isDerived = cn.superClass != null;
                  f.isMethod = false;
                  f.name = name == null ? "" : name;
                  ctor = f;
                  continue;
               }

               m.fn = f;
            } else {
               m.kind = 3;
               if (this.eatP("=")) {
                  m.value = this.fieldInit();
                  if (m.keyConst instanceof String ks) {
                     this.nameAnon(m.value, ks);
                  }
               }

               if (!this.eatP(";") && !this.isP("}") && !this.t.nl) {
                  throw this.unexpected();
               }
            }

            members.add(m);
         }
      }

      cn.end = this.t.end;
      this.advance();
      this.fn.strict = savedStrict;
      cn.members = members.toArray(new Ast.ClassMember[0]);
      cn.ctor = ctor != null ? ctor : this.defaultCtor(name, cn.superClass != null);
      cn.ctor.source = this.src;
      cn.ctor.start = start;
      cn.ctor.end = cn.end;
      return new Ast.ClassExpr(cn);
   }

   private Ast.FuncNode defaultCtor(String name, boolean derived) {
      Ast.FuncNode f = new Ast.FuncNode();
      f.name = name == null ? "" : name;
      f.isClassCtor = true;
      f.isDerived = derived;
      f.strict = true;
      if (derived) {
         Ast.Ident args = new Ast.Ident("args");
         args.strict = true;
         f.params = new Ast.Target[]{args};
         f.defaults = new Ast.Expr[]{null};
         f.restIndex = 0;
         Ast.Ident use = new Ast.Ident("args");
         use.strict = true;
         f.body = new Ast.Stmt[]{new Ast.ExprStmt(new Ast.SuperCall(new Ast.Expr[]{new Ast.Spread(use)}, true))};
      } else {
         f.simpleParams = new String[0];
      }

      return f;
   }

   private Ast.Expr fieldInit() {
      Parser.FnCtx ctx = new Parser.FnCtx(this.fn, false, false, false, true, true);
      Parser.FnCtx savedFn = this.fn;
      Parser.BlockCtx savedBlk = this.blk;
      this.fn = ctx;
      this.blk = new Parser.BlockCtx(true);

      Ast.Expr var4;
      try {
         var4 = this.assign(false);
      } finally {
         this.fn = savedFn;
         this.blk = savedBlk;
      }

      return var4;
   }

   private Ast.FuncNode staticBlock(int start) {
      Parser.FnCtx ctx = new Parser.FnCtx(this.fn, false, false, false, true, true);
      Parser.FnCtx savedFn = this.fn;
      Parser.BlockCtx savedBlk = this.blk;
      this.fn = ctx;
      this.blk = new Parser.BlockCtx(true);
      this.funcCounter++;
      Ast.FuncNode f = new Ast.FuncNode();
      f.isMethod = true;
      f.simpleParams = new String[0];
      this.expectP("{");
      ArrayList<Ast.Stmt> body = new ArrayList<>();

      while (!this.isP("}")) {
         if (this.t.type == 0) {
            throw this.unexpected();
         }

         body.add(this.statement());
      }

      int end = this.t.end;
      this.advance();
      f.body = body.toArray(new Ast.Stmt[0]);
      this.finishFunc(f, ctx, start, end);
      this.fn = savedFn;
      this.blk = savedBlk;
      return f;
   }

   private Ast.Target toTarget(Ast.Expr e, boolean allowPattern) {
      if (e instanceof Ast.Ident id) {
         return id;
      } else if (e instanceof Ast.Member m) {
         return m;
      } else if (e instanceof Ast.SuperMember sm) {
         return sm;
      } else if (allowPattern && e instanceof Ast.ArrayLit al) {
         ArrayList<Ast.Target> elems = new ArrayList<>();
         ArrayList<Ast.Expr> defaults = new ArrayList<>();
         Ast.Target rest = null;

         for (int j = 0; j < al.elems.length; j++) {
            Ast.Expr el = al.elems[j];
            if (el == null) {
               elems.add(null);
               defaults.add(null);
            } else if (el instanceof Ast.Spread sp) {
               if (j != al.elems.length - 1) {
                  throw this.err("Rest element must be last element");
               }

               rest = this.toTarget(sp.e, true);
            } else if (el instanceof Ast.Assign a && a.op == 0) {
               elems.add(a.target);
               defaults.add(a.value);
            } else {
               elems.add(this.toTarget(el, true));
               defaults.add(null);
            }
         }

         return new Ast.ArrayPattern(elems.toArray(new Ast.Target[0]), defaults.toArray(new Ast.Expr[0]), rest);
      } else if (allowPattern && e instanceof Ast.ObjectLit ol) {
         ArrayList<Ast.PatProp> props = new ArrayList<>();
         Ast.Target rest = null;

         for (Ast.PropDef p : ol.props) {
            if (p.kind == 3) {
               rest = this.toTarget(p.value, true);
            } else {
               if (p.kind != 0 && p.kind != 4) {
                  throw this.err("Invalid destructuring assignment target");
               }

               Ast.PatProp pp = new Ast.PatProp();
               pp.keyConst = p.keyConst;
               pp.keyExpr = p.keyExpr;
               if (p.value instanceof Parser.CoverInit ci) {
                  pp.target = ci.id;
                  pp.dflt = ci.dflt;
               } else if (p.value instanceof Ast.Assign a && a.op == 0) {
                  pp.target = a.target;
                  pp.dflt = a.value;
               } else {
                  pp.target = this.toTarget(p.value, true);
               }

               props.add(pp);
            }
         }

         return new Ast.ObjectPattern(props.toArray(new Ast.PatProp[0]), rest);
      } else {
         throw this.err("Invalid left-hand side in assignment");
      }
   }

   private static final class BlockCtx {
      final boolean fnTop;
      final ArrayList<String> names = new ArrayList<>();
      final ArrayList<Boolean> consts = new ArrayList<>();
      final ArrayList<Ast.FuncDecl> funcs = new ArrayList<>();

      BlockCtx(boolean fnTop) {
         this.fnTop = fnTop;
      }

      void addLex(String n, boolean isConst, int line) {
         if (this.names.contains(n)) {
            throw new JsSyntaxError("Identifier '" + n + "' has already been declared", line);
         } else {
            this.names.add(n);
            this.consts.add(isConst);
         }
      }

      String[] nameArray() {
         return this.names.toArray(new String[0]);
      }

      boolean[] constArray() {
         boolean[] r = new boolean[this.consts.size()];

         for (int i = 0; i < r.length; i++) {
            r[i] = this.consts.get(i);
         }

         return r;
      }

      Ast.FuncDecl[] funcArray() {
         return this.funcs.toArray(new Ast.FuncDecl[0]);
      }
   }

   private static final class CoverInit extends Ast.Expr {
      final Ast.Ident id;
      final Ast.Expr dflt;

      CoverInit(Ast.Ident id, Ast.Expr dflt) {
         this.id = id;
         this.dflt = dflt;
      }

      @Override
      Object eval(Scope s) {
         throw Js.syntaxError("Invalid shorthand property initializer");
      }
   }

   private static final class FnCtx {
      final Parser.FnCtx parent;
      final boolean isArrow;
      final boolean isAsync;
      final boolean isGen;
      final boolean isFunction;
      boolean strict;
      boolean usesArgs;
      boolean hasAwait;
      int loops;
      int switches;
      final ArrayList<String> labels = new ArrayList<>();
      final LinkedHashSet<String> vars = new LinkedHashSet<>();

      FnCtx(Parser.FnCtx parent, boolean isArrow, boolean isAsync, boolean isGen, boolean isFunction, boolean strict) {
         this.parent = parent;
         this.isArrow = isArrow;
         this.isAsync = isAsync;
         this.isGen = isGen;
         this.isFunction = isFunction;
         this.strict = strict;
      }
   }
}
