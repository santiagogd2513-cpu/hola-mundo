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
      super(Component.m_237115_("config.beautifuldecor.title"));
      this.parent = parent;
   }

   protected void m_7856_() {
      this.toggle = Button.m_253074_(this.toggleText(), b -> {
         ModClientConfig.VEHICLE_KEYS.set(!ModClientConfig.vehicleKeys());
         ModClientConfig.SPEC.save();
         b.m_93666_(this.toggleText());
      }).m_252987_(this.f_96543_ / 2 - 100, 40, 200, 20).m_253136_();
      this.m_142416_(this.toggle);
      this.m_142416_(Button.m_253074_(this.tunnelText(), b -> {
         ModClientConfig.TUNNEL_DARK.set(!(Boolean)ModClientConfig.TUNNEL_DARK.get());
         ModClientConfig.SPEC.save();
         b.m_93666_(this.tunnelText());
      }).m_252987_(this.f_96543_ / 2 - 100, 64, 200, 20).m_253136_());
      this.m_142416_(Button.m_253074_(this.amountText(), b -> {
         double v = (Double)ModClientConfig.TUNNEL_AMOUNT.get();
         double next = v >= 0.95 ? 0.4 : Math.round((v + 0.2) * 10.0) / 10.0;
         ModClientConfig.TUNNEL_AMOUNT.set(Math.min(1.0, next));
         ModClientConfig.SPEC.save();
         b.m_93666_(this.amountText());
      }).m_252987_(this.f_96543_ / 2 - 100, 88, 200, 20).m_253136_());
      this.m_142416_(Button.m_253074_(this.chatText(), b -> {
         ModClientConfig.CUSTOM_CHAT.set(!ModClientConfig.customChat());
         ModClientConfig.SPEC.save();
         b.m_93666_(this.chatText());
      }).m_252987_(this.f_96543_ / 2 - 100, 112, 200, 20).m_253136_());
      this.m_142416_(
         Button.m_253074_(Component.m_237115_("gui.done"), b -> this.m_7379_()).m_252987_(this.f_96543_ / 2 - 100, this.f_96544_ - 30, 200, 20).m_253136_()
      );
   }

   private Component toggleText() {
      return Component.m_237110_(
         "config.beautifuldecor.vehicle_keys", new Object[]{Component.m_237115_(ModClientConfig.vehicleKeys() ? "options.on" : "options.off")}
      );
   }

   private Component tunnelText() {
      return Component.m_237110_(
         "config.beautifuldecor.tunnel_dark", new Object[]{Component.m_237115_(ModClientConfig.TUNNEL_DARK.get() ? "options.on" : "options.off")}
      );
   }

   private Component amountText() {
      return Component.m_237110_("config.beautifuldecor.tunnel_amount", new Object[]{Math.round((Double)ModClientConfig.TUNNEL_AMOUNT.get() * 100.0)});
   }

   private Component chatText() {
      return Component.m_237110_(
         "config.beautifuldecor.custom_chat", new Object[]{Component.m_237115_(ModClientConfig.customChat() ? "options.on" : "options.off")}
      );
   }

   public void m_7379_() {
      this.f_96541_.m_91152_(this.parent);
   }

   public void m_88315_(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.m_280273_(g);
      g.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, 15, 16777215);
      super.m_88315_(g, mouseX, mouseY, partialTick);
      int y = 148;
      g.m_280653_(this.f_96547_, Component.m_237115_("config.beautifuldecor.explain"), this.f_96543_ / 2, y, 16771488);
      y += 18;
      String[][] rows = new String[][]{
         {"config.beautifuldecor.fn_horn", VehicleKeys.HORN.m_90863_().getString()},
         {"config.beautifuldecor.fn_light", VehicleKeys.LIGHT.m_90863_().getString()},
         {"config.beautifuldecor.fn_radio", VehicleKeys.RADIO.m_90863_().getString()},
         {"config.beautifuldecor.fn_gear", AirlinerKeys.GEAR.m_90863_().getString()}
      };

      for (String[] r : rows) {
         g.m_280430_(this.f_96547_, Component.m_237115_(r[0]), this.f_96543_ / 2 - 90, y, 16777215);
         g.m_280488_(this.f_96547_, "[" + r[1] + "]", this.f_96543_ / 2 + 50, y, 10551200);
         y += 14;
      }

      g.m_280653_(this.f_96547_, Component.m_237115_("config.beautifuldecor.change_keys"), this.f_96543_ / 2, y + 8, 12105924);
   }
}
