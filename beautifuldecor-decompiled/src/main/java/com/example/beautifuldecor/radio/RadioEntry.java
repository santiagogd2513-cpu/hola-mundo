package com.example.beautifuldecor.radio;

public final class RadioEntry {
   private String url = "";
   private String name = "";
   private boolean on;
   private int volume = 70;

   public RadioEntry() {
   }

   public RadioEntry(String url, String name, boolean on, int volume) {
      this.url = url == null ? "" : url;
      this.name = name == null ? "" : name;
      this.on = on && !this.url.isEmpty();
      this.volume = RadioStations.clampVolume(volume);
   }

   public String url() {
      return this.url;
   }

   public String name() {
      return this.name;
   }

   public boolean on() {
      return this.on;
   }

   public int volume() {
      return this.volume;
   }

   public boolean playing() {
      return this.on && !this.url.isEmpty();
   }

   public void select(String cleanUrl, String cleanName) {
      this.url = cleanUrl;
      this.name = cleanName != null && !cleanName.isEmpty() ? cleanName : RadioStations.nameFromUrl(cleanUrl);
      this.on = true;
   }

   public boolean setOn(boolean on) {
      this.on = on && !this.url.isEmpty();
      return this.on;
   }

   public void setVolume(int volume) {
      this.volume = RadioStations.clampVolume(volume);
   }

   public RadioEntry copy() {
      return new RadioEntry(this.url, this.name, this.on, this.volume);
   }
}
