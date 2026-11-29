package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.RadioTableBlock;
import com.example.beautifuldecor.radio.RadioEntry;
import com.example.beautifuldecor.radio.RadioHub;
import com.example.beautifuldecor.radio.RadioStations;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

public class RadioBlockPacket {
   public static final int SELECT = 0;
   public static final int POWER = 1;
   public static final int VOLUME = 2;
   public static final double REACH = 10.0;
   private final BlockPos pos;
   private final int action;
   private final String url;
   private final String name;
   private final int value;

   private RadioBlockPacket(BlockPos pos, int action, String url, String name, int value) {
      this.pos = pos;
      this.action = action;
      this.url = url == null ? "" : url;
      this.name = name == null ? "" : name;
      this.value = value;
   }

   public static RadioBlockPacket select(BlockPos pos, String url, String name) {
      String u = url == null ? "" : url;
      String n = name == null ? "" : name;
      return new RadioBlockPacket(pos, 0, u.length() > 400 ? "" : u, n.length() > 32 ? n.substring(0, 32) : n, 0);
   }

   public static RadioBlockPacket power(BlockPos pos, boolean on) {
      return new RadioBlockPacket(pos, 1, "", "", on ? 1 : 0);
   }

   public static RadioBlockPacket volume(BlockPos pos, int volume) {
      return new RadioBlockPacket(pos, 2, "", "", RadioStations.clampVolume(volume));
   }

   public static RadioBlockPacket decode(FriendlyByteBuf buf) {
      BlockPos pos = buf.readBlockPos();
      int action = buf.readByte();
      return action == 0
         ? new RadioBlockPacket(pos, action, buf.readUtf(400), buf.readUtf(32), 0)
         : new RadioBlockPacket(pos, action, "", "", buf.readVarInt());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeByte(this.action);
      if (this.action == 0) {
         buf.writeUtf(this.url, 400);
         buf.writeUtf(this.name, 32);
      } else {
         buf.writeVarInt(this.value);
      }
   }

   public static void handle(RadioBlockPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            ServerLevel level = player.serverLevel();
            BlockPos pos = packet.pos;
            if (level.isLoaded(pos) && !(player.distanceToSqr(Vec3.atCenterOf(pos)) > 100.0)) {
               BlockState state = level.getBlockState(pos);
               if (state.getBlock() instanceof RadioTableBlock) {
                  RadioHub hub = RadioHub.get(level);
                  RadioEntry entry = hub.getOrCreate(pos);
                  switch (packet.action) {
                     case 0:
                        String url = RadioStations.cleanUrl(packet.url);
                        if (url == null) {
                           return;
                        }

                        entry.select(url, RadioStations.cleanName(packet.name));
                        break;
                     case 1:
                        entry.setOn(packet.value != 0);
                        break;
                     case 2:
                        entry.setVolume(packet.value);
                        break;
                     default:
                        return;
                  }

                  hub.changed(level, pos);
                  if ((Boolean)state.getValue(RadioTableBlock.ON) != entry.playing()) {
                     level.setBlock(pos, (BlockState)state.setValue(RadioTableBlock.ON, entry.playing()), 3);
                  }
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
