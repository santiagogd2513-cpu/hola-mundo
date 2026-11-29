package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.AirlinerEntity;
import com.example.beautifuldecor.entity.BicycleEntity;
import com.example.beautifuldecor.entity.BulldozerEntity;
import com.example.beautifuldecor.entity.CraneEntity;
import com.example.beautifuldecor.entity.DeliveryTruckEntity;
import com.example.beautifuldecor.entity.FurdNoFiestaEntity;
import com.example.beautifuldecor.entity.FurdTransitoEntity;
import com.example.beautifuldecor.entity.HelicopterEntity;
import com.example.beautifuldecor.entity.HormigoneraEntity;
import com.example.beautifuldecor.entity.MotorcycleEntity;
import com.example.beautifuldecor.entity.PickupEntity;
import com.example.beautifuldecor.entity.SemiTruckEntity;
import com.example.beautifuldecor.entity.SupercarEntity;
import com.example.beautifuldecor.entity.ToyotaHiluEntity;
import com.example.beautifuldecor.entity.ToyotaLandCruceroEntity;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.entity.VolquetaEntity;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class VehicleCameraZoom {
   private static final double VANILLA = 4.0;
   private static boolean looked;
   private static Method move;
   private static boolean broken;

   private VehicleCameraZoom() {
   }

   static double distanceFor(Entity vehicle) {
      if (vehicle instanceof CraneEntity) {
         return 20.0;
      } else if (vehicle instanceof TrainCarEntity) {
         return 32.0;
      } else if (vehicle instanceof AirlinerEntity) {
         return 75.0;
      } else if (vehicle instanceof HelicopterEntity) {
         return 14.0;
      } else if (vehicle instanceof SemiTruckEntity) {
         return 16.0;
      } else if (vehicle instanceof DeliveryTruckEntity) {
         return 10.5;
      } else if (vehicle instanceof VolquetaEntity || vehicle instanceof HormigoneraEntity) {
         return 12.0;
      } else if (vehicle instanceof BulldozerEntity) {
         return 9.0;
      } else if (vehicle instanceof ToyotaHiluEntity || vehicle instanceof ToyotaLandCruceroEntity) {
         return 10.0;
      } else if (vehicle instanceof FurdTransitoEntity) {
         return 10.0;
      } else if (vehicle instanceof FurdNoFiestaEntity) {
         return 7.5;
      } else if (vehicle instanceof SupercarEntity) {
         return 8.5;
      } else if (vehicle instanceof PickupEntity) {
         return 8.0;
      } else if (vehicle instanceof MotorcycleEntity) {
         return 5.5;
      } else {
         return vehicle instanceof BicycleEntity ? 5.0 : 4.0;
      }
   }

   @SubscribeEvent
   public static void onCameraAngles(ComputeCameraAngles event) {
      if (!broken) {
         try {
            Minecraft mc = Minecraft.m_91087_();
            Camera camera = event.getCamera();
            if (mc.f_91074_ == null || mc.f_91073_ == null || !camera.m_90594_() || mc.f_91074_.m_20202_() == null) {
               return;
            }

            Entity vehicle = mc.f_91074_.m_20202_();
            double extra = distanceFor(vehicle) - 4.0;
            if (extra <= 0.01) {
               return;
            }

            Method m = moveMethod();
            if (m == null) {
               return;
            }

            Vector3f look = camera.m_253058_();
            Vec3 start = camera.m_90583_();
            Vec3 end = start.m_82520_(-look.x() * extra, -look.y() * extra, -look.z() * extra);
            HitResult hit = mc.f_91073_.m_45547_(new ClipContext(start, end, Block.VISUAL, Fluid.NONE, camera.m_90592_()));
            if (hit.m_6662_() != Type.MISS) {
               extra = Math.max(0.0, hit.m_82450_().m_82554_(start) - 0.2);
            }

            if (extra > 0.01) {
               m.invoke(camera, -Mth.m_14008_(extra, 0.0, 200.0), 0.0, 0.0);
            }
         } catch (Throwable var11) {
            broken = true;
            System.err.println("[BeautifulDecor] El alejamiento de la cámara en tercera persona se apagó por un error: " + var11);
         }
      }
   }

   private static Method moveMethod() {
      if (looked) {
         return move;
      } else {
         looked = true;

         try {
            for (Method m : Camera.class.getDeclaredMethods()) {
               Class<?>[] p = m.getParameterTypes();
               if (!Modifier.isStatic(m.getModifiers())
                  && m.getReturnType() == void.class
                  && p.length == 3
                  && p[0] == double.class
                  && p[1] == double.class
                  && p[2] == double.class) {
                  m.setAccessible(true);
                  Camera probe = new Camera();
                  m.invoke(probe, 1.0, 0.0, 0.0);
                  boolean isSetPosition = Math.abs(probe.m_90583_().f_82479_ - 1.0) < 1.0E-6;
                  Camera probe2 = new Camera();
                  m.invoke(probe2, 0.0, 0.0, 1.0);
                  boolean moved = probe2.m_90583_().m_82556_() > 0.5 && !isSetPosition;
                  if (moved) {
                     move = m;
                     break;
                  }
               }
            }
         } catch (Throwable var9) {
            move = null;
         }

         return move;
      }
   }
}
