package com.example.beautifuldecor.camera;

import com.example.beautifuldecor.network.CameraListPacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.PacketDistributor;

public class SecurityCameraHub extends SavedData {
   private static final String NAME = "beautifuldecor_cameras";
   public static final int BATCH = 400;
   private final Map<Long, CameraInfo> cameras = new LinkedHashMap<>();
   private int nextId = 1;

   public static SecurityCameraHub get(ServerLevel level) {
      return (SecurityCameraHub)level.m_8895_().m_164861_(SecurityCameraHub::load, SecurityCameraHub::new, "beautifuldecor_cameras");
   }

   public static SecurityCameraHub load(CompoundTag tag) {
      SecurityCameraHub hub = new SecurityCameraHub();
      hub.nextId = Math.max(1, tag.m_128451_("NextId"));
      ListTag list = tag.m_128437_("Cameras", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag t = list.m_128728_(i);
         int id = t.m_128451_("Id");
         hub.cameras.put(t.m_128454_("Pos"), new CameraInfo(id, t.m_128461_("Name"), t.m_128461_("Desc"), t.m_128471_("Rotate")));
         hub.nextId = Math.max(hub.nextId, id + 1);
      }

      return hub;
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      tag.m_128405_("NextId", this.nextId);
      ListTag list = new ListTag();

      for (Entry<Long, CameraInfo> e : this.cameras.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.m_128356_("Pos", e.getKey());
         t.m_128405_("Id", e.getValue().id());
         t.m_128359_("Name", e.getValue().name());
         t.m_128359_("Desc", e.getValue().description());
         t.m_128379_("Rotate", e.getValue().rotate());
         list.add(t);
      }

      tag.m_128365_("Cameras", list);
      return tag;
   }

   public CameraInfo find(BlockPos pos) {
      return this.cameras.get(pos.m_121878_());
   }

   public boolean contains(BlockPos pos) {
      return this.cameras.containsKey(pos.m_121878_());
   }

   public int count() {
      return this.cameras.size();
   }

   public CameraInfo register(BlockPos pos, String name, String description, boolean rotate) {
      CameraInfo existing = this.cameras.get(pos.m_121878_());
      if (existing != null) {
         return existing;
      } else {
         int id = this.nextId++;
         CameraInfo info = new CameraInfo(id, name, description, rotate);
         this.cameras.put(pos.m_121878_(), info);
         this.m_77762_();
         return info;
      }
   }

   public void changed(ServerLevel level, BlockPos pos) {
      this.m_77762_();
      CameraInfo info = this.cameras.get(pos.m_121878_());
      if (info != null) {
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::m_46472_), CameraListPacket.single(pos.m_121878_(), info));
      }
   }

   public void remove(ServerLevel level, BlockPos pos) {
      if (this.cameras.remove(pos.m_121878_()) != null) {
         this.m_77762_();
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::m_46472_), CameraListPacket.removal(pos.m_121878_()));
      }
   }

   public void sendAll(ServerPlayer player) {
      List<Entry<Long, CameraInfo>> all = new ArrayList<>(this.cameras.entrySet());
      if (all.isEmpty()) {
         ModMessages.sendToPlayer(player, CameraListPacket.full(new ArrayList<>(), true));
      } else {
         for (int from = 0; from < all.size(); from += 400) {
            ModMessages.sendToPlayer(player, CameraListPacket.full(all.subList(from, Math.min(all.size(), from + 400)), from == 0));
         }
      }
   }
}
