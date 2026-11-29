package com.example.beautifuldecor.browser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class Layout {
   private static final double CSS_PX = 0.55;
   private static final int MAX_ITEMS = 90000;
   private static final int MAX_TABLE_DEPTH = 4;
   private static final Set<String> SKIP = new HashSet<>(
      Arrays.asList(
         "script",
         "style",
         "head",
         "template",
         "svg",
         "canvas",
         "noembed",
         "noframes",
         "map",
         "datalist",
         "object",
         "embed",
         "math",
         "link",
         "meta",
         "base",
         "title",
         "param",
         "track",
         "source",
         "option",
         "optgroup",
         "colgroup",
         "col",
         "frame",
         "frameset",
         "select-menu",
         "#comment",
         "#fragment"
      )
   );
   private static final Set<String> BLOCK = new HashSet<>(
      Arrays.asList(
         "#document",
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
         "li",
         "dl",
         "dt",
         "dd",
         "blockquote",
         "pre",
         "form",
         "fieldset",
         "section",
         "article",
         "aside",
         "nav",
         "header",
         "footer",
         "main",
         "figure",
         "figcaption",
         "address",
         "details",
         "summary",
         "hr",
         "center",
         "legend",
         "menu",
         "dir",
         "caption",
         "noscript",
         "table",
         "tr",
         "td",
         "th",
         "tbody",
         "thead",
         "tfoot",
         "dialog",
         "listing",
         "xmp"
      )
   );
   private static final Set<String> DISPLAY_BLOCK = new HashSet<>(
      Arrays.asList("block", "flex", "grid", "list-item", "table", "flow-root", "table-row", "table-cell", "table-row-group")
   );
   private static final Set<String> DISPLAY_INLINE = new HashSet<>(
      Arrays.asList("inline", "inline-block", "inline-flex", "inline-grid", "contents", "inline-table")
   );
   private static final int T_TEXT = 0;
   private static final int T_SPACE = 1;
   private static final int T_IMAGE = 2;
   private static final int T_CONTROL = 3;

   private Layout() {
   }

   public static Page layout(Node doc, String baseUrl, Css.Sheet sheet, int width, Layout.Metrics metrics, Layout.Images images, int zoomPct) {
      Layout.Builder b = new Layout.Builder(new Page(), baseUrl, sheet, metrics, images, Math.max(50, zoomPct));
      Node baseTag = doc.find("base");
      if (baseTag != null && baseTag.attr("href") != null) {
         String nb = Url.resolve(baseUrl, baseTag.attr("href"));
         if (nb != null && Url.isWeb(nb)) {
            b.base = nb;
         }
      }

      Node title = doc.find("title");
      b.page.title = title == null ? "" : title.textContent();
      b.page.width = width;
      b.scripting = doc.scripting;
      b.cx = 6;
      b.cw = Math.max(60, width - 12);
      b.out = b.page.items;
      b.walkChildren(doc, new Layout.St());
      b.flushLine();
      b.page.height = b.y + 12;
      return b.page;
   }

   private static final class Builder {
      final Page page;
      String base;
      final Css.Sheet sheet;
      final Layout.Metrics m;
      final Layout.Images images;
      final int zoom;
      List<Page.Item> out;
      int y;
      int gap;
      int cx;
      int cw;
      int align;
      int extent;
      boolean measuring;
      int tableDepth;
      boolean skipNewline;
      boolean scripting;
      final List<int[]> lists = new ArrayList<>();
      List<Layout.Frag> line = new ArrayList<>();
      int lineW;

      Builder(Page page, String base, Css.Sheet sheet, Layout.Metrics m, Layout.Images images, int zoom) {
         this.page = page;
         this.base = base;
         this.sheet = sheet;
         this.m = m;
         this.images = images;
         this.zoom = zoom;
      }

      int eff(Layout.St s) {
         return Math.max(40, Math.round(s.scale * this.zoom / 100.0F));
      }

      boolean full() {
         return this.out.size() > 90000;
      }

      void applyGap() {
         this.y = this.y + this.gap;
         this.gap = 0;
      }

      void box(Node n, int x, int yy, int w, int h) {
         if (!this.measuring && h > 0 && w > 0 && n.isElement() && this.page.boxes.size() < 90000) {
            this.page.boxes.add(new Page.Box(n, x, yy, w, h));
         }
      }

      boolean hasContent() {
         for (Layout.Frag f : this.line) {
            if (f.type != 1) {
               return true;
            }
         }

         return false;
      }

      Page.Item add(int kind, int x, int yy, int w, int h) {
         Page.Item it = new Page.Item();
         it.kind = kind;
         it.x = x;
         it.y = yy;
         it.w = w;
         it.h = h;
         this.out.add(it);
         return it;
      }

      static int css(Map<String, String> d, String key, int dflt) {
         String v = d.get(key);
         if (v == null) {
            return dflt;
         } else {
            double px = Css.length(v.trim(), 16.0, 16.0);
            return Double.isNaN(px) ? dflt : (int)Math.max(0L, Math.min(40L, Math.round(px * 0.55)));
         }
      }

      static int cssIndent(Map<String, String> d) {
         return css(d, "margin-left", 0) + css(d, "padding-left", 0);
      }

      String resolve(String ref) {
         return Url.resolve(this.base, ref);
      }

      void noteAnchor(Node n) {
         if (!this.measuring) {
            String id = n.attr("id");
            if (id != null && !id.isEmpty()) {
               this.page.anchors.putIfAbsent(id, this.y + this.gap);
            }

            if (n.is("a")) {
               String name = n.attr("name");
               if (name != null && !name.isEmpty()) {
                  this.page.anchors.putIfAbsent(name, this.y + this.gap);
               }
            }
         }
      }

      Layout.St style(Node n, Layout.St parent, Map<String, String> d) {
         Layout.St s = new Layout.St(parent);
         s.node = n;
         String tag = n.tag;
         switch (tag) {
            case "b":
            case "strong":
               s.flags |= 1;
               break;
            case "th":
               s.flags |= 1;
               s.align = 1;
               break;
            case "i":
            case "em":
            case "cite":
            case "dfn":
            case "var":
            case "address":
               s.flags |= 2;
               break;
            case "u":
            case "ins":
               s.flags |= 4;
               break;
            case "s":
            case "strike":
            case "del":
               s.flags |= 8;
               break;
            case "code":
            case "kbd":
            case "samp":
            case "tt":
               s.role = 4;
               break;
            case "pre":
            case "listing":
            case "xmp":
               s.role = 4;
               s.pre = true;
               break;
            case "small":
               s.scale = s.scale * 85 / 100;
               break;
            case "big":
               s.scale = s.scale * 120 / 100;
               break;
            case "sub":
            case "sup":
               s.scale = s.scale * 75 / 100;
               break;
            case "h1":
               heading(s, 180);
               break;
            case "h2":
               heading(s, 145);
               break;
            case "h3":
               heading(s, 125);
               break;
            case "h4":
               heading(s, 110);
               break;
            case "h5":
               heading(s, 100);
               break;
            case "h6":
               heading(s, 90);
               break;
            case "mark":
               s.role = 5;
               break;
            case "figcaption":
               s.role = 3;
               break;
            case "caption":
               s.flags |= 1;
               s.align = 1;
               break;
            case "summary":
            case "legend":
               s.flags |= 1;
               break;
            case "center":
               s.align = 1;
         }

         String al = n.attr("align");
         if (al != null) {
            String var9 = al.toLowerCase(Locale.ROOT);
            switch (var9) {
               case "center":
               case "middle":
                  s.align = 1;
                  break;
               case "right":
                  s.align = 2;
                  break;
               case "left":
                  s.align = 0;
            }
         }

         this.applyCss(s, d, parent);
         return s;
      }

      static void heading(Layout.St s, int pct) {
         s.flags |= 1;
         s.role = 1;
         s.scale = s.scale * pct / 100;
      }

      void applyCss(Layout.St s, Map<String, String> d, Layout.St parent) {
         if (!d.isEmpty()) {
            String v = d.get("font-weight");
            if (v != null) {
               boolean bold = v.equals("bold") || v.equals("bolder");
               if (!bold && v.matches("\\d+")) {
                  bold = Integer.parseInt(v) >= 600;
               }

               if (bold) {
                  s.flags |= 1;
               } else if (v.equals("normal") || v.equals("lighter") || v.matches("\\d+")) {
                  s.flags &= -2;
               }
            }

            v = d.get("font-style");
            if (v != null) {
               if (v.startsWith("italic") || v.startsWith("oblique")) {
                  s.flags |= 2;
               } else if (v.equals("normal")) {
                  s.flags &= -3;
               }
            }

            v = d.get("text-decoration-line");
            if (v != null) {
               if (v.contains("none")) {
                  s.flags &= -13;
               }

               if (v.contains("underline")) {
                  s.flags |= 4;
               }

               if (v.contains("line-through")) {
                  s.flags |= 8;
               }
            }

            v = d.get("text-align");
            if (v != null) {
               switch (v) {
                  case "center":
                  case "-webkit-center":
                     s.align = 1;
                     break;
                  case "right":
                  case "end":
                     s.align = 2;
                     break;
                  case "left":
                  case "start":
                  case "justify":
                     s.align = 0;
               }
            }

            v = d.get("white-space");
            if (v != null) {
               s.pre = v.equals("pre") || v.equals("pre-wrap") || v.equals("break-spaces");
            }

            v = d.get("text-transform");
            if (v != null) {
               s.transform = switch (v) {
                  case "uppercase" -> 1;
                  case "lowercase" -> 2;
                  case "capitalize" -> 3;
                  default -> 0;
               };
            }

            v = d.get("list-style-type");
            if (v != null) {
               s.listNone = v.equals("none");
            }

            v = d.get("font-size");
            if (v != null) {
               int pct = fontPercent(v, parent.scale);
               if (pct > 0) {
                  s.scale = Math.max(50, Math.min(300, pct));
               }
            }
         }
      }

      static int fontPercent(String v, int parentScale) {
         switch (v) {
            case "xx-small":
               return 60;
            case "x-small":
               return 70;
            case "small":
               return 85;
            case "medium":
               return 100;
            case "large":
               return 115;
            case "x-large":
               return 130;
            case "xx-large":
            case "xxx-large":
               return 160;
            case "smaller":
               return parentScale * 85 / 100;
            case "larger":
               return parentScale * 118 / 100;
            default:
               if (v.endsWith("%")) {
                  try {
                     return (int)Math.round(parentScale * Double.parseDouble(v.substring(0, v.length() - 1)) / 100.0);
                  } catch (NumberFormatException ignored) {
                     return -1;
                  }
               } else if (v.endsWith("rem")) {
                  double px = Css.length(v, 16.0, 16.0);
                  return Double.isNaN(px) ? -1 : (int)Math.round(px / 16.0 * 100.0);
               } else if (v.endsWith("em")) {
                  double em = Css.length(v, 1.0, 1.0);
                  return Double.isNaN(em) ? -1 : (int)Math.round(parentScale * em);
               } else {
                  double px = Css.length(v, 16.0, 16.0);
                  return Double.isNaN(px) ? -1 : (int)Math.round(px / 16.0 * 100.0);
               }
         }
      }

      void walkChildren(Node n, Layout.St s) {
         for (Node c : n.children) {
            if (this.full()) {
               return;
            }

            this.walk(c, s);
         }
      }

      boolean isBlock(String tag, String display) {
         if (display != null) {
            if (Layout.DISPLAY_BLOCK.contains(display)) {
               return true;
            }

            if (Layout.DISPLAY_INLINE.contains(display)) {
               return false;
            }
         }

         return Layout.BLOCK.contains(tag);
      }

      void walk(Node n, Layout.St parent) {
         if (n.isText()) {
            this.text(n.text, parent);
         } else {
            String tag = n.tag;
            if (!Layout.SKIP.contains(tag) && n.attr("hidden") == null) {
               if (!tag.equals("dialog") || n.attr("open") != null) {
                  if (!this.scripting || !tag.equals("noscript")) {
                     Map<String, String> d = this.sheet == null ? Map.of() : this.sheet.match(n);
                     String display = d.get("display");
                     if (!"none".equals(display)
                        && !"hidden".equals(d.get("visibility"))
                        && !"collapse".equals(d.get("visibility"))
                        && !"0".equals(d.get("opacity"))) {
                        Layout.St s = this.style(n, parent, d);
                        this.noteAnchor(n);
                        switch (tag) {
                           case "br":
                              this.lineBreak(s);
                              break;
                           case "img":
                              this.image(n, s, d);
                              break;
                           case "input":
                           case "button":
                           case "select":
                           case "textarea":
                              this.control(n, s);
                              break;
                           case "hr":
                              this.rule();
                              break;
                           case "audio":
                              this.audio(n, s);
                              break;
                           case "video":
                              this.video(n, s);
                              break;
                           case "iframe":
                              this.iframe(n, s);
                              break;
                           case "table":
                              this.table(n, s, d);
                              break;
                           case "a":
                              String href = n.attr("href") == null ? null : this.resolve(n.attr("href"));
                              if (href != null && n.attr("download") != null && Url.isWeb(href)) {
                                 href = "hs:download?url=" + Url.encode(href);
                              }

                              if (href != null) {
                                 s.href = href;
                                 s.flags |= 4;
                                 s.role = 2;
                                 this.applyLinkCss(s, d);
                              }

                              this.genericElement(n, s, d, display);
                              break;
                           case "ul":
                           case "ol":
                           case "menu":
                           case "dir":
                              this.list(n, s, d);
                              break;
                           case "li":
                              if (this.isBlock("li", display)) {
                                 this.listItem(n, s, d);
                              } else {
                                 this.walkChildren(n, s);
                              }
                              break;
                           case "pre":
                           case "listing":
                           case "xmp":
                              this.preBlock(n, s, d);
                              break;
                           case "blockquote":
                              this.quote(n, s, d);
                              break;
                           case "p":
                              this.block(n, s, d, 6, 6, 0, true);
                              break;
                           case "h1":
                              this.block(n, s, d, 9, 6, 0, true);
                              break;
                           case "h2":
                              this.block(n, s, d, 8, 5, 0, true);
                              break;
                           case "h3":
                              this.block(n, s, d, 7, 4, 0, true);
                              break;
                           case "h4":
                           case "h5":
                           case "h6":
                              this.block(n, s, d, 6, 4, 0, true);
                              break;
                           case "dl":
                              this.block(n, s, d, 4, 4, 0, true);
                              break;
                           case "dt":
                              this.block(n, s, d, 3, 0, 0, true);
                              break;
                           case "dd":
                              this.block(n, s, d, 1, 1, 14, true);
                              break;
                           case "figure":
                              this.block(n, s, d, 6, 6, 0, true);
                              break;
                           case "form":
                           case "fieldset":
                              this.block(n, s, d, 4, 4, 0, true);
                              break;
                           default:
                              this.genericElement(n, s, d, display);
                        }
                     }
                  }
               }
            }
         }
      }

      void applyLinkCss(Layout.St s, Map<String, String> d) {
         String v = d.get("text-decoration-line");
         if (v != null && v.contains("none")) {
            s.flags &= -5;
         }
      }

      void genericElement(Node n, Layout.St s, Map<String, String> d, String display) {
         if (this.isBlock(n.tag, display)) {
            this.block(n, s, d, 0, 0, 0, true);
         } else {
            this.walkChildren(n, s);
         }
      }

      void block(Node n, Layout.St s, Map<String, String> d, int top, int bottom, int indent, boolean cssIndent) {
         this.flushLine();
         top = css(d, "margin-top", top);
         bottom = css(d, "margin-bottom", bottom);
         if (cssIndent) {
            indent += cssIndent(d);
         }

         this.gap = Math.max(this.gap, top);
         int oldCx = this.cx;
         int oldCw = this.cw;
         int oldAlign = this.align;
         int startY = this.y + this.gap;
         this.cx += indent;
         this.cw = Math.max(40, this.cw - indent);
         this.align = s.align;
         this.walkChildren(n, s);
         this.flushLine();
         this.box(n, oldCx, startY, oldCw, this.y - startY);
         this.cx = oldCx;
         this.cw = oldCw;
         this.align = oldAlign;
         this.gap = Math.max(this.gap, bottom);
      }

      void quote(Node n, Layout.St s, Map<String, String> d) {
         this.flushLine();
         this.gap = Math.max(this.gap, css(d, "margin-top", 6));
         this.applyGap();
         Page.Item bar = this.add(1, this.cx + 2, this.y, 2, 0);
         bar.fill = 1;
         int boxX = this.cx;
         int boxW = this.cw;
         int oldCx = this.cx;
         int oldCw = this.cw;
         int oldAlign = this.align;
         this.cx += 12;
         this.cw = Math.max(40, this.cw - 12);
         this.align = s.align;
         this.walkChildren(n, s);
         this.flushLine();
         bar.h = Math.max(2, this.y - bar.y);
         this.box(n, boxX, bar.y, boxW, bar.h);
         this.cx = oldCx;
         this.cw = oldCw;
         this.align = oldAlign;
         this.gap = Math.max(this.gap, css(d, "margin-bottom", 6));
      }

      void preBlock(Node n, Layout.St s, Map<String, String> d) {
         this.flushLine();
         this.gap = Math.max(this.gap, 6);
         this.applyGap();
         Page.Item bg = this.add(1, this.cx, this.y, this.cw, 0);
         bg.fill = 0;
         int oldCx = this.cx;
         int oldCw = this.cw;
         int oldAlign = this.align;
         this.cx += 4;
         this.cw = Math.max(40, this.cw - 8);
         this.align = 0;
         this.y += 3;
         this.skipNewline = true;
         this.walkChildren(n, s);
         this.skipNewline = false;
         this.flushLine();
         this.y += 3;
         bg.h = this.y - bg.y;
         this.box(n, bg.x, bg.y, bg.w, bg.h);
         this.cx = oldCx;
         this.cw = oldCw;
         this.align = oldAlign;
         this.gap = Math.max(this.gap, 6);
      }

      void rule() {
         this.flushLine();
         this.gap = Math.max(this.gap, 5);
         this.applyGap();
         Page.Item r = this.add(1, this.cx, this.y, this.cw, 1);
         r.fill = 3;
         this.y++;
         this.gap = 5;
      }

      void list(Node n, Layout.St s, Map<String, String> d) {
         boolean ordered = n.is("ol");
         int start = 1;

         try {
            if (n.attr("start") != null) {
               start = Integer.parseInt(n.attr("start").trim());
            }
         } catch (NumberFormatException ignored) {
         }

         this.lists.add(new int[]{ordered ? 1 : 0, start});
         int indent = s.listNone ? 0 : 14;
         if (d.containsKey("padding-left") || d.containsKey("margin-left")) {
            indent = cssIndent(d);
         }

         int depth = this.lists.size();
         this.block(n, s, d, depth == 1 ? 4 : 1, depth == 1 ? 4 : 1, indent, false);
         this.lists.remove(this.lists.size() - 1);
      }

      void listItem(Node n, Layout.St s, Map<String, String> d) {
         this.flushLine();
         this.gap = Math.max(this.gap, 1);
         this.applyGap();
         int[] list = this.lists.isEmpty() ? null : this.lists.get(this.lists.size() - 1);
         String label = null;
         if (!s.listNone) {
            label = list != null && list[0] == 1 ? list[1]++ + "." : "•";
         }

         if (label != null) {
            int sc = this.eff(s);
            int bw = this.m.width(label, 0, sc);
            Page.Item it = this.add(0, this.cx - bw - 4, this.y, bw, this.m.lineHeight(sc));
            it.text = label;
            it.scale = sc;
            it.role = 0;
            it.node = n;
            this.extent = Math.max(this.extent, it.x + it.w);
         }

         this.block(n, s, d, 0, 1, 0, true);
      }

      static boolean isCjk(int cp) {
         return cp >= 11904 && cp <= 40959
            || cp >= 44032 && cp <= 55215
            || cp >= 63744 && cp <= 64255
            || cp >= 65280 && cp <= 65519
            || cp >= 12288 && cp <= 12543;
      }

      static boolean isZeroWidth(char c) {
         return c >= 8203 && c <= 8207 || c == 8288 || c == '\ufeff' || c == 173;
      }

      void text(String raw, Layout.St s) {
         String t = raw;
         boolean dirty = false;

         for (int i = 0; i < t.length() && !dirty; i++) {
            dirty = isZeroWidth(t.charAt(i));
         }

         if (dirty) {
            StringBuilder sb = new StringBuilder(t.length());

            for (int i = 0; i < t.length(); i++) {
               if (!isZeroWidth(t.charAt(i))) {
                  sb.append(t.charAt(i));
               }
            }

            t = sb.toString();
         }

         if (s.pre) {
            this.preText(t, s);
         } else {
            int n = t.length();
            int ix = 0;

            while (ix < n && !this.full()) {
               char c = t.charAt(ix);
               if (Character.isWhitespace(c)) {
                  while (ix < n && Character.isWhitespace(t.charAt(ix))) {
                     ix++;
                  }

                  this.addSpace(s);
               } else {
                  int j = ix;
                  int cp = t.codePointAt(ix);
                  if (isCjk(cp)) {
                     j = ix + Character.charCount(cp);
                  } else {
                     while (j < n && !Character.isWhitespace(t.charAt(j)) && !isCjk(t.codePointAt(j))) {
                        j += Character.charCount(t.codePointAt(j));
                     }
                  }

                  this.addWord(transform(t.substring(ix, j), s), s);
                  ix = j;
               }
            }
         }
      }

      static String transform(String w, Layout.St s) {
         switch (s.transform) {
            case 1:
               return w.toUpperCase();
            case 2:
               return w.toLowerCase();
            case 3:
               return w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1);
            default:
               return w;
         }
      }

      void preText(String t, Layout.St s) {
         if (this.skipNewline) {
            this.skipNewline = false;
            if (t.startsWith("\r\n")) {
               t = t.substring(2);
            } else if (t.startsWith("\n")) {
               t = t.substring(1);
            }
         }

         StringBuilder seg = new StringBuilder();

         for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '\n') {
               if (seg.length() > 0) {
                  this.addWord(seg.toString(), s);
                  seg.setLength(0);
               }

               this.lineBreak(s);
            } else if (c == '\t') {
               seg.append("    ");
            } else if (c != '\r') {
               seg.append(c == 160 ? ' ' : c);
            }
         }

         if (seg.length() > 0) {
            this.addWord(seg.toString(), s);
         }
      }

      void addSpace(Layout.St s) {
         if (!this.line.isEmpty() && this.line.get(this.line.size() - 1).type != 1) {
            int sc = this.eff(s);
            Layout.Frag f = new Layout.Frag();
            f.type = 1;
            f.text = " ";
            f.flags = s.flags;
            f.scale = sc;
            f.role = s.role;
            f.href = s.href;
            f.node = s.node;
            f.w = this.m.width(" ", s.flags, sc);
            f.h = this.m.lineHeight(sc);
            this.line.add(f);
            this.lineW = this.lineW + f.w;
         }
      }

      void addWord(String word, Layout.St s) {
         if (!word.isEmpty()) {
            int sc = this.eff(s);
            int w = this.m.width(word, s.flags, sc);
            if (this.lineW + w > this.cw && this.hasContent()) {
               this.flushLine();
            }

            if (w <= this.cw) {
               this.pushText(word, s, sc);
            } else {
               int i = 0;

               while (i < word.length()) {
                  int end = i;
                  int acc = 0;

                  while (end < word.length()) {
                     int step = Character.charCount(word.codePointAt(end));
                     int cwid = this.m.width(word.substring(end, end + step), s.flags, sc);
                     if (acc + cwid > this.cw - this.lineW && end > i) {
                        break;
                     }

                     acc += cwid;
                     end += step;
                  }

                  if (end == i) {
                     end = i + Character.charCount(word.codePointAt(i));
                  }

                  this.pushText(word.substring(i, end), s, sc);
                  i = end;
                  if (end < word.length()) {
                     this.flushLine();
                  }
               }
            }
         }
      }

      void pushText(String piece, Layout.St s, int sc) {
         Layout.Frag f = new Layout.Frag();
         f.type = 0;
         f.text = piece;
         f.flags = s.flags;
         f.scale = sc;
         f.role = s.role;
         f.href = s.href;
         f.node = s.node;
         f.w = this.m.width(piece, s.flags, sc);
         f.h = this.m.lineHeight(sc);
         this.line.add(f);
         this.lineW = this.lineW + f.w;
      }

      void addInline(Layout.Frag f) {
         if (this.lineW + f.w > this.cw && this.hasContent()) {
            this.flushLine();
         }

         this.line.add(f);
         this.lineW = this.lineW + f.w;
      }

      void lineBreak(Layout.St s) {
         if (this.hasContent()) {
            this.flushLine();
         } else {
            this.line.clear();
            this.lineW = 0;
            this.applyGap();
            this.y = this.y + this.m.lineHeight(this.eff(s));
         }
      }

      void flushLine() {
         while (!this.line.isEmpty() && this.line.get(this.line.size() - 1).type == 1) {
            this.lineW = this.lineW - this.line.remove(this.line.size() - 1).w;
         }

         if (this.line.isEmpty()) {
            this.lineW = 0;
         } else {
            this.applyGap();
            int lineH = 0;

            for (Layout.Frag f : this.line) {
               lineH = Math.max(lineH, f.h);
            }

            int total = this.lineW;
            int x = this.cx;
            if (this.align == 1) {
               x += Math.max(0, (this.cw - total) / 2);
            } else if (this.align == 2) {
               x += Math.max(0, this.cw - total);
            }

            this.extent = Math.max(this.extent, x + total);
            Page.Item cur = null;
            StringBuilder sb = null;

            for (Layout.Frag f : this.line) {
               if (f.type != 0 && f.type != 1) {
                  if (cur != null) {
                     cur.text = sb.toString();
                     cur = null;
                  }

                  Page.Item it = this.add(f.type == 2 ? 2 : 3, x, this.y + lineH - f.h, f.w, f.h);
                  it.src = f.control != null ? f.control : f.src;
                  it.alt = f.alt;
                  it.text = f.text;
                  it.fill = f.fill;
                  it.href = f.href;
                  it.flags = f.flags;
                  it.scale = f.scale;
                  it.role = f.role;
                  it.node = f.node;
               } else if (cur != null
                  && cur.flags == f.flags
                  && cur.scale == f.scale
                  && cur.role == f.role
                  && cur.node == f.node
                  && Objects.equals(cur.href, f.href)) {
                  sb.append(f.text);
                  cur.w = cur.w + f.w;
               } else {
                  if (cur != null) {
                     cur.text = sb.toString();
                  }

                  cur = this.add(0, x, this.y + lineH - f.h, f.w, f.h);
                  cur.flags = f.flags;
                  cur.scale = f.scale;
                  cur.role = f.role;
                  cur.href = f.href;
                  cur.node = f.node;
                  sb = new StringBuilder(f.text);
               }

               x += f.w;
            }

            if (cur != null) {
               cur.text = sb.toString();
            }

            this.y += lineH;
            this.line = new ArrayList<>();
            this.lineW = 0;
         }
      }

      static int attrInt(Node n, String name) {
         String v = n.attr(name);
         if (v == null) {
            return -1;
         } else {
            v = v.trim().toLowerCase(Locale.ROOT);
            if (!v.endsWith("%") && !v.endsWith("auto")) {
               if (v.endsWith("px")) {
                  v = v.substring(0, v.length() - 2);
               }

               try {
                  return (int)Math.round(Double.parseDouble(v));
               } catch (NumberFormatException ignored) {
                  return -1;
               }
            } else {
               return -1;
            }
         }
      }

      String imageSource(Node n) {
         for (String key : new String[]{"src", "data-src", "data-lazy-src", "data-original"}) {
            String v = n.attr(key);
            if (v != null && !v.isBlank() && !v.trim().toLowerCase(Locale.ROOT).startsWith("data:")) {
               return this.resolve(v);
            }
         }

         String set = n.attr("srcset");
         if (set == null) {
            set = n.attr("data-srcset");
         }

         if (set != null && !set.isBlank()) {
            String first = set.trim().split(",")[0].trim().split("\\s+")[0];
            if (!first.isEmpty() && !first.toLowerCase(Locale.ROOT).startsWith("data:")) {
               return this.resolve(first);
            }
         }

         return null;
      }

      void image(Node n, Layout.St s, Map<String, String> d) {
         String alt = n.attr("alt") == null ? "" : n.attr("alt").trim();
         String src = this.imageSource(n);
         int aw = attrInt(n, "width");
         int ah = attrInt(n, "height");
         if (aw < 0) {
            aw = pxOf(d.get("width"));
         }

         if (ah < 0) {
            ah = pxOf(d.get("height"));
         }

         if ((aw < 0 || aw > 2) && (ah < 0 || ah > 2)) {
            if (src != null && Url.isWeb(src)) {
               int[] nat = this.images.size(src);
               if (!this.measuring) {
                  this.page.imageSrcs.add(src);
               }

               if (nat != null && nat[0] == 0) {
                  this.altText(alt, s);
               } else {
                  int w;
                  int h;
                  if (aw > 0 && ah > 0) {
                     w = aw;
                     h = ah;
                  } else if (nat != null) {
                     if (aw > 0) {
                        w = aw;
                        h = Math.max(1, Math.round((float)nat[1] * aw / nat[0]));
                     } else if (ah > 0) {
                        h = ah;
                        w = Math.max(1, Math.round((float)nat[0] * ah / nat[1]));
                     } else {
                        w = nat[0];
                        h = nat[1];
                     }
                  } else if (aw > 0) {
                     w = aw;
                     h = Math.max(8, aw * 3 / 4);
                  } else if (ah > 0) {
                     h = ah;
                     w = ah;
                  } else {
                     w = 96;
                     h = 64;
                  }

                  w = Math.max(1, (int)Math.round(w * 0.55 * this.zoom / 100.0));
                  h = Math.max(1, (int)Math.round(h * 0.55 * this.zoom / 100.0));
                  if (w > this.cw) {
                     h = Math.max(1, Math.round((float)h * this.cw / w));
                     w = this.cw;
                  }

                  if (h > 1600) {
                     w = Math.max(1, Math.round(w * 1600.0F / h));
                     h = 1600;
                  }

                  Layout.Frag f = new Layout.Frag();
                  f.type = 2;
                  f.w = w;
                  f.h = h;
                  f.src = src;
                  f.alt = alt;
                  f.href = s.href;
                  f.node = s.node;
                  f.scale = this.eff(s);
                  this.addInline(f);
               }
            } else {
               this.altText(alt, s);
            }
         }
      }

      static int pxOf(String v) {
         if (v == null) {
            return -1;
         } else {
            double px = Css.length(v.trim(), 16.0, 16.0);
            return Double.isNaN(px) ? -1 : (int)Math.round(px);
         }
      }

      void altText(String alt, Layout.St s) {
         if (alt != null && !alt.isBlank()) {
            Layout.St muted = new Layout.St(s);
            muted.role = s.href != null ? 2 : 3;
            muted.flags |= 2;
            this.text("[" + alt + "]", muted);
         }
      }

      void control(Node n, Layout.St s) {
         String tag = n.tag;
         String type = n.attr("type") == null ? "text" : n.attr("type").toLowerCase(Locale.ROOT);
         int sc = this.eff(s);
         int lh = this.m.lineHeight(sc);
         Layout.Frag f = new Layout.Frag();
         f.type = 3;
         f.scale = sc;
         f.flags = 0;
         f.role = 0;
         f.href = s.href;
         f.node = n;
         String label;
         switch (tag) {
            case "button":
               label = n.textContent();
               if (label.isEmpty()) {
                  label = "Botón";
               }

               f.control = "button";
               f.fill = 4;
               break;
            case "select":
               Node chosen = null;
               Node first = null;

               for (Node o : optionsOf(n)) {
                  first = first == null ? o : first;
                  if (o.isChecked()) {
                     chosen = o;
                  }
               }

               Node opt = chosen != null ? chosen : first;
               label = (opt == null ? "" : opt.textContent()) + " ▾";
               f.control = "select";
               f.fill = 5;
               break;
            case "textarea":
               label = tailLines(n.currentValue(), 3);
               f.control = "textarea";
               f.fill = 5;
               break;
            default:
               switch (type) {
                  case "hidden":
                     return;
                  case "checkbox":
                  case "radio":
                     f.control = type + (n.isChecked() ? "-on" : "");
                     f.fill = 5;
                     f.w = Math.max(8, lh - 2);
                     f.h = f.w;
                     f.text = "";
                     this.addInline(f);
                     return;
                  case "submit":
                  case "button":
                  case "reset":
                  case "image":
                     String vx = n.attr("value");
                     if (vx == null || vx.isBlank()) {
                        vx = type.equals("reset") ? "Restablecer" : (type.equals("image") ? (n.attr("alt") == null ? "Enviar" : n.attr("alt")) : "Enviar");
                     }

                     label = vx;
                     f.control = "button";
                     f.fill = 4;
                     break;
                  default:
                     String v = n.currentValue();
                     boolean placeholder = v.isEmpty();
                     if (placeholder) {
                        v = n.attr("placeholder") == null ? "" : n.attr("placeholder");
                     }

                     if (type.equals("password") && !placeholder) {
                        v = "•".repeat(Math.min(12, v.length()));
                     }

                     label = v;
                     f.control = placeholder ? "field-hint" : "field";
                     f.fill = 5;
               }
         }

         label = clip(label);
         f.text = label;
         int textW = this.m.width(label, 0, sc);
         if (f.fill == 4) {
            f.w = textW + 12;
            f.h = lh + 6;
         } else {
            int size = attrInt(n, "size");
            int base = size > 0 ? Math.min(size, 60) * 5 : 130;
            if (n.is("textarea")) {
               f.h = lh * 3 + 6;
               base = Math.max(base, 150);
            } else {
               f.h = lh + 6;
            }

            f.w = Math.max(40, Math.min(Math.max(base, textW + 10), this.cw));
         }

         f.w = Math.min(f.w, this.cw);
         this.addInline(f);
      }

      static List<Node> optionsOf(Node select) {
         List<Node> list = new ArrayList<>();

         for (Node o : select.children) {
            if (o.is("option")) {
               list.add(o);
            } else if (o.is("optgroup")) {
               for (Node p : o.children) {
                  if (p.is("option")) {
                     list.add(p);
                  }
               }
            }
         }

         return list;
      }

      static String tailLines(String v, int max) {
         String[] lines = v.replace("\r", "").split("\n", -1);
         int from = Math.max(0, lines.length - max);
         StringBuilder sb = new StringBuilder();

         for (int i = from; i < lines.length; i++) {
            if (i > from) {
               sb.append('\n');
            }

            sb.append(clip(lines[i]));
         }

         return sb.toString();
      }

      static String clip(String label) {
         return label.length() > 60 ? label.substring(0, 60) + "…" : label;
      }

      void audio(Node n, Layout.St s) {
         String src = n.attr("src");
         if (src == null) {
            for (Node c : n.children) {
               if (c.is("source") && c.attr("src") != null) {
                  src = c.attr("src");
                  break;
               }
            }
         }

         String abs = src == null ? null : this.resolve(src);
         if (abs != null && Url.isWeb(abs)) {
            Layout.St link = new Layout.St(s);
            link.href = "hs:play?src=" + Url.encode(abs);
            String name = Url.fileName(abs, null, null);
            this.fakeButton("▶ " + name, link);
         }
      }

      void video(Node n, Layout.St s) {
         String src = n.attr("src");
         if (src == null) {
            for (Node c : n.children) {
               if (c.is("source") && c.attr("src") != null) {
                  src = c.attr("src");
                  break;
               }
            }
         }

         String abs = src == null ? null : this.resolve(src);
         this.flushLine();
         if (abs != null && Url.isWeb(abs)) {
            Layout.St play = new Layout.St(s);
            play.href = "hs:playvideo?src=" + Url.encode(abs);
            this.fakeButton("▶ " + Url.fileName(abs, null, null), play);
            Layout.St link = new Layout.St(s);
            link.href = "hs:download?url=" + Url.encode(abs);
            link.role = 2;
            link.flags |= 4;
            this.addSpace(s);
            this.text("Descargar", link);
            this.flushLine();
         } else {
            Layout.St muted = new Layout.St(s);
            muted.role = 3;
            muted.flags |= 2;
            this.text("[Video]", muted);
            this.flushLine();
         }
      }

      void iframe(Node n, Layout.St s) {
         String abs = n.attr("src") == null ? null : this.resolve(n.attr("src"));
         if (abs != null && Url.isWeb(abs)) {
            Layout.St link = new Layout.St(s);
            link.href = abs;
            link.role = 2;
            link.flags |= 4;
            this.text("[Contenido incrustado: " + Url.hostOf(abs) + "]", link);
         }
      }

      void fakeButton(String label, Layout.St s) {
         int sc = this.eff(s);
         Layout.Frag f = new Layout.Frag();
         f.type = 3;
         f.control = "button";
         f.fill = 4;
         f.text = label.length() > 48 ? label.substring(0, 48) + "…" : label;
         f.scale = sc;
         f.href = s.href;
         f.node = s.node;
         f.w = Math.min(this.cw, this.m.width(f.text, 0, sc) + 12);
         f.h = this.m.lineHeight(sc) + 6;
         this.addInline(f);
      }

      void table(Node t, Layout.St s, Map<String, String> d) {
         this.flushLine();
         List<List<Layout.Cell>> rows = new ArrayList<>();
         Node[] caption = new Node[1];
         List<Node> stray = new ArrayList<>();
         int ncols = this.collectRows(t, rows, caption, stray);
         if (this.tableDepth < 4 && ncols != 0) {
            this.gap = Math.max(this.gap, 5);
            if (caption[0] != null) {
               this.walk(caption[0], s);
               this.flushLine();
            }

            for (Node extra : stray) {
               this.walk(extra, s);
            }

            this.flushLine();
            int pad = 3;
            boolean border = false;
            String b = t.attr("border");
            if (b != null) {
               try {
                  border = Integer.parseInt(b.trim()) > 0;
               } catch (NumberFormatException ignored) {
                  border = true;
               }
            }

            this.tableDepth++;
            int[] pref = new int[ncols];
            int[] min = new int[ncols];

            for (List<Layout.Cell> row : rows) {
               for (Layout.Cell c : row) {
                  if (c.span == 1) {
                     int nat = this.measureNatural(c.node, s) + 2 * pad;
                     pref[c.col] = Math.max(pref[c.col], nat);
                     min[c.col] = Math.max(min[c.col], Math.min(nat, this.longestWord(c.node, s) + 2 * pad));
                  }
               }
            }

            for (List<Layout.Cell> row : rows) {
               for (Layout.Cell cx : row) {
                  if (cx.span > 1) {
                     int need = this.measureNatural(cx.node, s) + 2 * pad;
                     int have = 0;

                     for (int k = 0; k < cx.span; k++) {
                        have += pref[cx.col + k];
                     }

                     if (need > have) {
                        int extra = (need - have) / cx.span + 1;

                        for (int k = 0; k < cx.span; k++) {
                           pref[cx.col + k] = pref[cx.col + k] + extra;
                        }
                     }
                  }
               }
            }

            for (int k = 0; k < ncols; k++) {
               pref[k] = Math.max(pref[k], 2 * pad + 4);
               min[k] = Math.min(Math.max(min[k], 2 * pad + 4), pref[k]);
            }

            int avail = this.cw;
            int[] widths = fitColumns(pref, min, avail, this.wantsFullWidth(t, d));
            this.tableDepth--;
            this.tableDepth++;
            this.applyGap();
            int tableX = this.cx;
            int tableW = 0;

            for (int w : widths) {
               tableW += w;
            }

            if (s.align == 1 || t.is("center")) {
               tableX += Math.max(0, (avail - tableW) / 2);
            }

            int rowTop = this.y;
            int tableTop = rowTop;

            for (List<Layout.Cell> row : rows) {
               int rowH = 0;
               int[] heights = new int[row.size()];

               for (int i = 0; i < row.size(); i++) {
                  Layout.Cell cxx = row.get(i);
                  int x = tableX;

                  for (int k = 0; k < cxx.col; k++) {
                     x += widths[k];
                  }

                  int w = 0;

                  for (int k = 0; k < cxx.span; k++) {
                     w += widths[cxx.col + k];
                  }

                  heights[i] = this.layoutCell(cxx.node, s, x + pad, Math.max(10, w - 2 * pad), rowTop + pad) + 2 * pad;
                  rowH = Math.max(rowH, heights[i]);
               }

               for (Layout.Cell cxx : row) {
                  int x = tableX;

                  for (int k = 0; k < cxx.col; k++) {
                     x += widths[k];
                  }

                  int w = 0;

                  for (int k = 0; k < cxx.span; k++) {
                     w += widths[cxx.col + k];
                  }

                  this.box(cxx.node, x, rowTop, w, rowH);
                  if (border) {
                     Page.Item r = this.add(1, x, rowTop, w, rowH);
                     r.fill = 2;
                     r.flags = 16;
                  }
               }

               rowTop += rowH;
            }

            this.box(t, tableX, tableTop, tableW, rowTop - tableTop);
            this.y = rowTop;
            this.extent = Math.max(this.extent, tableX + tableW);
            this.tableDepth--;
            this.gap = 5;
         } else {
            this.block(t, s, d, 4, 4, 0, true);
         }
      }

      boolean wantsFullWidth(Node t, Map<String, String> d) {
         String w = t.attr("width");
         String cw = d.get("width");
         return "100%".equals(w == null ? null : w.trim()) || "100%".equals(cw == null ? null : cw.trim());
      }

      static int[] fitColumns(int[] pref, int[] min, int avail, boolean fill) {
         int n = pref.length;
         int[] w = (int[])pref.clone();
         int total = 0;
         int totalMin = 0;

         for (int i = 0; i < n; i++) {
            total += pref[i];
            totalMin += min[i];
         }

         if (total <= avail) {
            if (fill && total > 0) {
               int extra = avail - total;
               int given = 0;

               for (int i = 0; i < n; i++) {
                  int add = (int)((long)extra * pref[i] / total);
                  w[i] += add;
                  given += add;
               }

               w[n - 1] = w[n - 1] + (extra - given);
            }

            return w;
         } else if (totalMin < avail) {
            int room = avail - totalMin;
            int flex = total - totalMin;
            int given = 0;

            for (int i = 0; i < n; i++) {
               w[i] = min[i] + (flex == 0 ? 0 : (int)((long)room * (pref[i] - min[i]) / flex));
               given += w[i];
            }

            w[n - 1] = w[n - 1] + Math.max(0, avail - given);
            return w;
         } else {
            int given = 0;

            for (int i = 0; i < n; i++) {
               w[i] = Math.max(8, (int)((long)avail * min[i] / Math.max(1, totalMin)));
               given += w[i];
            }

            return w;
         }
      }

      int collectRows(Node t, List<List<Layout.Cell>> rows, Node[] caption, List<Node> stray) {
         List<Node[]> raw = new ArrayList<>();
         this.gather(t, raw, caption, stray);
         int[] occupied = new int[64];
         int ncols = 0;
         int rowIndex = 0;

         for (Node[] cells : raw) {
            List<Layout.Cell> row = new ArrayList<>();
            int col = 0;

            for (Node cellNode : cells) {
               while (col < 63 && occupied[col] > 0) {
                  col++;
               }

               Layout.Cell c = new Layout.Cell();
               c.node = cellNode;
               c.col = Math.min(col, 62);
               c.span = Math.max(1, Math.min(attrIntOr(cellNode, "colspan", 1), 12));
               if (c.col + c.span > 63) {
                  c.span = 63 - c.col;
               }

               c.row = rowIndex;
               int rs = Math.max(1, Math.min(attrIntOr(cellNode, "rowspan", 1), 20));

               for (int k = 0; k < c.span; k++) {
                  occupied[c.col + k] = rs;
               }

               col = c.col + c.span;
               ncols = Math.max(ncols, col);
               row.add(c);
            }

            for (int k = 0; k < occupied.length; k++) {
               if (occupied[k] > 0) {
                  occupied[k]--;
               }
            }

            for (Layout.Cell c : row) {
               int rs = Math.max(1, Math.min(attrIntOr(c.node, "rowspan", 1), 20));

               for (int kx = 0; kx < c.span; kx++) {
                  occupied[c.col + kx] = Math.max(occupied[c.col + kx], rs - 1);
               }
            }

            if (!row.isEmpty()) {
               rows.add(row);
            }

            rowIndex++;
         }

         return ncols;
      }

      static int attrIntOr(Node n, String name, int dflt) {
         int v = attrInt(n, name);
         return v <= 0 ? dflt : v;
      }

      static boolean strayWorthy(Node c) {
         return c.isText() ? !c.text.isBlank() : !Layout.SKIP.contains(c.tag) && !c.tag.equals("tr") && !c.tag.equals("td") && !c.tag.equals("th");
      }

      void gather(Node n, List<Node[]> rows, Node[] caption, List<Node> stray) {
         for (Node c : n.children) {
            if (!c.isText()) {
               String var7 = c.tag;
               switch (var7) {
                  case "tr":
                     List<Node> cells = new ArrayList<>();

                     for (Node cell : c.children) {
                        if (cell.isText() || !cell.is("td") && !cell.is("th")) {
                           if (strayWorthy(cell)) {
                              stray.add(cell);
                           }
                        } else {
                           cells.add(cell);
                        }
                     }

                     if (!cells.isEmpty()) {
                        rows.add(cells.toArray(new Node[0]));
                     }
                     break;
                  case "thead":
                  case "tbody":
                  case "tfoot":
                     this.gather(c, rows, caption, stray);
                     break;
                  case "caption":
                     caption[0] = c;
                     break;
                  case "td":
                  case "th":
                     rows.add(new Node[]{c});
                     break;
                  default:
                     if (strayWorthy(c)) {
                        stray.add(c);
                     }
               }
            } else if (strayWorthy(c)) {
               stray.add(c);
            }
         }
      }

      int longestWord(Node cell, Layout.St s) {
         int best = 0;

         for (String word : cell.textContent().split("\\s+")) {
            if (!word.isEmpty()) {
               best = Math.max(best, this.m.width(word, s.flags, this.eff(s)));
            }
         }

         return Math.min(best, 220);
      }

      int measureNatural(Node cell, Layout.St s) {
         if (this.tableDepth >= 3) {
            return Math.min(300, this.m.width(cell.textContent(), s.flags, this.eff(s)));
         } else {
            Layout.Builder.Saved saved = this.save();
            this.out = new ArrayList<>();
            this.measuring = true;
            this.y = 0;
            this.gap = 0;
            this.cx = 0;
            this.cw = 100000;
            this.extent = 0;
            this.align = 0;
            this.walkCell(cell, s);
            this.flushLine();
            int w = this.extent;
            this.restore(saved);
            return Math.min(w, 900);
         }
      }

      int layoutCell(Node cell, Layout.St tableStyle, int x, int w, int top) {
         Layout.Builder.Saved saved = this.save();
         this.cx = x;
         this.cw = w;
         this.y = top;
         this.gap = 0;
         this.align = 0;
         this.extent = 0;
         this.walkCell(cell, tableStyle);
         this.flushLine();
         int h = this.y - top;
         int extentHere = this.extent;
         this.restore(saved);
         this.extent = Math.max(this.extent, extentHere);
         return h;
      }

      void walkCell(Node cell, Layout.St tableStyle) {
         Map<String, String> d = this.sheet == null ? Map.of() : this.sheet.match(cell);
         if (!"none".equals(d.get("display"))) {
            Layout.St s = this.style(cell, tableStyle, d);
            this.noteAnchor(cell);
            this.align = s.align;
            this.walkChildren(cell, s);
         }
      }

      Layout.Builder.Saved save() {
         Layout.Builder.Saved s = new Layout.Builder.Saved();
         s.out = this.out;
         s.y = this.y;
         s.gap = this.gap;
         s.cx = this.cx;
         s.cw = this.cw;
         s.align = this.align;
         s.extent = this.extent;
         s.measuring = this.measuring;
         s.line = this.line;
         s.lineW = this.lineW;
         s.skipNewline = this.skipNewline;
         this.line = new ArrayList<>();
         this.lineW = 0;
         return s;
      }

      void restore(Layout.Builder.Saved s) {
         this.out = s.out;
         this.y = s.y;
         this.gap = s.gap;
         this.cx = s.cx;
         this.cw = s.cw;
         this.align = s.align;
         this.extent = s.extent;
         this.measuring = s.measuring;
         this.line = s.line;
         this.lineW = s.lineW;
         this.skipNewline = s.skipNewline;
      }

      private static final class Saved {
         List<Page.Item> out;
         int y;
         int gap;
         int cx;
         int cw;
         int align;
         int extent;
         boolean measuring;
         List<Layout.Frag> line;
         int lineW;
         boolean skipNewline;
      }
   }

   private static final class Cell {
      Node node;
      int col;
      int span;
      int row;
   }

   private static final class Frag {
      int type;
      String text;
      int w;
      int h;
      int flags;
      int scale;
      int role;
      String href;
      String src;
      String alt;
      int fill;
      String control;
      Node node;
   }

   public interface Images {
      int[] size(String var1);
   }

   public interface Metrics {
      int width(String var1, int var2, int var3);

      int lineHeight(int var1);
   }

   private static final class St {
      int flags;
      int role;
      int scale = 100;
      int align;
      boolean pre;
      int transform;
      String href;
      boolean listNone;
      Node node;

      St() {
      }

      St(Layout.St o) {
         this.flags = o.flags;
         this.role = o.role;
         this.scale = o.scale;
         this.align = o.align;
         this.pre = o.pre;
         this.transform = o.transform;
         this.href = o.href;
         this.listNone = o.listNone;
         this.node = o.node;
      }
   }
}
