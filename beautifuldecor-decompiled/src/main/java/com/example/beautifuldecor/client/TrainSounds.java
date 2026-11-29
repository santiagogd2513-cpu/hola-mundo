package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.TrainCarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;

public final class TrainSounds {
   private TrainSounds() {
   }

   public static void tick(TrainCarEntity car) {
      if (car.variant().isLoco() || car.m_19879_() % 3 == 0) {
         float speed = Math.abs(car.visualSpeed());
         int state = car.brakeState();
         if (car.f_19797_ % 10 == 0) {
            SoundManager sm = Minecraft.m_91087_().m_91106_();
            if (car.soundRoll instanceof TrainWheelSound s && !sm.m_120403_(s)) {
               car.soundRoll = null;
            }

            if (car.soundBrake instanceof TrainWheelSound s && !sm.m_120403_(s)) {
               car.soundBrake = null;
            }

            if (car.soundEmergency instanceof TrainWheelSound s && !sm.m_120403_(s)) {
               car.soundEmergency = null;
            }
         }

         if (car.soundRoll == null && speed > 0.03F) {
            car.soundRoll = start(car, TrainWheelSound.Mode.ROLL);
         }

         if (car.soundBrake == null && state == 1 && speed > 0.04F) {
            car.soundBrake = start(car, TrainWheelSound.Mode.BRAKE);
         }

         if (car.soundEmergency == null && state == 2 && speed > 0.03F) {
            car.soundEmergency = start(car, TrainWheelSound.Mode.EMERGENCY);
         }
      }
   }

   private static Object start(TrainCarEntity car, TrainWheelSound.Mode mode) {
      TrainWheelSound s = new TrainWheelSound(car, mode);
      Minecraft.m_91087_().m_91106_().m_120367_(s);
      return s;
   }
}
