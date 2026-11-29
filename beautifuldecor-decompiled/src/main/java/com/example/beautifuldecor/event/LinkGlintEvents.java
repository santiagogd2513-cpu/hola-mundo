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
      if (player.m_6144_() && event.getHand() == InteractionHand.MAIN_HAND && !player.m_21205_().m_41619_()) {
         Level level = event.getLevel();
         if (level.m_8055_(event.getPos()).m_60734_() instanceof LightSwitchBlock) {
            if (!level.f_46443_) {
               LightSwitchBlockEntity.toggleLinkMode(level, event.getPos(), player);
            }

            event.setCancellationResult(InteractionResult.m_19078_(level.f_46443_));
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer sp && sp.f_19797_ % 12 == 0) {
         ServerLevel level = sp.m_284548_();
         BlockPos active = LightSwitchBlockEntity.activeSwitch(level, sp);
         if (active != null) {
            if (level.m_46749_(active) && level.m_7702_(active) instanceof LightSwitchBlockEntity sw) {
               glintSwitch(sp, sw, active);
            }
         } else {
            Item main = sp.m_21205_().m_41720_();
            Item off = sp.m_21206_().m_41720_();
            boolean sw = main == ModItems.WALL_SWITCH.get() || off == ModItems.WALL_SWITCH.get();
            boolean el = main == ModItems.ELEVATOR_CONTROLLER.get() || off == ModItems.ELEVATOR_CONTROLLER.get();
            if (sw || el) {
               int cx = sp.m_20183_().m_123341_() >> 4;
               int cz = sp.m_20183_().m_123343_() >> 4;
               List<BlockPos> controllers = new ArrayList<>();

               for (int dx = -2; dx <= 2; dx++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     if (level.m_7232_(cx + dx, cz + dz)) {
                        for (BlockEntity be : new ArrayList(level.m_6325_(cx + dx, cz + dz).m_62954_().values())) {
                           if (!(be.m_58899_().m_123331_(sp.m_20183_()) > 576.0)) {
                              if (sw && be instanceof LightSwitchBlockEntity s) {
                                 glintSwitch(sp, s, be.m_58899_());
                              } else if (el && be instanceof ElevatorControllerBlockEntity && controllers.size() < 16) {
                                 controllers.add(be.m_58899_());
                              }
                           }
                        }
                     }
                  }
               }

               if (sp.f_19797_ % 24 == 0) {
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
      sp.m_284548_().m_8624_(sp, ParticleTypes.f_123809_, true, p.m_123341_() + 0.5, p.m_123342_() + 0.7, p.m_123343_() + 0.5, n, 0.35, 0.3, 0.35, 0.4);
   }
}
