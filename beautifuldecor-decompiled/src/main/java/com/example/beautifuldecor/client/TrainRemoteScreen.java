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
      super(Component.m_237115_("gui.beautifuldecor.train.title"));
      this.data = data;
   }

   protected void m_7856_() {
      int left = (this.f_96543_ - 220) / 2;
      int top = Math.max(8, this.f_96544_ / 2 - 95);
      String keep = this.nameBox != null ? this.nameBox.m_94155_() : this.data.name;
      this.nameBox = new EditBox(this.f_96547_, left, top + 28, 220, 20, Component.m_237119_());
      this.nameBox.m_94199_(24);
      this.nameBox.m_94144_(keep);
      this.m_142416_(this.nameBox);
      boolean noRoute = this.data.stops.isEmpty();
      Component autoLabel = Component.m_237115_(this.data.auto ? "gui.beautifuldecor.train.auto_on" : "gui.beautifuldecor.train.auto_off");
      Button auto = Button.m_253074_(autoLabel, b -> this.send(this.data.auto ? 2 : 1)).m_252987_(left, top + 54, 220, 20).m_253136_();
      auto.f_93623_ = !noRoute || this.data.auto;
      this.m_142416_(auto);
      Component clearLabel = Component.m_237115_(this.confirmClear ? "gui.beautifuldecor.train.clear_confirm" : "gui.beautifuldecor.train.clear");
      Button clear = Button.m_253074_(clearLabel, b -> {
         if (this.confirmClear) {
            this.send(3);
         } else {
            this.confirmClear = true;
            this.m_232761_();
         }
      }).m_252987_(left, top + 78, 220, 20).m_253136_();
      clear.f_93623_ = !noRoute;
      this.m_142416_(clear);
      this.m_142416_(Button.m_253074_(Component.m_237115_("gui.beautifuldecor.train.ok"), b -> this.send(0)).m_252987_(left, top + 162, 108, 20).m_253136_());
      this.m_142416_(
         Button.m_253074_(Component.m_237115_("gui.beautifuldecor.train.cancel"), b -> this.m_7379_())
            .m_252987_(left + 110 + 2, top + 162, 108, 20)
            .m_253136_()
      );
   }

   private void send(int action) {
      ModMessages.CHANNEL.sendToServer(new TrainMenuSavePacket(this.data.entityId, this.nameBox.m_94155_(), action));
      this.m_7379_();
   }

   public void m_88315_(GuiGraphics g, int mouseX, int mouseY, float partial) {
      this.m_280273_(g);
      int left = (this.f_96543_ - 220) / 2;
      int top = Math.max(8, this.f_96544_ / 2 - 95);
      g.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, top + 4, 16777215);
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.train.name"), left, top + 17, 10526880);
      g.m_280430_(this.f_96547_, Component.m_237110_("gui.beautifuldecor.train.route", new Object[]{this.data.stops.size()}), left, top + 104, 10526880);
      int y = top + 116;
      int shown = Math.min(4, this.data.stops.size());

      for (int i = 0; i < shown; i++) {
         boolean depot = i == this.data.stops.size() - 1;
         String line = i + 1 + ". " + this.data.stops.get(i) + (depot ? "  (" + Component.m_237115_("gui.beautifuldecor.train.depot").getString() + ")" : "");
         g.m_280488_(this.f_96547_, line, left + 4, y, depot ? 16765024 : 16777215);
         y += 10;
      }

      if (this.data.stops.size() > shown) {
         g.m_280488_(this.f_96547_, "…", left + 4, y, 10526880);
      }

      super.m_88315_(g, mouseX, mouseY, partial);
   }
}
