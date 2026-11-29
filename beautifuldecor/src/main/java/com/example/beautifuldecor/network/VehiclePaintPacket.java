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
      int id = buf.readVarInt();
      int[] colors = new int[17];

      for (int i = 0; i < colors.length; i++) {
         colors[i] = buf.readInt();
      }

      return new VehiclePaintPacket(id, colors);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.entityId);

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
               Entity entity = player.level().getEntity(packet.entityId);
               if (entity != null && !entity.isRemoved() && entity instanceof PaintableVehicle vehicle) {
                  if (!(player.distanceToSqr(entity) > 400.0) || player.getVehicle() == entity) {
                     boolean changed = false;

                     for (int ch = 0; ch < 17; ch++) {
                        int value = VehiclePaint.clean(vehicle.paintKind(), ch, ch < packet.colors.length ? packet.colors[ch] : -1);
                        if (value != vehicle.getPaintRaw(ch)) {
                           vehicle.setPaintRaw(ch, value);
                           changed = true;
                        }
                     }

                     if (changed) {
                        entity.level()
                           .playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.AXE_WAX_OFF, SoundSource.NEUTRAL, 0.8F, 1.2F);
                     }
                  }
               }
            }
         }
      );
      context.setPacketHandled(true);
   }
}
