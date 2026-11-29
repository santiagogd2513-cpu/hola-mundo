package com.example.beautifuldecor.block;

import net.minecraft.world.level.block.state.BlockState;

public final class HsComputers {
   private HsComputers() {
   }

   public static boolean isHsComputer(BlockState state) {
      return state.getBlock() instanceof HsDesktopBlock || state.getBlock() instanceof LaptopBlock;
   }

   public static boolean isOn(BlockState state) {
      if (state.getBlock() instanceof HsDesktopBlock) {
         return (Boolean)state.getValue(HsDesktopBlock.ON);
      } else if (state.getBlock() instanceof LaptopBlock) {
         return (Boolean)state.getValue(LaptopBlock.OPEN);
      } else if (state.getBlock() instanceof AdScreenBlock) {
         return true;
      } else {
         return state.getBlock() instanceof TelevisionBlock ? (Boolean)state.getValue(TelevisionBlock.ON) : false;
      }
   }
}
