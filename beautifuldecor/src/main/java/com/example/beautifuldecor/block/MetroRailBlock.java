package com.example.beautifuldecor.block;

import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class MetroRailBlock extends FreightRailBlock {
   public MetroRailBlock(Properties properties) {
      super(properties);
   }

   @Override
   public int family() {
      return 2;
   }
}
