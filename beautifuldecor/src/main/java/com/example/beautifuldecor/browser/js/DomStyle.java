package com.example.beautifuldecor.browser.js;

import com.example.beautifuldecor.browser.Css;
import com.example.beautifuldecor.browser.Node;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class DomStyle {
   private static final Set<String> KNOWN = new HashSet<>(
      Arrays.asList(
         "align-content align-items align-self all animation animation-delay animation-direction animation-duration animation-fill-mode animation-iteration-count animation-name animation-play-state animation-timing-function appearance aspect-ratio backface-visibility background background-attachment background-blend-mode background-clip background-color background-image background-origin background-position background-position-x background-position-y background-repeat background-size border border-bottom border-bottom-color border-bottom-left-radius border-bottom-right-radius border-bottom-style border-bottom-width border-collapse border-color border-image border-left border-left-color border-left-style border-left-width border-radius border-right border-right-color border-right-style border-right-width border-spacing border-style border-top border-top-color border-top-left-radius border-top-right-radius border-top-style border-top-width border-width bottom box-shadow box-sizing caption-side caret-color clear clip clip-path color column-count column-gap column-rule columns content counter-increment counter-reset cursor direction display empty-cells filter flex flex-basis flex-direction flex-flow flex-grow flex-shrink flex-wrap float font font-family font-feature-settings font-kerning font-size font-size-adjust font-stretch font-style font-variant font-weight gap grid grid-area grid-auto-columns grid-auto-flow grid-auto-rows grid-column grid-column-end grid-column-gap grid-column-start grid-gap grid-row grid-row-end grid-row-gap grid-row-start grid-template grid-template-areas grid-template-columns grid-template-rows height hyphens image-rendering inset isolation justify-content justify-items justify-self left letter-spacing line-break line-height list-style list-style-image list-style-position list-style-type margin margin-bottom margin-left margin-right margin-top mask max-height max-width min-height min-width mix-blend-mode object-fit object-position opacity order orphans outline outline-color outline-offset outline-style outline-width overflow overflow-wrap overflow-x overflow-y padding padding-bottom padding-left padding-right padding-top page-break-after page-break-before page-break-inside perspective perspective-origin place-content place-items place-self pointer-events position quotes resize right row-gap scroll-behavior scroll-margin scroll-padding scrollbar-width tab-size table-layout text-align text-align-last text-decoration text-decoration-color text-decoration-line text-decoration-style text-indent text-overflow text-shadow text-transform top touch-action transform transform-origin transform-style transition transition-delay transition-duration transition-property transition-timing-function unicode-bidi user-select vertical-align visibility white-space widows width will-change word-break word-spacing word-wrap writing-mode z-index zoom"
            .split(" ")
      )
   );
   private static final Set<String> INHERITED = new HashSet<>(
      Arrays.asList(
         "color",
         "font-family",
         "font-size",
         "font-style",
         "font-weight",
         "line-height",
         "text-align",
         "text-transform",
         "visibility",
         "cursor",
         "white-space",
         "list-style-type",
         "letter-spacing",
         "direction",
         "word-spacing",
         "text-indent"
      )
   );
   private static final Set<String> BLOCKS = new HashSet<>(
      Arrays.asList(
         "html",
         "body",
         "div",
         "p",
         "h1",
         "h2",
         "h3",
         "h4",
         "h5",
         "h6",
         "ul",
         "ol",
         "dl",
         "dt",
         "dd",
         "pre",
         "blockquote",
         "form",
         "fieldset",
         "section",
         "article",
         "aside",
         "header",
         "footer",
         "nav",
         "main",
         "figure",
         "figcaption",
         "address",
         "hr",
         "details",
         "summary",
         "center",
         "dialog",
         "menu",
         "legend",
         "optgroup"
      )
   );
   private static final Set<String> HIDDEN = new HashSet<>(
      Arrays.asList("head", "script", "style", "meta", "link", "title", "template", "base", "noscript", "datalist", "area", "param", "source", "track")
   );
   private static final String[] SIDES = new String[]{"top", "right", "bottom", "left"};
   private static final Map<String, String> NAMED = new HashMap<>();

   private DomStyle() {
   }

   static String cssName(String s) {
      if (s.equals("cssFloat")) {
         return "float";
      } else if (s.startsWith("--")) {
         return s;
      } else {
         StringBuilder sb = new StringBuilder();

         for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isUpperCase(c)) {
               sb.append('-').append(Character.toLowerCase(c));
            } else {
               sb.append(c);
            }
         }

         String r = sb.toString();
         if (r.startsWith("webkit-") || r.startsWith("moz-") || r.startsWith("ms-")) {
            r = "-" + r;
         }

         return r;
      }
   }

   static boolean known(String kebab) {
      return KNOWN.contains(kebab) || kebab.startsWith("-webkit-") || kebab.startsWith("-moz-") || kebab.startsWith("-ms-");
   }

   static List<String[]> parse(String text) {
      List<String[]> out = new ArrayList<>();
      if (text == null) {
         return out;
      } else {
         int depth = 0;
         char quote = 0;
         int start = 0;

         for (int i = 0; i <= text.length(); i++) {
            char c = i < text.length() ? text.charAt(i) : 59;
            if (quote != 0) {
               if (c == '\\') {
                  i++;
               } else if (c == quote) {
                  quote = 0;
               }
            } else if (c == '"' || c == '\'') {
               quote = c;
            } else if (c == '(') {
               depth++;
            } else if (c == ')') {
               depth = Math.max(0, depth - 1);
            } else if (c == ';' && depth == 0) {
               addDecl(out, text.substring(start, Math.min(i, text.length())));
               start = i + 1;
            }
         }

         return out;
      }
   }

   private static void addDecl(List<String[]> out, String decl) {
      int colon = decl.indexOf(58);
      if (colon > 0) {
         String name = decl.substring(0, colon).trim();
         String value = decl.substring(colon + 1).trim();
         String prio = "";
         if (value.toLowerCase(Locale.ROOT).endsWith("!important")) {
            value = value.substring(0, value.length() - 10).trim();
            prio = "important";
         }

         if (!name.isEmpty() && !value.isEmpty()) {
            if (!name.startsWith("--")) {
               name = name.toLowerCase(Locale.ROOT);
            }

            for (String[] d : out) {
               if (d[0].equals(name)) {
                  d[1] = value;
                  d[2] = prio;
                  return;
               }
            }

            out.add(new String[]{name, value, prio});
         }
      }
   }

   static String serialize(List<String[]> list) {
      StringBuilder sb = new StringBuilder();

      for (String[] d : list) {
         if (sb.length() > 0) {
            sb.append(' ');
         }

         sb.append(d[0]).append(": ").append(d[1]);
         if (!d[2].isEmpty()) {
            sb.append(" !important");
         }

         sb.append(';');
      }

      return sb.toString();
   }

   private static boolean boxShorthand(String p) {
      return p.equals("margin") || p.equals("padding");
   }

   private static int hex(String s) {
      return Integer.parseInt(s, 16);
   }

   static String color(String v) {
      String s = v.trim().toLowerCase(Locale.ROOT);

      try {
         if (s.equals("transparent")) {
            return "rgba(0, 0, 0, 0)";
         }

         String named = NAMED.get(s);
         if (named != null) {
            return "rgb(" + named.replace(",", ", ") + ")";
         }

         if (s.startsWith("#")) {
            String h = s.substring(1);
            if (h.length() == 3 || h.length() == 4) {
               StringBuilder b = new StringBuilder();

               for (char c : h.toCharArray()) {
                  b.append(c).append(c);
               }

               h = b.toString();
            }

            if (h.length() == 6) {
               return "rgb(" + hex(h.substring(0, 2)) + ", " + hex(h.substring(2, 4)) + ", " + hex(h.substring(4, 6)) + ")";
            }

            if (h.length() == 8) {
               double a = Math.round(hex(h.substring(6, 8)) / 255.0 * 100.0) / 100.0;
               return "rgba(" + hex(h.substring(0, 2)) + ", " + hex(h.substring(2, 4)) + ", " + hex(h.substring(4, 6)) + ", " + Js.numToString(a) + ")";
            }
         }

         if (s.startsWith("rgb")) {
            int open = s.indexOf(40);
            int close = s.lastIndexOf(41);
            if (open > 0 && close > open) {
               String[] p = s.substring(open + 1, close).trim().split("[\\s,/]+");
               if (p.length >= 3) {
                  int[] c = new int[3];

                  for (int i = 0; i < 3; i++) {
                     c[i] = p[i].endsWith("%") ? (int)Math.round(Double.parseDouble(p[i].replace("%", "")) * 2.55) : (int)Math.round(Double.parseDouble(p[i]));
                  }

                  if (p.length >= 4 && !p[3].equals("1")) {
                     return "rgba(" + c[0] + ", " + c[1] + ", " + c[2] + ", " + p[3] + ")";
                  }

                  return "rgb(" + c[0] + ", " + c[1] + ", " + c[2] + ")";
               }
            }
         }
      } catch (NumberFormatException ignored) {
      }

      return v;
   }

   static JsObject declaration(DomHost h, Node n) {
      return new DomStyle.StyleObj(h, h.protos.get("CSSStyleDeclaration"), n);
   }

   static JsObject computed(DomHost h, Node n) {
      return new DomStyle.ComputedObj(h, h.protos.get("CSSStyleDeclaration"), n);
   }

   private static DomStyle.Decl self(Object t) {
      if (t instanceof DomStyle.Decl d) {
         return d;
      } else {
         throw Js.typeError("Illegal invocation");
      }
   }

   private static String normName(String name) {
      return name.startsWith("--") ? name : name.trim().toLowerCase(Locale.ROOT);
   }

   static void install(DomHost h) {
      Realm r = h.r;
      JsObject p = h.iface("CSSStyleDeclaration", null);
      Lib.method(r, p, "getPropertyValue", 1, (t, a) -> self(t).read(cssName(normName(DomHost.str(a, 0)))));
      Lib.method(r, p, "getPropertyPriority", 1, (t, a) -> self(t).priority(normName(DomHost.str(a, 0))));
      Lib.method(r, p, "setProperty", 2, (t, a) -> {
         DomStyle.Decl d = self(t);
         String name = normName(DomHost.str(a, 0));
         Object v = Js.arg(a, 1);
         String prio = Js.arg(a, 2) == Js.UNDEFINED ? "" : Js.toStr(Js.arg(a, 2)).toLowerCase(Locale.ROOT);
         if (!d.readOnly() && (name.startsWith("--") || known(name))) {
            d.write(name, v == Js.NULL ? "" : Js.toStr(v), prio.equals("important") ? "important" : "");
         }

         return Js.UNDEFINED;
      });
      Lib.method(r, p, "removeProperty", 1, (t, a) -> {
         DomStyle.Decl d = self(t);
         String name = normName(DomHost.str(a, 0));
         String old = d.read(name);
         if (!d.readOnly()) {
            d.write(name, "", "");
         }

         return old;
      });
      Lib.method(r, p, "item", 1, (t, a) -> {
         List<String> ns = self(t).names();
         double i = Js.toInteger(Js.arg(a, 0));
         return i >= 0.0 && i < ns.size() ? ns.get((int)i) : "";
      });
      Lib.getter(r, p, "length", (t, a) -> Js.num(self(t).names().size()));
      Lib.getter(r, p, "parentRule", (t, a) -> Js.NULL);
      Lib.accessor(r, p, "cssText", (t, a) -> self(t).cssText(), (t, a) -> {
         self(t).setCssText(Js.toStr(Js.arg(a, 0)));
         return Js.UNDEFINED;
      });
      p.setHidden(JsSymbol.ITERATOR, new NativeFunction(r, "values", 0, (t, a) -> {
         List<Object> names = new ArrayList<>(self(t).names());
         return r.arrayValues.call(new JsArray(r.arrayProto, new ArrayList<>(names)), Js.EMPTY);
      }));
      JsObject css = new JsObject(r.objectProto);
      Lib.tag(css, "CSS");
      Lib.method(r, css, "escape", 1, (t, a) -> escape(DomHost.str(a, 0)));
      Lib.method(r, css, "supports", 2, (t, a) -> {
         if (a.length >= 2) {
            String name = normName(Js.toStr(a[0]));
            return name.startsWith("--") || known(name);
         } else {
            String cond = DomHost.str(a, 0);
            int colon = cond.indexOf(58);
            if (colon < 0) {
               return false;
            } else {
               String name = cond.substring(0, colon).replace("(", "").trim().toLowerCase(Locale.ROOT);
               return name.startsWith("--") || known(name);
            }
         }
      });
      r.global.setHidden("CSS", css);
   }

   private static String escape(String s) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if (c == 0) {
            sb.append('�');
         } else if (c < '0' || c > '9' || i != 0 && (i != 1 || s.charAt(0) != '-')) {
            if (c == '-' && s.length() == 1) {
               sb.append("\\-");
            } else if (c < 128 && c != '-' && c != '_' && (c < '0' || c > '9') && (c < 'A' || c > 'Z') && (c < 'a' || c > 'z')) {
               if (c >= ' ' && c != 127) {
                  sb.append('\\').append(c);
               } else {
                  sb.append('\\').append(Integer.toHexString(c)).append(' ');
               }
            } else {
               sb.append(c);
            }
         } else {
            sb.append('\\').append(Integer.toHexString(c)).append(' ');
         }
      }

      return sb.toString();
   }

   static {
      String[] t = new String[]{
         "black",
         "0,0,0",
         "white",
         "255,255,255",
         "red",
         "255,0,0",
         "green",
         "0,128,0",
         "blue",
         "0,0,255",
         "yellow",
         "255,255,0",
         "gray",
         "128,128,128",
         "grey",
         "128,128,128",
         "orange",
         "255,165,0",
         "purple",
         "128,0,128",
         "silver",
         "192,192,192",
         "maroon",
         "128,0,0",
         "navy",
         "0,0,128",
         "teal",
         "0,128,128",
         "lime",
         "0,255,0",
         "aqua",
         "0,255,255",
         "cyan",
         "0,255,255",
         "fuchsia",
         "255,0,255",
         "magenta",
         "255,0,255",
         "olive",
         "128,128,0",
         "pink",
         "255,192,203",
         "brown",
         "165,42,42",
         "gold",
         "255,215,0",
         "indigo",
         "75,0,130",
         "violet",
         "238,130,238",
         "coral",
         "255,127,80",
         "crimson",
         "220,20,60",
         "tomato",
         "255,99,71",
         "salmon",
         "250,128,114",
         "khaki",
         "240,230,140",
         "lightgray",
         "211,211,211",
         "lightgrey",
         "211,211,211",
         "darkgray",
         "169,169,169",
         "darkgrey",
         "169,169,169",
         "dimgray",
         "105,105,105",
         "whitesmoke",
         "245,245,245",
         "gainsboro",
         "220,220,220",
         "skyblue",
         "135,206,235",
         "royalblue",
         "65,105,225",
         "steelblue",
         "70,130,180",
         "darkblue",
         "0,0,139",
         "darkgreen",
         "0,100,0",
         "darkred",
         "139,0,0"
      };

      for (int i = 0; i < t.length; i += 2) {
         NAMED.put(t[i], t[i + 1]);
      }
   }

   static final class ComputedObj extends DomStyle.Decl {
      final Node el;
      private final IdentityHashMap<Node, Map<String, String>> declared = new IdentityHashMap<>();
      private final IdentityHashMap<Node, Double> sizes = new IdentityHashMap<>();

      ComputedObj(DomHost h, JsObject proto, Node el) {
         super(h, proto);
         this.el = el;
      }

      @Override
      boolean readOnly() {
         return true;
      }

      private Map<String, String> decls(Node n) {
         Map<String, String> m = this.declared.get(n);
         if (m == null) {
            Css.Sheet sheet = this.h.env.sheet();
            if (sheet != null) {
               m = sheet.match(n);
            } else {
               String inline = n.attr("style");
               m = (Map<String, String>)(inline == null ? new HashMap<>() : Css.parseDeclarations(inline, null));
            }

            this.declared.put(n, m);
         }

         return m;
      }

      private static Node parentElement(Node n) {
         Node p = n.parent;
         return p != null && p.isElement() ? p : null;
      }

      double fontSize(Node n) {
         Double cached = this.sizes.get(n);
         if (cached != null) {
            return cached;
         } else {
            Node p = parentElement(n);
            double parent = p == null ? 16.0 : this.fontSize(p);
            double size = parent;
            String v = this.decls(n).get("font-size");
            if (v != null) {
               size = resolveSize(v.trim(), parent, parent);
            } else {
               String var9 = n.tag;
               switch (var9) {
                  case "h1":
                     size = parent * 2.0;
                     break;
                  case "h2":
                     size = parent * 1.5;
                     break;
                  case "h3":
                     size = parent * 1.17;
                     break;
                  case "h5":
                     size = parent * 0.83;
                     break;
                  case "h6":
                     size = parent * 0.67;
                     break;
                  case "small":
                  case "sub":
                  case "sup":
                  case "big":
                     size = n.tag.equals("big") ? parent * 1.2 : parent * 0.83;
               }
            }

            this.sizes.put(n, size);
            return size;
         }
      }

      private static double resolveSize(String v, double parent, double dflt) {
         switch (v) {
            case "xx-small":
               return 9.0;
            case "x-small":
               return 10.0;
            case "small":
               return 13.0;
            case "medium":
               return 16.0;
            case "large":
               return 18.0;
            case "x-large":
               return 24.0;
            case "xx-large":
               return 32.0;
            case "smaller":
               return parent / 1.2;
            case "larger":
               return parent * 1.2;
            case "inherit":
            case "unset":
            case "initial":
               return parent;
            default:
               if (v.endsWith("%")) {
                  try {
                     return parent * Double.parseDouble(v.substring(0, v.length() - 1)) / 100.0;
                  } catch (NumberFormatException ignored) {
                     return dflt;
                  }
               } else {
                  double d = Css.length(v, parent, 16.0);
                  return Double.isNaN(d) ? dflt : d;
               }
         }
      }

      private static String px(double d) {
         return Js.numToString(Math.round(d * 1000.0) / 1000.0) + "px";
      }

      private String lookup(Node n, String prop) {
         Map<String, String> m = this.decls(n);
         String v = m.get(prop);
         if (v == null || !v.equals("inherit") && !v.equals("unset") && !v.equals("initial")) {
            if (v == null && DomStyle.INHERITED.contains(prop)) {
               Node p = parentElement(n);
               if (p != null) {
                  return this.lookup(p, prop);
               }
            }

            return v;
         } else if (v.equals("initial")) {
            return null;
         } else {
            Node p = parentElement(n);
            return p == null ? null : this.lookup(p, prop);
         }
      }

      private String display(Node n) {
         String d = this.decls(n).get("display");
         if (d != null && !d.equals("inherit") && !d.equals("initial") && !d.equals("unset")) {
            return d;
         } else {
            String t = n.tag;
            if (DomStyle.HIDDEN.contains(t)) {
               return "none";
            } else if (DomStyle.BLOCKS.contains(t)) {
               return "block";
            } else {
               switch (t) {
                  case "li":
                     return "list-item";
                  case "table":
                     return "table";
                  case "tr":
                     return "table-row";
                  case "td":
                  case "th":
                     return "table-cell";
                  case "thead":
                     return "table-header-group";
                  case "tbody":
                     return "table-row-group";
                  case "tfoot":
                     return "table-footer-group";
                  case "caption":
                     return "table-caption";
                  case "input":
                  case "button":
                  case "select":
                  case "textarea":
                  case "meter":
                  case "progress":
                     return "inline-block";
                  default:
                     return "inline";
               }
            }
         }
      }

      @Override
      String read(String prop) {
         Node n = this.el;
         switch (prop) {
            case "display":
               return this.display(n);
            case "font-size":
               return px(this.fontSize(n));
            case "font-weight": {
               String v = this.lookup(n, prop);
               if (v == null) {
                  String var41 = n.tag;

                  return switch (var41) {
                     case "b", "strong", "th", "h1", "h2", "h3", "h4", "h5", "h6" -> "700";
                     default -> "400";
                  };
               }

               return !v.equals("bold") && !v.equals("bolder") ? (v.equals("normal") ? "400" : (v.equals("lighter") ? "300" : v)) : "700";
            }
            case "font-style": {
               String v = this.lookup(n, prop);
               return v != null ? v : (!n.tag.equals("i") && !n.tag.equals("em") && !n.tag.equals("cite") && !n.tag.equals("var") ? "normal" : "italic");
            }
            case "color": {
               String v = this.lookup(n, prop);
               return v == null ? (n.is("a") ? "rgb(0, 0, 238)" : "rgb(0, 0, 0)") : DomStyle.color(v);
            }
            case "background-color": {
               String v = this.decls(n).get(prop);
               if (v != null) {
                  return DomStyle.color(v);
               } else {
                  v = this.decls(n).get("background");
                  if (v != null) {
                     for (String t : v.split("\\s+")) {
                        String c = DomStyle.color(t);
                        if (c.startsWith("rgb")) {
                           return c;
                        }
                     }
                  }

                  return "rgba(0, 0, 0, 0)";
               }
            }
            case "visibility": {
               String v = this.lookup(n, prop);
               return v == null ? "visible" : v;
            }
            case "line-height": {
               String v = this.lookup(n, prop);
               if (v != null && !v.equals("normal")) {
                  double d = Css.length(v, this.fontSize(n), 16.0);
                  if (Double.isNaN(d) || !v.endsWith("px") && !v.endsWith("em") && !v.endsWith("pt") && !v.endsWith("rem")) {
                     try {
                        return px(Double.parseDouble(v) * this.fontSize(n));
                     } catch (NumberFormatException ignored) {
                        return v;
                     }
                  }

                  return px(d);
               }

               return "normal";
            }
            case "text-align": {
               String v = this.lookup(n, prop);
               return v == null ? "start" : v;
            }
            case "font-family": {
               String v = this.lookup(n, prop);
               return v == null ? "serif" : v;
            }
            case "width":
            case "height":
            case "top":
            case "left":
            case "right":
            case "bottom":
            case "min-width":
            case "min-height":
            case "max-width":
            case "max-height": {
               String v = this.decls(n).get(prop);
               if ((prop.equals("width") || prop.equals("height")) && (v == null || v.equals("auto") || v.endsWith("%"))) {
                  double[] box = DomGeometry.page(this.h, n);
                  if (box != null) {
                     return px(prop.equals("width") ? box[2] : box[3]);
                  }
               }

               if (v == null) {
                  return prop.startsWith("max-") ? "none" : (prop.startsWith("min-") ? "0px" : "auto");
               }

               double d = Css.length(v, this.fontSize(n), 16.0);
               return Double.isNaN(d) ? v : px(d);
            }
            case "margin-top":
            case "margin-right":
            case "margin-bottom":
            case "margin-left":
            case "padding-top":
            case "padding-right":
            case "padding-bottom":
            case "padding-left":
            case "border-top-width":
            case "border-right-width":
            case "border-bottom-width":
            case "border-left-width": {
               String v = this.decls(n).get(prop);
               if (v == null) {
                  return "0px";
               }

               double d = Css.length(v, this.fontSize(n), 16.0);
               return Double.isNaN(d) ? "0px" : px(d);
            }
            case "opacity": {
               String v = this.decls(n).get(prop);
               return v == null ? "1" : v;
            }
            case "position": {
               String v = this.decls(n).get(prop);
               return v == null ? "static" : v;
            }
            case "overflow":
            case "overflow-x":
            case "overflow-y": {
               String v = this.decls(n).get(prop);
               if (v == null) {
                  v = this.decls(n).get("overflow");
               }

               return v == null ? "visible" : v;
            }
            case "z-index": {
               String v = this.decls(n).get(prop);
               return v == null ? "auto" : v;
            }
            case "float": {
               String v = this.decls(n).get("float");
               return v == null ? "none" : v;
            }
            case "box-sizing": {
               String v = this.decls(n).get(prop);
               return v == null ? "content-box" : v;
            }
            case "white-space": {
               String v = this.lookup(n, prop);
               return v == null ? (n.is("pre") ? "pre" : "normal") : v;
            }
            case "cursor": {
               String v = this.lookup(n, prop);
               return v == null ? "auto" : v;
            }
            case "list-style-type": {
               String v = this.lookup(n, prop);
               return v == null ? "disc" : v;
            }
            case "text-decoration":
            case "text-decoration-line": {
               String v = this.decls(n).get("text-decoration-line");
               return v == null ? (!n.is("a") && !n.is("u") ? "none" : "underline") : v;
            }
            case "text-transform": {
               String v = this.lookup(n, prop);
               return v == null ? "none" : v;
            }
            case "transform":
            case "filter":
            case "box-shadow":
            case "text-shadow":
            case "background-image": {
               String v = this.decls(n).get(prop);
               return v == null ? "none" : v;
            }
            case "pointer-events": {
               String v = this.lookup(n, prop);
               return v == null ? "auto" : v;
            }
            case "direction": {
               String v = this.lookup(n, prop);
               return v == null ? "ltr" : v;
            }
            default: {
               String v = this.lookup(n, prop);
               return v == null ? "" : v;
            }
         }
      }

      @Override
      String priority(String prop) {
         return "";
      }

      @Override
      List<String> names() {
         List<String> out = new ArrayList<>(this.decls(this.el).keySet());
         return out;
      }

      @Override
      boolean write(String prop, String value, String priority) {
         return false;
      }

      @Override
      String cssText() {
         return "";
      }

      @Override
      boolean setCssText(String text) {
         return false;
      }
   }

   abstract static class Decl extends DomObj {
      final DomHost h;

      Decl(DomHost h, JsObject proto) {
         super(proto, null);
         this.h = h;
      }

      abstract String read(String var1);

      abstract String priority(String var1);

      abstract List<String> names();

      abstract boolean write(String var1, String var2, String var3);

      abstract String cssText();

      abstract boolean setCssText(String var1);

      boolean readOnly() {
         return false;
      }

      @Override
      public Prop getOwn(Object key) {
         Prop p = super.getOwn(key);
         if (p == null && key instanceof String s && !s.isEmpty()) {
            int idx = Js.arrayIndex(s);
            if (idx >= 0) {
               List<String> ns = this.names();
               return idx < ns.size() ? new Prop(ns.get(idx), 2) : null;
            } else if (this.proto != null && this.proto.hasProperty(s)) {
               return null;
            } else {
               String k = DomStyle.cssName(s);
               return !DomStyle.known(k) ? null : new Prop(this.read(k), this.readOnly() ? 2 : 7);
            }
         } else {
            return p;
         }
      }

      @Override
      protected boolean writeOwn(Object key, Prop p, Object value) {
         if (key instanceof String s && super.getOwn(key) == null) {
            String k = DomStyle.cssName(s);
            if (DomStyle.known(k)) {
               return this.write(k, value == Js.NULL ? "" : Js.toStr(value), "");
            }
         }

         return super.writeOwn(key, p, value);
      }
   }

   static final class StyleObj extends DomStyle.Decl {
      final Node owner;

      StyleObj(DomHost h, JsObject proto, Node owner) {
         super(h, proto);
         this.owner = owner;
      }

      private List<String[]> list() {
         return DomStyle.parse(this.owner.attr("style"));
      }

      private void save(List<String[]> l) {
         this.owner.setAttr("style", DomStyle.serialize(l));
         Node.touch();
      }

      @Override
      String read(String prop) {
         List<String[]> l = this.list();

         for (String[] d : l) {
            if (d[0].equals(prop)) {
               return d[1];
            }
         }

         for (String box : new String[]{"margin", "padding"}) {
            if (prop.startsWith(box + "-")) {
               for (String[] dx : l) {
                  if (dx[0].equals(box)) {
                     String[] t = dx[1].trim().split("\\s+");
                     String top = t[0];
                     String right = t.length > 1 ? t[1] : t[0];
                     String bottom = t.length > 2 ? t[2] : t[0];
                     String left = t.length > 3 ? t[3] : right;
                     String side = prop.substring(box.length() + 1);
                     return side.equals("top") ? top : (side.equals("right") ? right : (side.equals("bottom") ? bottom : (side.equals("left") ? left : "")));
                  }
               }
            }
         }

         return "";
      }

      @Override
      String priority(String prop) {
         for (String[] d : this.list()) {
            if (d[0].equals(prop)) {
               return d[2];
            }
         }

         return "";
      }

      @Override
      List<String> names() {
         List<String> out = new ArrayList<>();

         for (String[] d : this.list()) {
            out.add(d[0]);
         }

         return out;
      }

      @Override
      boolean write(String prop, String value, String priority) {
         List<String[]> l = this.list();
         String v = value.trim();
         if (DomStyle.boxShorthand(prop)) {
            for (String side : DomStyle.SIDES) {
               String lp = prop + "-" + side;
               l.removeIf(d -> d[0].equals(lp));
            }
         }

         String[] hit = null;

         for (String[] d : l) {
            if (d[0].equals(prop)) {
               hit = d;
               break;
            }
         }

         if (v.isEmpty()) {
            if (hit != null) {
               l.remove(hit);
               this.save(l);
            }

            return true;
         } else {
            if (v.toLowerCase(Locale.ROOT).endsWith("!important")) {
               v = v.substring(0, v.length() - 10).trim();
               priority = "important";
            }

            if (hit != null) {
               hit[1] = v;
               hit[2] = priority;
            } else {
               l.add(new String[]{prop, v, priority});
            }

            this.save(l);
            return true;
         }
      }

      @Override
      String cssText() {
         return DomStyle.serialize(this.list());
      }

      @Override
      boolean setCssText(String text) {
         this.save(DomStyle.parse(text));
         return true;
      }
   }
}
