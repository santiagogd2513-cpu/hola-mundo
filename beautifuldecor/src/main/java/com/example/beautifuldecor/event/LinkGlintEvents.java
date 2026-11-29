package com.example.beautifuldecor.event;

import com.example.beautifuldecor.block.LightSwitchBlock;
import com.example.beautifuldecor.block.entity.ElevatorControllerBlockEntity;
import com.example.beautifuldecor.block.entity.LightSwitchBlockEntity;
import com.example.beautifuldecor.elevator.ElevatorShaft;
import com.example.beautifuldecor.init.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class LinkGlintEvents {
   private static final int RADIUS = 24;
   private static final int MAX_CONTROLLERS = 16;

   private LinkGlintEvents() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRightClick(RightClickBlock event) {
      Player player = event.getEntity();
      if (player.isShiftKeyDown() && event.getHand() == InteractionHand.MAIN_HAND && !player.getMainHandItem().isEmpty()) {
         Level level = event.getLevel();
         if (level.getBlockState(event.getPos()).getBlock() instanceof LightSwitchBlock) {
            if (!level.isClientSide) {
               LightSwitchBlockEntity.toggleLinkMode(level, event.getPos(), player);
            }

            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer sp && sp.tickCount % 12 == 0) {
         ServerLevel level = sp.serverLevel();
         BlockPos active = LightSwitchBlockEntity.activeSwitch(level, sp);
         if (active != null) {
            if (level.isLoaded(active) && level.getBlockEntity(active) instanceof LightSwitchBlockEntity sw) {
               glintSwitch(sp, sw, active);
            }
         } else {
            Item main = sp.getMainHandItem().getItem();
            Item off = sp.getOffhandItem().getItem();
            boolean sw = main == ModItems.WALL_SWITCH.get() || off == ModItems.WALL_SWITCH.get();
            boolean el = main == ModItems.ELEVATOR_CONTROLLER.get() || off == ModItems.ELEVATOR_CONTROLLER.get();
            if (sw || el) {
               int cx = sp.blockPosition().getX() >> 4;
               int cz = sp.blockPosition().getZ() >> 4;
               List<BlockPos> controllers = new ArrayList<>();

               for (int dx = -2; dx <= 2; dx++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     if (level.hasChunk(cx + dx, cz + dz)) {
                        for (BlockEntity be : new ArrayList<>(level.getChunk(cx + dx, cz + dz).getBlockEntities().values())) {
                           if (!(be.getBlockPos().distSqr(sp.blockPosition()) > 576.0)) {
                              if (sw && be instanceof LightSwitchBlockEntity s) {
                                 glintSwitch(sp, s, be.getBlockPos());
                              } else if (el && be instanceof ElevatorControllerBlockEntity && controllers.size() < 16) {
                                 controllers.add(be.getBlockPos());
                              }
                           }
                        }
                     }
                  }
               }

               if (sp.tickCount % 24 == 0) {
                  for (BlockPos c : controllers) {
                     if (ElevatorShaft.network(level, c).size() > 1) {
                        glint(sp, c, 7);
                     }
                  }
               }
            }
         }
      }
   }

   private static void glintSwitch(ServerPlayer sp, LightSwitchBlockEntity sw, BlockPos pos) {
      glint(sp, pos, 5);

      for (BlockPos l : sw.linkedLightsView()) {
         glint(sp, l, 7);
      }
   }

   private static void glint(ServerPlayer sp, BlockPos p, int n) {
      sp.serverLevel().sendParticles(sp, ParticleTypes.ENCHANT, true, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, n, 0.35, 0.3, 0.35, 0.4);
   }
}
