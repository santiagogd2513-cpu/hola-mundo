package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.SkinnableVehicle;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.VehicleSkinPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public class VehicleSkinScreen extends Screen {
   private final Entity entity;
   private final SkinnableVehicle vehicle;
   private final Screen parent;

   public VehicleSkinScreen(Entity entity, SkinnableVehicle vehicle, Screen parent) {
      super(Component.m_237115_("gui.beautifuldecor.skins.title"));
      this.entity = entity;
      this.vehicle = vehicle;
      this.parent = parent;
   }

   protected void m_7856_() {
      int n = this.vehicle.skinCount();
      int y = this.f_96544_ / 2 - n * 12;

      for (int i = 0; i < n; i++) {
         int skin = i;
         Component name = Component.m_237115_(this.vehicle.skinKey(i));
         Button b = Button.m_253074_((Component)(i == this.vehicle.getSkin() ? Component.m_237113_("> ").m_7220_(name).m_130946_(" <") : name), btn -> {
            ModMessages.CHANNEL.sendToServer(new VehicleSkinPacket(this.entity.m_19879_(), skin));
            this.f_96541_.m_91152_(this.parent);
         }).m_252987_(this.f_96543_ / 2 - 100, y + i * 24, 200, 20).m_253136_();
         this.m_142416_(b);
      }

      this.m_142416_(
         Button.m_253074_(Component.m_237115_("gui.back"), btn -> this.m_7379_()).m_252987_(this.f_96543_ / 2 - 100, y + n * 24 + 8, 200, 20).m_253136_()
      );
   }

   public void m_7379_() {
      this.f_96541_.m_91152_(this.parent);
   }

   public void m_88315_(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.m_280273_(g);
      g.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, this.f_96544_ / 2 - this.vehicle.skinCount() * 12 - 24, 16777215);
      super.m_88315_(g, mouseX, mouseY, partialTick);
   }
}
