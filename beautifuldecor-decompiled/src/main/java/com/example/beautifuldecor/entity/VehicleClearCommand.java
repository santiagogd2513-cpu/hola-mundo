package com.example.beautifuldecor.entity;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "beautifuldecor"
)
public final class VehicleClearCommand {
   private VehicleClearCommand() {
   }

   @SubscribeEvent
   public static void onRegister(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("bdquitarvehiculos").requires(src -> src.m_6761_(2)))
               .executes(ctx -> clear((CommandSourceStack)ctx.getSource(), -1.0)))
            .then(
               Commands.m_82129_("radio", DoubleArgumentType.doubleArg(1.0))
                  .executes(ctx -> clear((CommandSourceStack)ctx.getSource(), DoubleArgumentType.getDouble(ctx, "radio")))
            )
      );
   }

   private static int clear(CommandSourceStack src, double radius) {
      ServerLevel level = src.m_81372_();
      List<Entity> targets = new ArrayList<>();
      if (radius > 0.0) {
         AABB box = AABB.m_165882_(src.m_81371_(), radius * 2.0, radius * 2.0, radius * 2.0);
         targets.addAll(level.m_6249_((Entity)null, box, ex -> ex instanceof PaintableVehicle));
      } else {
         for (Entity e : level.m_8583_()) {
            if (e instanceof PaintableVehicle) {
               targets.add(e);
            }
         }
      }

      for (Entity ex : targets) {
         ex.m_146870_();
      }

      int n = targets.size();
      src.m_288197_(() -> Component.m_237110_("commands.beautifuldecor.clear_vehicles", new Object[]{n}), true);
      return n;
   }
}
