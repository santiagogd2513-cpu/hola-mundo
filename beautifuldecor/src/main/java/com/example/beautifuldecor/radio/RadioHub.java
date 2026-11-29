package com.example.beautifuldecor.radio;

import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.RadioStatePacket;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.PacketDistributor;

public class RadioHub extends SavedData {
   private static final String NAME = "beautifuldecor_radios";
   private final Map<Long, RadioEntry> radios = new LinkedHashMap<>();

   public static RadioHub get(ServerLevel level) {
      return (RadioHub)level.getDataStorage().computeIfAbsent(RadioHub::load, RadioHub::new, "beautifuldecor_radios");
   }

   public static RadioHub load(CompoundTag tag) {
      RadioHub hub = new RadioHub();
      ListTag list = tag.getList("Radios", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag t = list.getCompound(i);
         hub.radios
            .put(
               t.getLong("Pos"),
               new RadioEntry(t.getString("Url"), t.getString("Name"), t.getBoolean("On"), t.contains("Volume", 3) ? t.getInt("Volume") : 70)
            );
      }

      return hub;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Entry<Long, RadioEntry> e : this.radios.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.putLong("Pos", e.getKey());
         t.putString("Url", e.getValue().url());
         t.putString("Name", e.getValue().name());
         t.putBoolean("On", e.getValue().on());
         t.putInt("Volume", e.getValue().volume());
         list.add(t);
      }

      tag.put("Radios", list);
      return tag;
   }

   public RadioEntry find(BlockPos pos) {
      return this.radios.get(pos.asLong());
   }

   public RadioEntry getOrCreate(BlockPos pos) {
      return this.radios.computeIfAbsent(pos.asLong(), k -> new RadioEntry());
   }

   public void changed(ServerLevel level, BlockPos pos) {
      this.setDirty();
      RadioEntry e = this.radios.get(pos.asLong());
      if (e != null) {
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), RadioStatePacket.single(pos.asLong(), e));
      }
   }

   public void remove(ServerLevel level, BlockPos pos) {
      if (this.radios.remove(pos.asLong()) != null) {
         this.setDirty();
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), RadioStatePacket.removal(pos.asLong()));
      }
   }

   public void sendAll(ServerPlayer player) {
      ModMessages.sendToPlayer(player, RadioStatePacket.full(this.radios));
   }
}
