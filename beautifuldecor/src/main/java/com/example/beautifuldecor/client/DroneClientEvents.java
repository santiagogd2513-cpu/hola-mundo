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
      return minecraft.player != null && minecraft.getCameraEntity() instanceof DroneEntity drone && drone.isLocalControl() && !drone.isRemoved() ? drone : null;
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null && minecraft.level != null) {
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
      if (minecraft.getCameraEntity() instanceof DroneEntity drone
         && (drone.isRemoved() || drone.level() != minecraft.level || !drone.isPilotedBy(minecraft.player))) {
         leaveDroneCamera(minecraft, drone);
      }
   }

   private static void tickStart(Minecraft minecraft) {
      DroneEntity drone = controlledDrone(minecraft);
      if (drone != null) {
         minecraft.options.keyAttack.setDown(false);
         minecraft.options.keyUse.setDown(false);
         minecraft.player.setDeltaMovement(Vec3.ZERO);
         float forward = 0.0F;
         float strafe = 0.0F;
         float vertical = 0.0F;
         if (minecraft.screen == null) {
            if (minecraft.options.keyUp.isDown()) {
               forward++;
            }

            if (minecraft.options.keyDown.isDown()) {
               forward--;
            }

            if (minecraft.options.keyRight.isDown()) {
               strafe++;
            }

            if (minecraft.options.keyLeft.isDown()) {
               strafe--;
            }

            if (minecraft.options.keyJump.isDown()) {
               vertical++;
            }

            if (minecraft.options.keyShift.isDown()) {
               vertical--;
            }
         }

         drone.setLocalInput(forward, strafe, vertical);
         drone.setViewRotation(minecraft.player.getYRot(), Mth.clamp(minecraft.player.getXRot(), -90.0F, 90.0F));
      }
   }

   private static void tickEnd(Minecraft minecraft) {
      if (reenterCooldown > 0) {
         reenterCooldown--;
      }

      DroneEntity drone = controlledDrone(minecraft);
      if (drone != null) {
         if (!minecraft.isPaused()) {
            ModMessages.CHANNEL
               .sendToServer(
                  new DroneControlPacket(
                     drone.getId(),
                     drone.getX(),
                     drone.getY(),
                     drone.getZ(),
                     minecraft.player.getYRot(),
                     Mth.clamp(minecraft.player.getXRot(), -90.0F, 90.0F)
                  )
               );
         }
      } else if (reenterCooldown == 0 && !(minecraft.getCameraEntity() instanceof DroneEntity)) {
         for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof DroneEntity piloted && !piloted.isRemoved() && piloted.isPilotedBy(minecraft.player)) {
               enterDroneCamera(minecraft, piloted);
               break;
            }
         }
      }

      updateMotorSounds(minecraft);
   }

   private static void enterDroneCamera(Minecraft minecraft, DroneEntity drone) {
      minecraft.setCameraEntity(drone);
      drone.beginLocalControl(minecraft.player.position(), minecraft.player.getYRot(), Mth.clamp(minecraft.player.getXRot(), -90.0F, 90.0F));
   }

   private static void leaveDroneCamera(Minecraft minecraft, DroneEntity drone) {
      if (drone != null) {
         drone.endLocalControl();
      }

      if (minecraft.player != null) {
         minecraft.setCameraEntity(minecraft.player);
         minecraft.player.setDeltaMovement(Vec3.ZERO);
      }

      reenterCooldown = 40;
   }

   @SubscribeEvent
   public static void onDroneKey(Key event) {
      Minecraft minecraft = Minecraft.getInstance();
      DroneEntity drone = controlledDrone(minecraft);
      if (drone != null && minecraft.screen == null && event.getAction() == 1 && event.getKey() == 82) {
         ModMessages.CHANNEL.sendToServer(DroneControlPacket.exit(drone.getId()));
         leaveDroneCamera(minecraft, drone);
      }
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft minecraft = Minecraft.getInstance();
         DroneEntity drone = controlledDrone(minecraft);
         if (drone != null) {
            float partialTick = event.renderTickTime;
            drone.setViewRotation(minecraft.player.getViewYRot(partialTick), Mth.clamp(minecraft.player.getViewXRot(partialTick), -90.0F, 90.0F));
         }
      }
   }

   @SubscribeEvent
   public static void onCameraAngles(ComputeCameraAngles event) {
      if (Minecraft.getInstance().getCameraEntity() instanceof DroneEntity drone) {
         float var3 = (float)event.getPartialTick();
         event.setPitch(event.getPitch() + drone.getLeanForward(var3) * 3.5F);
         event.setRoll(event.getRoll() - drone.getLeanSide(var3) * 4.8F);
      }
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      if (controlledDrone(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBlockHighlight(Block event) {
      if (controlledDrone(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractionKey(InteractionKeyMappingTriggered event) {
      if (controlledDrone(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      if (controlledDrone(Minecraft.getInstance()) != null) {
         Input input = event.getInput();
         input.leftImpulse = 0.0F;
         input.forwardImpulse = 0.0F;
         input.up = false;
         input.down = false;
         input.left = false;
         input.right = false;
         input.jumping = false;
         input.shiftKeyDown = false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLeftClickBlock(LeftClickBlock event) {
      if (event.getLevel().isClientSide && controlledDrone(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickBlock(RightClickBlock event) {
      if (event.getLevel().isClientSide && controlledDrone(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickItem(RightClickItem event) {
      if (event.getLevel().isClientSide && controlledDrone(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract event) {
      if (event.getLevel().isClientSide && controlledDrone(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void renderDroneControls(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.getInstance();
         DroneEntity drone = controlledDrone(minecraft);
         if (drone != null) {
            int width = event.getWindow().getGuiScaledWidth();
            int height = event.getWindow().getGuiScaledHeight();
            String controls = Component.translatable("hud.beautifuldecor.drone_controls").getString();
            int controlsX = Math.max(6, (width - minecraft.font.width(controls)) / 2);
            event.getGuiGraphics().drawString(minecraft.font, controls, controlsX, height - 16, -1, true);
            double distance = drone.position().distanceTo(minecraft.player.position());
            int maxRange = 548;
            String range = Component.translatable(
                  "hud.beautifuldecor.drone_range", new Object[]{String.valueOf((int)Math.round(distance)), String.valueOf(maxRange)}
               )
               .getString();
            int rangeX = Math.max(6, (width - minecraft.font.width(range)) / 2);
            int rangeColor = distance > 465.8 ? -21931 : -3092272;
            event.getGuiGraphics().drawString(minecraft.font, range, rangeX, height - 28, rangeColor, true);
         }
      }
   }

   private static void updateMotorSounds(Minecraft minecraft) {
      Set<Integer> pilotedIds = new HashSet<>();

      for (Entity entity : minecraft.level.entitiesForRendering()) {
         if (entity instanceof DroneEntity drone && drone.isPiloted()) {
            int id = drone.getId();
            pilotedIds.add(id);
            if (!MOTOR_SOUNDS.containsKey(id)) {
               int remaining = MOTOR_START_DELAYS.getOrDefault(id, 76);
               if (remaining <= 0) {
                  DroneMotorSound sound = new DroneMotorSound(drone);
                  MOTOR_SOUNDS.put(id, sound);
                  MOTOR_START_DELAYS.remove(id);
                  minecraft.getSoundManager().play(sound);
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
            minecraft.getSoundManager().stop(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllMotorSounds(Minecraft minecraft) {
      for (DroneMotorSound sound : MOTOR_SOUNDS.values()) {
         minecraft.getSoundManager().stop(sound);
      }

      MOTOR_SOUNDS.clear();
      MOTOR_START_DELAYS.clear();
   }
}
