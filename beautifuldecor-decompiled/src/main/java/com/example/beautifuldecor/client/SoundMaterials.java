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
      if (state.m_60795_()) {
         return 0.0;
      } else if (state.m_61138_(BlockStateProperties.f_61446_)) {
         return state.m_61143_(BlockStateProperties.f_61446_) ? 0.03 : base(state);
      } else if (state.m_60812_(level, pos).m_83281_()) {
         return 0.0;
      } else {
         double base = base(state);
         return state.m_60838_(level, pos) ? base : base * 0.3;
      }
   }

   public static double reflectivity(BlockState state) {
      SoundType type = state.m_60827_();
      if (type == SoundType.f_56745_) {
         return 0.1;
      } else if (state.m_204336_(BlockTags.f_13035_)) {
         return 0.2;
      } else if (type == SoundType.f_56744_) {
         return 0.45;
      } else if (isWood(type)) {
         return 0.5;
      } else if (type == SoundType.f_56746_ || type == SoundType.f_56739_ || type == SoundType.f_56740_ || type == SoundType.f_56747_) {
         return 0.5;
      } else {
         return type != SoundType.f_56743_ && type != SoundType.f_154663_ ? 0.9 : 0.85;
      }
   }

   private static double base(BlockState state) {
      SoundType type = state.m_60827_();
      if (type == SoundType.f_56745_) {
         return 0.95;
      } else if (type == SoundType.f_56744_) {
         return 0.05;
      } else if (state.m_204336_(BlockTags.f_13035_)) {
         return 0.25;
      } else if (isWood(type)) {
         return 0.4;
      } else if (type == SoundType.f_56743_ || type == SoundType.f_154663_) {
         return 0.8;
      } else {
         return type != SoundType.f_56746_
               && type != SoundType.f_56739_
               && type != SoundType.f_56740_
               && type != SoundType.f_56747_
               && type != SoundType.f_154681_
            ? 0.75
            : 0.55;
      }
   }

   private static boolean isWood(SoundType type) {
      return type == SoundType.f_56736_ || type == SoundType.f_243772_ || type == SoundType.f_271497_ || type == SoundType.f_244244_;
   }
}
