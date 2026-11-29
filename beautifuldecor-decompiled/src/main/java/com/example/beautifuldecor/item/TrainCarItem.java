package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.FreightRailBlock;
import com.example.beautifuldecor.entity.RailPath;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.entity.VehiclePaint;
import com.example.beautifuldecor.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TrainCarItem extends Item {
   private final TrainCarEntity.Variant variant;

   public TrainCarItem(TrainCarEntity.Variant variant, Properties properties) {
      super(properties);
      this.variant = variant;
   }

   public InteractionResult m_6225_(UseOnContext context) {
      Level level = context.m_43725_();
      BlockPos pos = context.m_8083_();
      if (!this.isMyRail(level, pos)) {
         pos = pos.m_121945_(context.m_43719_());
         if (!this.isMyRail(level, pos)) {
            if (!level.f_46443_ && context.m_43723_() != null && level.m_8055_(pos).m_60734_() instanceof FreightRailBlock) {
               context.m_43723_().m_5661_(Component.m_237115_("message.beautifuldecor.train_wrong_rail"), true);
            }

            return InteractionResult.PASS;
         }
      }

      if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = context.m_43723_();
         ServerLevel server = (ServerLevel)level;
         TrainCarEntity car = (TrainCarEntity)((EntityType)ModEntities.TRAIN_CAR.get()).m_20615_(level);
         if (car == null) {
            return InteractionResult.FAIL;
         } else {
            car.setVariant(this.variant);
            if (this.variant.isSteam()) {
               car.addCargo(new ItemStack(Items.f_42413_, 128));
            }

            VehiclePaint.restore(car, context.m_43722_());
            RailPath.Lookup lk = car.railLookup();
            double wb = this.variant.wheelbase;
            Vec3 click = Vec3.m_82512_(pos);
            TrainCarEntity bestAnchor = null;
            boolean behind = true;
            RailPath.Cursor bestFront = null;
            double best = 14.0;

            for (TrainCarEntity other : level.m_45976_(TrainCarEntity.class, new AABB(pos).m_82400_(40.0))) {
               if (other.isPlaced() && other.variant().family == this.variant.family) {
                  if (other.isTail()) {
                     RailPath.Cursor rear = other.rearCursor(lk);
                     RailPath.Cursor front = rear.copy();
                     front.advance(-TrainCarEntity.stride(other.variant(), this.variant), lk);
                     double d = centerOf(front, wb, lk).m_82554_(click);
                     if (d < best) {
                        best = d;
                        bestAnchor = other;
                        behind = true;
                        bestFront = front;
                     }
                  }

                  if (other.isHead()) {
                     RailPath.Cursor rearOfNew = other.frontCursor();
                     rearOfNew.advance(TrainCarEntity.stride(this.variant, other.variant()), lk);
                     RailPath.Cursor front = rearOfNew.copy();
                     front.advance(wb, lk);
                     double d = centerOf(front, wb, lk).m_82554_(click);
                     if (d < best) {
                        best = d;
                        bestAnchor = other;
                        behind = false;
                        bestFront = front;
                     }
                  }
               }
            }

            RailPath.Cursor front;
            if (bestAnchor != null) {
               front = bestFront;
               if (!fits(bestFront, wb, lk)) {
                  return fail(player, "message.beautifuldecor.train_no_track");
               }

               if (bestAnchor.trainLength() >= 500) {
                  return fail(player, "message.beautifuldecor.train_max_cars");
               }
            } else {
               RailPath.Shape shape = FreightRailBlock.pathShape(level.m_8055_(pos));
               double[] t = new double[2];
               shape.tangent(shape.length() / 2.0, t);
               Vec3 look = player != null ? player.m_20154_() : Vec3.f_82478_;
               int dir = t[0] * look.f_82479_ + t[1] * look.f_82481_ >= 0.0 ? 1 : -1;
               front = new RailPath.Cursor(pos.m_123341_(), pos.m_123342_(), pos.m_123343_(), shape, shape.length() / 2.0, dir);
               front.advance(wb / 2.0, lk);
               if (!fits(front, wb, lk)) {
                  return fail(player, "message.beautifuldecor.train_no_track");
               }
            }

            car.placeOn(front);
            server.m_7967_(car);
            if (bestAnchor != null) {
               if (behind) {
                  bestAnchor.coupleBehind(car);
               } else {
                  car.coupleBehind(bestAnchor);
               }
            }

            if (player == null || !player.m_150110_().f_35937_) {
               context.m_43722_().m_41774_(1);
            }

            return InteractionResult.CONSUME;
         }
      }
   }

   public InteractionResult attachToTrain(Player player, TrainCarEntity clicked, ItemStack stack) {
      if (!(clicked.m_9236_() instanceof ServerLevel server && clicked.isPlaced())) {
         return InteractionResult.PASS;
      } else if (clicked.variant().family != this.variant.family) {
         return fail(player, "message.beautifuldecor.train_wrong_rail");
      } else if (clicked.trainLength() >= 500) {
         if (player != null) {
            player.m_5661_(Component.m_237110_("message.beautifuldecor.train_max_cars", new Object[]{500}), true);
         }

         return InteractionResult.FAIL;
      } else {
         TrainCarEntity car = (TrainCarEntity)((EntityType)ModEntities.TRAIN_CAR.get()).m_20615_(server);
         if (car == null) {
            return InteractionResult.FAIL;
         } else {
            car.setVariant(this.variant);
            if (this.variant.isSteam()) {
               car.addCargo(new ItemStack(Items.f_42413_, 128));
            }

            VehiclePaint.restore(car, stack);
            RailPath.Lookup lk = car.railLookup();
            TrainCarEntity tail = clicked.tailOfTrain();
            RailPath.Cursor front = tail.rearCursor(lk).copy();
            front.advance(-TrainCarEntity.stride(tail.variant(), this.variant), lk);
            if (!fits(front, this.variant.wheelbase, lk)) {
               return fail(player, "message.beautifuldecor.train_no_track");
            } else {
               car.placeOn(front);
               server.m_7967_(car);
               tail.coupleBehind(car);
               if (player == null || !player.m_150110_().f_35937_) {
                  stack.m_41774_(1);
               }

               server.m_6263_(null, car.m_20185_(), car.m_20186_() + 1.0, car.m_20189_(), SoundEvents.f_11669_, SoundSource.NEUTRAL, 0.6F, 1.4F);
               return InteractionResult.CONSUME;
            }
         }
      }
   }

   private boolean isMyRail(Level level, BlockPos pos) {
      return level.m_8055_(pos).m_60734_() instanceof FreightRailBlock rail && rail.family() == this.variant.family;
   }

   private static boolean fits(RailPath.Cursor front, double wheelbase, RailPath.Lookup lk) {
      RailPath.Cursor c = front.copy();
      return Math.abs(c.advance(-wheelbase, lk)) > wheelbase - 1.0E-6;
   }

   private static Vec3 centerOf(RailPath.Cursor front, double wheelbase, RailPath.Lookup lk) {
      RailPath.Cursor rear = front.copy();
      rear.advance(-wheelbase, lk);
      double[] a = new double[3];
      double[] b = new double[3];
      front.worldPoint(a);
      rear.worldPoint(b);
      return new Vec3((a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0, (a[2] + b[2]) / 2.0);
   }

   private static InteractionResult fail(Player player, String key) {
      if (player != null) {
         player.m_5661_(Component.m_237115_(key), true);
      }

      return InteractionResult.FAIL;
   }
}
