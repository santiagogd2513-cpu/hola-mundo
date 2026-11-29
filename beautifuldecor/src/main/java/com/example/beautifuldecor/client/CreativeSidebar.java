package com.example.beautifuldecor.client;

import com.example.beautifuldecor.TabOrder;
import com.example.beautifuldecor.init.ModCategory;
import com.example.beautifuldecor.init.ModCreativeTabs;
import com.example.beautifuldecor.init.ModItems;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Init.Pre;
import net.minecraftforge.client.event.ScreenEvent.Render.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.slf4j.Logger;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class CreativeSidebar {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int SIZE = 20;
   private static final int GAP = 2;
   private static final int ROWS = 6;
   private static volatile Field selectedField;
   private static volatile Method selectMethod;
   private static volatile boolean fieldTried;
   private static volatile boolean methodTried;

   private static ItemStack icon(ModCategory c) {
      return switch (c) {
         case ALL -> new ItemStack(Items.COMPASS);
         case FURNITURE -> new ItemStack((ItemLike)ModItems.WOODEN_TABLE.get());
         case BEDS -> new ItemStack((ItemLike)ModItems.BED_BLUE.get());
         case ELECTRONICS -> new ItemStack((ItemLike)ModItems.TELEVISION.get());
         case KITCHEN_BATH -> new ItemStack((ItemLike)ModItems.SINK.get());
         case FOOD -> new ItemStack((ItemLike)ModItems.PLATE_BURGER.get());
         case LIGHTING -> new ItemStack((ItemLike)ModItems.CEILING_LIGHT.get());
         case OPENINGS -> new ItemStack((ItemLike)ModItems.GLASS_DOOR.get());
         case OUTDOOR -> new ItemStack((ItemLike)ModItems.STREET_LAMP.get());
         case CARS -> new ItemStack((ItemLike)ModItems.MINI_FERRARI.get());
         case SLIDES -> new ItemStack((ItemLike)ModItems.SLIDES.get("red").get());
         case STAIRS -> new ItemStack((ItemLike)ModItems.EXTRA_ITEMS.get("stairs_oak").get());
         case DECOR -> new ItemStack((ItemLike)ModItems.FLOWER_VASE.get());
      };
   }

   private static synchronized Field selectedField() {
      if (!fieldTried) {
         fieldTried = true;
         selectedField = ReflectFind.staticField(CreativeModeInventoryScreen.class, CreativeModeTab.class, "selectedTab");
         if (selectedField == null) {
            LOGGER.warn("[BeautifulDecor] no se encontró la pestaña creativa seleccionada; no habrá barra de categorías");
         }
      }

      return selectedField;
   }

   private static synchronized Method selectMethod() {
      if (!methodTried) {
         methodTried = true;
         selectMethod = ReflectFind.voidMethod(CreativeModeInventoryScreen.class, CreativeModeTab.class, "selectTab");
         if (selectMethod == null) {
            LOGGER.warn("[BeautifulDecor] no se encontró el cambio de pestaña creativa; las categorías no recargarán la lista");
         }
      }

      return selectMethod;
   }

   private static Object selectedTab() {
      Field f = fieldTried ? selectedField : selectedField();
      if (f == null) {
         return null;
      } else {
         try {
            return f.get(null);
         } catch (RuntimeException | IllegalAccessException ignored) {
            return null;
         }
      }
   }

   private static boolean isOurTab() {
      Object tab = selectedTab();
      return tab != null && tab == ModCreativeTabs.BEAUTIFUL_DECOR.get();
   }

   private static boolean isAnyModTab() {
      Object tab = selectedTab();
      return tab != null
         && (
            tab == ModCreativeTabs.BEAUTIFUL_DECOR.get()
               || tab == ModCreativeTabs.BEAUTIFUL_DECOR_TECH.get()
               || tab == ModCreativeTabs.BEAUTIFUL_DECOR_VEHICLES.get()
               || tab == ModCreativeTabs.BEAUTIFUL_DECOR_PARTS.get()
         );
   }

   private static int buttonX(CreativeModeInventoryScreen screen, int index) {
      int column = index / 6;
      return screen.getGuiLeft() - 22 * (column + 1) - 4;
   }

   private static int buttonY(CreativeModeInventoryScreen screen, int index) {
      return screen.getGuiTop() + 4 + index % 6 * 22;
   }

   @SubscribeEvent
   public static void onInit(Pre event) {
      if (event.getScreen() instanceof CreativeModeInventoryScreen) {
         TabOrder.moveToEnd();
      }
   }

   @SubscribeEvent
   public static void onRender(Post event) {
      if (event.getScreen() instanceof CreativeModeInventoryScreen screen && isOurTab()) {
         GuiGraphics g = event.getGuiGraphics();
         Minecraft mc = Minecraft.getInstance();
         ModCategory hovered = null;
         ModCategory[] all = ModCategory.values();

         for (int i = 0; i < all.length; i++) {
            int x = buttonX(screen, i);
            int y = buttonY(screen, i);
            boolean hover = event.getMouseX() >= x && event.getMouseX() < x + 20 && event.getMouseY() >= y && event.getMouseY() < y + 20;
            boolean selected = all[i] == ModCategory.selected;
            g.fill(x - 1, y - 1, x + 20 + 1, y + 20 + 1, selected ? -3704065 : -16777216);
            g.fill(x, y, x + 20, y + 20, hover ? -9419635 : -13359553);
            g.renderItem(icon(all[i]), x + 2, y + 2);
            if (hover) {
               hovered = all[i];
            }
         }

         if (hovered != null) {
            g.renderTooltip(mc.font, Component.translatable(hovered.translationKey()), event.getMouseX(), event.getMouseY());
         }
      }
   }

   @SubscribeEvent
   public static void onClick(net.minecraftforge.client.event.ScreenEvent.MouseButtonPressed.Pre event) {
      if (event.getButton() == 0 && event.getScreen() instanceof CreativeModeInventoryScreen screen && isOurTab()) {
         ModCategory[] all = ModCategory.values();

         for (int i = 0; i < all.length; i++) {
            int x = buttonX(screen, i);
            int y = buttonY(screen, i);
            if (event.getMouseX() >= x && event.getMouseX() < x + 20 && event.getMouseY() >= y && event.getMouseY() < y + 20) {
               event.setCanceled(true);
               if (all[i] != ModCategory.selected) {
                  ModCategory.selected = all[i];
                  refresh(screen);
               }

               return;
            }
         }
      }
   }

   private static void refresh(CreativeModeInventoryScreen screen) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         try {
            CreativeModeTab tab = (CreativeModeTab)ModCreativeTabs.BEAUTIFUL_DECOR.get();
            tab.buildContents(new ItemDisplayParameters(mc.level.enabledFeatures(), mc.player.canUseGameMasterBlocks(), mc.level.registryAccess()));
            Method select = selectMethod();
            if (select != null) {
               select.invoke(screen, tab);
            }
         } catch (Exception e) {
            LOGGER.error("No se pudo actualizar la categoría del inventario creativo", e);
         }
      }
   }
}
