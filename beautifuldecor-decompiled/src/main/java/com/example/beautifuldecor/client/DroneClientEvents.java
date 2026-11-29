package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.DroneEntity;
import com.example.beautifuldecor.network.DroneControlPacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.client.event.RenderHighlightEvent.Block;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class DroneClientEvents {
   private static final Map<Integer, DroneMotorSound> MOTOR_SOUNDS = new HashMap<>();
   private static final Map<Integer, Integer> MOTOR_START_DELAYS = new HashMap<>();
   private static int reenterCooldown;

   private DroneClientEvents() {
   }

   private static DroneEntity controlledDrone(Minecraft minecraft) {
      return minecraft.f_91074_ != null && minecraft.m_91288_() instanceof DroneEntity drone && drone.isLocalControl() && !drone.m_213877_() ? drone : null;
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      Minecraft minecraft = Minecraft.m_91087_();
      if (minecraft.f_91074_ != null && minecraft.f_91073_ != null) {
         validateCamera(minecraft);
         if (event.phase == Phase.START) {
            tickStart(minecraft);
         } else {
            tickEnd(minecraft);
         }
      } else {
         if (event.phase == Phase.END) {
            stopAllMotorSounds(minecraft);
            reenterCooldown = 0;
         }
      }
   }

   private static void validateCamera(Minecraft minecraft) {
      if (minecraft.m_91288_() instanceof DroneEntity drone
         && (drone.m_213877_() || drone.m_9236_() != minecraft.f_91073_ || !drone.isPilotedBy(minecraft.f_91074_))) {
         leaveDroneCamera(minecraft, drone);
      }
   }

   private static void tickStart(Minecraft minecraft) {
      DroneEntity drone = controlledDrone(minecraft);
      if (drone != null) {
         minecraft.f_91066_.f_92096_.m_7249_(false);
         minecraft.f_91066_.f_92095_.m_7249_(false);
         minecraft.f_91074_.m_20256_(Vec3.f_82478_);
         float forward = 0.0F;
         float strafe = 0.0F;
         float vertical = 0.0F;
         if (minecraft.f_91080_ == null) {
            if (minecraft.f_91066_.f_92085_.m_90857_()) {
               forward++;
            }

            if (minecraft.f_91066_.f_92087_.m_90857_()) {
               forward--;
            }

            if (minecraft.f_91066_.f_92088_.m_90857_()) {
               strafe++;
            }

            if (minecraft.f_91066_.f_92086_.m_90857_()) {
               strafe--;
            }

            if (minecraft.f_91066_.f_92089_.m_90857_()) {
               vertical++;
            }

            if (minecraft.f_91066_.f_92090_.m_90857_()) {
               vertical--;
            }
         }

         drone.setLocalInput(forward, strafe, vertical);
         drone.setViewRotation(minecraft.f_91074_.m_146908_(), Mth.m_14036_(minecraft.f_91074_.m_146909_(), -90.0F, 90.0F));
      }
   }

   private static void tickEnd(Minecraft minecraft) {
      if (reenterCooldown > 0) {
         reenterCooldown--;
      }

      DroneEntity drone = controlledDrone(minecraft);
      if (drone != null) {
         if (!minecraft.m_91104_()) {
            ModMessages.CHANNEL
               .sendToServer(
                  new DroneControlPacket(
                     drone.m_19879_(),
                     drone.m_20185_(),
                     drone.m_20186_(),
                     drone.m_20189_(),
                     minecraft.f_91074_.m_146908_(),
                     Mth.m_14036_(minecraft.f_91074_.m_146909_(), -90.0F, 90.0F)
                  )
               );
         }
      } else if (reenterCooldown == 0 && !(minecraft.m_91288_() instanceof DroneEntity)) {
         for (Entity entity : minecraft.f_91073_.m_104735_()) {
            if (entity instanceof DroneEntity piloted && !piloted.m_213877_() && piloted.isPilotedBy(minecraft.f_91074_)) {
               enterDroneCamera(minecraft, piloted);
               break;
            }
         }
      }

      updateMotorSounds(minecraft);
   }

   private static void enterDroneCamera(Minecraft minecraft, DroneEntity drone) {
      minecraft.m_91118_(drone);
      drone.beginLocalControl(minecraft.f_91074_.m_20182_(), minecraft.f_91074_.m_146908_(), Mth.m_14036_(minecraft.f_91074_.m_146909_(), -90.0F, 90.0F));
   }

   private static void leaveDroneCamera(Minecraft minecraft, DroneEntity drone) {
      if (drone != null) {
         drone.endLocalControl();
      }

      if (minecraft.f_91074_ != null) {
         minecraft.m_91118_(minecraft.f_91074_);
         minecraft.f_91074_.m_20256_(Vec3.f_82478_);
      }

      reenterCooldown = 40;
   }

   @SubscribeEvent
   public static void onDroneKey(Key event) {
      Minecraft minecraft = Minecraft.m_91087_();
      DroneEntity drone = controlledDrone(minecraft);
      if (drone != null && minecraft.f_91080_ == null && event.getAction() == 1 && event.getKey() == 82) {
         ModMessages.CHANNEL.sendToServer(DroneControlPacket.exit(drone.m_19879_()));
         leaveDroneCamera(minecraft, drone);
      }
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft minecraft = Minecraft.m_91087_();
         DroneEntity drone = controlledDrone(minecraft);
         if (drone != null) {
            float partialTick = event.renderTickTime;
            drone.setViewRotation(minecraft.f_91074_.m_5675_(partialTick), Mth.m_14036_(minecraft.f_91074_.m_5686_(partialTick), -90.0F, 90.0F));
         }
      }
   }

   @SubscribeEvent
   public static void onCameraAngles(ComputeCameraAngles event) {
      if (Minecraft.m_91087_().m_91288_() instanceof DroneEntity drone) {
         float var3 = (float)event.getPartialTick();
         event.setPitch(event.getPitch() + drone.getLeanForward(var3) * 3.5F);
         event.setRoll(event.getRoll() - drone.getLeanSide(var3) * 4.8F);
      }
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      if (controlledDrone(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBlockHighlight(Block event) {
      if (controlledDrone(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractionKey(InteractionKeyMappingTriggered event) {
      if (controlledDrone(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      if (controlledDrone(Minecraft.m_91087_()) != null) {
         Input input = event.getInput();
         input.f_108566_ = 0.0F;
         input.f_108567_ = 0.0F;
         input.f_108568_ = false;
         input.f_108569_ = false;
         input.f_108570_ = false;
         input.f_108571_ = false;
         input.f_108572_ = false;
         input.f_108573_ = false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLeftClickBlock(LeftClickBlock event) {
      if (event.getLevel().f_46443_ && controlledDrone(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickBlock(RightClickBlock event) {
      if (event.getLevel().f_46443_ && controlledDrone(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickItem(RightClickItem event) {
      if (event.getLevel().f_46443_ && controlledDrone(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract event) {
      if (event.getLevel().f_46443_ && controlledDrone(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void renderDroneControls(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.m_91087_();
         DroneEntity drone = controlledDrone(minecraft);
         if (drone != null) {
            int width = event.getWindow().m_85445_();
            int height = event.getWindow().m_85446_();
            String controls = Component.m_237115_("hud.beautifuldecor.drone_controls").getString();
            int controlsX = Math.max(6, (width - minecraft.f_91062_.m_92895_(controls)) / 2);
            event.getGuiGraphics().m_280056_(minecraft.f_91062_, controls, controlsX, height - 16, -1, true);
            double distance = drone.m_20182_().m_82554_(minecraft.f_91074_.m_20182_());
            int maxRange = 548;
            String range = Component.m_237110_(
                  "hud.beautifuldecor.drone_range", new Object[]{String.valueOf((int)Math.round(distance)), String.valueOf(maxRange)}
               )
               .getString();
            int rangeX = Math.max(6, (width - minecraft.f_91062_.m_92895_(range)) / 2);
            int rangeColor = distance > 465.8 ? -21931 : -3092272;
            event.getGuiGraphics().m_280056_(minecraft.f_91062_, range, rangeX, height - 28, rangeColor, true);
         }
      }
   }

   private static void updateMotorSounds(Minecraft minecraft) {
      Set<Integer> pilotedIds = new HashSet<>();

      for (Entity entity : minecraft.f_91073_.m_104735_()) {
         if (entity instanceof DroneEntity drone && drone.isPiloted()) {
            int id = drone.m_19879_();
            pilotedIds.add(id);
            if (!MOTOR_SOUNDS.containsKey(id)) {
               int remaining = MOTOR_START_DELAYS.getOrDefault(id, 76);
               if (remaining <= 0) {
                  DroneMotorSound sound = new DroneMotorSound(drone);
                  MOTOR_SOUNDS.put(id, sound);
                  MOTOR_START_DELAYS.remove(id);
                  minecraft.m_91106_().m_120367_(sound);
               } else {
                  MOTOR_START_DELAYS.put(id, remaining - 1);
               }
            }
         }
      }

      MOTOR_START_DELAYS.keySet().removeIf(idx -> !pilotedIds.contains(idx));
      Iterator<Entry<Integer, DroneMotorSound>> iterator = MOTOR_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         DroneMotorSound sound = iterator.next().getValue();
         if (sound.isFinished()) {
            minecraft.m_91106_().m_120399_(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllMotorSounds(Minecraft minecraft) {
      for (DroneMotorSound sound : MOTOR_SOUNDS.values()) {
         minecraft.m_91106_().m_120399_(sound);
      }

      MOTOR_SOUNDS.clear();
      MOTOR_START_DELAYS.clear();
   }
}
