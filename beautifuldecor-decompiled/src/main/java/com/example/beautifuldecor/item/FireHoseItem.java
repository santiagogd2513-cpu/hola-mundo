package com.example.beautifuldecor.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FireHoseItem extends Item {
   public static final double RANGE = 10.0;

   public FireHoseItem() {
      super(new Properties().m_41487_(1).m_41503_(300));
   }

   public UseAnim m_6164_(ItemStack stack) {
      return UseAnim.BOW;
   }

   public int m_8105_(ItemStack stack) {
      return 72000;
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      player.m_6672_(hand);
      return InteractionResultHolder.m_19096_(player.m_21120_(hand));
   }

   public void m_5929_(Level level, LivingEntity user, ItemStack stack, int remaining) {
      if (!level.f_46443_) {
         Vec3 start = user.m_146892_().m_82520_(0.0, -0.2, 0.0);
         Vec3 look = user.m_20252_(1.0F);
         Vec3 end = start;

         for (double d = 0.5; d <= 10.0; d += 0.5) {
            Vec3 p = start.m_82549_(look.m_82490_(d));
            BlockPos bp = BlockPos.m_274446_(p);
            if (!level.m_8055_(bp).m_60812_(level, bp).m_83281_()) {
               break;
            }

            end = p;
            FireExtinguisherItem.extinguishArea(level, p, 0, 0);

            for (LivingEntity e : level.m_6443_(LivingEntity.class, new AABB(p, p).m_82400_(0.8), t -> t != user)) {
               e.m_20095_();
               e.m_5997_(look.f_82479_ * 0.05, 0.01, look.f_82481_ * 0.05);
               e.f_19864_ = true;
            }
         }

         FireExtinguisherItem.extinguishArea(level, end, 1, 1);
         if (level instanceof ServerLevel sl) {
            for (int i = 1; i <= 8; i++) {
               Vec3 p = start.m_82549_(look.m_82490_(i * 10.0 / 8.0 * (0.6 + 0.4 * level.f_46441_.m_188500_())));
               sl.m_8767_(ParticleTypes.f_123769_, p.f_82479_, p.f_82480_, p.f_82481_, 3, 0.1, 0.1, 0.1, 0.02);
            }

            sl.m_8767_(ParticleTypes.f_123796_, end.f_82479_, end.f_82480_, end.f_82481_, 2, 0.2, 0.2, 0.2, 0.01);
         }

         if (user.f_19797_ % 4 == 0) {
            level.m_5594_(null, user.m_20183_(), SoundEvents.f_11917_, SoundSource.PLAYERS, 0.3F, 1.5F);
         }

         if (user.f_19797_ % 10 == 0) {
            stack.m_41622_(1, user, px -> px.m_21190_(user.m_7655_()));
         }
      }
   }
}
