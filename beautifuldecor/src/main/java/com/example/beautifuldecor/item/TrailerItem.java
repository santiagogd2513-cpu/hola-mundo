package com.example.beautifuldecor.item;

import com.example.beautifuldecor.entity.TrailerEntity;
import com.example.beautifuldecor.init.ModEntities;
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

public class TrailerItem extends Item {
   private final int kind;

   public TrailerItem(int kind, Properties properties) {
      super(properties);
      this.kind = kind;
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      Direction face = context.getClickedFace();
      if (face == Direction.DOWN) {
         return InteractionResult.FAIL;
      } else if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = context.getPlayer();
         Vec3 click = context.getClickLocation();
         BlockPos target = context.getClickedPos().relative(face);
         double x = face == Direction.UP ? click.x : target.getX() + 0.5;
         double y = face == Direction.UP ? click.y : target.getY();
         double z = face == Direction.UP ? click.z : target.getZ() + 0.5;
         TrailerEntity trailer = (TrailerEntity)((EntityType)ModEntities.TRAILER.get()).create(level);
         if (trailer == null) {
            return InteractionResult.FAIL;
         } else {
            trailer.setKind(this.kind);
            trailer.moveTo(x, y + 0.01, z, player != null ? player.getYRot() : 0.0F, 0.0F);
            level.addFreshEntity(trailer);
            level.playSound(null, x, y, z, SoundEvents.ANVIL_PLACE, SoundSource.NEUTRAL, 0.5F, 1.2F);
            if (player == null || !player.getAbilities().instabuild) {
               context.getItemInHand().shrink(1);
            }

            return InteractionResult.CONSUME;
         }
      }
   }
}
