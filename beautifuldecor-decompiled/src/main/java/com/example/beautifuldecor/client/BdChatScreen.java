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

   protected void m_7856_() {
      super.m_7856_();
      int x = 4;
      int y = 4;
      int w = 56;
      x = this.button(x, y, w, "bd.chat.spawn", b -> this.f_96541_.f_91074_.f_108617_.m_246623_("spawnpoint"));
      x = this.button(x, y, w, "bd.chat.tp", b -> this.openTp());
      x = this.button(x, y, w, "bd.chat.time", b -> this.openTime());
      x = this.button(x, y, w, "bd.chat.weather", b -> this.openWeather());
      x = this.button(x, y, w, "bd.chat.namecolor", b -> this.openColor());
   }

   private int button(int x, int y, int w, String key, OnPress action) {
      this.m_142416_(Button.m_253074_(Component.m_237115_(key), action).m_252987_(x, y, w, 18).m_253136_());
      return x + w + 2;
   }

   private void openTp() {
      this.f_96541_.m_91152_(new BdChatScreen("/tp "));
   }

   private void openTime() {
      List<BdPickerScreen.Option> opts = new ArrayList<>();
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.chat.time.dawn"), "time set 0"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.chat.time.noon"), "time set 6000"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.chat.time.sunset"), "time set 12000"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.chat.time.night"), "time set 18000"));
      this.f_96541_.m_91152_(new BdPickerScreen(Component.m_237115_("bd.chat.time"), opts, this));
   }

   private void openWeather() {
      List<BdPickerScreen.Option> opts = new ArrayList<>();
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.weather.clear"), "bdclima despejado"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.weather.rain"), "bdclima lluvia"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.weather.storm"), "bdclima tormenta"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.weather.cloudy"), "bdclima nublado"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.weather.hail1"), "bdclima granizo1"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.weather.hail2"), "bdclima granizo2"));
      opts.add(new BdPickerScreen.Option(Component.m_237115_("bd.weather.hail3"), "bdclima granizo3"));
      this.f_96541_.m_91152_(new BdPickerScreen(Component.m_237115_("bd.chat.weather"), opts, this));
   }

   private void openColor() {
      List<BdPickerScreen.Option> opts = new ArrayList<>();

      for (ChatFormatting c : ChatFormatting.values()) {
         if (c.m_126664_()) {
            opts.add(new BdPickerScreen.Option(Component.m_237113_(c.m_126666_()).m_130940_(c), "bdnamecolor " + c.m_126666_()));
         }
      }

      this.f_96541_.m_91152_(new BdPickerScreen(Component.m_237115_("bd.chat.namecolor"), opts, this));
   }
}
