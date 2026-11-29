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
      super(Component.translatable("gui.beautifuldecor.plan.save_title"));
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      super.init();
      if (this.nameBox != null) {
         this.nameText = this.nameBox.getValue();
         this.descText = this.descBox.getValue();
      }

      int left = (this.width - 240) / 2;
      int top = Math.max(4, this.height / 2 - 60);
      this.nameBox = new EditBox(this.font, left, top + 26, 240, 18, Component.translatable("gui.beautifuldecor.plan.name"));
      this.nameBox.setMaxLength(40);
      this.nameBox.setValue(this.nameText);
      this.descBox = new EditBox(this.font, left, top + 62, 240, 18, Component.translatable("gui.beautifuldecor.plan.description"));
      this.descBox.setMaxLength(120);
      this.descBox.setValue(this.descText);
      this.addRenderableWidget(this.nameBox);
      this.addRenderableWidget(this.descBox);
      this.setInitialFocus(this.nameBox);
      this.addRenderableWidget(DarkButton.of(Component.translatable("gui.beautifuldecor.plan.save_do"), b -> {
         if (!this.nameBox.getValue().isBlank()) {
            PlanClient.sendText(PlanServer.Action.SAVE, this.nameBox.getValue(), this.descBox.getValue());
            this.minecraft.setScreen(new PlanScreen());
         }
      }).bounds(left, top + 92, 118, 20).build());
      this.addRenderableWidget(
         DarkButton.of(Component.translatable("gui.beautifuldecor.plan.cancel"), b -> this.minecraft.setScreen(new PlanScreen()))
            .bounds(left + 120 + 2, top + 92, 118, 20)
            .build()
      );
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int left = (this.width - 240) / 2;
      int top = Math.max(4, this.height / 2 - 60);
      DarkUi.backdrop(gui, this.width, this.height, left - 10, top - 8, 260, 130);
      gui.drawCenteredString(this.font, this.title, this.width / 2, top, -13058568);
      gui.drawString(this.font, Component.translatable("gui.beautifuldecor.plan.name"), left, top + 15, -7563867, true);
      gui.drawString(this.font, Component.translatable("gui.beautifuldecor.plan.description"), left, top + 51, -7563867, true);
      super.render(gui, mouseX, mouseY, partial);
   }
}
