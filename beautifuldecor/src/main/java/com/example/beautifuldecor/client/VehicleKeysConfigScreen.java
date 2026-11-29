package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class VehicleKeysConfigScreen extends Screen {
   private final Screen parent;
   private Button toggle;

   public VehicleKeysConfigScreen(Screen parent) {
      super(Component.translatable("config.beautifuldecor.title"));
      this.parent = parent;
   }

   protected void init() {
      this.toggle = Button.builder(this.toggleText(), b -> {
         ModClientConfig.VEHICLE_KEYS.set(!ModClientConfig.vehicleKeys());
         ModClientConfig.SPEC.save();
         b.setMessage(this.toggleText());
      }).bounds(this.width / 2 - 100, 40, 200, 20).build();
      this.addRenderableWidget(this.toggle);
      this.addRenderableWidget(Button.builder(this.tunnelText(), b -> {
         ModClientConfig.TUNNEL_DARK.set(!(Boolean)ModClientConfig.TUNNEL_DARK.get());
         ModClientConfig.SPEC.save();
         b.setMessage(this.tunnelText());
      }).bounds(this.width / 2 - 100, 64, 200, 20).build());
      this.addRenderableWidget(Button.builder(this.amountText(), b -> {
         double v = (Double)ModClientConfig.TUNNEL_AMOUNT.get();
         double next = v >= 0.95 ? 0.4 : Math.round((v + 0.2) * 10.0) / 10.0;
         ModClientConfig.TUNNEL_AMOUNT.set(Math.min(1.0, next));
         ModClientConfig.SPEC.save();
         b.setMessage(this.amountText());
      }).bounds(this.width / 2 - 100, 88, 200, 20).build());
      this.addRenderableWidget(Button.builder(this.chatText(), b -> {
         ModClientConfig.CUSTOM_CHAT.set(!ModClientConfig.customChat());
         ModClientConfig.SPEC.save();
         b.setMessage(this.chatText());
      }).bounds(this.width / 2 - 100, 112, 200, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.done"), b -> this.onClose()).bounds(this.width / 2 - 100, this.height - 30, 200, 20).build()
      );
   }

   private Component toggleText() {
      return Component.translatable(
         "config.beautifuldecor.vehicle_keys", new Object[]{Component.translatable(ModClientConfig.vehicleKeys() ? "options.on" : "options.off")}
      );
   }

   private Component tunnelText() {
      return Component.translatable(
         "config.beautifuldecor.tunnel_dark", new Object[]{Component.translatable(ModClientConfig.TUNNEL_DARK.get() ? "options.on" : "options.off")}
      );
   }

   private Component amountText() {
      return Component.translatable("config.beautifuldecor.tunnel_amount", new Object[]{Math.round((Double)ModClientConfig.TUNNEL_AMOUNT.get() * 100.0)});
   }

   private Component chatText() {
      return Component.translatable(
         "config.beautifuldecor.custom_chat", new Object[]{Component.translatable(ModClientConfig.customChat() ? "options.on" : "options.off")}
      );
   }

   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      g.drawCenteredString(this.font, this.title, this.width / 2, 15, 16777215);
      super.render(g, mouseX, mouseY, partialTick);
      int y = 148;
      g.drawCenteredString(this.font, Component.translatable("config.beautifuldecor.explain"), this.width / 2, y, 16771488);
      y += 18;
      String[][] rows = new String[][]{
         {"config.beautifuldecor.fn_horn", VehicleKeys.HORN.getTranslatedKeyMessage().getString()},
         {"config.beautifuldecor.fn_light", VehicleKeys.LIGHT.getTranslatedKeyMessage().getString()},
         {"config.beautifuldecor.fn_radio", VehicleKeys.RADIO.getTranslatedKeyMessage().getString()},
         {"config.beautifuldecor.fn_gear", AirlinerKeys.GEAR.getTranslatedKeyMessage().getString()}
      };

      for (String[] r : rows) {
         g.drawString(this.font, Component.translatable(r[0]), this.width / 2 - 90, y, 16777215);
         g.drawString(this.font, "[" + r[1] + "]", this.width / 2 + 50, y, 10551200);
         y += 14;
      }

      g.drawCenteredString(this.font, Component.translatable("config.beautifuldecor.change_keys"), this.width / 2, y + 8, 12105924);
   }
}
