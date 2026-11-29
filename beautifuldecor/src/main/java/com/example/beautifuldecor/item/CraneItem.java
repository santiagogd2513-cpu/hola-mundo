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

   public InteractionResult useOn(UseOnContext context) {
      if (context.getClickedFace() == Direction.DOWN) {
         return InteractionResult.FAIL;
      } else if (context.getLevel().isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = context.getPlayer();
         Vec3 click = context.getClickLocation();
         double x = context.getClickedFace() == Direction.UP ? click.x : context.getClickedPos().relative(context.getClickedFace()).getX() + 0.5;
         double y = context.getClickedFace() == Direction.UP ? click.y : context.getClickedPos().relative(context.getClickedFace()).getY();
         double z = context.getClickedFace() == Direction.UP ? click.z : context.getClickedPos().relative(context.getClickedFace()).getZ() + 0.5;
         CraneEntity crane = (CraneEntity)((EntityType)ModEntities.TOWER_CRANE.get()).create(context.getLevel());
         if (crane == null) {
            return InteractionResult.FAIL;
         } else {
            crane.moveTo(x, y + 0.01, z, 0.0F, 0.0F);
            crane.setSlew(player != null ? player.getYRot() : 0.0F);
            context.getLevel().addFreshEntity(crane);
            context.getLevel().playSound(null, x, y, z, SoundEvents.ANVIL_PLACE, SoundSource.NEUTRAL, 0.6F, 0.8F);
            if (player == null || !player.getAbilities().instabuild) {
               context.getItemInHand().shrink(1);
            }

            return InteractionResult.CONSUME;
         }
      }
   }
}
