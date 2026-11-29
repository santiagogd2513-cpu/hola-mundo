package com.example.beautifuldecor.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FireExtinguisherItem extends Item {
   public FireExtinguisherItem() {
      super(new Properties().m_41487_(1).m_41503_(40));
   }

   public static int extinguishArea(Level level, Vec3 center, int radius, int up) {
      int count = 0;
      BlockPos c = BlockPos.m_274446_(center);

      for (BlockPos p : BlockPos.m_121940_(c.m_7918_(-radius, -up, -radius), c.m_7918_(radius, up, radius))) {
         BlockState s = level.m_8055_(p);
         if (s.m_60734_() instanceof BaseFireBlock) {
            level.m_7471_(p, false);
            count++;
         } else if (s.m_61138_(BlockStateProperties.f_61443_) && s.m_204336_(BlockTags.f_13087_) && (Boolean)s.m_61143_(BlockStateProperties.f_61443_)) {
            level.m_7731_(p, (BlockState)s.m_61124_(BlockStateProperties.f_61443_, Boolean.FALSE), 3);
            count++;
         }
      }

      return count;
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (player.m_36335_().m_41519_(this)) {
         return InteractionResultHolder.m_19100_(stack);
      } else if (level.f_46443_) {
         return InteractionResultHolder.m_19090_(stack);
      } else {
         Vec3 look = player.m_20252_(1.0F);
         Vec3 center = player.m_146892_().m_82549_(look.m_82490_(3.0));
         extinguishArea(level, center, 2, 1);

         for (LivingEntity e : level.m_45976_(LivingEntity.class, new AABB(center, center).m_82377_(2.5, 1.5, 2.5))) {
            e.m_20095_();
         }

         if (player.m_6144_()) {
            player.m_20095_();
         }

         level.m_5594_(null, player.m_20183_(), SoundEvents.f_11937_, SoundSource.PLAYERS, 1.0F, 1.0F);
         if (level instanceof ServerLevel sl) {
            sl.m_8767_(ParticleTypes.f_123796_, center.f_82479_, center.f_82480_, center.f_82481_, 40, 1.2, 0.6, 1.2, 0.05);
         }

         player.m_36335_().m_41524_(this, 20);
         stack.m_41622_(1, player, p -> p.m_21190_(hand));
         return InteractionResultHolder.m_19096_(stack);
      }
   }
}
