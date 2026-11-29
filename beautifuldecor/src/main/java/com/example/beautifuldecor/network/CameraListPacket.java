package com.example.beautifuldecor.network;

import com.example.beautifuldecor.camera.CameraInfo;
import com.example.beautifuldecor.client.CameraClientRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class CameraListPacket {
   public final boolean reset;
   public final List<CameraListPacket.Item> sets;
   public final List<Long> removes;

   private CameraListPacket(boolean reset, List<CameraListPacket.Item> sets, List<Long> removes) {
      this.reset = reset;
      this.sets = sets;
      this.removes = removes;
   }

   public static CameraListPacket single(long pos, CameraInfo info) {
      List<CameraListPacket.Item> l = new ArrayList<>();
      l.add(new CameraListPacket.Item(pos, info.id(), info.name()));
      return new CameraListPacket(false, l, new ArrayList<>());
   }

   public static CameraListPacket removal(long pos) {
      List<Long> r = new ArrayList<>();
      r.add(pos);
      return new CameraListPacket(false, new ArrayList<>(), r);
   }

   public static CameraListPacket full(List<Entry<Long, CameraInfo>> part, boolean reset) {
      List<CameraListPacket.Item> l = new ArrayList<>();

      for (Entry<Long, CameraInfo> e : part) {
         l.add(new CameraListPacket.Item(e.getKey(), e.getValue().id(), e.getValue().name()));
      }

      return new CameraListPacket(reset, l, new ArrayList<>());
   }

   public static CameraListPacket decode(FriendlyByteBuf buf) {
      boolean reset = buf.readBoolean();
      int n = buf.readVarInt();
      List<CameraListPacket.Item> sets = new ArrayList<>();

      for (int i = 0; i < n; i++) {
         sets.add(new CameraListPacket.Item(buf.readLong(), buf.readVarInt(), buf.readUtf(32)));
      }

      int m = buf.readVarInt();
      List<Long> removes = new ArrayList<>();

      for (int i = 0; i < m; i++) {
         removes.add(buf.readLong());
      }

      return new CameraListPacket(reset, sets, removes);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.reset);
      buf.writeVarInt(this.sets.size());

      for (CameraListPacket.Item it : this.sets) {
         buf.writeLong(it.pos());
         buf.writeVarInt(it.id());
         buf.writeUtf(it.name(), 32);
      }

      buf.writeVarInt(this.removes.size());

      for (long r : this.removes) {
         buf.writeLong(r);
      }
   }

   public static void handle(CameraListPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CameraClientRegistry.onList(packet)));
      context.setPacketHandled(true);
   }

   public record Item(long pos, int id, String name) {
   }
}
