package com.example.beautifuldecor.block;

import com.example.beautifuldecor.entity.VehicleEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

public class MechanicWorkshopBlock extends Block {
   private static final double RADIUS = 5.0;

   public MechanicWorkshopBlock(Properties properties) {
      super(properties);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && player.m_21205_().m_41619_()) {
         if (level.f_46443_) {
            return InteractionResult.SUCCESS;
         } else {
            AABB box = new AABB(pos).m_82377_(5.0, 3.0, 5.0);
            List<VehicleEntity> found = level.m_45976_(VehicleEntity.class, box);
            if (found.isEmpty()) {
               player.m_5661_(Component.m_237113_("No hay ningún vehículo cerca del taller."), true);
               return InteractionResult.CONSUME;
            } else {
               VehicleEntity closest = found.get(0);
               double best = closest.m_20280_(player);

               for (VehicleEntity v : found) {
                  double d = v.m_20275_(pos.m_123341_() + 0.5, pos.m_123342_() + 0.5, pos.m_123343_() + 0.5);
                  if (d < best) {
                     best = d;
                     closest = v;
                  }
               }

               if (player.m_6144_()) {
                  closest.repairFully();
                  level.m_5594_(null, pos, SoundEvents.f_11671_, SoundSource.BLOCKS, 0.6F, 1.0F);
                  player.m_5661_(Component.m_237113_("Vehículo reparado por completo: ruedas, parachoques, motor y pintura al 100%."), true);
               } else {
                  player.m_5661_(
                     Component.m_237113_(
                        "Ruedas "
                           + closest.getWheelHp()
                           + "% · Parachoques "
                           + closest.getBumperHp()
                           + "% · Motor "
                           + closest.getEngineHp()
                           + "% · Pintura "
                           + closest.getPaintHp()
                           + "% — agáchate y haz clic para reparar."
                     ),
                     false
                  );
               }

               return InteractionResult.CONSUME;
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }
}
