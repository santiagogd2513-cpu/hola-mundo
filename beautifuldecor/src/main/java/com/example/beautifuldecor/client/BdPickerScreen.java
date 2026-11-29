package com.example.beautifuldecor.client;

import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BdPickerScreen extends Screen {
   private final List<BdPickerScreen.Option> options;
   private final Screen parent;

   public BdPickerScreen(Component title, List<BdPickerScreen.Option> options, Screen parent) {
      super(title);
      this.options = options;
      this.parent = parent;
   }

   protected void init() {
      int y = this.height / 2 - this.options.size() * 12;
      int w = 160;

      for (BdPickerScreen.Option opt : this.options) {
         this.addRenderableWidget(Button.builder(opt.label(), b -> this.choose(opt)).bounds(this.width / 2 - w / 2, y, w, 20).build());
         y += 22;
      }

      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.cancel"), b -> this.minecraft.setScreen(this.parent))
            .bounds(this.width / 2 - w / 2, y + 6, w, 20)
            .build()
      );
   }

   private void choose(BdPickerScreen.Option opt) {
      if (this.minecraft != null && this.minecraft.player != null) {
         this.minecraft.player.connection.sendCommand(opt.command());
      }

      this.minecraft.setScreen(null);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public record Option(Component label, String command) {
   }
}
