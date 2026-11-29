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

   public InteractionResult m_6225_(UseOnContext ctx) {
      Level level = ctx.m_43725_();
      BlockPos mech = ctx.m_8083_();
      BlockState ms = level.m_8055_(mech);
      Player player = ctx.m_43723_();
      if (!(ms.m_60734_() instanceof CrossingMechanismBlock)) {
         if (player != null && !level.f_46443_) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.barrier_needs_mechanism"), true);
         }

         return InteractionResult.FAIL;
      } else {
         Direction f = ctx.m_43719_().m_122434_().m_122479_() ? ctx.m_43719_() : (Direction)ms.m_61143_(CrossingMechanismBlock.FACING);
         Direction old = (Direction)ms.m_61143_(CrossingMechanismBlock.FACING);
         if (CrossingMechanismBlock.hasArm(level, mech, old)) {
            if (player != null && !level.f_46443_) {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.barrier_already"), true);
            }

            return InteractionResult.FAIL;
         } else {
            for (int i = 1; i <= 3; i++) {
               BlockState s = level.m_8055_(mech.m_5484_(f, i));
               if (!s.m_247087_()) {
                  if (player != null && !level.f_46443_) {
                     player.m_5661_(Component.m_237115_("hud.beautifuldecor.barrier_no_room"), true);
                  }

                  return InteractionResult.FAIL;
               }
            }

            if (level.f_46443_) {
               return InteractionResult.SUCCESS;
            } else {
               level.m_7731_(mech, (BlockState)ms.m_61124_(CrossingMechanismBlock.FACING, f), 3);

               for (int ix = 1; ix <= 3; ix++) {
                  level.m_7731_(
                     mech.m_5484_(f, ix),
                     (BlockState)((BlockState)((BlockState)((Block)ModBlocks.CROSSING_BARRIER.get()).m_49966_().m_61124_(CrossingBarrierBlock.FACING, f))
                           .m_61124_(CrossingBarrierBlock.PART, ix - 1))
                        .m_61124_(CrossingBarrierBlock.ARM, 0),
                     3
                  );
               }

               CrossingMechanismBlock.ensureTower(level, mech, f, 0);
               level.m_5594_(null, mech, SoundEvents.f_12011_, SoundSource.BLOCKS, 0.8F, 1.2F);
               if (player == null || !player.m_7500_()) {
                  ctx.m_43722_().m_41774_(1);
               }

               return InteractionResult.CONSUME;
            }
         }
      }
   }
}
