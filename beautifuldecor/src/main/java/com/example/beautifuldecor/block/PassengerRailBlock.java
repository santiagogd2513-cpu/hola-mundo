package com.example.beautifuldecor.block;

import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class PassengerRailBlock extends FreightRailBlock {
   public PassengerRailBlock(Properties properties) {
      super(properties);
   }

   @Override
   public int family() {
      return 1;
   }
}
