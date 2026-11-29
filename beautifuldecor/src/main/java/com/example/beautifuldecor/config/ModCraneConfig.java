package com.example.beautifuldecor.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class ModCraneConfig {
   public static final ForgeConfigSpec SPEC;
   public static final IntValue ROPE_MAX;
   public static final IntValue SINK_MAX;
   public static final IntValue WIDTH_MAX;
   public static final IntValue LENGTH_MAX;
   public static final IntValue JIB_MAX;
   public static final IntValue CARGO_MAX;
   public static final IntValue CARRY_HEIGHT;
   public static final IntValue BLOCKS_PER_TICK;

   private ModCraneConfig() {
   }

   static {
      Builder b = new Builder();
      b.push("crane");
      ROPE_MAX = b.comment("Cuerda reforzada: hasta cuántos bloques baja el gancho desde la pluma.").defineInRange("ropeMax", 60, 5, 400);
      SINK_MAX = b.comment("Cuántos bloques puede hundirse la parte que se abre (las placas del gancho).").defineInRange("sinkMax", 30, 1, 200);
      WIDTH_MAX = b.comment("Ancho máximo del gancho abierto (eje X), en bloques.").defineInRange("widthMax", 50, 2, 200);
      LENGTH_MAX = b.comment("Largo máximo del gancho abierto (eje Z), en bloques.").defineInRange("lengthMax", 50, 2, 200);
      JIB_MAX = b.comment("Alcance máximo del carro sobre la pluma, en bloques (el dibujo de la pluma mide 40).").defineInRange("jibReach", 40, 5, 40);
      CARGO_MAX = b.comment("Máximo de bloques (no aire) que el gancho puede llevar a la vez.").defineInRange("cargoMaxBlocks", 120000, 100, 1000000);
      CARRY_HEIGHT = b.comment("Hasta cuántos bloques por encima del fondo de las placas agarra el gancho (la casa y lo que lleve encima).")
         .defineInRange("carryHeight", 100, 4, 300);
      BLOCKS_PER_TICK = b.comment("Bloques que se quitan o se ponen por tick al agarrar y soltar (más bajo = menos lag).")
         .defineInRange("blocksPerTick", 3000, 100, 50000);
      b.pop();
      SPEC = b.build();
   }
}
