package com.example.beautifuldecor.browser.js;

import java.util.List;

final class Token {
   static final int EOF = 0;
   static final int NUM = 1;
   static final int STR = 2;
   static final int TEMPLATE = 3;
   static final int REGEX = 4;
   static final int NAME = 5;
   static final int PUNCT = 6;
   static final int PRIVATE = 7;
   int type;
   String text = "";
   double num;
   int pos;
   int end;
   int line;
   boolean nl;
   boolean escaped;
   List<String> cooked;
   List<String> raws;
   List<List<Token>> exprs;
   String flags = "";

   boolean is(String p) {
      return this.type == 6 && this.text.equals(p);
   }

   boolean isName(String n) {
      return this.type == 5 && !this.escaped && this.text.equals(n);
   }

   @Override
   public String toString() {
      return this.type == 0 ? "fin del código" : this.text;
   }
}
