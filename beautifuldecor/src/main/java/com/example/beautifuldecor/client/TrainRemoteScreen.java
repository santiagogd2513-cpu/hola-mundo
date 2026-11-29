package com.example.beautifuldecor.client;

import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.TrainMenuOpenPacket;
import com.example.beautifuldecor.network.TrainMenuSavePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TrainRemoteScreen extends Screen {
   private static final int W = 220;
   private final TrainMenuOpenPacket data;
   private EditBox nameBox;
   private boolean confirmClear;

   public TrainRemoteScreen(TrainMenuOpenPacket data) {
      super(Component.translatable("gui.beautifuldecor.train.title"));
      this.data = data;
   }

   protected void init() {
      int left = (this.width - 220) / 2;
      int top = Math.max(8, this.height / 2 - 95);
      String keep = this.nameBox != null ? this.nameBox.getValue() : this.data.name;
      this.nameBox = new EditBox(this.font, left, top + 28, 220, 20, Component.empty());
      this.nameBox.setMaxLength(24);
      this.nameBox.setValue(keep);
      this.addRenderableWidget(this.nameBox);
      boolean noRoute = this.data.stops.isEmpty();
      Component autoLabel = Component.translatable(this.data.auto ? "gui.beautifuldecor.train.auto_on" : "gui.beautifuldecor.train.auto_off");
      Button auto = Button.builder(autoLabel, b -> this.send(this.data.auto ? 2 : 1)).bounds(left, top + 54, 220, 20).build();
      auto.active = !noRoute || this.data.auto;
      this.addRenderableWidget(auto);
      Component clearLabel = Component.translatable(this.confirmClear ? "gui.beautifuldecor.train.clear_confirm" : "gui.beautifuldecor.train.clear");
      Button clear = Button.builder(clearLabel, b -> {
         if (this.confirmClear) {
            this.send(3);
         } else {
            this.confirmClear = true;
            this.rebuildWidgets();
         }
      }).bounds(left, top + 78, 220, 20).build();
      clear.active = !noRoute;
      this.addRenderableWidget(clear);
      this.addRenderableWidget(Button.builder(Component.translatable("gui.beautifuldecor.train.ok"), b -> this.send(0)).bounds(left, top + 162, 108, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.beautifuldecor.train.cancel"), b -> this.onClose())
            .bounds(left + 110 + 2, top + 162, 108, 20)
            .build()
      );
   }

   private void send(int action) {
      ModMessages.CHANNEL.sendToServer(new TrainMenuSavePacket(this.data.entityId, this.nameBox.getValue(), action));
      this.onClose();
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      this.renderBackground(g);
      int left = (this.width - 220) / 2;
      int top = Math.max(8, this.height / 2 - 95);
      g.drawCenteredString(this.font, this.title, this.width / 2, top + 4, 16777215);
      g.drawString(this.font, Component.translatable("gui.beautifuldecor.train.name"), left, top + 17, 10526880);
      g.drawString(this.font, Component.translatable("gui.beautifuldecor.train.route", new Object[]{this.data.stops.size()}), left, top + 104, 10526880);
      int y = top + 116;
      int shown = Math.min(4, this.data.stops.size());

      for (int i = 0; i < shown; i++) {
         boolean depot = i == this.data.stops.size() - 1;
         String line = i + 1 + ". " + this.data.stops.get(i) + (depot ? "  (" + Component.translatable("gui.beautifuldecor.train.depot").getString() + ")" : "");
         g.drawString(this.font, line, left + 4, y, depot ? 16765024 : 16777215);
         y += 10;
      }

      if (this.data.stops.size() > shown) {
         g.drawString(this.font, "…", left + 4, y, 10526880);
      }

      super.render(g, mouseX, mouseY, partial);
   }
}
