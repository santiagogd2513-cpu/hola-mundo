package com.example.beautifuldecor.network;

import com.example.beautifuldecor.plan.PlanServer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class PlanActionPacket {
   public final PlanServer.Action action;
   public final BlockPos pos;
   public final boolean flag;
   public final int rot;
   public final boolean mirror;
   public final String text;
   public final String text2;

   public PlanActionPacket(PlanServer.Action action, BlockPos pos, boolean flag, int rot, boolean mirror, String text, String text2) {
      this.action = action;
      this.pos = pos;
      this.flag = flag;
      this.rot = rot;
      this.mirror = mirror;
      this.text = text;
      this.text2 = text2;
   }

   public PlanActionPacket(PlanServer.Action action) {
      this(action, BlockPos.ZERO, false, 0, false, "", "");
   }

   public static PlanActionPacket text(PlanServer.Action action, String text, String text2) {
      return new PlanActionPacket(action, BlockPos.ZERO, false, 0, false, text, text2);
   }

   public static PlanActionPacket decode(FriendlyByteBuf buf) {
      PlanServer.Action[] all = PlanServer.Action.values();
      int ordinal = Math.max(0, Math.min(all.length - 1, buf.readVarInt()));
      return new PlanActionPacket(all[ordinal], buf.readBlockPos(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean(), buf.readUtf(200), buf.readUtf(400));
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.action.ordinal());
      buf.writeBlockPos(this.pos);
      buf.writeBoolean(this.flag);
      buf.writeVarInt(this.rot);
      buf.writeBoolean(this.mirror);
      buf.writeUtf(this.text, 200);
      buf.writeUtf(this.text2, 400);
   }

   public static void handle(PlanActionPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer sender = context.getSender();
         if (sender != null) {
            PlanServer.handle(sender, packet);
         }
      });
      context.setPacketHandled(true);
   }
}
