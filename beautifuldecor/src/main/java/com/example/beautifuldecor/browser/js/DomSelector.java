package com.example.beautifuldecor.browser.js;

import com.example.beautifuldecor.browser.Node;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class DomSelector {
   private DomSelector() {
   }

   static DomSelector.Sel[] parse(DomHost h, String text) {
      DomSelector.P p = new DomSelector.P(h, text);
      List<DomSelector.Sel> list = new ArrayList<>();
      p.ws();

      while (true) {
         list.add(complex(p, false));
         p.ws();
         if (!p.more()) {
            return list.toArray(new DomSelector.Sel[0]);
         }

         if (p.peek() != ',') {
            throw p.error();
         }

         p.i++;
         p.ws();
      }
   }

   private static DomSelector.Sel complex(DomSelector.P p, boolean relative) {
      List<DomSelector.Compound> parts = new ArrayList<>();
      List<Character> combs = new ArrayList<>();
      if (relative) {
         DomSelector.Compound scope = new DomSelector.Compound();
         DomSelector.Pseudo ps = new DomSelector.Pseudo();
         ps.name = "scope";
         scope.pseudos.add(ps);
         parts.add(scope);
         char c = ' ';
         if (p.more() && (p.peek() == '>' || p.peek() == '+' || p.peek() == '~')) {
            c = p.peek();
            p.i++;
            p.ws();
         }

         combs.add(c);
      }

      parts.add(compound(p));

      while (true) {
         int save = p.i;

         boolean space;
         for (space = false; p.more() && Character.isWhitespace(p.peek()); space = true) {
            p.i++;
         }

         if (!p.more()) {
            break;
         }

         char c = p.peek();
         if (c == ',' || c == ')') {
            break;
         }

         char comb;
         if (c != '>' && c != '+' && c != '~') {
            if (!space) {
               p.i = save;
               throw p.error();
            }

            comb = ' ';
         } else {
            comb = c;
            p.i++;
            p.ws();
         }

         combs.add(comb);
         parts.add(compound(p));
      }

      DomSelector.Sel s = new DomSelector.Sel();
      s.parts = parts.toArray(new DomSelector.Compound[0]);
      s.combs = new char[combs.size()];

      for (int i = 0; i < s.combs.length; i++) {
         s.combs[i] = combs.get(i);
      }

      return s;
   }

   private static DomSelector.Compound compound(DomSelector.P p) {
      DomSelector.Compound c = new DomSelector.Compound();
      boolean any = false;
      if (p.more()) {
         char ch = p.peek();
         if (ch == '*') {
            p.i++;
            c.tag = "*";
            any = true;
         } else if (DomSelector.P.identStart(ch) && ch != '\\' || ch == '\\') {
            c.tag = p.ident().toLowerCase(Locale.ROOT);
            any = true;
         }
      }

      for (; p.more(); any = true) {
         char ch = p.peek();
         if (ch == '#') {
            p.i++;
            c.id = p.ident();
         } else if (ch == '.') {
            p.i++;
            c.classes.add(p.ident());
         } else if (ch == '[') {
            p.i++;
            c.attrs.add(attrTest(p));
         } else {
            if (ch != ':') {
               break;
            }

            p.i++;
            if (p.more() && p.peek() == ':') {
               p.i++;
               p.ident();
               if (p.more() && p.peek() == '(') {
                  skipParens(p);
               }

               c.never = true;
            } else {
               c.pseudos.add(pseudo(p, c));
            }
         }
      }

      if (!any) {
         throw p.error();
      } else {
         return c;
      }
   }

   private static void skipParens(DomSelector.P p) {
      int depth = 0;

      while (p.more()) {
         char c = p.peek();
         p.i++;
         if (c == '(') {
            depth++;
         } else if (c == ')') {
            if (--depth == 0) {
               return;
            }
         }
      }

      throw p.error();
   }

   private static DomSelector.AttrTest attrTest(DomSelector.P p) {
      DomSelector.AttrTest t = new DomSelector.AttrTest();
      p.ws();
      t.name = p.ident().toLowerCase(Locale.ROOT);
      p.ws();
      if (!p.more()) {
         throw p.error();
      } else {
         char c = p.peek();
         if (c == ']') {
            p.i++;
            t.op = 0;
            return t;
         } else {
            if (c == '=') {
               t.op = '=';
               p.i++;
            } else {
               if ("~|^$*".indexOf(c) < 0 || p.i + 1 >= p.s.length() || p.s.charAt(p.i + 1) != '=') {
                  throw p.error();
               }

               t.op = c;
               p.i += 2;
            }

            p.ws();
            if (!p.more()) {
               throw p.error();
            } else {
               t.val = p.peek() != '"' && p.peek() != '\'' ? p.ident() : p.quoted();
               p.ws();
               if (!p.more() || p.peek() != 'i' && p.peek() != 'I') {
                  if (p.more() && (p.peek() == 's' || p.peek() == 'S')) {
                     p.i++;
                     p.ws();
                  }
               } else {
                  t.ci = true;
                  p.i++;
                  p.ws();
               }

               if (p.more() && p.peek() == ']') {
                  p.i++;
                  return t;
               } else {
                  throw p.error();
               }
            }
         }
      }
   }

   private static DomSelector.Pseudo pseudo(DomSelector.P p, DomSelector.Compound owner) {
      DomSelector.Pseudo ps = new DomSelector.Pseudo();
      ps.name = p.ident().toLowerCase(Locale.ROOT);
      boolean paren = p.more() && p.peek() == '(';
      String var4 = ps.name;
      switch (var4) {
         case "before":
         case "after":
         case "first-line":
         case "first-letter":
            owner.never = true;
            return ps;
         default:
            if (!paren) {
               var4 = ps.name;
               switch (var4) {
                  case "first-child":
                  case "last-child":
                  case "only-child":
                  case "first-of-type":
                  case "last-of-type":
                  case "only-of-type":
                  case "empty":
                  case "root":
                  case "checked":
                  case "disabled":
                  case "enabled":
                  case "required":
                  case "optional":
                  case "read-only":
                  case "read-write":
                  case "focus":
                  case "hover":
                  case "active":
                  case "visited":
                  case "link":
                  case "any-link":
                  case "target":
                  case "focus-within":
                  case "focus-visible":
                  case "placeholder-shown":
                  case "indeterminate":
                  case "default":
                  case "valid":
                  case "invalid":
                  case "in-range":
                  case "out-of-range":
                  case "scope":
                  case "defined":
                  case "fullscreen":
                  case "first":
                  case "left":
                  case "right":
                  case "selected":
                  case "visible":
                  case "hidden":
                     if (!ps.name.equals("selected") && !ps.name.equals("visible") && !ps.name.equals("hidden")) {
                        return ps;
                     }

                     throw p.error();
                  default:
                     throw p.error();
               }
            } else {
               p.i++;
               p.ws();
               var4 = ps.name;
               label270:
               switch (var4) {
                  case "not":
                  case "is":
                  case "where":
                  case "matches":
                  case "-webkit-any":
                  case "-moz-any":
                  case "has":
                     boolean rel = ps.name.equals("has");
                     List<DomSelector.Sel> list = new ArrayList<>();

                     while (true) {
                        p.ws();
                        list.add(complex(p, rel));
                        p.ws();
                        if (!p.more() || p.peek() != ',') {
                           ps.args = list.toArray(new DomSelector.Sel[0]);
                           break label270;
                        }

                        p.i++;
                     }
                  case "nth-child":
                  case "nth-last-child":
                  case "nth-of-type":
                  case "nth-last-of-type":
                     int end = p.i;

                     for (int depth = 1; end < p.s.length() && depth > 0; end++) {
                        char c = p.s.charAt(end);
                        if (c == '(') {
                           depth++;
                        } else if (c == ')') {
                           if (--depth == 0) {
                              break;
                           }
                        }
                     }

                     String expr = p.s.substring(p.i, end).trim().toLowerCase(Locale.ROOT);
                     int of = expr.indexOf(" of ");
                     if (of >= 0) {
                        expr = expr.substring(0, of).trim();
                     }

                     int[] ab = nth(expr);
                     if (ab == null) {
                        throw p.error();
                     }

                     ps.a = ab[0];
                     ps.b = ab[1];
                     p.i = end;
                     break;
                  case "lang":
                  case "dir":
                     int langEnd = p.s.indexOf(41, p.i);
                     if (langEnd < 0) {
                        throw p.error();
                     }

                     ps.args = null;
                     p.i = langEnd;
                     owner.never = ps.name.equals("lang") ? owner.never : owner.never;
                     break;
                  default:
                     throw p.error();
               }

               p.ws();
               if (p.more() && p.peek() == ')') {
                  p.i++;
                  return ps;
               } else {
                  throw p.error();
               }
            }
      }
   }

   static int[] nth(String e) {
      String s = e.replace(" ", "");
      if (s.equals("odd")) {
         return new int[]{2, 1};
      } else if (s.equals("even")) {
         return new int[]{2, 0};
      } else {
         try {
            int n = s.indexOf(110);
            if (n < 0) {
               return new int[]{0, Integer.parseInt(s)};
            } else {
               String as = s.substring(0, n);
               int a = !as.isEmpty() && !as.equals("+") ? (as.equals("-") ? -1 : Integer.parseInt(as)) : 1;
               String bs = s.substring(n + 1);
               int b = bs.isEmpty() ? 0 : Integer.parseInt(bs.startsWith("+") ? bs.substring(1) : bs);
               return new int[]{a, b};
            }
         } catch (NumberFormatException ignored) {
            return null;
         }
      }
   }

   static boolean matches(DomHost h, Node el, DomSelector.Sel[] list, Node scope) {
      for (DomSelector.Sel s : list) {
         if (match(h, el, s, s.parts.length - 1, scope)) {
            return true;
         }
      }

      return false;
   }

   private static boolean match(DomHost h, Node el, DomSelector.Sel s, int idx, Node scope) {
      if (!compoundMatches(h, el, s.parts[idx], scope)) {
         return false;
      } else if (idx == 0) {
         return true;
      } else {
         switch (s.combs[idx - 1]) {
            case '+':
               Node prev = prevElement(el);
               return prev != null && match(h, prev, s, idx - 1, scope);
            case '>':
               Node px = el.parent;
               return px != null && px.isElement() && match(h, px, s, idx - 1, scope);
            case '~':
               for (Node q = prevElement(el); q != null; q = prevElement(q)) {
                  if (match(h, q, s, idx - 1, scope)) {
                     return true;
                  }
               }

               return false;
            default:
               for (Node p = el.parent; p != null; p = p.parent) {
                  if (p.isElement() && match(h, p, s, idx - 1, scope)) {
                     return true;
                  }
               }

               return false;
         }
      }
   }

   static Node prevElement(Node n) {
      if (n.parent == null) {
         return null;
      } else {
         List<Node> sib = n.parent.children;
         int i = n.parent.indexOfChild(n);

         for (int k = i - 1; k >= 0; k--) {
            if (sib.get(k).isElement()) {
               return sib.get(k);
            }
         }

         return null;
      }
   }

   static Node nextElement(Node n) {
      if (n.parent == null) {
         return null;
      } else {
         List<Node> sib = n.parent.children;
         int i = n.parent.indexOfChild(n);

         for (int k = i + 1; k < sib.size(); k++) {
            if (sib.get(k).isElement()) {
               return sib.get(k);
            }
         }

         return null;
      }
   }

   private static boolean compoundMatches(DomHost h, Node el, DomSelector.Compound c, Node scope) {
      if (!c.never && el.isElement()) {
         if (c.tag != null && !c.tag.equals("*") && !c.tag.equals(el.tag)) {
            return false;
         } else if (c.id != null && !c.id.equals(el.attr("id"))) {
            return false;
         } else {
            for (String cl : c.classes) {
               boolean found = false;

               for (String x : el.classes()) {
                  if (x.equals(cl)) {
                     found = true;
                     break;
                  }
               }

               if (!found) {
                  return false;
               }
            }

            for (DomSelector.AttrTest t : c.attrs) {
               if (!attrMatches(el, t)) {
                  return false;
               }
            }

            for (DomSelector.Pseudo ps : c.pseudos) {
               if (!pseudoMatches(h, el, ps, scope)) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean attrMatches(Node el, DomSelector.AttrTest t) {
      String v = el.attr(t.name);
      if (v == null) {
         return false;
      } else if (t.op == 0) {
         return true;
      } else {
         String a = t.ci ? v.toLowerCase(Locale.ROOT) : v;
         String b = t.ci ? t.val.toLowerCase(Locale.ROOT) : t.val;
         switch (t.op) {
            case '$':
               return !b.isEmpty() && a.endsWith(b);
            case '*':
               return !b.isEmpty() && a.contains(b);
            case '=':
               return a.equals(b);
            case '^':
               return !b.isEmpty() && a.startsWith(b);
            case '|':
               return a.equals(b) || a.startsWith(b + "-");
            case '~':
               if (!b.isEmpty() && !b.chars().anyMatch(Character::isWhitespace)) {
                  for (String w : a.trim().split("\\s+")) {
                     if (w.equals(b)) {
                        return true;
                     }
                  }

                  return false;
               }

               return false;
            default:
               return false;
         }
      }
   }

   static boolean isDisabled(Node el) {
      if (!el.is("input") && !el.is("button") && !el.is("select") && !el.is("textarea") && !el.is("fieldset") && !el.is("option") && !el.is("optgroup")) {
         return false;
      } else if (el.hasAttr("disabled")) {
         return true;
      } else {
         for (Node p = el.parent; p != null; p = p.parent) {
            if (p.is("fieldset") && p.hasAttr("disabled")) {
               return true;
            }

            if (p.is("optgroup") && p.hasAttr("disabled") && el.is("option")) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean pseudoMatches(DomHost h, Node el, DomSelector.Pseudo ps, Node scope) {
      String var4 = ps.name;
      switch (var4) {
         case "scope":
            return scope == null ? el.parent == h.doc : el == scope;
         case "root":
            return el.parent == h.doc;
         case "first-child":
            return prevElement(el) == null;
         case "last-child":
            return nextElement(el) == null;
         case "only-child":
            return prevElement(el) == null && nextElement(el) == null;
         case "first-of-type":
            return nthOfType(el, false) == 1;
         case "last-of-type":
            return nthOfType(el, true) == 1;
         case "only-of-type":
            return nthOfType(el, false) == 1 && nthOfType(el, true) == 1;
         case "nth-child":
            return nthMatch(ps, position(el, false, false));
         case "nth-last-child":
            return nthMatch(ps, position(el, true, false));
         case "nth-of-type":
            return nthMatch(ps, nthOfType(el, false));
         case "nth-last-of-type":
            return nthMatch(ps, nthOfType(el, true));
         case "empty":
            for (Node c : el.children) {
               if (c.isElement() || c.isText() && !c.text.isEmpty()) {
                  return false;
               }
            }

            return true;
         case "not":
            return !matches(h, el, ps.args, scope);
         case "is":
         case "where":
         case "matches":
         case "-webkit-any":
         case "-moz-any":
            return matches(h, el, ps.args, scope);
         case "has":
            return hasMatch(h, el, ps.args);
         case "checked":
            return el.is("input") && ("checkbox".equals(inputType(el)) || "radio".equals(inputType(el))) && el.isChecked() || el.is("option") && el.isChecked();
         case "disabled":
            return isDisabled(el);
         case "enabled":
            return (el.is("input") || el.is("button") || el.is("select") || el.is("textarea") || el.is("fieldset")) && !isDisabled(el);
         case "required":
            return (el.is("input") || el.is("select") || el.is("textarea")) && el.hasAttr("required");
         case "optional":
            return (el.is("input") || el.is("select") || el.is("textarea")) && !el.hasAttr("required");
         case "read-write":
            return isEditable(el);
         case "read-only":
            return !isEditable(el);
         case "focus":
         case "focus-visible":
            return h.focused == el;
         case "focus-within":
            for (Node f = h.focused; f != null; f = f.parent) {
               if (f == el) {
                  return true;
               }
            }

            return false;
         case "link":
         case "any-link":
            return (el.is("a") || el.is("area")) && el.hasAttr("href");
         case "placeholder-shown":
            return (el.is("input") || el.is("textarea")) && el.hasAttr("placeholder") && el.currentValue().isEmpty();
         case "valid":
         case "in-range":
         case "defined":
            return true;
         default:
            return false;
      }
   }

   static String inputType(Node el) {
      String t = el.attr("type");
      return t == null ? "text" : t.trim().toLowerCase(Locale.ROOT);
   }

   static boolean isEditable(Node el) {
      if (el.is("textarea")) {
         return !el.hasAttr("readonly") && !isDisabled(el);
      } else if (el.is("input")) {
         String t = inputType(el);
         boolean text = DomForms.isTextLike(t);
         return text && !el.hasAttr("readonly") && !isDisabled(el);
      } else {
         String ce = el.attr("contenteditable");
         return ce != null && !ce.equalsIgnoreCase("false");
      }
   }

   private static boolean hasMatch(DomHost h, Node el, DomSelector.Sel[] args) {
      List<Node> cands = new ArrayList<>();

      for (DomSelector.Sel s : args) {
         char first = s.combs.length > 0 ? s.combs[0] : 32;
         cands.clear();
         if (first != '+' && first != '~') {
            DomNodes.collect(el, cands, n -> n.isElement());
         } else if (el.parent != null) {
            int i = el.parent.indexOfChild(el);

            for (int k = i + 1; k < el.parent.children.size(); k++) {
               Node sib = el.parent.children.get(k);
               if (sib.isElement()) {
                  cands.add(sib);
                  DomNodes.collect(sib, cands, n -> n.isElement());
               }
            }
         }

         for (Node d : cands) {
            if (match(h, d, s, s.parts.length - 1, el)) {
               return true;
            }
         }
      }

      return false;
   }

   private static int position(Node el, boolean fromEnd, boolean sameType) {
      if (el.parent == null) {
         return 1;
      } else {
         int pos = 0;
         List<Node> sib = el.parent.children;
         if (!fromEnd) {
            for (Node c : sib) {
               if (c.isElement() && (!sameType || c.tag.equals(el.tag))) {
                  pos++;
               }

               if (c == el) {
                  return pos;
               }
            }
         } else {
            for (int k = sib.size() - 1; k >= 0; k--) {
               Node c = sib.get(k);
               if (c.isElement() && (!sameType || c.tag.equals(el.tag))) {
                  pos++;
               }

               if (c == el) {
                  return pos;
               }
            }
         }

         return pos;
      }
   }

   private static int nthOfType(Node el, boolean fromEnd) {
      return position(el, fromEnd, true);
   }

   private static boolean nthMatch(DomSelector.Pseudo ps, int pos) {
      if (ps.a == 0) {
         return pos == ps.b;
      } else {
         int d = pos - ps.b;
         return d % ps.a == 0 && d / ps.a >= 0;
      }
   }

   static List<Node> all(DomHost h, Node root, DomSelector.Sel[] list, boolean firstOnly) {
      List<Node> out = new ArrayList<>();
      scan(h, root, root, list, firstOnly, out);
      return out;
   }

   private static boolean scan(DomHost h, Node n, Node root, DomSelector.Sel[] list, boolean firstOnly, List<Node> out) {
      for (Node c : n.children) {
         if (c.isElement()) {
            if (matches(h, c, list, root.isElement() ? root : null)) {
               out.add(c);
               if (firstOnly) {
                  return true;
               }
            }

            if (scan(h, c, root, list, firstOnly, out)) {
               return true;
            }
         }
      }

      return false;
   }

   static Node closest(DomHost h, Node el, DomSelector.Sel[] list) {
      for (Node n = el; n != null; n = n.parent) {
         if (n.isElement() && matches(h, n, list, el)) {
            return n;
         }
      }

      return null;
   }

   static final class AttrTest {
      String name;
      char op;
      String val = "";
      boolean ci;
   }

   static final class Compound {
      String tag;
      String id;
      final List<String> classes = new ArrayList<>();
      final List<DomSelector.AttrTest> attrs = new ArrayList<>();
      final List<DomSelector.Pseudo> pseudos = new ArrayList<>();
      boolean never;
   }

   private static final class P {
      final DomHost h;
      final String s;
      int i;

      P(DomHost h, String s) {
         this.h = h;
         this.s = s;
      }

      JsException error() {
         return this.h.domError("SyntaxError", "'" + this.s + "' is not a valid selector.");
      }

      boolean more() {
         return this.i < this.s.length();
      }

      char peek() {
         return this.s.charAt(this.i);
      }

      void ws() {
         while (this.more() && Character.isWhitespace(this.peek())) {
            this.i++;
         }
      }

      static boolean identStart(char c) {
         return Character.isLetter(c) || c == '_' || c == '-' || c == '\\' || c > 127;
      }

      static boolean identPart(char c) {
         return Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '\\' || c > 127;
      }

      String ident() {
         StringBuilder sb = new StringBuilder();

         while (this.more()) {
            char c = this.peek();
            if (c != '\\') {
               if (!identPart(c)) {
                  break;
               }

               sb.append(c);
               this.i++;
            } else {
               this.i++;
               if (!this.more()) {
                  break;
               }

               char e = this.peek();
               if (Character.digit(e, 16) < 0) {
                  sb.append(e);
                  this.i++;
               } else {
                  int j = this.i;

                  while (j < this.s.length() && j - this.i < 6 && Character.digit(this.s.charAt(j), 16) >= 0) {
                     j++;
                  }

                  sb.appendCodePoint(Integer.parseInt(this.s.substring(this.i, j), 16));
                  this.i = j;
                  if (this.more() && Character.isWhitespace(this.peek())) {
                     this.i++;
                  }
               }
            }
         }

         if (sb.length() == 0) {
            throw this.error();
         } else {
            return sb.toString();
         }
      }

      String quoted() {
         char q = this.peek();
         this.i++;

         StringBuilder sb;
         for (sb = new StringBuilder(); this.more() && this.peek() != q; this.i++) {
            char c = this.peek();
            if (c == '\\' && this.i + 1 < this.s.length()) {
               this.i++;
               c = this.peek();
            }

            sb.append(c);
         }

         if (!this.more()) {
            throw this.error();
         } else {
            this.i++;
            return sb.toString();
         }
      }
   }

   static final class Pseudo {
      String name;
      DomSelector.Sel[] args;
      int a;
      int b;
   }

   static final class Sel {
      DomSelector.Compound[] parts;
      char[] combs;
   }
}
