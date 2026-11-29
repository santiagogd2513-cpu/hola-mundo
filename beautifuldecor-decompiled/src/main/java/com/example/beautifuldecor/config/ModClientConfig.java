package com.example.beautifuldecor.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class ModClientConfig {
   public static final ForgeConfigSpec SPEC;
   public static final BooleanValue VEHICLE_KEYS;
   public static final BooleanValue TUNNEL_DARK;
   public static final DoubleValue TUNNEL_AMOUNT;
   public static final DoubleValue SAVED_GAMMA;
   public static final BooleanValue SOUND_PHYSICS;
   public static final IntValue SOUND_QUALITY;
   public static final IntValue AIRCRAFT_RANGE;
   public static final BooleanValue CUSTOM_CHAT;

   private ModClientConfig() {
   }

   public static boolean vehicleKeys() {
      return (Boolean)VEHICLE_KEYS.get();
   }

   public static boolean customChat() {
      return (Boolean)CUSTOM_CHAT.get();
   }

   static {
      Builder builder = new Builder();
      VEHICLE_KEYS = builder.comment("Usar teclas para las funciones de los interiores (claxon, luces, radio). Apagado = solo los botones del tablero.")
         .define("vehicleKeys", false);
      TUNNEL_DARK = builder.comment("Bajo tierra o bajo techo el mundo se ve oscuro de verdad y las luces destacan.").define("tunnelDark", true);
      TUNNEL_AMOUNT = builder.comment("Cuánto oscurece (0 = nada, 1 = máximo).").defineInRange("tunnelDarkAmount", 0.8, 0.0, 1.0);
      SAVED_GAMMA = builder.comment("No tocar: brillo original guardado por si el juego se cierra dentro de un túnel.")
         .defineInRange("savedGamma", -1.0, -1.0, 5.0);
      SOUND_PHYSICS = builder.comment("Motor de sonido de BD: las paredes apagan el sonido, los huecos lo dejan pasar y los espacios cerrados hacen eco.")
         .define("soundPhysics", true);
      SOUND_QUALITY = builder.comment(
            "Calidad del motor de sonido: 0 = bajo, 1 = normal, 2 = alto, 3 = ultra (por defecto), 4 = extremo (el más pesado de todos)."
         )
         .defineInRange("soundQualityV2", 3, 0, 4);
      AIRCRAFT_RANGE = builder.comment("Hasta dónde se oye el avión, en bloques.").defineInRange("aircraftRange", 200, 50, 600);
      CUSTOM_CHAT = builder.comment("Cambia el chat de T por uno con botones: teletransporte, poner la hora, poner el clima y color de tu nombre.")
         .define("customChat", true);
      SPEC = builder.build();
   }
}
