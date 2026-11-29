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
      return (RadioHub)level.m_8895_().m_164861_(RadioHub::load, RadioHub::new, "beautifuldecor_radios");
   }

   public static RadioHub load(CompoundTag tag) {
      RadioHub hub = new RadioHub();
      ListTag list = tag.m_128437_("Radios", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag t = list.m_128728_(i);
         hub.radios
            .put(
               t.m_128454_("Pos"),
               new RadioEntry(t.m_128461_("Url"), t.m_128461_("Name"), t.m_128471_("On"), t.m_128425_("Volume", 3) ? t.m_128451_("Volume") : 70)
            );
      }

      return hub;
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Entry<Long, RadioEntry> e : this.radios.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.m_128356_("Pos", e.getKey());
         t.m_128359_("Url", e.getValue().url());
         t.m_128359_("Name", e.getValue().name());
         t.m_128379_("On", e.getValue().on());
         t.m_128405_("Volume", e.getValue().volume());
         list.add(t);
      }

      tag.m_128365_("Radios", list);
      return tag;
   }

   public RadioEntry find(BlockPos pos) {
      return this.radios.get(pos.m_121878_());
   }

   public RadioEntry getOrCreate(BlockPos pos) {
      return this.radios.computeIfAbsent(pos.m_121878_(), k -> new RadioEntry());
   }

   public void changed(ServerLevel level, BlockPos pos) {
      this.m_77762_();
      RadioEntry e = this.radios.get(pos.m_121878_());
      if (e != null) {
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::m_46472_), RadioStatePacket.single(pos.m_121878_(), e));
      }
   }

   public void remove(ServerLevel level, BlockPos pos) {
      if (this.radios.remove(pos.m_121878_()) != null) {
         this.m_77762_();
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::m_46472_), RadioStatePacket.removal(pos.m_121878_()));
      }
   }

   public void sendAll(ServerPlayer player) {
      ModMessages.sendToPlayer(player, RadioStatePacket.full(this.radios));
   }
}
