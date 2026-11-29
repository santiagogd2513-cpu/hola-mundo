package com.example.beautifuldecor.weather;

import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.NameColorPacket;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team.CollisionRule;
import net.minecraft.world.scores.Team.Visibility;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "beautifuldecor"
)
public final class NameColorServer {
   private static final Map<UUID, Integer> COLORS = new HashMap<>();

   private NameColorServer() {
   }

   @SubscribeEvent
   public static void onRegister(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
      d.register(
         (LiteralArgumentBuilder)Commands.m_82127_("bdnamecolor")
            .then(
               Commands.m_82129_("color", StringArgumentType.word())
                  .suggests(
                     (ctx, b) -> SharedSuggestionProvider.m_82981_(
                        Arrays.stream(ChatFormatting.values()).filter(ChatFormatting::m_126664_).map(c -> c.m_126666_()), b
                     )
                  )
                  .executes(ctx -> set((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "color")))
            )
      );
   }

   private static int set(CommandSourceStack src, String name) throws CommandSyntaxException {
      ServerPlayer player = src.m_81375_();
      ChatFormatting color = ChatFormatting.m_126657_(name);
      if (color != null && color.m_126664_()) {
         apply(player, color);
         return 1;
      } else {
         src.m_81352_(Component.m_237115_("bd.namecolor.unknown"));
         return 0;
      }
   }

   private static void apply(ServerPlayer player, ChatFormatting color) {
      COLORS.put(player.m_20148_(), color.m_126665_() == null ? 16777215 : color.m_126665_());
      Scoreboard board = player.f_8924_.m_129896_();
      String teamName = "bdname_" + color.m_126666_();
      PlayerTeam team = board.m_83489_(teamName);
      if (team == null) {
         team = board.m_83492_(teamName);
         team.m_83351_(color);
         team.m_83346_(Visibility.ALWAYS);
         team.m_83344_(CollisionRule.NEVER);
      }

      PlayerTeam current = board.m_83500_(player.m_6302_());
      if (current != null && current != team) {
         board.m_6519_(player.m_6302_(), current);
      }

      if (current != team) {
         board.m_6546_(player.m_6302_(), team);
      }

      broadcast(player.f_8924_);
   }

   private static void broadcast(MinecraftServer server) {
      NameColorPacket packet = new NameColorPacket(new HashMap<>(COLORS));

      for (ServerPlayer p : server.m_6846_().m_11314_()) {
         ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), packet);
      }
   }

   @SubscribeEvent
   public static void onJoin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new NameColorPacket(new HashMap<>(COLORS)));
         WeatherCommands.syncTo(player);
      }
   }
}
