package com.example.beautifuldecor.client;

import com.example.beautifuldecor.plan.PlanServer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PlanSaveScreen extends Screen {
   private static final int W = 240;
   private EditBox nameBox;
   private EditBox descBox;
   private String nameText = "";
   private String descText = "";

   public PlanSaveScreen() {
      super(Component.m_237115_("gui.beautifuldecor.plan.save_title"));
   }

   public boolean m_7043_() {
      return false;
   }

   protected void m_7856_() {
      super.m_7856_();
      if (this.nameBox != null) {
         this.nameText = this.nameBox.m_94155_();
         this.descText = this.descBox.m_94155_();
      }

      int left = (this.f_96543_ - 240) / 2;
      int top = Math.max(4, this.f_96544_ / 2 - 60);
      this.nameBox = new EditBox(this.f_96547_, left, top + 26, 240, 18, Component.m_237115_("gui.beautifuldecor.plan.name"));
      this.nameBox.m_94199_(40);
      this.nameBox.m_94144_(this.nameText);
      this.descBox = new EditBox(this.f_96547_, left, top + 62, 240, 18, Component.m_237115_("gui.beautifuldecor.plan.description"));
      this.descBox.m_94199_(120);
      this.descBox.m_94144_(this.descText);
      this.m_142416_(this.nameBox);
      this.m_142416_(this.descBox);
      this.m_264313_(this.nameBox);
      this.m_142416_(DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.save_do"), b -> {
         if (!this.nameBox.m_94155_().isBlank()) {
            PlanClient.sendText(PlanServer.Action.SAVE, this.nameBox.m_94155_(), this.descBox.m_94155_());
            this.f_96541_.m_91152_(new PlanScreen());
         }
      }).bounds(left, top + 92, 118, 20).build());
      this.m_142416_(
         DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.cancel"), b -> this.f_96541_.m_91152_(new PlanScreen()))
            .bounds(left + 120 + 2, top + 92, 118, 20)
            .build()
      );
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int left = (this.f_96543_ - 240) / 2;
      int top = Math.max(4, this.f_96544_ / 2 - 60);
      DarkUi.backdrop(gui, this.f_96543_, this.f_96544_, left - 10, top - 8, 260, 130);
      gui.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, top, -13058568);
      gui.m_280614_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.plan.name"), left, top + 15, -7563867, true);
      gui.m_280614_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.plan.description"), left, top + 51, -7563867, true);
      super.m_88315_(gui, mouseX, mouseY, partial);
   }
}
