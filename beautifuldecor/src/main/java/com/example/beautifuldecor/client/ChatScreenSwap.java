package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "beautifuldecor",
   value = {Dist.CLIENT}
)
public final class ChatScreenSwap {
   private ChatScreenSwap() {
   }

   @SubscribeEvent
   public static void onOpening(Opening event) {
      if (ModClientConfig.customChat() && event.getNewScreen() instanceof ChatScreen && !(event.getNewScreen() instanceof BdChatScreen)) {
         event.setNewScreen(new BdChatScreen(""));
      }
   }
}
