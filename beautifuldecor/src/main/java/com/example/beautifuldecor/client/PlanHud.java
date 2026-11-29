package com.example.beautifuldecor.client;

import com.example.beautifuldecor.plan.PlanClipboard;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class PlanHud {
   private PlanHud() {
   }

   @SubscribeEvent
   public static void onRender(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null && !mc.options.hideGui) {
         boolean holding = PlanRenderer.holdingTool(mc);
         if (holding || PlanClient.preview) {
            GuiGraphics g = event.getGuiGraphics();
            int x = 6;
            int y = 6;
            BlockPos a = PlanClient.a;
            BlockPos b = PlanClient.b;
            if (a != null && b != null) {
               int sx = Math.abs(a.getX() - b.getX()) + 1;
               int sy = Math.abs(a.getY() - b.getY()) + 1;
               int sz = Math.abs(a.getZ() - b.getZ()) + 1;
               y = line(g, mc, y, -11690753, Component.translatable("hud.beautifuldecor.plan.selection", new Object[]{sx, sy, sz, (long)sx * sy * sz}).getString());
            } else if (holding) {
               y = line(g, mc, y, -7563867, Component.translatable("hud.beautifuldecor.plan.no_selection").getString());
            }

            PlanClipboard c = PlanClient.clip;
            if (c != null && holding) {
               y = line(g, mc, y, -4668202, Component.translatable("hud.beautifuldecor.plan.clipboard", new Object[]{c.sx, c.sy, c.sz}).getString());
            }

            if (PlanClient.preview && c != null) {
               PlanClient.Diff d = PlanClient.shown;
               y = line(g, mc, y, -8585332, Component.translatable("hud.beautifuldecor.plan.preview").getString());
               if (d != null) {
                  y = line(g, mc, y, -22746, Component.translatable("hud.beautifuldecor.plan.replaces", new Object[]{d.replaced}).getString());
                  y = line(g, mc, y, -44462, Component.translatable("hud.beautifuldecor.plan.removes", new Object[]{d.removed}).getString());
                  y = line(g, mc, y, -4668202, Component.translatable("hud.beautifuldecor.plan.new", new Object[]{d.added}).getString());
               } else {
                  y = line(g, mc, y, -4668202, Component.translatable("hud.beautifuldecor.plan.calculating").getString());
               }

               y = line(
                  g,
                  mc,
                  y,
                  -7563867,
                  Component.translatable("hud.beautifuldecor.plan.keys", new Object[]{PlanKeys.CONFIRM.getTranslatedKeyMessage(), PlanKeys.CANCEL.getTranslatedKeyMessage()}).getString()
               );
               y = line(g, mc, y, -7563867, Component.translatable("hud.beautifuldecor.plan.menu_hint", new Object[]{PlanKeys.MENU.getTranslatedKeyMessage()}).getString());
               materials(g, mc, y + 4);
            }
         }
      }
   }

   private static void materials(GuiGraphics g, Minecraft mc, int top) {
      List<PlanProgress.Entry> list = PlanProgress.entries;
      if (!list.isEmpty()) {
         int left = 6;
         int y = line(g, mc, top, -11690753, Component.translatable("hud.beautifuldecor.plan.materials", new Object[]{PlanProgress.totalRemaining()}).getString());
         int rowH = 17;
         int colW = 128;
         int rows = Math.max(1, (mc.getWindow().getGuiScaledHeight() - y - 6) / rowH);
         int cols = Math.max(1, Math.min(3, (mc.getWindow().getGuiScaledWidth() / 2 - left) / colW));
         int shown = Math.min(list.size(), rows * cols);
         boolean more = list.size() > shown;
         if (more) {
            shown = Math.max(0, shown - 1);
         }

         for (int k = 0; k < shown; k++) {
            PlanProgress.Entry e = list.get(k);
            int cx = left + k / rows * colW;
            int cy = y + k % rows * rowH;
            if (!e.icon.isEmpty()) {
               g.renderItem(e.icon, cx, cy);
            }

            int color = e.remaining == 0 ? -10682486 : -1;
            String name = mc.font.plainSubstrByWidth(e.name.getString(), colW - 52);
            g.drawString(mc.font, (e.remaining == 0 ? "✔ " : e.remaining + "  ") + name, cx + 19, cy + 4, color, true);
         }

         if (more) {
            g.drawString(
               mc.font,
               Component.translatable("hud.beautifuldecor.plan.more", new Object[]{list.size() - shown}).getString(),
               left + shown / rows * colW,
               y + shown % rows * rowH + 4,
               -7563867,
               true
            );
         }
      }
   }

   private static int line(GuiGraphics g, Minecraft mc, int y, int color, String text) {
      g.drawString(mc.font, text, 6, y, color, true);
      return y + 11;
   }
}
