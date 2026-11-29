package com.example.beautifuldecor.browser.js;

import java.util.regex.Pattern;

final class JsRegExp extends JsObject {
   final String source;
   final String flags;
   final JsRegExp.Compiled compiled;
   final boolean global;
   final boolean sticky;

   JsRegExp(JsObject proto, String source, String flags, JsRegExp.Compiled compiled) {
      super(proto);
      this.source = source;
      this.flags = flags;
      this.compiled = compiled;
      this.global = flags.indexOf(103) >= 0;
      this.sticky = flags.indexOf(121) >= 0;
      this.defineOwn("lastIndex", new Prop(0.0, 1));
   }

   @Override
   public String className() {
      return "RegExp";
   }

   int lastIndex() {
      double d = Js.toInteger(this.get("lastIndex"));
      return d < 0.0 ? 0 : (int)Math.min(d, 2.147483647E9);
   }

   void setLastIndex(int i) {
      this.put("lastIndex", Js.num(i));
   }

   static final class Compiled {
      final Pattern pattern;
      final String[] names;

      Compiled(Pattern pattern, String[] names) {
         this.pattern = pattern;
         this.names = names;
      }
   }
}
