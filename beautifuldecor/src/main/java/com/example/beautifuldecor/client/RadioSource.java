package com.example.beautifuldecor.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public interface RadioSource {
   Component label();

   boolean valid(LocalPlayer var1);

   boolean isOn();

   String url();

   String stationName();

   int volume();

   boolean shouldPlay();

   HsAudioPlayer player();

   void select(String var1, String var2);

   void power(boolean var1);

   void setVolume(int var1);
}
