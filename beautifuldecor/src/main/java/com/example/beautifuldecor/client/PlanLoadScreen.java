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
      super(Component.translatable("gui.beautifuldecor.plan.load_title"));
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      super.init();
      PlanClient.send(PlanServer.Action.LIST);
      this.rebuild();
   }

   private int rows() {
      return Math.max(2, (this.height - 110) / 22);
   }

   private void rebuild() {
      this.clearWidgets();
      List<PlanStorage.Entry> list = PlanClient.list;
      this.shownCount = list.size();
      int left = (this.width - 260) / 2;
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
         this.addRenderableWidget(DarkButton.of(Component.literal(label), b -> {
            this.selected = e.id();
            this.confirmDelete = false;
            this.rebuild();
         }).bounds(left, top + i * 22, 260, 20).build());
      }

      int by = this.height - 80;
      ((Button)this.addRenderableWidget(DarkButton.of(Component.literal("<"), b -> {
         this.page--;
         this.rebuild();
      }).bounds(left, by, 30, 18).build())).active = this.page > 0;
      ((Button)this.addRenderableWidget(DarkButton.of(Component.literal(">"), b -> {
         this.page++;
         this.rebuild();
      }).bounds(left + 260 - 30, by, 30, 18).build())).active = this.page < pages - 1;
      int by2 = this.height - 56;
      Button load = (Button)this.addRenderableWidget(DarkButton.of(Component.translatable("gui.beautifuldecor.plan.load_do"), b -> {
         PlanClient.sendText(PlanServer.Action.LOAD, this.selected, "");
         this.minecraft.setScreen(new PlanScreen());
      }).bounds(left, by2, 84, 20).build());
      load.active = !this.selected.isEmpty();
      boolean isLit = list.stream().anyMatch(e -> e.id().equals(this.selected) && e.litematic());
      Button del = (Button)this.addRenderableWidget(
         DarkButton.of(Component.translatable(this.confirmDelete ? "gui.beautifuldecor.plan.delete_confirm" : "gui.beautifuldecor.plan.delete"), b -> {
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
      del.active = !this.selected.isEmpty() && !isLit;
      this.addRenderableWidget(
         DarkButton.of(Component.translatable("gui.beautifuldecor.plan.back"), b -> this.minecraft.setScreen(new PlanScreen()))
            .bounds(left + 176, by2, 84, 20)
            .build()
      );
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      if (PlanClient.list.size() != this.shownCount) {
         this.rebuild();
      }

      int left = (this.width - 260) / 2;
      DarkUi.backdrop(gui, this.width, this.height, left - 10, 2, 280, this.height - 4);
      gui.drawCenteredString(this.font, this.title, this.width / 2, 8, -13058568);
      if (PlanClient.list.isEmpty()) {
         gui.drawCenteredString(this.font, Component.translatable("gui.beautifuldecor.plan.no_saved"), this.width / 2, 40, -7563867);
      }

      for (PlanStorage.Entry e : PlanClient.list) {
         if (e.id().equals(this.selected) && !e.description().isEmpty()) {
            gui.drawString(this.font, e.description(), left, this.height - 100 + 16, -1512720, true);
         }
      }

      super.render(gui, mouseX, mouseY, partial);
   }
}
