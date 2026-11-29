package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.TrainCarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;

public final class TrainSounds {
   private TrainSounds() {
   }

   public static void tick(TrainCarEntity car) {
      if (car.variant().isLoco() || car.getId() % 3 == 0) {
         float speed = Math.abs(car.visualSpeed());
         int state = car.brakeState();
         if (car.tickCount % 10 == 0) {
            SoundManager sm = Minecraft.getInstance().getSoundManager();
            if (car.soundRoll instanceof TrainWheelSound s && !sm.isActive(s)) {
               car.soundRoll = null;
            }

            if (car.soundBrake instanceof TrainWheelSound s && !sm.isActive(s)) {
               car.soundBrake = null;
            }

            if (car.soundEmergency instanceof TrainWheelSound s && !sm.isActive(s)) {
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
      Minecraft.getInstance().getSoundManager().play(s);
      return s;
   }
}
