package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.FuelVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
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
public final class FuelHud {
   private FuelHud() {
   }

   @SubscribeEvent
   public static void onRender(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null && !mc.options.hideGui) {
         Entity vehicle = mc.player.getVehicle();
         if (vehicle instanceof FuelVehicle fuel && fuel.fuelSpec() != null && vehicle.getControllingPassenger() == mc.player) {
            float frac = Math.max(0.0F, Math.min(1.0F, (float)fuel.fuel() / fuel.fuelSpec().capacity()));
            int color;
            if (frac <= 0.1F) {
               color = mc.level.getGameTime() / 6L % 2L == 0L ? -2084816 : -9431016;
            } else if (frac <= 0.25F) {
               color = -2056160;
            } else {
               color = -11746740;
            }

            GuiGraphics g = event.getGuiGraphics();
            int w = event.getWindow().getGuiScaledWidth();
            int h = event.getWindow().getGuiScaledHeight();
            int bw = 80;
            int bh = 7;
            int x = w - bw - 12;
            int y = h - 40;
            g.fill(x - 1, y - 1, x + bw + 1, y + bh + 1, -1442840576);
            g.fill(x, y, x + bw, y + bh, -14013910);
            g.fill(x, y, x + Math.round(bw * frac), y + bh, color);
            String label = Component.translatable("hud.beautifuldecor.fuel_hud").getString() + " " + Math.round(frac * 100.0F) + "%";
            g.drawString(mc.font, label, x, y - 10, -1, true);
         }
      }
   }
}
