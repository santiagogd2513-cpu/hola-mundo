package com.example.beautifuldecor.client;

import net.minecraft.client.KeyMapping;

public final class VehicleKeys {
   public static final String CATEGORY = "key.categories.beautifuldecor";
   public static final KeyMapping LIGHT = new KeyMapping("key.beautifuldecor.motorcycle_light", 71, "key.categories.beautifuldecor");
   public static final KeyMapping HORN = new KeyMapping("key.beautifuldecor.motorcycle_horn", 72, "key.categories.beautifuldecor");
   public static final KeyMapping RADIO = new KeyMapping("key.beautifuldecor.vehicle_radio", 88, "key.categories.beautifuldecor");

   private VehicleKeys() {
   }
}
