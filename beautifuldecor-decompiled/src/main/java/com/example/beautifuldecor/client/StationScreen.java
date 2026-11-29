package com.example.beautifuldecor.client;

import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.StationOpenPacket;
import com.example.beautifuldecor.network.StationSavePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class StationScreen extends Screen {
   private static final int W = 220;
   private final StationOpenPacket data;
   private EditBox nameBox;
   private EditBox dwell;
   private EditBox depart;
   private EditBox travel;
   private EditBox open;
   private EditBox close;

   public StationScreen(StationOpenPacket data) {
      super(Component.m_237115_("gui.beautifuldecor.station.title"));
      this.data = data;
   }

   private EditBox number(int x, int y, int w, String value, int maxLen) {
      EditBox box = new EditBox(this.f_96547_, x, y, w, 20, Component.m_237119_());
      box.m_94199_(maxLen);
      box.m_94153_(s -> s.matches("\\d*"));
      box.m_94144_(value);
      this.m_142416_(box);
      return box;
   }

   protected void m_7856_() {
      int left = (this.f_96543_ - 220) / 2;
      int top = Math.max(8, this.f_96544_ / 2 - 115);
      String keep = this.nameBox != null ? this.nameBox.m_94155_() : this.data.name;
      this.nameBox = new EditBox(this.f_96547_, left, top + 34, 220, 20, Component.m_237119_());
      this.nameBox.m_94199_(24);
      this.nameBox.m_94144_(keep);
      this.m_142416_(this.nameBox);
      this.dwell = this.number(left, top + 70, 100, String.valueOf(this.data.dwell), 3);
      this.depart = this.number(left, top + 106, 100, String.valueOf(this.data.depart), 3);
      this.travel = this.number(left + 120, top + 106, 100, String.valueOf(this.data.travel), 3);
      this.open = this.number(left, top + 154, 100, String.valueOf(this.data.open), 2);
      this.close = this.number(left + 120, top + 154, 100, String.valueOf(this.data.close), 2);
      this.m_142416_(Button.m_253074_(Component.m_237115_("gui.beautifuldecor.train.ok"), b -> this.save()).m_252987_(left, top + 190, 108, 20).m_253136_());
      this.m_142416_(
         Button.m_253074_(Component.m_237115_("gui.beautifuldecor.train.cancel"), b -> this.m_7379_())
            .m_252987_(left + 110 + 2, top + 190, 108, 20)
            .m_253136_()
      );
   }

   private static int num(EditBox box, int fallback) {
      try {
         return Integer.parseInt(box.m_94155_());
      } catch (NumberFormatException var3) {
         return fallback;
      }
   }

   private void save() {
      ModMessages.CHANNEL
         .sendToServer(
            new StationSavePacket(
               this.data.pos, this.nameBox.m_94155_(), num(this.dwell, 20), num(this.depart, 40), num(this.travel, 80), num(this.open, 0), num(this.close, 24)
            )
         );
      this.m_7379_();
   }

   public void m_88315_(GuiGraphics g, int mouseX, int mouseY, float partial) {
      this.m_280273_(g);
      int left = (this.f_96543_ - 220) / 2;
      int top = Math.max(8, this.f_96544_ / 2 - 115);
      g.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, top + 4, 16777215);
      if (this.data.index >= 0) {
         boolean depot = this.data.index == this.data.total - 1;
         Component where = depot
            ? Component.m_237110_("gui.beautifuldecor.station.depot", new Object[]{this.data.index + 1})
            : Component.m_237110_("gui.beautifuldecor.station.stop", new Object[]{this.data.index + 1, this.data.total});
         g.m_280653_(this.f_96547_, where, this.f_96543_ / 2, top + 16, depot ? 16765024 : 8446080);
      }

      int grey = 10526880;
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.station.name"), left, top + 24, grey);
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.station.dwell"), left, top + 60, grey);
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.station.depart"), left, top + 96, grey);
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.station.travel"), left + 120, top + 96, grey);
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.station.schedule"), left, top + 130, grey);
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.station.open"), left, top + 143, grey);
      g.m_280430_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.station.close"), left + 120, top + 143, grey);
      super.m_88315_(g, mouseX, mouseY, partial);
   }
}
