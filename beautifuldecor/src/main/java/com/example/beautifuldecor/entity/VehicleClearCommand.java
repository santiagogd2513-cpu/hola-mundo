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
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("bdquitarvehiculos").requires(src -> src.hasPermission(2)))
               .executes(ctx -> clear((CommandSourceStack)ctx.getSource(), -1.0)))
            .then(
               Commands.argument("radio", DoubleArgumentType.doubleArg(1.0))
                  .executes(ctx -> clear((CommandSourceStack)ctx.getSource(), DoubleArgumentType.getDouble(ctx, "radio")))
            )
      );
   }

   private static int clear(CommandSourceStack src, double radius) {
      ServerLevel level = src.getLevel();
      List<Entity> targets = new ArrayList<>();
      if (radius > 0.0) {
         AABB box = AABB.ofSize(src.getPosition(), radius * 2.0, radius * 2.0, radius * 2.0);
         targets.addAll(level.getEntities((Entity)null, box, ex -> ex instanceof PaintableVehicle));
      } else {
         for (Entity e : level.getAllEntities()) {
            if (e instanceof PaintableVehicle) {
               targets.add(e);
            }
         }
      }

      for (Entity ex : targets) {
         ex.discard();
      }

      int n = targets.size();
      src.sendSuccess(() -> Component.translatable("commands.beautifuldecor.clear_vehicles", new Object[]{n}), true);
      return n;
   }
}
