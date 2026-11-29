package com.example.beautifuldecor.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;

public class BdChatScreen extends ChatScreen {
   public BdChatScreen(String initial) {
      super(initial);
   }

   protected void init() {
      super.init();
      int x = 4;
      int y = 4;
      int w = 56;
      x = this.button(x, y, w, "bd.chat.spawn", b -> this.minecraft.player.connection.sendCommand("spawnpoint"));
      x = this.button(x, y, w, "bd.chat.tp", b -> this.openTp());
      x = this.button(x, y, w, "bd.chat.time", b -> this.openTime());
      x = this.button(x, y, w, "bd.chat.weather", b -> this.openWeather());
      x = this.button(x, y, w, "bd.chat.namecolor", b -> this.openColor());
   }

   private int button(int x, int y, int w, String key, OnPress action) {
      this.addRenderableWidget(Button.builder(Component.translatable(key), action).bounds(x, y, w, 18).build());
      return x + w + 2;
   }

   private void openTp() {
      this.minecraft.setScreen(new BdChatScreen("/tp "));
   }

   private void openTime() {
      List<BdPickerScreen.Option> opts = new ArrayList<>();
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.chat.time.dawn"), "time set 0"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.chat.time.noon"), "time set 6000"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.chat.time.sunset"), "time set 12000"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.chat.time.night"), "time set 18000"));
      this.minecraft.setScreen(new BdPickerScreen(Component.translatable("bd.chat.time"), opts, this));
   }

   private void openWeather() {
      List<BdPickerScreen.Option> opts = new ArrayList<>();
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.weather.clear"), "bdclima despejado"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.weather.rain"), "bdclima lluvia"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.weather.storm"), "bdclima tormenta"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.weather.cloudy"), "bdclima nublado"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.weather.hail1"), "bdclima granizo1"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.weather.hail2"), "bdclima granizo2"));
      opts.add(new BdPickerScreen.Option(Component.translatable("bd.weather.hail3"), "bdclima granizo3"));
      this.minecraft.setScreen(new BdPickerScreen(Component.translatable("bd.chat.weather"), opts, this));
   }

   private void openColor() {
      List<BdPickerScreen.Option> opts = new ArrayList<>();

      for (ChatFormatting c : ChatFormatting.values()) {
         if (c.isColor()) {
            opts.add(new BdPickerScreen.Option(Component.literal(c.getName()).withStyle(c), "bdnamecolor " + c.getName()));
         }
      }

      this.minecraft.setScreen(new BdPickerScreen(Component.translatable("bd.chat.namecolor"), opts, this));
   }
}
