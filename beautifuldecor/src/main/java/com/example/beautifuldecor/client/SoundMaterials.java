package com.example.beautifuldecor.client;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class SoundMaterials {
   private SoundMaterials() {
   }

   public static double absorption(BlockState state, BlockGetter level, BlockPos pos) {
      if (state.isAir()) {
         return 0.0;
      } else if (state.hasProperty(BlockStateProperties.OPEN)) {
         return state.getValue(BlockStateProperties.OPEN) ? 0.03 : base(state);
      } else if (state.getCollisionShape(level, pos).isEmpty()) {
         return 0.0;
      } else {
         double base = base(state);
         return state.isCollisionShapeFullBlock(level, pos) ? base : base * 0.3;
      }
   }

   public static double reflectivity(BlockState state) {
      SoundType type = state.getSoundType();
      if (type == SoundType.WOOL) {
         return 0.1;
      } else if (state.is(BlockTags.LEAVES)) {
         return 0.2;
      } else if (type == SoundType.GLASS) {
         return 0.45;
      } else if (isWood(type)) {
         return 0.5;
      } else if (type == SoundType.SAND || type == SoundType.GRAVEL || type == SoundType.GRASS || type == SoundType.SNOW) {
         return 0.5;
      } else {
         return type != SoundType.METAL && type != SoundType.COPPER ? 0.9 : 0.85;
      }
   }

   private static double base(BlockState state) {
      SoundType type = state.getSoundType();
      if (type == SoundType.WOOL) {
         return 0.95;
      } else if (type == SoundType.GLASS) {
         return 0.05;
      } else if (state.is(BlockTags.LEAVES)) {
         return 0.25;
      } else if (isWood(type)) {
         return 0.4;
      } else if (type == SoundType.METAL || type == SoundType.COPPER) {
         return 0.8;
      } else {
         return type != SoundType.SAND
               && type != SoundType.GRAVEL
               && type != SoundType.GRASS
               && type != SoundType.SNOW
               && type != SoundType.POWDER_SNOW
            ? 0.75
            : 0.55;
      }
   }

   private static boolean isWood(SoundType type) {
      return type == SoundType.WOOD || type == SoundType.BAMBOO_WOOD || type == SoundType.CHERRY_WOOD || type == SoundType.NETHER_WOOD;
   }
}
