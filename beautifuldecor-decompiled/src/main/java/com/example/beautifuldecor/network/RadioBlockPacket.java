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
      BlockPos pos = buf.m_130135_();
      int action = buf.readByte();
      return action == 0
         ? new RadioBlockPacket(pos, action, buf.m_130136_(400), buf.m_130136_(32), 0)
         : new RadioBlockPacket(pos, action, "", "", buf.m_130242_());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);
      buf.writeByte(this.action);
      if (this.action == 0) {
         buf.m_130072_(this.url, 400);
         buf.m_130072_(this.name, 32);
      } else {
         buf.m_130130_(this.value);
      }
   }

   public static void handle(RadioBlockPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            ServerLevel level = player.m_284548_();
            BlockPos pos = packet.pos;
            if (level.m_46749_(pos) && !(player.m_20238_(Vec3.m_82512_(pos)) > 100.0)) {
               BlockState state = level.m_8055_(pos);
               if (state.m_60734_() instanceof RadioTableBlock) {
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
                  if ((Boolean)state.m_61143_(RadioTableBlock.ON) != entry.playing()) {
                     level.m_7731_(pos, (BlockState)state.m_61124_(RadioTableBlock.ON, entry.playing()), 3);
                  }
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
