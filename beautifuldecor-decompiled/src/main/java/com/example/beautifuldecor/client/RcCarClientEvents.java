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
      return minecraft.f_91074_ != null && minecraft.m_91288_() instanceof RcCarEntity car && car.isLocalControl() && !car.m_213877_() ? car : null;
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
      if (minecraft.m_91288_() instanceof RcCarEntity car && (car.m_213877_() || car.m_9236_() != minecraft.f_91073_ || !car.isPilotedBy(minecraft.f_91074_))) {
         leaveCarCamera(minecraft, car);
      }
   }

   private static void tickStart(Minecraft minecraft) {
      RcCarEntity car = controlledCar(minecraft);
      if (car != null) {
         minecraft.f_91066_.f_92096_.m_7249_(false);
         minecraft.f_91066_.f_92095_.m_7249_(false);
         Vec3 motion = minecraft.f_91074_.m_20184_();
         minecraft.f_91074_.m_20334_(0.0, motion.f_82480_, 0.0);
         boolean forward = false;
         boolean back = false;
         boolean left = false;
         boolean right = false;
         boolean brake = false;
         if (minecraft.f_91080_ == null) {
            forward = minecraft.f_91066_.f_92085_.m_90857_();
            back = minecraft.f_91066_.f_92087_.m_90857_();
            left = minecraft.f_91066_.f_92086_.m_90857_();
            right = minecraft.f_91066_.f_92088_.m_90857_();
            brake = minecraft.f_91066_.f_92089_.m_90857_();
         }

         car.setLocalInput(forward, back, left, right, brake);
         car.setViewRotation(minecraft.f_91074_.m_146908_(), Mth.m_14036_(minecraft.f_91074_.m_146909_(), -90.0F, 90.0F));
      }
   }

   private static void tickEnd(Minecraft minecraft) {
      if (reenterCooldown > 0) {
         reenterCooldown--;
      }

      RcCarEntity car = controlledCar(minecraft);
      if (car != null) {
         if (!minecraft.m_91104_()) {
            float delta = car.getYawDelta();
            if (delta != 0.0F) {
               minecraft.f_91074_.m_146922_(minecraft.f_91074_.m_146908_() + delta);
            }

            ModMessages.CHANNEL.sendToServer(new RcCarControlPacket(car.m_19879_(), car.m_20185_(), car.m_20186_(), car.m_20189_(), car.m_146908_()));
         }
      } else if (reenterCooldown == 0 && !(minecraft.m_91288_() instanceof RcCarEntity)) {
         for (Entity entity : minecraft.f_91073_.m_104735_()) {
            if (entity instanceof RcCarEntity piloted && !piloted.m_213877_() && piloted.isPilotedBy(minecraft.f_91074_)) {
               enterCarCamera(minecraft, piloted);
               break;
            }
         }
      }

      updateMotorSounds(minecraft);
   }

   private static void enterCarCamera(Minecraft minecraft, RcCarEntity car) {
      Player player = minecraft.f_91074_;
      float heading = car.m_146908_();
      player.m_146922_(heading);
      player.f_19859_ = heading;
      player.m_146926_(8.0F);
      player.f_19860_ = 8.0F;
      minecraft.m_91118_(car);
      car.beginLocalControl(player.m_20182_(), heading, 8.0F);
   }

   private static void leaveCarCamera(Minecraft minecraft, RcCarEntity car) {
      if (car != null) {
         car.endLocalControl();
      }

      if (minecraft.f_91074_ != null) {
         minecraft.m_91118_(minecraft.f_91074_);
      }

      reenterCooldown = 40;
   }

   @SubscribeEvent
   public static void onCarKey(Key event) {
      Minecraft minecraft = Minecraft.m_91087_();
      RcCarEntity car = controlledCar(minecraft);
      if (car != null && minecraft.f_91080_ == null && event.getAction() == 1 && event.getKey() == 82) {
         ModMessages.CHANNEL.sendToServer(RcCarControlPacket.exit(car.m_19879_()));
         leaveCarCamera(minecraft, car);
      }
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft minecraft = Minecraft.m_91087_();
         RcCarEntity car = controlledCar(minecraft);
         if (car != null) {
            float partialTick = event.renderTickTime;
            car.setViewRotation(minecraft.f_91074_.m_5675_(partialTick), Mth.m_14036_(minecraft.f_91074_.m_5686_(partialTick), -90.0F, 90.0F));
         }
      }
   }

   @SubscribeEvent
   public static void onFov(ComputeFov event) {
      RcCarEntity car = controlledCar(Minecraft.m_91087_());
      if (car != null) {
         float k = Mth.m_14036_(Math.abs(car.getVisualSpeed()) / 0.45F, 0.0F, 1.0F);
         event.setFOV(event.getFOV() + 12.0 * k * k);
      }
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      if (controlledCar(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBlockHighlight(Block event) {
      if (controlledCar(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractionKey(InteractionKeyMappingTriggered event) {
      if (controlledCar(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      if (controlledCar(Minecraft.m_91087_()) != null) {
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
      if (event.getLevel().f_46443_ && controlledCar(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickBlock(RightClickBlock event) {
      if (event.getLevel().f_46443_ && controlledCar(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickItem(RightClickItem event) {
      if (event.getLevel().f_46443_ && controlledCar(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract event) {
      if (event.getLevel().f_46443_ && controlledCar(Minecraft.m_91087_()) != null) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void renderCarHud(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         Minecraft minecraft = Minecraft.m_91087_();
         RcCarEntity car = controlledCar(minecraft);
         if (car != null && !minecraft.f_91066_.f_92062_) {
            int width = event.getWindow().m_85445_();
            int height = event.getWindow().m_85446_();
            String controls = Component.m_237115_("hud.beautifuldecor.rc_car_controls").getString();
            event.getGuiGraphics()
               .m_280056_(minecraft.f_91062_, controls, Math.max(6, (width - minecraft.f_91062_.m_92895_(controls)) / 2), height - 58, -1, true);
            double distance = car.m_20182_().m_82554_(minecraft.f_91074_.m_20182_());
            String range = Component.m_237110_("hud.beautifuldecor.rc_car_range", new Object[]{String.valueOf((int)Math.round(distance)), String.valueOf(256)})
               .getString();
            int rangeColor = distance > 217.6 ? -21931 : -3092272;
            event.getGuiGraphics()
               .m_280056_(minecraft.f_91062_, range, Math.max(6, (width - minecraft.f_91062_.m_92895_(range)) / 2), height - 70, rangeColor, true);
            String speed = Component.m_237110_(
                  "hud.beautifuldecor.rc_car_speed", new Object[]{String.valueOf(Math.round(Math.abs(car.getVisualSpeed()) * 20.0F))}
               )
               .getString();
            event.getGuiGraphics()
               .m_280056_(minecraft.f_91062_, speed, Math.max(6, (width - minecraft.f_91062_.m_92895_(speed)) / 2), height - 82, -1509968, true);
         }
      }
   }

   private static void updateMotorSounds(Minecraft minecraft) {
      Set<Integer> pilotedIds = new HashSet<>();

      for (Entity entity : minecraft.f_91073_.m_104735_()) {
         if (entity instanceof RcCarEntity car && car.isPiloted()) {
            int id = car.m_19879_();
            pilotedIds.add(id);
            if (!MOTOR_SOUNDS.containsKey(id)) {
               int remaining = MOTOR_START_DELAYS.getOrDefault(id, 14);
               if (remaining <= 0) {
                  RcCarMotorSound sound = new RcCarMotorSound(car);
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
      Iterator<Entry<Integer, RcCarMotorSound>> iterator = MOTOR_SOUNDS.entrySet().iterator();

      while (iterator.hasNext()) {
         RcCarMotorSound sound = iterator.next().getValue();
         if (sound.isFinished()) {
            minecraft.m_91106_().m_120399_(sound);
            iterator.remove();
         }
      }
   }

   private static void stopAllMotorSounds(Minecraft minecraft) {
      for (RcCarMotorSound sound : MOTOR_SOUNDS.values()) {
         minecraft.m_91106_().m_120399_(sound);
      }

      MOTOR_SOUNDS.clear();
      MOTOR_START_DELAYS.clear();
   }
}
