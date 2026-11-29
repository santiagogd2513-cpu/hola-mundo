package com.example.beautifuldecor.client;

import com.example.beautifuldecor.plan.PlanServer;
import com.example.beautifuldecor.plan.PlanStorage;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PlanLoadScreen extends Screen {
   private static final int W = 260;
   private static final int ROW = 22;
   private int page;
   private String selected = "";
   private boolean confirmDelete;
   private int shownCount = -1;

   public PlanLoadScreen() {
      super(Component.m_237115_("gui.beautifuldecor.plan.load_title"));
   }

   public boolean m_7043_() {
      return false;
   }

   protected void m_7856_() {
      super.m_7856_();
      PlanClient.send(PlanServer.Action.LIST);
      this.rebuild();
   }

   private int rows() {
      return Math.max(2, (this.f_96544_ - 110) / 22);
   }

   private void rebuild() {
      this.m_169413_();
      List<PlanStorage.Entry> list = PlanClient.list;
      this.shownCount = list.size();
      int left = (this.f_96543_ - 260) / 2;
      int top = 22;
      int rows = this.rows();
      int pages = Math.max(1, (list.size() + rows - 1) / rows);
      this.page = Math.max(0, Math.min(this.page, pages - 1));

      for (int i = 0; i < rows; i++) {
         int idx = this.page * rows + i;
         if (idx >= list.size()) {
            break;
         }

         PlanStorage.Entry e = list.get(idx);
         String label = (e.id().equals(this.selected) ? "> " : "")
            + (e.litematic() ? "[L] " : "")
            + e.name()
            + "  ("
            + e.sx()
            + "×"
            + e.sy()
            + "×"
            + e.sz()
            + ")";
         this.m_142416_(DarkButton.of(Component.m_237113_(label), b -> {
            this.selected = e.id();
            this.confirmDelete = false;
            this.rebuild();
         }).bounds(left, top + i * 22, 260, 20).build());
      }

      int by = this.f_96544_ - 80;
      ((Button)this.m_142416_(DarkButton.of(Component.m_237113_("<"), b -> {
         this.page--;
         this.rebuild();
      }).bounds(left, by, 30, 18).build())).f_93623_ = this.page > 0;
      ((Button)this.m_142416_(DarkButton.of(Component.m_237113_(">"), b -> {
         this.page++;
         this.rebuild();
      }).bounds(left + 260 - 30, by, 30, 18).build())).f_93623_ = this.page < pages - 1;
      int by2 = this.f_96544_ - 56;
      Button load = (Button)this.m_142416_(DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.load_do"), b -> {
         PlanClient.sendText(PlanServer.Action.LOAD, this.selected, "");
         this.f_96541_.m_91152_(new PlanScreen());
      }).bounds(left, by2, 84, 20).build());
      load.f_93623_ = !this.selected.isEmpty();
      boolean isLit = list.stream().anyMatch(e -> e.id().equals(this.selected) && e.litematic());
      Button del = (Button)this.m_142416_(
         DarkButton.of(Component.m_237115_(this.confirmDelete ? "gui.beautifuldecor.plan.delete_confirm" : "gui.beautifuldecor.plan.delete"), b -> {
            if (this.confirmDelete) {
               PlanClient.sendText(PlanServer.Action.DELETE, this.selected, "");
               this.selected = "";
               this.confirmDelete = false;
            } else {
               this.confirmDelete = true;
            }

            this.rebuild();
         }).bounds(left + 88, by2, 84, 20).build()
      );
      del.f_93623_ = !this.selected.isEmpty() && !isLit;
      this.m_142416_(
         DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.back"), b -> this.f_96541_.m_91152_(new PlanScreen()))
            .bounds(left + 176, by2, 84, 20)
            .build()
      );
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      if (PlanClient.list.size() != this.shownCount) {
         this.rebuild();
      }

      int left = (this.f_96543_ - 260) / 2;
      DarkUi.backdrop(gui, this.f_96543_, this.f_96544_, left - 10, 2, 280, this.f_96544_ - 4);
      gui.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, 8, -13058568);
      if (PlanClient.list.isEmpty()) {
         gui.m_280653_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.plan.no_saved"), this.f_96543_ / 2, 40, -7563867);
      }

      for (PlanStorage.Entry e : PlanClient.list) {
         if (e.id().equals(this.selected) && !e.description().isEmpty()) {
            gui.m_280056_(this.f_96547_, e.description(), left, this.f_96544_ - 100 + 16, -1512720, true);
         }
      }

      super.m_88315_(gui, mouseX, mouseY, partial);
   }
}
