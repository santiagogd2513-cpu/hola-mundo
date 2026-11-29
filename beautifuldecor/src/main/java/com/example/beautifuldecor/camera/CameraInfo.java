package com.example.beautifuldecor.camera;

public final class CameraInfo {
   public static final int MAX_NAME = 32;
   public static final int MAX_DESC = 120;
   private final int id;
   private String name;
   private String description;
   private boolean rotate;

   public CameraInfo(int id, String name, String description, boolean rotate) {
      this.id = id;
      this.name = clean(name, 32);
      this.description = clean(description, 120);
      this.rotate = rotate;
   }

   public static String clean(String text, int max) {
      if (text == null) {
         return "";
      } else {
         String t = text.replaceAll("[\\r\\n\\t]+", " ").trim();
         return t.length() > max ? t.substring(0, max).trim() : t;
      }
   }

   public static String defaultName(int id) {
      return "Cámara " + id;
   }

   public int id() {
      return this.id;
   }

   public String name() {
      return this.name.isEmpty() ? defaultName(this.id) : this.name;
   }

   public String description() {
      return this.description;
   }

   public boolean rotate() {
      return this.rotate;
   }

   public void set(String name, String description, boolean rotate) {
      this.name = clean(name, 32);
      this.description = clean(description, 120);
      this.rotate = rotate;
   }
}
