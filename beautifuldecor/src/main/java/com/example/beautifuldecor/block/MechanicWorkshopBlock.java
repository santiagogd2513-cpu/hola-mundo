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

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty()) {
         if (level.isClientSide) {
            return InteractionResult.SUCCESS;
         } else {
            AABB box = new AABB(pos).inflate(5.0, 3.0, 5.0);
            List<VehicleEntity> found = level.getEntitiesOfClass(VehicleEntity.class, box);
            if (found.isEmpty()) {
               player.displayClientMessage(Component.literal("No hay ningún vehículo cerca del taller."), true);
               return InteractionResult.CONSUME;
            } else {
               VehicleEntity closest = found.get(0);
               double best = closest.distanceToSqr(player);

               for (VehicleEntity v : found) {
                  double d = v.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                  if (d < best) {
                     best = d;
                     closest = v;
                  }
               }

               if (player.isShiftKeyDown()) {
                  closest.repairFully();
                  level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.0F);
                  player.displayClientMessage(Component.literal("Vehículo reparado por completo: ruedas, parachoques, motor y pintura al 100%."), true);
               } else {
                  player.displayClientMessage(
                     Component.literal(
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
