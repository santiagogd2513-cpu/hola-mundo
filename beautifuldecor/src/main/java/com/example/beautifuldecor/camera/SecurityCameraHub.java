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
      return (SecurityCameraHub)level.getDataStorage().computeIfAbsent(SecurityCameraHub::load, SecurityCameraHub::new, "beautifuldecor_cameras");
   }

   public static SecurityCameraHub load(CompoundTag tag) {
      SecurityCameraHub hub = new SecurityCameraHub();
      hub.nextId = Math.max(1, tag.getInt("NextId"));
      ListTag list = tag.getList("Cameras", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag t = list.getCompound(i);
         int id = t.getInt("Id");
         hub.cameras.put(t.getLong("Pos"), new CameraInfo(id, t.getString("Name"), t.getString("Desc"), t.getBoolean("Rotate")));
         hub.nextId = Math.max(hub.nextId, id + 1);
      }

      return hub;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("NextId", this.nextId);
      ListTag list = new ListTag();

      for (Entry<Long, CameraInfo> e : this.cameras.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.putLong("Pos", e.getKey());
         t.putInt("Id", e.getValue().id());
         t.putString("Name", e.getValue().name());
         t.putString("Desc", e.getValue().description());
         t.putBoolean("Rotate", e.getValue().rotate());
         list.add(t);
      }

      tag.put("Cameras", list);
      return tag;
   }

   public CameraInfo find(BlockPos pos) {
      return this.cameras.get(pos.asLong());
   }

   public boolean contains(BlockPos pos) {
      return this.cameras.containsKey(pos.asLong());
   }

   public int count() {
      return this.cameras.size();
   }

   public CameraInfo register(BlockPos pos, String name, String description, boolean rotate) {
      CameraInfo existing = this.cameras.get(pos.asLong());
      if (existing != null) {
         return existing;
      } else {
         int id = this.nextId++;
         CameraInfo info = new CameraInfo(id, name, description, rotate);
         this.cameras.put(pos.asLong(), info);
         this.setDirty();
         return info;
      }
   }

   public void changed(ServerLevel level, BlockPos pos) {
      this.setDirty();
      CameraInfo info = this.cameras.get(pos.asLong());
      if (info != null) {
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), CameraListPacket.single(pos.asLong(), info));
      }
   }

   public void remove(ServerLevel level, BlockPos pos) {
      if (this.cameras.remove(pos.asLong()) != null) {
         this.setDirty();
         ModMessages.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), CameraListPacket.removal(pos.asLong()));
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
