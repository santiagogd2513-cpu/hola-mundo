package com.example.beautifuldecor;

import com.example.beautifuldecor.init.ModCreativeTabs;
import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.common.CreativeModeTabRegistry;
import org.slf4j.Logger;

public final class TabOrder {
   private static final Logger LOGGER = LogUtils.getLogger();

   private TabOrder() {
   }

   public static void moveToEnd() {
      try {
         List<CreativeModeTab> mine = List.of(
            (CreativeModeTab)ModCreativeTabs.BEAUTIFUL_DECOR.get(),
            (CreativeModeTab)ModCreativeTabs.BEAUTIFUL_DECOR_TECH.get(),
            (CreativeModeTab)ModCreativeTabs.BEAUTIFUL_DECOR_VEHICLES.get(),
            (CreativeModeTab)ModCreativeTabs.BEAUTIFUL_DECOR_PARTS.get()
         );
         TabReorder.Result result = TabReorder.moveToEnd(CreativeModeTabRegistry.class, mine);
         if (result.found() == 0) {
            LOGGER.info("Beautiful Decor: no se encontró la lista ordenada de pestañas (Forge la arma más tarde)");
         } else if (!result.failed().isEmpty()) {
            LOGGER.warn("Beautiful Decor: las pestañas no quedaron al final en {} (solo cambia su lugar en el inventario creativo)", result.failed());
         }
      } catch (Throwable var2) {
         LOGGER.warn("Beautiful Decor: no se pudieron mover las pestañas al final: {}", var2.toString());
      }
   }
}
