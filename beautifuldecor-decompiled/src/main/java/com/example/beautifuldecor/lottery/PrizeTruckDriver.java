package com.example.beautifuldecor.lottery;

import com.example.beautifuldecor.entity.DeliveryTruckEntity;
import com.example.beautifuldecor.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PrizeTruckDriver {
   public static final int ARRIVING = 1;
   public static final int DELIVERING = 2;
   public static final int LEAVING = 3;
   private static final double[] SPEED = new double[]{0.0, 0.3, 0.5, 0.8};
   private static final float[] TURN = new float[]{0.0F, 0.0F, 25.0F, -25.0F, 50.0F, -50.0F, 80.0F, -80.0F, 110.0F, -110.0F};
   private static final int GIVE_UP = 3600;

   private PrizeTruckDriver() {
   }

   public static ItemStack[] prize(int tier) {
      return switch (tier) {
         case 1 -> new ItemStack[]{new ItemStack(Items.f_42415_, 64), new ItemStack(Items.f_42415_, 64), new ItemStack(Items.f_42415_, 64)};
         case 2 -> new ItemStack[]{new ItemStack(Items.f_42417_, 64), new ItemStack(Items.f_42417_, 32)};
         default -> new ItemStack[]{new ItemStack(Items.f_42416_, 32)};
      };
   }

   public static boolean dispatch(ServerPlayer player, int tier) {
      ServerLevel level = player.m_284548_();
      BlockPos at = player.m_20183_();
      Vec3 target = target(level, player);
      Vec3 spawn = null;
      double start = level.f_46441_.m_188500_() * 360.0;

      for (int i = 0; i < 12 && spawn == null; i++) {
         double ang = Math.toRadians(start + i * 30.0);
         double dist = i < 8 ? 40.0 : 18.0;
         int x = Mth.m_14107_(target.f_82479_ + Math.cos(ang) * dist);
         int z = Mth.m_14107_(target.f_82481_ + Math.sin(ang) * dist);
         if (level.m_46805_(new BlockPos(x, 64, z))) {
            int y = level.m_6924_(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (level.m_6425_(new BlockPos(x, y - 1, z)).m_76178_()) {
               Vec3 p = new Vec3(x + 0.5, y, z + 0.5);
               if (level.m_45772_(new AABB(p.f_82479_ - 1.5, p.f_82480_ + 0.1, p.f_82481_ - 1.5, p.f_82479_ + 1.5, p.f_82480_ + 2.8, p.f_82481_ + 1.5))) {
                  spawn = p;
               }
            }
         }
      }

      if (spawn == null) {
         spawn = new Vec3(target.f_82479_, target.f_82480_, target.f_82481_);
      }

      DeliveryTruckEntity truck = (DeliveryTruckEntity)((EntityType)ModEntities.DELIVERY_TRUCK.get()).m_20615_(level);
      if (truck == null) {
         return false;
      } else {
         truck.m_7678_(spawn.f_82479_, spawn.f_82480_, spawn.f_82481_, 0.0F, 0.0F);
         truck.m_146922_((float)Math.toDegrees(Math.atan2(-(target.f_82479_ - spawn.f_82479_), target.f_82481_ - spawn.f_82481_)));
         truck.startPrize(tier, player.m_20148_(), target, spawn);
         level.m_7967_(truck);
         return true;
      }
   }

   private static Vec3 target(ServerLevel level, ServerPlayer player) {
      BlockPos at = player.m_20183_();
      if (level.m_45527_(at)) {
         return new Vec3(player.m_20185_() + 4.0, player.m_20186_(), player.m_20189_());
      } else {
         BlockPos best = null;
         double bestD = 1.7976931348623157E308;

         for (BlockPos p : BlockPos.m_121940_(at.m_7918_(-24, -6, -24), at.m_7918_(24, 6, 24))) {
            BlockState s = level.m_8055_(p);
            if (s.m_60734_() instanceof DoorBlock && s.m_61143_(DoorBlock.f_52730_) == DoubleBlockHalf.LOWER) {
               double d = p.m_123331_(at);
               if (d < bestD) {
                  bestD = d;
                  best = p.m_7949_();
               }
            }
         }

         if (best != null) {
            Direction f = (Direction)level.m_8055_(best).m_61143_(DoorBlock.f_52726_);
            Vec3 pick = null;

            for (Direction side : new Direction[]{f, f.m_122424_()}) {
               BlockPos out = best.m_5484_(side, 5);
               if (level.m_45527_(out.m_6630_(2))) {
                  int y = level.m_6924_(Types.MOTION_BLOCKING_NO_LEAVES, out.m_123341_(), out.m_123343_());
                  Vec3 v = new Vec3(out.m_123341_() + 0.5, Math.max(y, best.m_123342_()), out.m_123343_() + 0.5);
                  if (pick == null) {
                     pick = v;
                  }
               }
            }

            if (pick != null) {
               return pick;
            }
         }

         return new Vec3(player.m_20185_(), player.m_20186_(), player.m_20189_());
      }
   }

   public static void drive(DeliveryTruckEntity t) {
      if (t.m_9236_() instanceof ServerLevel level) {
         t.prizeTicks++;
         Vec3 goal = t.prizeStage == 3 ? t.prizeSpawn : t.prizeTarget;
         double dx = goal.f_82479_ - t.m_20185_();
         double dz = goal.f_82481_ - t.m_20189_();
         double dist = Math.sqrt(dx * dx + dz * dz);
         if (t.prizeStage == 1) {
            if (dist < 3.0) {
               t.prizeStage = 2;
               t.prizeTicks = 0;
            } else if (t.prizeTicks > 3600) {
               t.m_6034_(t.prizeTarget.f_82479_, t.prizeTarget.f_82480_ + 0.2, t.prizeTarget.f_82481_);
               t.prizeStage = 2;
               t.prizeTicks = 0;
            }
         }

         if (t.prizeStage == 2) {
            t.m_20334_(0.0, t.m_20184_().f_82480_, 0.0);
            if (t.prizeTicks == 5 || t.prizeTicks == 20 || t.prizeTicks == 35) {
               t.honk();
            }

            if (t.prizeTicks == 45) {
               drop(level, t);
               t.prizeStage = 3;
               t.prizeTicks = 0;
            }
         } else if (t.prizeStage != 3 || t.prizeTicks <= 300 && !(dist < 4.0)) {
            steer(level, t, dx, dz, SPEED[Mth.m_14045_(t.prizeTier, 1, 3)] * (t.prizeStage == 3 ? 0.8 : 1.0));
         } else {
            t.m_146870_();
         }
      }
   }

   private static void steer(ServerLevel level, DeliveryTruckEntity t, double dx, double dz, double speed) {
      float want = (float)Math.toDegrees(Math.atan2(-dx, dz));
      AABB box = t.m_20191_();
      float[] var10 = TURN;
      int var11 = var10.length;
      int var12 = 0;

      float h;
      double vx;
      double vz;
      boolean lift;
      while (true) {
         if (var12 >= var11) {
            t.m_20334_(0.0, t.m_20184_().f_82480_, 0.0);
            return;
         }

         float turn = var10[var12];
         h = want + turn;
         vx = -Mth.m_14031_(h * 0.017453292F) * speed;
         vz = Mth.m_14089_(h * 0.017453292F) * speed;
         lift = false;
         if (level.m_45756_(t, box.m_82386_(vx, 0.0, vz))) {
            break;
         }

         if (level.m_45756_(t, box.m_82386_(vx, 1.01, vz))) {
            lift = true;
            break;
         }

         var12++;
      }

      if (lift && t.m_20096_()) {
         t.m_6034_(t.m_20185_(), t.m_20186_() + 1.01, t.m_20189_());
      }

      float yaw = t.m_146908_() + Mth.m_14036_(Mth.m_14177_(h - t.m_146908_()), -9.0F, 9.0F);
      t.m_146922_(yaw);
      t.f_19859_ = yaw;
      t.m_20334_(vx / 0.82, t.m_20184_().f_82480_, vz / 0.82);
   }

   private static void drop(ServerLevel level, DeliveryTruckEntity t) {
      float yaw = t.m_146908_() * 0.017453292F;
      double bx = t.m_20185_() + Mth.m_14031_(yaw) * 3.8;
      double bz = t.m_20189_() - Mth.m_14089_(yaw) * 3.8;

      for (ItemStack stack : prize(t.prizeTier)) {
         ItemEntity e = new ItemEntity(
            level, bx + (level.f_46441_.m_188500_() - 0.5), t.m_20186_() + 0.6, bz + (level.f_46441_.m_188500_() - 0.5), stack.m_41777_()
         );
         e.m_20334_((level.f_46441_.m_188500_() - 0.5) * 0.1, 0.2, (level.f_46441_.m_188500_() - 0.5) * 0.1);
         level.m_7967_(e);
      }

      ServerPlayer owner = t.prizeOwner == null ? null : level.m_7654_().m_6846_().m_11259_(t.prizeOwner);
      if (owner != null) {
         owner.m_213846_(Component.m_237115_("message.beautifuldecor.lottery_delivered"));
      }
   }
}
