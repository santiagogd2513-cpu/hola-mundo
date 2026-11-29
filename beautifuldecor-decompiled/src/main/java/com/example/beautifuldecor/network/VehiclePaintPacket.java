package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.PaintableVehicle;
import com.example.beautifuldecor.entity.VehiclePaint;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent.Context;

public class VehiclePaintPacket {
   private static final double MAX_DISTANCE_SQR = 400.0;
   private final int entityId;
   private final int[] colors;

   public VehiclePaintPacket(int entityId, int[] colors) {
      this.entityId = entityId;
      this.colors = (int[])colors.clone();
   }

   public static VehiclePaintPacket decode(FriendlyByteBuf buf) {
      int id = buf.m_130242_();
      int[] colors = new int[17];

      for (int i = 0; i < colors.length; i++) {
         colors[i] = buf.readInt();
      }

      return new VehiclePaintPacket(id, colors);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.entityId);

      for (int i = 0; i < 17; i++) {
         buf.writeInt(i < this.colors.length ? this.colors[i] : -1);
      }
   }

   public static void handle(VehiclePaintPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
               Entity entity = player.m_9236_().m_6815_(packet.entityId);
               if (entity != null && !entity.m_213877_() && entity instanceof PaintableVehicle vehicle) {
                  if (!(player.m_20280_(entity) > 400.0) || player.m_20202_() == entity) {
                     boolean changed = false;

                     for (int ch = 0; ch < 17; ch++) {
                        int value = VehiclePaint.clean(vehicle.paintKind(), ch, ch < packet.colors.length ? packet.colors[ch] : -1);
                        if (value != vehicle.getPaintRaw(ch)) {
                           vehicle.setPaintRaw(ch, value);
                           changed = true;
                        }
                     }

                     if (changed) {
                        entity.m_9236_()
                           .m_6263_(null, entity.m_20185_(), entity.m_20186_(), entity.m_20189_(), SoundEvents.f_144060_, SoundSource.NEUTRAL, 0.8F, 1.2F);
                     }
                  }
               }
            }
         }
      );
      context.setPacketHandled(true);
   }
}
