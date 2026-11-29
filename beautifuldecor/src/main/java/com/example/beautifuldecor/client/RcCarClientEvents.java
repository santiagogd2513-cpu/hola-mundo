package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.RcCarEntity;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.RcCarControlPacket;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.client.event.RenderHighlightEvent.Block;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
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
public final class RcCarClientEvents {
   private static final Map<Integer, RcCarMotorSound> MOTOR_SOUNDS = new HashMap<>();
   private static final Map<Integer, Integer> MOTOR_START_DELAYS = new HashMap<>();
   private static int reenterCooldown;

   private RcCarClientEvents() {
   }

   private static RcCarEntity controlledCar(Minecraft minecraft) {
      return minecraft.player != null && minecraft.getCameraEntity() instanceof RcCarEntity car && car.isLocalControl() && !car.isRemoved() ? car : null;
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
      if (minecraft.getCameraEntity() instanceof RcCarEntity car && (car.isRemoved() || car.level() != minecraft.level || !car.isPilotedBy(minecraft.player))) {
         leaveCarCamera(minecraft, car);
      }
   }

   private static void tickStart(Minecraft minecraft) {
      RcCarEntity car = controlledCar(minecraft);
      if (car != null) {
         minecraft.options.keyAttack.setDown(false);
         minecraft.options.keyUse.setDown(false);
         Vec3 motion = minecraft.player.getDeltaMovement();
         minecraft.player.setDeltaMovement(0.0, motion.y, 0.0);
         boolean forward = false;
         boolean back = false;
         boolean left = false;
         boolean right = false;
         boolean brake = false;
         if (minecraft.screen == null) {
            forward = minecraft.options.keyUp.isDown();
            back = minecraft.options.keyDown.isDown();
            left = minecraft.options.keyLeft.isDown();
            right = minecraft.options.keyRight.isDown();
            brake = minecraft.options.keyJump.isDown();
         }

         car.setLocalInput(forward, back, left, right, brake);
         car.setViewRotation(minecraft.player.getYRot(), Mth.clamp(minecraft.player.getXRot(), -90.0F, 90.0F));
      }
   }

   private static void tickEnd(Minecraft minecraft) {
      if (reenterCooldown > 0) {
         reenterCooldown--;
      }

      RcCarEntity car = controlledCar(minecraft);
      if (car != null) {
         if (!minecraft.isPaused()) {
            float delta = car.getYawDelta();
            if (delta != 0.0F) {
               minecraft.player.setYRot(minecraft.player.getYRot() + delta);
            }

            ModMessages.CHANNEL.sendToServer(new RcCarControlPacket(car.getId(), car.getX(), car.getY(), car.getZ(), car.getYRot()));
         }
      } else if (reenterCooldown == 0 && !(minecraft.getCameraEntity() instanceof RcCarEntity)) {
         for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof RcCarEntity piloted && !piloted.isRemoved() && piloted.isPilotedBy(minecraft.player)) {
               enterCarCamera(minecraft, piloted);
               break;
            }
         }
      }

      updateMotorSounds(minecraft);
   }

   private static void enterCarCamera(Minecraft minecraft, RcCarEntity car) {
      Player player = minecraft.player;
      float heading = car.getYRot();
      player.setYRot(heading);
      player.yRotO = heading;
      player.setXRot(8.0F);
      player.xRotO = 8.0F;
      minecraft.setCameraEntity(car);
      car.beginLocalControl(player.position(), heading, 8.0F);
   }

   private static void leaveCarCamera(Minecraft minecraft, RcCarEntity car) {
      if (car != null) {
         car.endLocalControl();
      }

      if (minecraft.player != null) {
         minecraft.setCameraEntity(minecraft.player);
      }

      reenterCooldown = 40;
   }

   @SubscribeEvent
   public static void onCarKey(Key event) {
      Minecraft minecraft = Minecraft.getInstance();
      RcCarEntity car = controlledCar(minecraft);
      if (car != null && minecraft.screen == null && event.getAction() == 1 && event.getKey() == 82) {
         ModMessages.CHANNEL.sendToServer(RcCarControlPacket.exit(car.getId()));
         leaveCarCamera(minecraft, car);
      }
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft minecraft = Minecraft.getInstance();
         RcCarEntity car = controlledCar(minecraft);
         if (car != null) {
            float partialTick = event.renderTickTime;
            car.setViewRotation(minecraft.player.getViewYRot(partialTick), Mth.clamp(minecraft.player.getViewXRot(partialTick), -90.0F, 90.0F));
         }
      }
   }

   @SubscribeEvent
   public static void onFov(ComputeFov event) {
      RcCarEntity car = controlledCar(Minecraft.getInstance());
      if (car != null) {
         float k = Mth.clamp(Math.abs(car.getVisualSpeed()) / 0.45F, 0.0F, 1.0F);
         event.setFOV(event.getFOV() + 12.0 * k * k);
      }
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      if (controlledCar(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBlockHighlight(Block event) {
      if (controlledCar(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractionKey(InteractionKeyMappingTriggered event) {
      if (controlledCar(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      if (controlledCar(Minecraft.getInstance()) != null) {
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
      if (event.getLevel().isClientSide && controlledCar(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickBlock(RightClickBlock event) {
      if (event.getLevel().isClientSide && controlledCar(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickItem(RightClickItem event) {
      if (event.getLevel().isClientSide && controlledCar(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract event) {
      if (event.getLevel().isClientSide && controlledCar(Minecraft.getInstance()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void renderCarHud(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.getInstance();
         RcCarEntity car = controlledCar(minecraft);
         if (car != null && !minecraft.options.hideGui) {
            int width = event.getWindow().getGuiScaledWidth();
            int height = event.getWindow().getGuiScaledHeight();
            String controls = Component.translatable("hud.beautifuldecor.rc_car_controls").getString();
            event.getGuiGraphics()
               .drawString(minecraft.font, controls, Math.max(6, (width - minecraft.font.width(controls)) / 2), height - 58, -1, true);
            double distance = car.position().distanceTo(minecraft.player.position());
            String range = Component.translatable("hud.beautifuldecor.rc_car_range", new Object[]{String.valueOf((int)Math.round(distance)), String.valueOf(256)})
               .getString();
            int rangeColor = distance > 217.6 ? -21931 : -3092272;
            event.getGuiGraphics()
               .drawString(minecraft.font, range, Math.max(6, (width - minecraft.font.width(range)) / 2), height - 70, rangeColor, true);
            String speed = Component.translatable(
                  "hud.beautifuldecor.rc_car_speed", new Object[]{String.valueOf(Math.round(Math.abs(car.getVisualSpeed()) * 20.0F))}
               )
               .getString();
            event.getGuiGraphics()
               .drawString(minecraft.font, speed, Math.max(6, (width - minecraft.font.width(speed)) / 2), height - 82, -1509968, true);
         }
      }
   }

   private static void updateMotorSounds(Minecraft minecraft) {
      Set<Integer> pilotedIds = new HashSet<>();

      for (Entity entity : minecraft.level.entitiesForRendering()) {
         if (entity instanceof RcCarEntity car && car.isPiloted()) {
            int id = car.getId();
            pilotedIds.add(id);
            if (!MOTOR_SOUNDS.containsKey(id)) {
               int remaining = MOTOR_START_DELAYS.getOrDefault(id, 14);
               if (remaining <= 0) {
                  RcCarMotorSound sound = new RcCarMotorSound(car);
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
      Iterator<Entry<Integer, RcCarMotorSound>> iterator = MOTOR_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         RcCarMotorSound sound = iterator.next().getValue();
         if (sound.isFinished()) {
            minecraft.getSoundManager().stop(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllMotorSounds(Minecraft minecraft) {
      for (RcCarMotorSound sound : MOTOR_SOUNDS.values()) {
         minecraft.getSoundManager().stop(sound);
      }

      MOTOR_SOUNDS.clear();
      MOTOR_START_DELAYS.clear();
   }
}
