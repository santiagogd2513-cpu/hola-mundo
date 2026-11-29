package com.example.beautifuldecor.client;

import com.example.beautifuldecor.plan.PlanClipboard;
import com.example.beautifuldecor.plan.PlanServer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PlanScreen extends Screen {
   private static final int GAP = 4;
   private Button airButton;
   private Button stepButton;
   private Button copyButton;
   private Button pasteButton;

   public PlanScreen() {
      super(Component.m_237115_("gui.beautifuldecor.plan.title"));
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_280273_(GuiGraphics gui) {
      if (!PlanClient.preview) {
         int bw = 104;
         int left = (this.f_96543_ - (bw * 2 + 4)) / 2;
         int y0 = Math.max(4, (this.f_96544_ - 198) / 2);
         DarkUi.backdrop(gui, this.f_96543_, this.f_96544_, left - 12, y0 - 8, bw * 2 + 4 + 24, 214);
      }
   }

   private static Component tr(String key, Object... args) {
      return Component.m_237110_(key, args);
   }

   private Button add(String label, int x, int y, int w, int h, OnPress press) {
      return (Button)this.m_142416_(DarkButton.of(Component.m_237115_(label), press).bounds(x, y, w, h).build());
   }

   private void act(PlanServer.Action action) {
      PlanClient.send(action);
   }

   protected void m_7856_() {
      super.m_7856_();
      if (PlanClient.preview) {
         this.initPreview();
      } else {
         this.initMenu();
      }
   }

   private void initMenu() {
      int bw = 104;
      int bh = 18;
      int left = (this.f_96543_ - (bw * 2 + 4)) / 2;
      int top = Math.max(4, (this.f_96544_ - (7 * (bh + 4) + 44)) / 2) + 44;
      int c2 = left + bw + 4;
      int r = bh + 4;
      this.add("gui.beautifuldecor.plan.corner_a", left, top, bw, bh, b -> this.act(PlanServer.Action.SET_A_HERE));
      this.add("gui.beautifuldecor.plan.corner_b", c2, top, bw, bh, b -> this.act(PlanServer.Action.SET_B_HERE));
      this.copyButton = this.add("gui.beautifuldecor.plan.copy", left, top + r, bw, bh, b -> this.act(PlanServer.Action.COPY));
      this.pasteButton = this.add("gui.beautifuldecor.plan.paste", c2, top + r, bw, bh, b -> {
         PlanClient.startPreview();
         this.m_7379_();
      });
      this.pasteButton.f_93623_ = PlanClient.clip != null;
      this.add("gui.beautifuldecor.plan.undo", left, top + 2 * r, bw, bh, b -> this.act(PlanServer.Action.UNDO));
      this.add("gui.beautifuldecor.plan.clear", c2, top + 2 * r, bw, bh, b -> this.act(PlanServer.Action.CLEAR));
      this.airButton = this.add(airKey(), left, top + 3 * r, bw, bh, b -> {
         PlanClient.toggleAir();
         b.m_93666_(tr(airKey()));
      });
      this.add("gui.beautifuldecor.plan.close", c2, top + 3 * r, bw, bh, b -> this.m_7379_());
      Button save = this.add("gui.beautifuldecor.plan.save", left, top + 4 * r, bw, bh, b -> this.f_96541_.m_91152_(new PlanSaveScreen()));
      this.add("gui.beautifuldecor.plan.load", c2, top + 4 * r, bw, bh, b -> this.f_96541_.m_91152_(new PlanLoadScreen()));
      this.add("gui.beautifuldecor.plan.fill", left, top + 5 * r, bw, bh, b -> this.f_96541_.m_91152_(new PlanFillScreen(false)));
      this.add("gui.beautifuldecor.plan.replace", c2, top + 5 * r, bw, bh, b -> this.f_96541_.m_91152_(new PlanFillScreen(true)));
      this.add(
         "gui.beautifuldecor.plan.recent_list",
         left,
         top + 6 * r,
         bw * 2 + 4,
         bh,
         b -> this.f_96541_.m_91152_(new PlanRecentScreen(this, blk -> this.f_96541_.m_91152_(new PlanFillScreen(false, blk))))
      );
   }

   private static String airKey() {
      return PlanClient.ignoreAir ? "gui.beautifuldecor.plan.air_off" : "gui.beautifuldecor.plan.air_on";
   }

   private void initPreview() {
      int bw = 70;
      int bh = 18;
      int step = bh + 2;
      int c1 = this.f_96543_ - 6 - (bw * 2 + 4);
      int c2 = c1 + bw + 4;
      int y = this.f_96544_ - 6 - bh;
      this.add("gui.beautifuldecor.plan.confirm", c1, y, bw, bh, b -> {
         PlanClient.confirm();
         this.m_7379_();
      });
      this.add("gui.beautifuldecor.plan.cancel", c2, y, bw, bh, b -> {
         PlanClient.cancelPreview();
         this.m_7379_();
      });
      y -= step;
      this.airButton = this.add(airKey(), c1, y, bw, bh, b -> {
         PlanClient.toggleAir();
         b.m_93666_(tr(airKey()));
      });
      this.add("gui.beautifuldecor.plan.here", c2, y, bw, bh, b -> PlanClient.moveHere());
      y -= step;
      this.add("gui.beautifuldecor.plan.x_minus", c1, y, bw, bh, b -> PlanClient.nudge(-1, 0, 0));
      this.add("gui.beautifuldecor.plan.x_plus", c2, y, bw, bh, b -> PlanClient.nudge(1, 0, 0));
      y -= step;
      this.add("gui.beautifuldecor.plan.y_minus", c1, y, bw, bh, b -> PlanClient.nudge(0, -1, 0));
      this.add("gui.beautifuldecor.plan.y_plus", c2, y, bw, bh, b -> PlanClient.nudge(0, 1, 0));
      y -= step;
      this.add("gui.beautifuldecor.plan.z_minus", c1, y, bw, bh, b -> PlanClient.nudge(0, 0, -1));
      this.add("gui.beautifuldecor.plan.z_plus", c2, y, bw, bh, b -> PlanClient.nudge(0, 0, 1));
      y -= step;
      this.add("gui.beautifuldecor.plan.rotate", c1, y, bw, bh, b -> PlanClient.rotate());
      this.add("gui.beautifuldecor.plan.flip", c2, y, bw, bh, b -> PlanClient.flip());
      y -= step;
      this.stepButton = (Button)this.m_142416_(DarkButton.of(tr("gui.beautifuldecor.plan.step", PlanClient.step), b -> {
         PlanClient.cycleStep();
         b.m_93666_(tr("gui.beautifuldecor.plan.step", PlanClient.step));
      }).bounds(c1, y, bw, bh).build());
      this.add("gui.beautifuldecor.plan.close_walk", c2, y, bw, bh, b -> this.m_7379_());
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      this.m_280273_(gui);
      if (!PlanClient.preview && this.copyButton != null && this.pasteButton != null) {
         this.pasteButton.f_93623_ = PlanClient.clip != null;
      }

      super.m_88315_(gui, mouseX, mouseY, partial);
      if (PlanClient.preview) {
         int c1 = this.f_96543_ - 6 - 144;
         int y = this.f_96544_ - 6 - 18 - 140 - 24;
         PlanClipboard c = PlanClient.clip;
         PlanClient.Diff d = PlanClient.shown;
         if (c != null) {
            gui.m_280614_(this.f_96547_, tr("gui.beautifuldecor.plan.offset", PlanClient.nx, PlanClient.ny, PlanClient.nz), c1, y, -7563867, true);
            if (d != null) {
               gui.m_280614_(this.f_96547_, tr("gui.beautifuldecor.plan.counts", d.replaced, d.removed), c1, y + 11, -22746, true);
            }
         }
      } else {
         int cx = this.f_96543_ / 2;
         int y = Math.max(4, (this.f_96544_ - 176) / 2);
         gui.m_280653_(this.f_96547_, this.f_96539_, cx, y, -13058568);
         String sel = PlanClient.hasSelection()
            ? tr(
                  "hud.beautifuldecor.plan.selection",
                  Math.abs(PlanClient.a.m_123341_() - PlanClient.b.m_123341_()) + 1,
                  Math.abs(PlanClient.a.m_123342_() - PlanClient.b.m_123342_()) + 1,
                  Math.abs(PlanClient.a.m_123343_() - PlanClient.b.m_123343_()) + 1,
                  (long)(Math.abs(PlanClient.a.m_123341_() - PlanClient.b.m_123341_()) + 1)
                     * (Math.abs(PlanClient.a.m_123342_() - PlanClient.b.m_123342_()) + 1)
                     * (Math.abs(PlanClient.a.m_123343_() - PlanClient.b.m_123343_()) + 1)
               )
               .getString()
            : tr("hud.beautifuldecor.plan.no_selection").getString();
         gui.m_280137_(this.f_96547_, sel, cx, y + 14, -1);
         PlanClipboard c = PlanClient.clip;
         String clip = c == null
            ? tr("gui.beautifuldecor.plan.no_clipboard").getString()
            : tr("hud.beautifuldecor.plan.clipboard", c.sx, c.sy, c.sz).getString();
         gui.m_280137_(this.f_96547_, clip, cx, y + 26, -7563867);
      }
   }
}
