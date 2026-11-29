package com.example.beautifuldecor.block;

import net.minecraft.world.level.block.state.BlockState;

public final class HsComputers {
   private HsComputers() {
   }

   public static boolean isHsComputer(BlockState state) {
      return state.m_60734_() instanceof HsDesktopBlock || state.m_60734_() instanceof LaptopBlock;
   }

   public static boolean isOn(BlockState state) {
      if (state.m_60734_() instanceof HsDesktopBlock) {
         return (Boolean)state.m_61143_(HsDesktopBlock.ON);
      } else if (state.m_60734_() instanceof LaptopBlock) {
         return (Boolean)state.m_61143_(LaptopBlock.OPEN);
      } else if (state.m_60734_() instanceof AdScreenBlock) {
         return true;
      } else {
         return state.m_60734_() instanceof TelevisionBlock ? (Boolean)state.m_61143_(TelevisionBlock.ON) : false;
      }
   }
}
