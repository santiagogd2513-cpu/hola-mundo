package com.example.beautifuldecor.item;

import com.example.beautifuldecor.entity.CraneEntity;
import com.example.beautifuldecor.init.ModEntities;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

public class CraneItem extends Item {
   public CraneItem(Properties properties) {
      super(properties);
   }

   public InteractionResult m_6225_(UseOnContext context) {
      if (context.m_43719_() == Direction.DOWN) {
         return InteractionResult.FAIL;
      } else if (context.m_43725_().f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = context.m_43723_();
         Vec3 click = context.m_43720_();
         double x = context.m_43719_() == Direction.UP ? click.f_82479_ : context.m_8083_().m_121945_(context.m_43719_()).m_123341_() + 0.5;
         double y = context.m_43719_() == Direction.UP ? click.f_82480_ : context.m_8083_().m_121945_(context.m_43719_()).m_123342_();
         double z = context.m_43719_() == Direction.UP ? click.f_82481_ : context.m_8083_().m_121945_(context.m_43719_()).m_123343_() + 0.5;
         CraneEntity crane = (CraneEntity)((EntityType)ModEntities.TOWER_CRANE.get()).m_20615_(context.m_43725_());
         if (crane == null) {
            return InteractionResult.FAIL;
         } else {
            crane.m_7678_(x, y + 0.01, z, 0.0F, 0.0F);
            crane.setSlew(player != null ? player.m_146908_() : 0.0F);
            context.m_43725_().m_7967_(crane);
            context.m_43725_().m_6263_(null, x, y, z, SoundEvents.f_11669_, SoundSource.NEUTRAL, 0.6F, 0.8F);
            if (player == null || !player.m_150110_().f_35937_) {
               context.m_43722_().m_41774_(1);
            }

            return InteractionResult.CONSUME;
         }
      }
   }
}
