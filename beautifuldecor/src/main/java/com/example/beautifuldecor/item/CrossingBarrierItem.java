package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.CrossingBarrierBlock;
import com.example.beautifuldecor.block.CrossingMechanismBlock;
import com.example.beautifuldecor.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class CrossingBarrierItem extends BlockItem {
   public CrossingBarrierItem(Properties properties) {
      super((Block)ModBlocks.CROSSING_BARRIER.get(), properties);
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      BlockPos mech = ctx.getClickedPos();
      BlockState ms = level.getBlockState(mech);
      Player player = ctx.getPlayer();
      if (!(ms.getBlock() instanceof CrossingMechanismBlock)) {
         if (player != null && !level.isClientSide) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.barrier_needs_mechanism"), true);
         }

         return InteractionResult.FAIL;
      } else {
         Direction f = ctx.getClickedFace().getAxis().isHorizontal() ? ctx.getClickedFace() : (Direction)ms.getValue(CrossingMechanismBlock.FACING);
         Direction old = (Direction)ms.getValue(CrossingMechanismBlock.FACING);
         if (CrossingMechanismBlock.hasArm(level, mech, old)) {
            if (player != null && !level.isClientSide) {
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.barrier_already"), true);
            }

            return InteractionResult.FAIL;
         } else {
            for (int i = 1; i <= 3; i++) {
               BlockState s = level.getBlockState(mech.relative(f, i));
               if (!s.canBeReplaced()) {
                  if (player != null && !level.isClientSide) {
                     player.displayClientMessage(Component.translatable("hud.beautifuldecor.barrier_no_room"), true);
                  }

                  return InteractionResult.FAIL;
               }
            }

            if (level.isClientSide) {
               return InteractionResult.SUCCESS;
            } else {
               level.setBlock(mech, (BlockState)ms.setValue(CrossingMechanismBlock.FACING, f), 3);

               for (int ix = 1; ix <= 3; ix++) {
                  level.setBlock(
                     mech.relative(f, ix),
                     (BlockState)((BlockState)((BlockState)((Block)ModBlocks.CROSSING_BARRIER.get()).defaultBlockState().setValue(CrossingBarrierBlock.FACING, f))
                           .setValue(CrossingBarrierBlock.PART, ix - 1))
                        .setValue(CrossingBarrierBlock.ARM, 0),
                     3
                  );
               }

               CrossingMechanismBlock.ensureTower(level, mech, f, 0);
               level.playSound(null, mech, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 1.2F);
               if (player == null || !player.isCreative()) {
                  ctx.getItemInHand().shrink(1);
               }

               return InteractionResult.CONSUME;
            }
         }
      }
   }
}
