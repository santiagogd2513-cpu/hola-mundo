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
         (LiteralArgumentBuilder)Commands.literal("bdnamecolor")
            .then(
               Commands.argument("color", StringArgumentType.word())
                  .suggests(
                     (ctx, b) -> SharedSuggestionProvider.suggest(
                        Arrays.stream(ChatFormatting.values()).filter(ChatFormatting::isColor).map(c -> c.getName()), b
                     )
                  )
                  .executes(ctx -> set((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "color")))
            )
      );
   }

   private static int set(CommandSourceStack src, String name) throws CommandSyntaxException {
      ServerPlayer player = src.getPlayerOrException();
      ChatFormatting color = ChatFormatting.getByName(name);
      if (color != null && color.isColor()) {
         apply(player, color);
         return 1;
      } else {
         src.sendFailure(Component.translatable("bd.namecolor.unknown"));
         return 0;
      }
   }

   private static void apply(ServerPlayer player, ChatFormatting color) {
      COLORS.put(player.getUUID(), color.getColor() == null ? 16777215 : color.getColor());
      Scoreboard board = player.server.getScoreboard();
      String teamName = "bdname_" + color.getName();
      PlayerTeam team = board.getPlayerTeam(teamName);
      if (team == null) {
         team = board.addPlayerTeam(teamName);
         team.setColor(color);
         team.setNameTagVisibility(Visibility.ALWAYS);
         team.setCollisionRule(CollisionRule.NEVER);
      }

      PlayerTeam current = board.getPlayersTeam(player.getScoreboardName());
      if (current != null && current != team) {
         board.removePlayerFromTeam(player.getScoreboardName(), current);
      }

      if (current != team) {
         board.addPlayerToTeam(player.getScoreboardName(), team);
      }

      broadcast(player.server);
   }

   private static void broadcast(MinecraftServer server) {
      NameColorPacket packet = new NameColorPacket(new HashMap<>(COLORS));

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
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
