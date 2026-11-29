package com.example.beautifuldecor.browser.js;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class Lexer {
   private static final String[] PUNCT = new String[]{
      ">>>=",
      "...",
      "===",
      "!==",
      "**=",
      "<<=",
      ">>=",
      ">>>",
      "&&=",
      "||=",
      "??=",
      "=>",
      "==",
      "!=",
      "<=",
      ">=",
      "&&",
      "||",
      "??",
      "?.",
      "++",
      "--",
      "+=",
      "-=",
      "*=",
      "/=",
      "%=",
      "&=",
      "|=",
      "^=",
      "<<",
      ">>",
      "**",
      "{",
      "}",
      "(",
      ")",
      "[",
      "]",
      ";",
      ",",
      "<",
      ">",
      "+",
      "-",
      "*",
      "/",
      "%",
      "&",
      "|",
      "^",
      "!",
      "~",
      "?",
      ":",
      "=",
      ".",
      "@"
   };
   private static final Set<String> REGEX_AFTER = Set.of(
      "return", "typeof", "instanceof", "in", "of", "new", "delete", "void", "throw", "case", "do", "else", "yield", "await"
   );
   private final String src;
   private int p;
   private int line = 1;

   Lexer(String src) {
      this.src = src.startsWith("#!") ? "//" + src : src;
   }

   private JsSyntaxError err(String msg) {
      return new JsSyntaxError(msg, this.line);
   }

   List<Token> tokenize() {
      return this.lexList(false);
   }

   private List<Token> lexList(boolean untilBrace) {
      ArrayList<Token> out = new ArrayList<>();
      int depth = 0;
      Token prev = null;

      while (true) {
         boolean nl = this.skipSpace();
         if (this.p >= this.src.length()) {
            if (untilBrace) {
               throw this.err("Unterminated template literal");
            }

            Token eof = new Token();
            eof.type = 0;
            eof.pos = this.p;
            eof.end = this.p;
            eof.line = this.line;
            eof.nl = nl;
            out.add(eof);
            return out;
         }

         Token t = this.next(prev);
         t.nl = nl;
         if (untilBrace && t.type == 6) {
            if (t.text.equals("{")) {
               depth++;
            } else if (t.text.equals("}")) {
               if (depth == 0) {
                  Token eof = new Token();
                  eof.type = 0;
                  eof.pos = t.pos;
                  eof.end = t.pos;
                  eof.line = t.line;
                  out.add(eof);
                  return out;
               }

               depth--;
            }
         }

         out.add(t);
         prev = t;
      }
   }

   private boolean skipSpace() {
      boolean nl = false;
      int n = this.src.length();

      while (this.p < n) {
         char c = this.src.charAt(this.p);
         if (c == '\n' || c == 8232 || c == 8233) {
            nl = true;
            this.line++;
            this.p++;
         } else if (c == '\r') {
            nl = true;
            this.p++;
            if (this.p < n && this.src.charAt(this.p) == '\n') {
               this.p++;
            }

            this.line++;
         } else if (c != ' ' && c != '\t' && !NumFmt.isWs(c)) {
            if (c == '/' && this.p + 1 < n && this.src.charAt(this.p + 1) == '/') {
               this.p += 2;

               while (this.p < n && !isLineEnd(this.src.charAt(this.p))) {
                  this.p++;
               }
            } else if (c == '/' && this.p + 1 < n && this.src.charAt(this.p + 1) == '*') {
               int e = this.src.indexOf("*/", this.p + 2);
               if (e < 0) {
                  throw this.err("Invalid or unexpected token");
               }

               for (int i = this.p; i < e; i++) {
                  char d = this.src.charAt(i);
                  if (d == '\n' || d == 8232 || d == 8233 || d == '\r' && (i + 1 >= n || this.src.charAt(i + 1) != '\n')) {
                     nl = true;
                     this.line++;
                  }
               }

               this.p = e + 2;
            } else if (c == '<' && this.src.startsWith("<!--", this.p)) {
               while (this.p < n && !isLineEnd(this.src.charAt(this.p))) {
                  this.p++;
               }
            } else {
               if (c != '-' || !nl || !this.src.startsWith("-->", this.p)) {
                  break;
               }

               while (this.p < n && !isLineEnd(this.src.charAt(this.p))) {
                  this.p++;
               }
            }
         } else {
            this.p++;
         }
      }

      return nl;
   }

   private static boolean isLineEnd(char c) {
      return c == '\n' || c == '\r' || c == 8232 || c == 8233;
   }

   private static boolean idStart(int c) {
      return c == 36 || c == 95 || c >= 97 && c <= 122 || c >= 65 && c <= 90 || c > 127 && Character.isUnicodeIdentifierStart(c);
   }

   private static boolean idPart(int c) {
      return c == 36
         || c == 95
         || c >= 97 && c <= 122
         || c >= 65 && c <= 90
         || c >= 48 && c <= 57
         || c > 127 && (Character.isUnicodeIdentifierPart(c) || c == 8204 || c == 8205) && !Character.isIdentifierIgnorable(c);
   }

   private boolean regexAllowed(Token prev) {
      if (prev == null) {
         return true;
      } else {
         switch (prev.type) {
            case 1:
            case 2:
            case 3:
            case 4:
            case 7:
               return false;
            case 5:
               return !prev.escaped && REGEX_AFTER.contains(prev.text);
            case 6:
               return !prev.text.equals(")") && !prev.text.equals("]") && !prev.text.equals("}") && !prev.text.equals("++") && !prev.text.equals("--");
            default:
               return true;
         }
      }
   }

   private Token next(Token prev) {
      char c = this.src.charAt(this.p);
      Token t = new Token();
      t.pos = this.p;
      t.line = this.line;
      int cp = this.src.codePointAt(this.p);
      if (!idStart(cp) && c != '\\') {
         if (c != '#' || this.p + 1 >= this.src.length() || !idStart(this.src.codePointAt(this.p + 1)) && this.src.charAt(this.p + 1) != '\\') {
            if ((c < '0' || c > '9') && (c != '.' || this.p + 1 >= this.src.length() || !isDigit(this.src.charAt(this.p + 1)))) {
               if (c == '"' || c == '\'') {
                  this.lexString(t, c);
               } else if (c == '`') {
                  this.lexTemplate(t);
               } else if (c == '/' && this.regexAllowed(prev)) {
                  this.lexRegex(t);
               } else {
                  t.type = 6;
                  String found = null;

                  for (String s : PUNCT) {
                     if (this.src.startsWith(s, this.p)) {
                        found = s;
                        break;
                     }
                  }

                  if (found == null) {
                     throw this.err("Invalid or unexpected token");
                  }

                  if (found.equals("?.") && this.p + 2 < this.src.length() && isDigit(this.src.charAt(this.p + 2))) {
                     found = "?";
                  }

                  t.text = found;
                  this.p = this.p + found.length();
               }
            } else {
               this.lexNumber(t);
            }
         } else {
            this.p++;
            this.lexName(t, 7);
            t.text = "#" + t.text;
         }
      } else {
         this.lexName(t, 5);
      }

      t.end = this.p;
      return t;
   }

   private static boolean isDigit(char c) {
      return c >= '0' && c <= '9';
   }

   private void lexName(Token t, int type) {
      StringBuilder sb = new StringBuilder();
      boolean first = true;

      while (true) {
         label54: {
            if (this.p < this.src.length()) {
               int cp = this.src.codePointAt(this.p);
               if (cp == 92) {
                  if (this.p + 1 >= this.src.length() || this.src.charAt(this.p + 1) != 'u') {
                     throw this.err("Invalid or unexpected token");
                  }

                  this.p += 2;
                  int v = this.readUnicodeEscape();
                  if (first ? !idStart(v) : !idPart(v)) {
                     throw this.err("Invalid Unicode escape sequence");
                  }

                  sb.appendCodePoint(v);
                  t.escaped = true;
                  break label54;
               }

               if (first ? idStart(cp) : idPart(cp)) {
                  sb.appendCodePoint(cp);
                  this.p = this.p + Character.charCount(cp);
                  break label54;
               }
            }

            t.type = type;
            t.text = sb.toString();
            return;
         }

         first = false;
      }
   }

   private int readUnicodeEscape() {
      if (this.p < this.src.length() && this.src.charAt(this.p) == '{') {
         int e = this.src.indexOf(125, this.p);
         if (e < 0) {
            throw this.err("Invalid Unicode escape sequence");
         } else {
            try {
               int v = Integer.parseInt(this.src.substring(this.p + 1, e), 16);
               if (v > 1114111) {
                  throw this.err("Undefined Unicode code-point");
               } else {
                  this.p = e + 1;
                  return v;
               }
            } catch (NumberFormatException ignored) {
               throw this.err("Invalid Unicode escape sequence");
            }
         }
      } else if (this.p + 4 > this.src.length()) {
         throw this.err("Invalid Unicode escape sequence");
      } else {
         try {
            int v = Integer.parseInt(this.src.substring(this.p, this.p + 4), 16);
            this.p += 4;
            return v;
         } catch (NumberFormatException ignored) {
            throw this.err("Invalid Unicode escape sequence");
         }
      }
   }

   private void lexNumber(Token t) {
      t.type = 1;
      int start = this.p;
      int n = this.src.length();
      char c = this.src.charAt(this.p);
      if (c == '0' && this.p + 1 < n) {
         char d = this.src.charAt(this.p + 1);
         int radix = d == 'x' || d == 'X' ? 16 : (d == 'o' || d == 'O' ? 8 : (d != 'b' && d != 'B' ? 0 : 2));
         if (radix != 0) {
            this.p += 2;
            double v = 0.0;
            int digits = 0;

            while (this.p < n) {
               char e = this.src.charAt(this.p);
               if (e == '_') {
                  this.p++;
               } else {
                  int dg = Character.digit(e, radix);
                  if (dg < 0 || e > 127) {
                     break;
                  }

                  v = v * radix + dg;
                  digits++;
                  this.p++;
               }
            }

            if (digits == 0) {
               throw this.err("Invalid or unexpected token");
            }

            if (this.p < n && this.src.charAt(this.p) == 'n') {
               throw this.err("BigInt literals are not supported");
            }

            t.num = v;
            t.text = this.src.substring(start, this.p);
            this.checkAfterNumber();
            return;
         }

         if (isDigit(d)) {
            int q = this.p + 1;

            boolean octal;
            for (octal = true; q < n && isDigit(this.src.charAt(q)); q++) {
               if (this.src.charAt(q) >= '8') {
                  octal = false;
               }
            }

            if (octal) {
               double v = 0.0;

               for (int i = this.p + 1; i < q; i++) {
                  v = v * 8.0 + (this.src.charAt(i) - '0');
               }

               this.p = q;
               t.num = v;
               t.text = this.src.substring(start, q);
               this.checkAfterNumber();
               return;
            }
         }
      }

      StringBuilder sb;
      for (sb = new StringBuilder(); this.p < n && (isDigit(this.src.charAt(this.p)) || this.src.charAt(this.p) == '_'); this.p++) {
         if (this.src.charAt(this.p) != '_') {
            sb.append(this.src.charAt(this.p));
         }
      }

      if (this.p < n && this.src.charAt(this.p) == 'n') {
         throw this.err("BigInt literals are not supported");
      } else {
         if (this.p < n && this.src.charAt(this.p) == '.') {
            sb.append('.');
            this.p++;

            for (; this.p < n && (isDigit(this.src.charAt(this.p)) || this.src.charAt(this.p) == '_'); this.p++) {
               if (this.src.charAt(this.p) != '_') {
                  sb.append(this.src.charAt(this.p));
               }
            }
         }

         if (this.p < n && (this.src.charAt(this.p) == 'e' || this.src.charAt(this.p) == 'E')) {
            int save = this.p;
            StringBuilder ex = new StringBuilder("e");
            this.p++;
            if (this.p < n && (this.src.charAt(this.p) == '+' || this.src.charAt(this.p) == '-')) {
               ex.append(this.src.charAt(this.p));
               this.p++;
            }

            int ed;
            for (ed = 0; this.p < n && isDigit(this.src.charAt(this.p)); ed++) {
               ex.append(this.src.charAt(this.p));
               this.p++;
            }

            if (ed == 0) {
               this.p = save;
               throw this.err("Invalid or unexpected token");
            }

            sb.append((CharSequence)ex);
         }

         String s = sb.toString();
         if (s.startsWith(".")) {
            s = "0" + s;
         }

         if (s.endsWith(".")) {
            s = s + "0";
         }

         s = s.replace(".e", ".0e");
         t.num = Double.parseDouble(s);
         t.text = this.src.substring(start, this.p);
         this.checkAfterNumber();
      }
   }

   private void checkAfterNumber() {
      if (this.p < this.src.length()) {
         int cp = this.src.codePointAt(this.p);
         if (idStart(cp) || isDigit((char)cp)) {
            throw this.err("Invalid or unexpected token");
         }
      }
   }

   private void lexString(Token t, char quote) {
      t.type = 2;
      this.p++;
      StringBuilder sb = new StringBuilder();
      int n = this.src.length();

      while (this.p < n) {
         char c = this.src.charAt(this.p);
         if (c == quote) {
            this.p++;
            t.text = sb.toString();
            return;
         }

         if (c == '\n' || c == '\r') {
            throw this.err("Invalid or unexpected token");
         }

         if (c == '\\') {
            t.escaped = true;
            this.p++;
            String r = this.escape(false);
            if (r == null) {
               throw this.err("Invalid escape sequence");
            }

            sb.append(r);
         } else {
            sb.append(c);
            this.p++;
         }
      }

      throw this.err("Invalid or unexpected token");
   }

   private String escape(boolean template) {
      if (this.p >= this.src.length()) {
         throw this.err("Invalid or unexpected token");
      } else {
         char c = this.src.charAt(this.p++);
         switch (c) {
            case '\n':
            case '\u2028':
            case '\u2029':
               this.line++;
               return "";
            case '\r':
               if (this.p < this.src.length() && this.src.charAt(this.p) == '\n') {
                  this.p++;
               }

               this.line++;
               return "";
            case 'b':
               return "\b";
            case 'f':
               return "\f";
            case 'n':
               return "\n";
            case 'r':
               return "\r";
            case 't':
               return "\t";
            case 'u':
               try {
                  return new String(Character.toChars(this.readUnicodeEscape()));
               } catch (JsSyntaxError ignored) {
                  return null;
               }
            case 'v':
               return "\u000b";
            case 'x':
               if (this.p + 2 > this.src.length()) {
                  return null;
               } else {
                  try {
                     int v = Integer.parseInt(this.src.substring(this.p, this.p + 2), 16);
                     this.p += 2;
                     return String.valueOf((char)v);
                  } catch (NumberFormatException ignored) {
                     return null;
                  }
               }
            default:
               if (c >= '0' && c <= '7') {
                  if (c != '0' || this.p < this.src.length() && isDigit(this.src.charAt(this.p))) {
                     if (template) {
                        return null;
                     } else {
                        int v = c - '0';
                        int max = c <= '3' ? 2 : 1;

                        while (max-- > 0 && this.p < this.src.length() && this.src.charAt(this.p) >= '0' && this.src.charAt(this.p) <= '7') {
                           v = v * 8 + (this.src.charAt(this.p++) - '0');
                        }

                        return String.valueOf((char)v);
                     }
                  } else {
                     return "\u0000";
                  }
               } else {
                  return (c == '8' || c == '9') && template ? null : String.valueOf(c);
               }
         }
      }
   }

   private void lexTemplate(Token t) {
      t.type = 3;
      this.p++;
      t.cooked = new ArrayList<>();
      t.raws = new ArrayList<>();
      t.exprs = new ArrayList<>();
      StringBuilder cooked = new StringBuilder();
      StringBuilder raw = new StringBuilder();
      boolean valid = true;
      int n = this.src.length();

      while (this.p < n) {
         char c = this.src.charAt(this.p);
         if (c == '`') {
            this.p++;
            t.cooked.add(valid ? cooked.toString() : null);
            t.raws.add(raw.toString());
            t.text = "`";
            return;
         }

         if (c == '$' && this.p + 1 < n && this.src.charAt(this.p + 1) == '{') {
            this.p += 2;
            t.cooked.add(valid ? cooked.toString() : null);
            t.raws.add(raw.toString());
            cooked.setLength(0);
            raw.setLength(0);
            valid = true;
            t.exprs.add(this.lexList(true));
         } else if (c == '\\') {
            int start = this.p++;
            String r = this.escape(true);
            if (r == null) {
               valid = false;
            } else {
               cooked.append(r);
            }

            raw.append(this.src, start, this.p);
         } else if (c == '\r') {
            this.p++;
            if (this.p < n && this.src.charAt(this.p) == '\n') {
               this.p++;
            }

            this.line++;
            cooked.append('\n');
            raw.append('\n');
         } else {
            if (c == '\n' || c == 8232 || c == 8233) {
               this.line++;
            }

            cooked.append(c);
            raw.append(c);
            this.p++;
         }
      }

      throw this.err("Unterminated template literal");
   }

   private void lexRegex(Token t) {
      t.type = 4;
      this.p++;
      int n = this.src.length();
      StringBuilder sb = new StringBuilder();
      boolean inClass = false;

      while (this.p < n && !isLineEnd(this.src.charAt(this.p))) {
         char c = this.src.charAt(this.p);
         if (c == '\\') {
            sb.append(c);
            this.p++;
            if (this.p >= n || isLineEnd(this.src.charAt(this.p))) {
               throw this.err("Invalid regular expression: missing /");
            }

            sb.append(this.src.charAt(this.p));
            this.p++;
         } else {
            if (c == '[') {
               inClass = true;
            } else if (c == ']') {
               inClass = false;
            } else if (c == '/' && !inClass) {
               this.p++;
               c = (char)this.p;

               while (this.p < n && idPart(this.src.charAt(this.p))) {
                  this.p++;
               }

               t.text = sb.toString();
               t.flags = this.src.substring(c, this.p);
               return;
            }

            sb.append(c);
            this.p++;
         }
      }

      throw this.err("Invalid regular expression: missing /");
   }
}
