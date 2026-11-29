package com.example.beautifuldecor.browser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Node {
   public final String tag;
   public String text;
   public final Map<String, String> attrs;
   public final List<Node> children = new ArrayList<>();
   public Node parent;
   public Object host;
   public String formValue;
   public Boolean formChecked;
   public int caret = -1;
   public int selAnchor = -1;
   public boolean scripting;
   private static volatile int mutations;
   private String[] classCache;

   public static int mutations() {
      return mutations;
   }

   public static synchronized void touch() {
      mutations++;
   }

   private Node(String tag, String text, Map<String, String> attrs) {
      this.tag = tag;
      this.text = text;
      this.attrs = attrs;
   }

   public static Node element(String tag, Map<String, String> attrs) {
      return new Node(tag, null, (Map<String, String>)(attrs == null ? new LinkedHashMap<>() : attrs));
   }

   public static Node text(String text) {
      return new Node(null, text, null);
   }

   public static Node comment(String data) {
      return new Node("#comment", data, new LinkedHashMap<>());
   }

   public static Node fragment() {
      return element("#fragment", null);
   }

   public boolean isText() {
      return this.tag == null;
   }

   public boolean isComment() {
      return "#comment".equals(this.tag);
   }

   public boolean isElement() {
      return this.tag != null && !this.tag.startsWith("#");
   }

   public boolean is(String name) {
      return name.equals(this.tag);
   }

   public String attr(String name) {
      return this.attrs == null ? null : this.attrs.get(name);
   }

   public boolean hasAttr(String name) {
      return this.attrs != null && this.attrs.containsKey(name);
   }

   public void setAttr(String name, String value) {
      if (this.attrs != null) {
         this.attrs.put(name, value);
         if (name.equals("class")) {
            this.classCache = null;
         }
      }
   }

   public void removeAttr(String name) {
      if (this.attrs != null) {
         this.attrs.remove(name);
         if (name.equals("class")) {
            this.classCache = null;
         }
      }
   }

   public String[] classes() {
      if (this.classCache == null) {
         String value = this.attr("class");
         this.classCache = value != null && !value.isBlank() ? value.trim().split("\\s+") : new String[0];
      }

      return this.classCache;
   }

   public boolean hasClass(String cls) {
      for (String part : this.classes()) {
         if (part.equals(cls)) {
            return true;
         }
      }

      return false;
   }

   public void add(Node child) {
      child.parent = this;
      this.children.add(child);
   }

   public void insert(int index, Node child) {
      child.parent = this;
      this.children.add(Math.max(0, Math.min(index, this.children.size())), child);
   }

   public int removeChild(Node child) {
      int i = this.indexOfChild(child);
      if (i >= 0) {
         this.children.remove(i);
         child.parent = null;
      }

      return i;
   }

   public int indexOfChild(Node child) {
      for (int i = 0; i < this.children.size(); i++) {
         if (this.children.get(i) == child) {
            return i;
         }
      }

      return -1;
   }

   public Node root() {
      Node n = this;

      while (n.parent != null) {
         n = n.parent;
      }

      return n;
   }

   public String currentValue() {
      if (this.formValue != null) {
         return this.formValue;
      } else if (this.is("textarea")) {
         return this.rawText();
      } else if (this.is("option")) {
         String v = this.attr("value");
         return v != null ? v : this.textContent();
      } else {
         String v = this.attr("value");
         return v == null ? "" : v;
      }
   }

   public boolean isChecked() {
      return this.formChecked != null ? this.formChecked : this.attr(this.is("option") ? "selected" : "checked") != null;
   }

   public Node find(String name) {
      for (Node child : this.children) {
         if (!child.isText()) {
            if (child.tag.equals(name)) {
               return child;
            }

            Node deeper = child.find(name);
            if (deeper != null) {
               return deeper;
            }
         }
      }

      return null;
   }

   public String textContent() {
      StringBuilder sb = new StringBuilder();
      collectText(this, sb);
      return sb.toString().replaceAll("\\s+", " ").trim();
   }

   private static void collectText(Node n, StringBuilder sb) {
      if (n.isText()) {
         sb.append(n.text);
      } else if (!n.tag.equals("script") && !n.tag.equals("style")) {
         for (Node c : n.children) {
            collectText(c, sb);
         }
      }
   }

   public String rawText() {
      StringBuilder sb = new StringBuilder();

      for (Node c : this.children) {
         if (c.isText()) {
            sb.append(c.text);
         } else {
            sb.append(c.rawText());
         }
      }

      return sb.toString();
   }
}
