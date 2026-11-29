package com.example.beautifuldecor.item;

import com.example.beautifuldecor.entity.HelicopterEntity;
import com.example.beautifuldecor.entity.VehiclePaint;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class HelicopterItem extends Item {
   private final Supplier<? extends EntityType<? extends HelicopterEntity>> type;

   public HelicopterItem(Supplier<? extends EntityType<? extends HelicopterEntity>> type, Properties properties) {
      super(properties);
      this.type = type;
   }

   public InteractionResult m_6225_(UseOnContext context) {
      Level level = context.m_43725_();
      Direction face = context.m_43719_();
      if (face == Direction.DOWN) {
         return InteractionResult.FAIL;
      } else if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = context.m_43723_();
         Vec3 click = context.m_43720_();
         BlockPos target = context.m_8083_().m_121945_(face);
         double x = face == Direction.UP ? click.f_82479_ : target.m_123341_() + 0.5;
         double y = face == Direction.UP ? click.f_82480_ : target.m_123342_();
         double z = face == Direction.UP ? click.f_82481_ : target.m_123343_() + 0.5;
         HelicopterEntity helicopter = (HelicopterEntity)this.type.get().m_20615_(level);
         if (helicopter == null) {
            return InteractionResult.FAIL;
         } else {
            helicopter.m_7678_(x, y + 0.01, z, player != null ? player.m_146908_() : 0.0F, 0.0F);
            if (!level.m_45786_(helicopter)) {
               return InteractionResult.FAIL;
            } else {
               VehiclePaint.restore(helicopter, context.m_43722_());
               level.m_7967_(helicopter);
               level.m_6263_(null, x, y, z, SoundEvents.f_11669_, SoundSource.NEUTRAL, 0.5F, 1.2F);
               if (player == null || !player.m_150110_().f_35937_) {
                  context.m_43722_().m_41774_(1);
               }

               return InteractionResult.CONSUME;
            }
         }
      }
   }
}
