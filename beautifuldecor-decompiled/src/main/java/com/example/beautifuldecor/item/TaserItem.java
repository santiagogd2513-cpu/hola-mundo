package com.example.beautifuldecor.item;

import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class TaserItem extends Item {
   public static final double RANGE = 12.0;
   public static final int STUN_TICKS = 100;

   public TaserItem() {
      super(new Properties().m_41487_(1).m_41503_(64));
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (player.m_36335_().m_41519_(this)) {
         return InteractionResultHolder.m_19100_(stack);
      } else if (level.f_46443_) {
         return InteractionResultHolder.m_19090_(stack);
      } else {
         Vec3 start = player.m_146892_();
         Vec3 end = start.m_82549_(player.m_20252_(1.0F).m_82490_(12.0));
         AABB box = player.m_20191_().m_82369_(player.m_20252_(1.0F).m_82490_(12.0)).m_82400_(1.0);
         EntityHitResult hit = ProjectileUtil.m_37304_(level, player, start, end, box, e -> e instanceof LivingEntity && e.m_6084_() && !e.m_5833_());
         level.m_5594_(null, player.m_20183_(), (SoundEvent)ModSounds.TASER_ZAP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
         player.m_36335_().m_41524_(this, 60);
         Vec3 to = end;
         if (hit != null) {
            Entity e = hit.m_82443_();
            to = hit.m_82450_();
            if (e instanceof LivingEntity target) {
               target.m_7292_(new MobEffectInstance(MobEffects.f_19597_, 100, 9, false, true, true));
               target.m_7292_(new MobEffectInstance(MobEffects.f_19603_, 100, 128, false, false, false));
               target.m_20334_(0.0, Math.min(0.0, target.m_20184_().f_82480_), 0.0);
               target.f_19864_ = true;
               if (level instanceof ServerLevel sl) {
                  sl.m_8767_(ParticleTypes.f_175830_, target.m_20185_(), target.m_20186_() + target.m_20206_() * 0.5, target.m_20189_(), 24, 0.3, 0.5, 0.3, 0.2);
               }
            }
         }

         if (level instanceof ServerLevel sl) {
            int n = (int)Math.max(2.0, start.m_82554_(to) * 2.0);

            for (int i = 1; i <= n; i++) {
               Vec3 p = start.m_165921_(to, (double)i / n);
               sl.m_8767_(ParticleTypes.f_175830_, p.f_82479_, p.f_82480_ - 0.15, p.f_82481_, 1, 0.05, 0.05, 0.05, 0.0);
            }
         }

         stack.m_41622_(1, player, px -> px.m_21190_(hand));
         return InteractionResultHolder.m_19096_(stack);
      }
   }
}
