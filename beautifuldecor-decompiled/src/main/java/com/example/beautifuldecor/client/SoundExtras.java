package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.entity.VehicleEntity;
import com.example.beautifuldecor.init.ModSounds;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class SoundExtras {
   private static final Map<Integer, SoundExtras.TunnelState> TUNNELS = new HashMap<>();
   private static final Map<Integer, SoundExtras.WindSound> WINDS = new HashMap<>();

   private SoundExtras() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ != null && mc.f_91074_ != null) {
            if ((Boolean)ModClientConfig.SOUND_PHYSICS.get()) {
               for (Entity entity : mc.f_91073_.m_104735_()) {
                  if (entity instanceof VehicleEntity vehicle && !vehicle.m_213877_()) {
                     SoundExtras.WindSound current = WINDS.get(vehicle.m_19879_());
                     if ((current == null || current.m_7801_())
                        && vehicle.m_20280_(mc.f_91074_) < 3600.0
                        && Math.abs(vehicle.getVisualSpeed()) > 0.4F * Math.max(0.01F, vehicle.getMaxSpeed())) {
                        SoundExtras.WindSound sound = new SoundExtras.WindSound(vehicle);
                        WINDS.put(vehicle.m_19879_(), sound);
                        mc.m_91106_().m_120367_(sound);
                     }
                  }
               }

               WINDS.values().removeIf(AbstractTickableSoundInstance::m_7801_);

               for (Entity entityx : mc.f_91073_.m_104735_()) {
                  if (entityx instanceof TrainCarEntity car && car.isHead()) {
                     trackTunnel(mc, car);
                  }
               }

               Iterator<Entry<Integer, SoundExtras.TunnelState>> it = TUNNELS.entrySet().iterator();

               while (it.hasNext()) {
                  if (mc.f_91073_.m_6815_(it.next().getKey()) == null) {
                     it.remove();
                  }
               }
            }
         } else {
            TUNNELS.clear();
            WINDS.clear();
         }
      }
   }

   private static void trackTunnel(Minecraft mc, TrainCarEntity car) {
      double speed = car.movingSpeed();
      SoundExtras.TunnelState st = TUNNELS.computeIfAbsent(car.m_19879_(), id -> new SoundExtras.TunnelState());
      if (speed < 0.2) {
         st.idle++;
         if (st.idle > 40) {
            st.covered = false;
            st.length = 0.0;
         }
      } else {
         st.idle = 0;
         boolean covered = roofAbove(mc, car);
         if (covered) {
            st.length += speed;
         }

         double strength = Mth.m_14008_(speed / 3.8, 0.0, 1.2);
         if (speed >= 0.9) {
            if (covered && !st.covered) {
               boom(mc, car, 0.45 * strength);
            } else if (!covered && st.covered && st.length >= 30.0) {
               double lengthFactor = 1.0 - Math.exp(-st.length / 180.0);
               boom(mc, car, strength * (0.3 + 0.7 * lengthFactor));
            }
         }

         if (covered != st.covered) {
            st.covered = covered;
            if (covered) {
               st.length = 0.0;
            }
         }
      }
   }

   private static boolean roofAbove(Minecraft mc, Entity e) {
      MutableBlockPos pos = new MutableBlockPos(e.m_20185_(), e.m_20186_() + 3.0, e.m_20189_());

      for (int i = 0; i < 10; i++) {
         if (!mc.f_91073_.m_8055_(pos).m_60812_(mc.f_91073_, pos).m_83281_()) {
            return true;
         }

         pos.m_122184_(0, 1, 0);
      }

      return false;
   }

   private static void boom(Minecraft mc, Entity at, double strength) {
      if (!(strength < 0.05)) {
         float volume = (float)Math.min(4.0, 1.0 + strength * 3.0);
         mc.f_91073_
            .m_7785_(
               at.m_20185_(),
               at.m_20186_() + 2.0,
               at.m_20189_(),
               (SoundEvent)ModSounds.TUNNEL_BOOM.get(),
               SoundSource.NEUTRAL,
               volume,
               (float)(1.05 - 0.25 * strength),
               false
            );
      }
   }

   private static final class TunnelState {
      boolean covered;
      double length;
      int idle;
   }

   private static final class WindSound extends AbstractTickableSoundInstance {
      private final VehicleEntity vehicle;
      private final float shapePitch;
      private final float shapeGain;

      WindSound(VehicleEntity vehicle) {
         super((SoundEvent)ModSounds.VEHICLE_WIND.get(), SoundSource.NEUTRAL, RandomSource.m_216327_());
         this.vehicle = vehicle;
         String n = vehicle.getClass().getSimpleName();
         if (n.contains("Truck")) {
            this.shapePitch = 0.7F;
            this.shapeGain = 0.9F;
         } else if (!n.contains("Motorcycle") && !n.contains("Bicycle")) {
            this.shapePitch = 1.0F;
            this.shapeGain = 0.7F;
         } else {
            this.shapePitch = 1.2F;
            this.shapeGain = 1.0F;
         }

         this.f_119578_ = true;
         this.f_119579_ = 0;
         this.f_119573_ = 0.0F;
         this.f_119580_ = Attenuation.LINEAR;
         this.update();
      }

      private void update() {
         this.f_119575_ = this.vehicle.m_20185_();
         this.f_119576_ = this.vehicle.m_20186_() + 1.0;
         this.f_119577_ = this.vehicle.m_20189_();
      }

      public void m_7788_() {
         Minecraft mc = Minecraft.m_91087_();
         float fraction = Mth.m_14036_(Math.abs(this.vehicle.getVisualSpeed()) / Math.max(0.01F, this.vehicle.getMaxSpeed()), 0.0F, 1.0F);
         boolean rider = mc.f_91074_ != null && mc.f_91074_.m_20202_() == this.vehicle;
         if (!this.vehicle.m_213877_() && mc.f_91074_ != null && (rider || !(fraction < 0.2F) && !(this.vehicle.m_20280_(mc.f_91074_) > 4900.0))) {
            this.update();
            this.f_119573_ = Mth.m_14036_((float)Math.pow(fraction, 1.6) * this.shapeGain * 1.2F, 0.0F, 1.0F);
            this.f_119574_ = this.shapePitch * (0.8F + 0.4F * fraction);
         } else {
            this.m_119609_();
         }
      }
   }
}
