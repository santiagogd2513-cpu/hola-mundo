package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.RadioBlockClient;
import com.example.beautifuldecor.radio.RadioEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class RadioStatePacket {
   public final boolean full;
   public final List<RadioStatePacket.Item> sets;
   public final List<Long> removes;

   private RadioStatePacket(boolean full, List<RadioStatePacket.Item> sets, List<Long> removes) {
      this.full = full;
      this.sets = sets;
      this.removes = removes;
   }

   private static RadioStatePacket.Item item(long pos, RadioEntry e) {
      return new RadioStatePacket.Item(pos, e.url(), e.name(), e.on(), e.volume());
   }

   public static RadioStatePacket single(long pos, RadioEntry e) {
      List<RadioStatePacket.Item> l = new ArrayList<>();
      l.add(item(pos, e));
      return new RadioStatePacket(false, l, new ArrayList<>());
   }

   public static RadioStatePacket removal(long pos) {
      List<Long> r = new ArrayList<>();
      r.add(pos);
      return new RadioStatePacket(false, new ArrayList<>(), r);
   }

   public static RadioStatePacket full(Map<Long, RadioEntry> all) {
      List<RadioStatePacket.Item> l = new ArrayList<>();

      for (Entry<Long, RadioEntry> e : all.entrySet()) {
         l.add(item(e.getKey(), e.getValue()));
      }

      return new RadioStatePacket(true, l, new ArrayList<>());
   }

   public static RadioStatePacket decode(FriendlyByteBuf buf) {
      boolean full = buf.readBoolean();
      int n = buf.readVarInt();
      List<RadioStatePacket.Item> sets = new ArrayList<>();

      for (int i = 0; i < n; i++) {
         sets.add(new RadioStatePacket.Item(buf.readLong(), buf.readUtf(400), buf.readUtf(32), buf.readBoolean(), buf.readVarInt()));
      }

      int m = buf.readVarInt();
      List<Long> removes = new ArrayList<>();

      for (int i = 0; i < m; i++) {
         removes.add(buf.readLong());
      }

      return new RadioStatePacket(full, sets, removes);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.full);
      buf.writeVarInt(this.sets.size());

      for (RadioStatePacket.Item it : this.sets) {
         buf.writeLong(it.pos());
         buf.writeUtf(it.url(), 400);
         buf.writeUtf(it.name(), 32);
         buf.writeBoolean(it.on());
         buf.writeVarInt(it.volume());
      }

      buf.writeVarInt(this.removes.size());

      for (long r : this.removes) {
         buf.writeLong(r);
      }
   }

   public static void handle(RadioStatePacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RadioBlockClient.onState(packet)));
      context.setPacketHandled(true);
   }

   public record Item(long pos, String url, String name, boolean on, int volume) {
   }
}
