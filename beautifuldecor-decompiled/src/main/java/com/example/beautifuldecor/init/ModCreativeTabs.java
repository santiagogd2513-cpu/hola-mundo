package com.example.beautifuldecor.init;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
   public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.f_279569_, "beautifuldecor");
   public static final RegistryObject<CreativeModeTab> BEAUTIFUL_DECOR = CREATIVE_MODE_TABS.register(
      "beautifuldecor",
      () -> CreativeModeTab.builder()
         .m_257941_(Component.m_237115_("itemGroup.beautifuldecor"))
         .m_257737_(() -> new ItemStack((ItemLike)ModItems.TAB_ICON.get()))
         .withSearchBar()
         .withTabsAfter(new ResourceKey[]{CreativeModeTabs.f_256837_})
         .m_257501_((parameters, output) -> {
            ModCategory category = ModCategory.selected;
            List<RegistryObject<Item>> items = new ArrayList<>();

            for (RegistryObject<Item> entry : ModItems.ITEMS.getEntries()) {
               String path = entry.getId().m_135815_();
               if (isDecorTabItem(path) && category.matches(path)) {
                  items.add(entry);
               }
            }

            items.sort((a, b) -> ModCreativeOrder.compareDecor(a.getId().m_135815_(), b.getId().m_135815_()));

            for (RegistryObject<Item> entryx : items) {
               output.m_246326_((ItemLike)entryx.get());
            }
         })
         .m_257652_()
   );
   public static final RegistryObject<CreativeModeTab> BEAUTIFUL_DECOR_TECH = CREATIVE_MODE_TABS.register(
      "beautifuldecor_tech",
      () -> CreativeModeTab.builder()
         .m_257941_(Component.m_237115_("itemGroup.beautifuldecor_tech"))
         .m_257737_(() -> iconOrFallback(ModItems.TELEVISION, ModItems.TAB_ICON))
         .withSearchBar()
         .withTabsAfter(new ResourceKey[]{BEAUTIFUL_DECOR.getKey()})
         .m_257501_((parameters, output) -> {
            List<RegistryObject<Item>> items = new ArrayList<>();

            for (RegistryObject<Item> entry : ModItems.ITEMS.getEntries()) {
               if (isTechTabItem(entry.getId().m_135815_())) {
                  items.add(entry);
               }
            }

            items.sort((a, b) -> ModCreativeOrder.compareTech(a.getId().m_135815_(), b.getId().m_135815_()));

            for (RegistryObject<Item> entryx : items) {
               output.m_246326_((ItemLike)entryx.get());
            }
         })
         .m_257652_()
   );
   public static final RegistryObject<CreativeModeTab> BEAUTIFUL_DECOR_VEHICLES = CREATIVE_MODE_TABS.register(
      "beautifuldecor_vehicles",
      () -> CreativeModeTab.builder()
         .m_257941_(Component.m_237115_("itemGroup.beautifuldecor_vehicles"))
         .m_257737_(() -> iconOrFallback(ModItems.MOTORCYCLE, ModItems.TAB_ICON))
         .withSearchBar()
         .withTabsAfter(new ResourceKey[]{BEAUTIFUL_DECOR_TECH.getKey()})
         .m_257501_((parameters, output) -> {
            for (String id : ModCreativeTabs.VEHICLE_IDS) {
               for (RegistryObject<Item> entry : ModItems.ITEMS.getEntries()) {
                  if (entry.getId().m_135815_().equals(id)) {
                     output.m_246326_((ItemLike)entry.get());
                  }
               }
            }
         })
         .m_257652_()
   );
   public static final RegistryObject<CreativeModeTab> BEAUTIFUL_DECOR_PARTS = CREATIVE_MODE_TABS.register(
      "beautifuldecor_parts",
      () -> CreativeModeTab.builder()
         .m_257941_(Component.m_237115_("itemGroup.beautifuldecor_parts"))
         .m_257737_(() -> iconOrFallback(ModItems.STATION_CONTROLLER, ModItems.TAB_ICON))
         .withSearchBar()
         .withTabsAfter(new ResourceKey[]{BEAUTIFUL_DECOR_VEHICLES.getKey()})
         .m_257501_((parameters, output) -> {
            for (String id : ModCreativeTabs.PARTS_IDS) {
               for (RegistryObject<Item> entry : ModItems.ITEMS.getEntries()) {
                  if (entry.getId().m_135815_().equals(id)) {
                     output.m_246326_((ItemLike)entry.get());
                  }
               }
            }
         })
         .m_257652_()
   );
   public static final List<String> PARTS_IDS = List.of(
      "freight_rail",
      "passenger_rail",
      "metro_rail",
      "train_remote",
      "crane_remote",
      "plan_tool",
      "station_controller",
      "depot_controller",
      "crossing_detector",
      "crossing_post",
      "crossing_mechanism",
      "crossing_light",
      "crossing_barrier",
      "toll_booth",
      "toll_mechanism",
      "carwash_button",
      "carwash_motor",
      "carwash_sponge",
      "carwash_sprayer",
      "mechanic_workshop"
   );
   public static final List<String> VEHICLE_IDS = List.of(
      "bicycle",
      "motorcycle",
      "ford_f150",
      "furd_nofiesta",
      "furd_transito",
      "toyota_hilu",
      "toyota_land_crucero",
      "volqueta",
      "hormigonera",
      "bulldozer",
      "tower_crane",
      "delivery_truck",
      "semi_truck",
      "trailer_cargo",
      "trailer_logs",
      "trailer_tank",
      "hose",
      "trailer_carrier",
      "helicopter",
      "bugotti_chillon",
      "airliner",
      "freight_loco",
      "coal_wagon",
      "food_wagon",
      "mineral_wagon",
      "steam_classic",
      "steam_modern",
      "coach_low",
      "coach_mid",
      "coach_high",
      "metro_head",
      "metro_car"
   );

   private ModCreativeTabs() {
   }

   public static void register(IEventBus eventBus) {
      CREATIVE_MODE_TABS.register(eventBus);
   }

   public static boolean isDecorTabItem(String path) {
      if (path.equals("tab_icon") || path.equals("lottery_ticket")) {
         return false;
      } else {
         return path.startsWith("pump_nozzle_") ? false : !isTechTabItem(path) && !isVehicleTabItem(path) && !PARTS_IDS.contains(path);
      }
   }

   public static boolean isVehicleTabItem(String path) {
      return VEHICLE_IDS.contains(path);
   }

   public static boolean isTechTabItem(String path) {
      return path.equals("tab_icon")
         ? false
         : path.equals("television")
            || path.equals("wii_console")
            || path.equals("nintendo_switch")
            || path.equals("xbox_360")
            || path.equals("xbox_one")
            || path.equals("kinect_sensor")
            || path.equals("hs_laptop")
            || path.equals("hs_desktop")
            || path.startsWith("hs_desktop_")
            || path.equals("printer")
            || path.equals("microphone")
            || path.equals("pa_speaker")
            || path.equals("radio_table")
            || path.equals("radio_speaker")
            || path.startsWith("security_")
            || path.startsWith("ad_screen_")
            || path.startsWith("ad_tv")
            || path.equals("hsnews_mic")
            || path.equals("drone")
            || path.equals("drone_remote")
            || path.equals("rc_car")
            || path.equals("rc_car_remote")
            || path.startsWith("xbox_")
            || path.startsWith("tv_")
            || path.startsWith("fan_")
            || path.startsWith("pedestal_fan_")
            || path.startsWith("ceiling_fan_")
            || path.startsWith("elevator_")
            || path.startsWith("escalator_");
   }

   private static ItemStack iconOrFallback(RegistryObject<Item> preferred, RegistryObject<Item> fallback) {
      try {
         return new ItemStack((ItemLike)preferred.get());
      } catch (Exception var3) {
         return new ItemStack((ItemLike)fallback.get());
      }
   }
}
