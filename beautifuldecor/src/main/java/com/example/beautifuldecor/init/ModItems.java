package com.example.beautifuldecor.init;

import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.item.AirlinerItem;
import com.example.beautifuldecor.item.CraneItem;
import com.example.beautifuldecor.item.CraneRemoteItem;
import com.example.beautifuldecor.item.CrossingBarrierItem;
import com.example.beautifuldecor.item.DroneRemoteItem;
import com.example.beautifuldecor.item.ElevatorLinkBlockItem;
import com.example.beautifuldecor.item.EscalatorEditorItem;
import com.example.beautifuldecor.item.FireExtinguisherItem;
import com.example.beautifuldecor.item.FireHoseItem;
import com.example.beautifuldecor.item.HandcuffsItem;
import com.example.beautifuldecor.item.HelicopterItem;
import com.example.beautifuldecor.item.HoseItem;
import com.example.beautifuldecor.item.HsNewsMicItem;
import com.example.beautifuldecor.item.LotteryTicketItem;
import com.example.beautifuldecor.item.PaSpeakerItem;
import com.example.beautifuldecor.item.PlanToolItem;
import com.example.beautifuldecor.item.PumpNozzleItem;
import com.example.beautifuldecor.item.RadioSpeakerItem;
import com.example.beautifuldecor.item.RcCarRemoteItem;
import com.example.beautifuldecor.item.RojoToroCanItem;
import com.example.beautifuldecor.item.SodaItem;
import com.example.beautifuldecor.item.SpotiflyHeadphonesItem;
import com.example.beautifuldecor.item.TaserItem;
import com.example.beautifuldecor.item.TrailerItem;
import com.example.beautifuldecor.item.TrainCarItem;
import com.example.beautifuldecor.item.TrainRemoteItem;
import com.example.beautifuldecor.item.VehicleItem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "beautifuldecor");
   public static final RegistryObject<Item> WOODEN_TABLE = ITEMS.register(
      "wooden_table", () -> new BlockItem((Block)ModBlocks.WOODEN_TABLE.get(), new Properties())
   );
   public static final RegistryObject<Item> WOODEN_CHAIR = ITEMS.register(
      "wooden_chair", () -> new BlockItem((Block)ModBlocks.WOODEN_CHAIR.get(), new Properties())
   );
   public static final RegistryObject<Item> SOFA_RED = ITEMS.register("sofa_red", () -> new BlockItem((Block)ModBlocks.SOFA_RED.get(), new Properties()));
   public static final RegistryObject<Item> SOFA_BLUE = ITEMS.register("sofa_blue", () -> new BlockItem((Block)ModBlocks.SOFA_BLUE.get(), new Properties()));
   public static final RegistryObject<Item> CEILING_LIGHT = ITEMS.register(
      "ceiling_light", () -> new BlockItem((Block)ModBlocks.CEILING_LIGHT.get(), new Properties())
   );
   public static final RegistryObject<Item> WALL_LIGHT = ITEMS.register("wall_light", () -> new BlockItem((Block)ModBlocks.WALL_LIGHT.get(), new Properties()));
   public static final RegistryObject<Item> FLOOR_LAMP = ITEMS.register("floor_lamp", () -> new BlockItem((Block)ModBlocks.FLOOR_LAMP.get(), new Properties()));
   public static final RegistryObject<Item> TELEVISION = ITEMS.register("television", () -> new BlockItem((Block)ModBlocks.TELEVISION.get(), new Properties()));
   public static final RegistryObject<Item> WII_CONSOLE = ITEMS.register(
      "wii_console", () -> new BlockItem((Block)ModBlocks.WII_CONSOLE.get(), new Properties())
   );
   public static final RegistryObject<Item> KITCHEN_COUNTER = ITEMS.register(
      "kitchen_counter", () -> new BlockItem((Block)ModBlocks.KITCHEN_COUNTER.get(), new Properties())
   );
   public static final RegistryObject<Item> SINK = ITEMS.register("sink", () -> new BlockItem((Block)ModBlocks.SINK.get(), new Properties()));
   public static final RegistryObject<Item> SHOWER = ITEMS.register("shower", () -> new BlockItem((Block)ModBlocks.SHOWER.get(), new Properties()));
   public static final RegistryObject<Item> CEILING_SHOWER = ITEMS.register(
      "ceiling_shower", () -> new BlockItem((Block)ModBlocks.CEILING_SHOWER.get(), new Properties())
   );
   public static final RegistryObject<Item> TOILET_PAPER = ITEMS.register(
      "toilet_paper", () -> new BlockItem((Block)ModBlocks.TOILET_PAPER.get(), new Properties())
   );
   public static final RegistryObject<Item> ROJOTORO_CAN = ITEMS.register("rojotoro_can", () -> new RojoToroCanItem());
   public static final RegistryObject<Item> ROJOTORO_MINIBAR = ITEMS.register(
      "rojotoro_minibar", () -> new BlockItem((Block)ModBlocks.ROJOTORO_MINIBAR.get(), new Properties())
   );
   public static final RegistryObject<Item> PAINTING_ROJOTORO = ITEMS.register(
      "painting_rojotoro", () -> new BlockItem((Block)ModBlocks.PAINTING_ROJOTORO.get(), new Properties())
   );
   public static final RegistryObject<Item> HANDCUFFS = ITEMS.register("handcuffs", () -> new HandcuffsItem());
   public static final RegistryObject<Item> TASER = ITEMS.register("taser", () -> new TaserItem());
   public static final RegistryObject<Item> PAINTING_POLISIA = ITEMS.register(
      "painting_polisia", () -> new BlockItem((Block)ModBlocks.PAINTING_POLISIA.get(), new Properties())
   );
   public static final RegistryObject<Item> FIRE_EXTINGUISHER = ITEMS.register("fire_extinguisher", () -> new FireExtinguisherItem());
   public static final RegistryObject<Item> FIRE_HOSE = ITEMS.register("fire_hose", () -> new FireHoseItem());
   public static final RegistryObject<Item> PAINTING_AGUACERO = ITEMS.register(
      "painting_aguacero", () -> new BlockItem((Block)ModBlocks.PAINTING_AGUACERO.get(), new Properties())
   );
   public static final RegistryObject<Item> HSNEWS_MIC = ITEMS.register("hsnews_mic", () -> new HsNewsMicItem());
   public static final RegistryObject<Item> PAINTING_HSNEWS = ITEMS.register(
      "painting_hsnews", () -> new BlockItem((Block)ModBlocks.PAINTING_HSNEWS.get(), new Properties())
   );
   public static final RegistryObject<Item> PAINTING_SPOTIFLY = ITEMS.register(
      "painting_spotifly", () -> new BlockItem((Block)ModBlocks.PAINTING_SPOTIFLY.get(), new Properties())
   );
   public static final RegistryObject<Item> RADIOLA = ITEMS.register("radiola", () -> new BlockItem((Block)ModBlocks.RADIOLA.get(), new Properties()));
   public static final RegistryObject<Item> SPOTIFLY_HEADPHONES = ITEMS.register("spotifly_headphones", () -> new SpotiflyHeadphonesItem());
   public static final RegistryObject<Item> LOTTERY_TICKET = ITEMS.register("lottery_ticket", () -> new LotteryTicketItem());
   public static final RegistryObject<Item> PAINTING_LOTERIA = ITEMS.register(
      "painting_loteria", () -> new BlockItem((Block)ModBlocks.PAINTING_LOTERIA.get(), new Properties())
   );
   public static final RegistryObject<Item> LOTTERY_BOOTH = ITEMS.register(
      "lottery_booth", () -> new BlockItem((Block)ModBlocks.LOTTERY_BOOTH.get(), new Properties())
   );
   public static final RegistryObject<Item> CASH_REGISTER = ITEMS.register(
      "cash_register", () -> new BlockItem((Block)ModBlocks.CASH_REGISTER.get(), new Properties())
   );
   public static final RegistryObject<Item> BURGUER_ROYAL = ITEMS.register(
      "burguer_royal",
      () -> new Item(
         new Properties()
            .stacksTo(16)
            .food(new Builder().nutrition(12).saturationMod(0.9F).effect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1), 1.0F).build())
      )
   );
   public static final RegistryObject<Item> BURGUER_COUNTER = ITEMS.register(
      "burguer_counter", () -> new BlockItem((Block)ModBlocks.BURGUER_COUNTER.get(), new Properties())
   );
   public static final RegistryObject<Item> BURGUER_CROWN = ITEMS.register(
      "burguer_crown", () -> new BlockItem((Block)ModBlocks.BURGUER_CROWN.get(), new Properties())
   );
   public static final RegistryObject<Item> PAINTING_BURGUERREINO = ITEMS.register(
      "painting_burguerreino", () -> new BlockItem((Block)ModBlocks.PAINTING_BURGUERREINO.get(), new Properties())
   );
   public static final RegistryObject<Item> PAINTING_VALLEY_DAWN = ITEMS.register(
      "painting_valley_dawn", () -> new BlockItem((Block)ModBlocks.PAINTING_VALLEY_DAWN.get(), new Properties())
   );
   public static final RegistryObject<Item> PAINTING_POLICE_CHASE = ITEMS.register(
      "painting_police_chase", () -> new BlockItem((Block)ModBlocks.PAINTING_POLICE_CHASE.get(), new Properties())
   );
   public static final RegistryObject<Item> PAINTING_CIRCUIT_AERIAL = ITEMS.register(
      "painting_circuit_aerial", () -> new BlockItem((Block)ModBlocks.PAINTING_CIRCUIT_AERIAL.get(), new Properties())
   );
   public static final RegistryObject<Item> PLANT_POT = ITEMS.register("plant_pot", () -> new BlockItem((Block)ModBlocks.PLANT_POT.get(), new Properties()));
   public static final RegistryObject<Item> DECORATIVE_VASE = ITEMS.register(
      "decorative_vase", () -> new BlockItem((Block)ModBlocks.DECORATIVE_VASE.get(), new Properties())
   );
   public static final RegistryObject<Item> BOOKSHELF_DECOR = ITEMS.register(
      "bookshelf_decor", () -> new BlockItem((Block)ModBlocks.BOOKSHELF_DECOR.get(), new Properties())
   );
   public static final RegistryObject<Item> ROUND_BULB = ITEMS.register("round_bulb", () -> new BlockItem((Block)ModBlocks.ROUND_BULB.get(), new Properties()));
   public static final RegistryObject<Item> NIGHT_LAMP = ITEMS.register("night_lamp", () -> new BlockItem((Block)ModBlocks.NIGHT_LAMP.get(), new Properties()));
   public static final RegistryObject<Item> DESK_LAMP = ITEMS.register("desk_lamp", () -> new BlockItem((Block)ModBlocks.DESK_LAMP.get(), new Properties()));
   public static final RegistryObject<Item> NIGHTSTAND = ITEMS.register("nightstand", () -> new BlockItem((Block)ModBlocks.NIGHTSTAND.get(), new Properties()));
   public static final RegistryObject<Item> BED_WHITE = ITEMS.register("bed_white", () -> new BlockItem((Block)ModBlocks.BED_WHITE.get(), new Properties()));
   public static final RegistryObject<Item> BED_BLUE = ITEMS.register("bed_blue", () -> new BlockItem((Block)ModBlocks.BED_BLUE.get(), new Properties()));
   public static final RegistryObject<Item> BATHTUB = ITEMS.register("bathtub", () -> new BlockItem((Block)ModBlocks.BATHTUB.get(), new Properties()));
   public static final RegistryObject<Item> MODERN_CHAIR = ITEMS.register(
      "modern_chair", () -> new BlockItem((Block)ModBlocks.MODERN_CHAIR.get(), new Properties())
   );
   public static final RegistryObject<Item> BED_PINK = ITEMS.register("bed_pink", () -> new BlockItem((Block)ModBlocks.BED_PINK.get(), new Properties()));
   public static final RegistryObject<Item> BED_GREEN = ITEMS.register("bed_green", () -> new BlockItem((Block)ModBlocks.BED_GREEN.get(), new Properties()));
   public static final RegistryObject<Item> PICNIC_RUG = ITEMS.register("picnic_rug", () -> new BlockItem((Block)ModBlocks.PICNIC_RUG.get(), new Properties()));
   public static final RegistryObject<Item> DISHWASHER = ITEMS.register("dishwasher", () -> new BlockItem((Block)ModBlocks.DISHWASHER.get(), new Properties()));
   public static final RegistryObject<Item> WASHING_MACHINE = ITEMS.register(
      "washing_machine", () -> new BlockItem((Block)ModBlocks.WASHING_MACHINE.get(), new Properties())
   );
   public static final RegistryObject<Item> MICROWAVE = ITEMS.register("microwave", () -> new BlockItem((Block)ModBlocks.MICROWAVE.get(), new Properties()));
   public static final RegistryObject<Item> STOVE = ITEMS.register("stove", () -> new BlockItem((Block)ModBlocks.STOVE.get(), new Properties()));
   public static final RegistryObject<Item> PICNIC_BASKET = ITEMS.register(
      "picnic_basket", () -> new BlockItem((Block)ModBlocks.PICNIC_BASKET.get(), new Properties())
   );
   public static final RegistryObject<Item> GLASS_RED = ITEMS.register("glass_red", () -> new BlockItem((Block)ModBlocks.GLASS_RED.get(), new Properties()));
   public static final RegistryObject<Item> GLASS_BLUE = ITEMS.register("glass_blue", () -> new BlockItem((Block)ModBlocks.GLASS_BLUE.get(), new Properties()));
   public static final RegistryObject<Item> GLASS_GREEN = ITEMS.register(
      "glass_green", () -> new BlockItem((Block)ModBlocks.GLASS_GREEN.get(), new Properties())
   );
   public static final RegistryObject<Item> GLASS_YELLOW = ITEMS.register(
      "glass_yellow", () -> new BlockItem((Block)ModBlocks.GLASS_YELLOW.get(), new Properties())
   );
   public static final RegistryObject<Item> GLASS_SLIDING_DOOR = ITEMS.register(
      "glass_sliding_door", () -> new BlockItem((Block)ModBlocks.GLASS_SLIDING_DOOR.get(), new Properties())
   );
   public static final RegistryObject<Item> WOODEN_DOOR_METAL = ITEMS.register(
      "wooden_door_metal", () -> new BlockItem((Block)ModBlocks.WOODEN_DOOR_METAL.get(), new Properties())
   );
   public static final RegistryObject<Item> GLASS_DOOR = ITEMS.register("glass_door", () -> new BlockItem((Block)ModBlocks.GLASS_DOOR.get(), new Properties()));
   public static final RegistryObject<Item> METAL_DOOR_BLACK = ITEMS.register(
      "metal_door_black", () -> new BlockItem((Block)ModBlocks.METAL_DOOR_BLACK.get(), new Properties())
   );
   public static final RegistryObject<Item> CIRCULAR_BULB = ITEMS.register(
      "circular_bulb", () -> new BlockItem((Block)ModBlocks.CIRCULAR_BULB.get(), new Properties())
   );
   public static final RegistryObject<Item> CEILING_LIGHT_SQUARE = ITEMS.register(
      "ceiling_light_square", () -> new BlockItem((Block)ModBlocks.CEILING_LIGHT_SQUARE.get(), new Properties())
   );
   public static final RegistryObject<Item> CEILING_LIGHT_ROUND = ITEMS.register(
      "ceiling_light_round", () -> new BlockItem((Block)ModBlocks.CEILING_LIGHT_ROUND.get(), new Properties())
   );
   public static final RegistryObject<Item> CEILING_BULB = ITEMS.register(
      "ceiling_bulb", () -> new BlockItem((Block)ModBlocks.CEILING_BULB.get(), new Properties())
   );
   public static final RegistryObject<Item> OFFICE_LED_PANEL = ITEMS.register(
      "office_led_panel", () -> new BlockItem((Block)ModBlocks.OFFICE_LED_PANEL.get(), new Properties())
   );
   public static final RegistryObject<Item> ROUND_LED_PANEL = ITEMS.register(
      "round_led_panel", () -> new BlockItem((Block)ModBlocks.ROUND_LED_PANEL.get(), new Properties())
   );
   public static final RegistryObject<Item> WAREHOUSE_LIGHT = ITEMS.register(
      "warehouse_light", () -> new BlockItem((Block)ModBlocks.WAREHOUSE_LIGHT.get(), new Properties())
   );
   public static final RegistryObject<Item> WALL_SWITCH = ITEMS.register(
      "wall_switch", () -> new BlockItem((Block)ModBlocks.WALL_SWITCH.get(), new Properties())
   );
   public static final RegistryObject<Item> TRAFFIC_LIGHT = ITEMS.register(
      "traffic_light", () -> new BlockItem((Block)ModBlocks.TRAFFIC_LIGHT.get(), new Properties())
   );
   public static final RegistryObject<Item> STREET_LAMP = ITEMS.register(
      "street_lamp", () -> new BlockItem((Block)ModBlocks.STREET_LAMP.get(), new Properties())
   );
   public static final RegistryObject<Item> DIVING_BOARD = ITEMS.register(
      "diving_board", () -> new BlockItem((Block)ModBlocks.DIVING_BOARD.get(), new Properties())
   );
   public static final RegistryObject<Item> METAL_MESH = ITEMS.register("metal_mesh", () -> new BlockItem((Block)ModBlocks.METAL_MESH.get(), new Properties()));
   public static final RegistryObject<Item> EMPANADA_CART = ITEMS.register(
      "empanada_cart", () -> new BlockItem((Block)ModBlocks.EMPANADA_CART.get(), new Properties())
   );
   public static final RegistryObject<Item> FLOWER_VASE = ITEMS.register(
      "flower_vase", () -> new BlockItem((Block)ModBlocks.FLOWER_VASE.get(), new Properties())
   );
   public static final RegistryObject<Item> TOILET = ITEMS.register("toilet", () -> new BlockItem((Block)ModBlocks.TOILET.get(), new Properties()));
   public static final RegistryObject<Item> CURTAIN_RED = ITEMS.register(
      "curtain_red", () -> new BlockItem((Block)ModBlocks.CURTAIN_RED.get(), new Properties())
   );
   public static final RegistryObject<Item> CURTAIN_BLUE = ITEMS.register(
      "curtain_blue", () -> new BlockItem((Block)ModBlocks.CURTAIN_BLUE.get(), new Properties())
   );
   public static final RegistryObject<Item> CURTAIN_WHITE = ITEMS.register(
      "curtain_white", () -> new BlockItem((Block)ModBlocks.CURTAIN_WHITE.get(), new Properties())
   );
   public static final RegistryObject<Item> CURTAIN_GREEN = ITEMS.register(
      "curtain_green", () -> new BlockItem((Block)ModBlocks.CURTAIN_GREEN.get(), new Properties())
   );
   public static final RegistryObject<Item> WINDOW_CLEAR = ITEMS.register(
      "window_clear", () -> new BlockItem((Block)ModBlocks.WINDOW_CLEAR.get(), new Properties())
   );
   public static final RegistryObject<Item> WINDOW_BLUE = ITEMS.register(
      "window_blue", () -> new BlockItem((Block)ModBlocks.WINDOW_BLUE.get(), new Properties())
   );
   public static final RegistryObject<Item> WINDOW_TINTED = ITEMS.register(
      "window_tinted", () -> new BlockItem((Block)ModBlocks.WINDOW_TINTED.get(), new Properties())
   );
   public static final RegistryObject<Item> WINDOW_GREEN = ITEMS.register(
      "window_green", () -> new BlockItem((Block)ModBlocks.WINDOW_GREEN.get(), new Properties())
   );
   public static final RegistryObject<Item> WINDOW_DARK = ITEMS.register(
      "window_dark", () -> new BlockItem((Block)ModBlocks.WINDOW_DARK.get(), new Properties())
   );
   public static final RegistryObject<Item> REFINED_OAK_PLANKS = ITEMS.register(
      "refined_oak_planks", () -> new BlockItem((Block)ModBlocks.REFINED_OAK_PLANKS.get(), new Properties())
   );
   public static final RegistryObject<Item> OAK_PARQUET = ITEMS.register(
      "oak_parquet", () -> new BlockItem((Block)ModBlocks.OAK_PARQUET.get(), new Properties())
   );
   public static final RegistryObject<Item> MINI_FIESTA = ITEMS.register(
      "mini_fiesta", () -> new BlockItem((Block)ModBlocks.MINI_FIESTA.get(), new Properties())
   );
   public static final RegistryObject<Item> DOG_BED_PINK = ITEMS.register(
      "dog_bed_pink", () -> new BlockItem((Block)ModBlocks.DOG_BED_PINK.get(), new Properties())
   );
   public static final RegistryObject<Item> DOG_BED_BLUE = ITEMS.register(
      "dog_bed_blue", () -> new BlockItem((Block)ModBlocks.DOG_BED_BLUE.get(), new Properties())
   );
   public static final RegistryObject<Item> DOG_BED_GRAY = ITEMS.register(
      "dog_bed_gray", () -> new BlockItem((Block)ModBlocks.DOG_BED_GRAY.get(), new Properties())
   );
   public static final RegistryObject<Item> DOG_DOOR = ITEMS.register("dog_door", () -> new BlockItem((Block)ModBlocks.DOG_DOOR.get(), new Properties()));
   public static final RegistryObject<Item> CONCRETE_RAMP_WHITE = ITEMS.register(
      "concrete_ramp_white", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_WHITE.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_ORANGE = ITEMS.register(
      "concrete_ramp_orange", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_ORANGE.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_MAGENTA = ITEMS.register(
      "concrete_ramp_magenta", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_MAGENTA.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_LIGHT_BLUE = ITEMS.register(
      "concrete_ramp_light_blue", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_LIGHT_BLUE.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_YELLOW = ITEMS.register(
      "concrete_ramp_yellow", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_YELLOW.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_LIME = ITEMS.register(
      "concrete_ramp_lime", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_LIME.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_PINK = ITEMS.register(
      "concrete_ramp_pink", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_PINK.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_GRAY = ITEMS.register(
      "concrete_ramp_gray", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_GRAY.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_LIGHT_GRAY = ITEMS.register(
      "concrete_ramp_light_gray", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_LIGHT_GRAY.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_CYAN = ITEMS.register(
      "concrete_ramp_cyan", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_CYAN.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_PURPLE = ITEMS.register(
      "concrete_ramp_purple", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_PURPLE.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_BLUE = ITEMS.register(
      "concrete_ramp_blue", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_BLUE.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_BROWN = ITEMS.register(
      "concrete_ramp_brown", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_BROWN.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_GREEN = ITEMS.register(
      "concrete_ramp_green", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_GREEN.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_RED = ITEMS.register(
      "concrete_ramp_red", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_RED.get(), new Properties())
   );
   public static final RegistryObject<Item> CONCRETE_RAMP_BLACK = ITEMS.register(
      "concrete_ramp_black", () -> new BlockItem((Block)ModBlocks.CONCRETE_RAMP_BLACK.get(), new Properties())
   );
   public static final RegistryObject<Item> FENCE_METAL = ITEMS.register(
      "fence_metal", () -> new BlockItem((Block)ModBlocks.FENCE_METAL.get(), new Properties())
   );
   public static final RegistryObject<Item> FENCE_ALUMINUM = ITEMS.register(
      "fence_aluminum", () -> new BlockItem((Block)ModBlocks.FENCE_ALUMINUM.get(), new Properties())
   );
   public static final RegistryObject<Item> FENCE_CARBON = ITEMS.register(
      "fence_carbon", () -> new BlockItem((Block)ModBlocks.FENCE_CARBON.get(), new Properties())
   );
   public static final RegistryObject<Item> FENCE_STEEL = ITEMS.register(
      "fence_steel", () -> new BlockItem((Block)ModBlocks.FENCE_STEEL.get(), new Properties())
   );
   public static final RegistryObject<Item> FENCE_GOLD = ITEMS.register("fence_gold", () -> new BlockItem((Block)ModBlocks.FENCE_GOLD.get(), new Properties()));
   public static final RegistryObject<Item> TALL_LAMP_LED_1 = ITEMS.register(
      "tall_lamp_led_1", () -> new BlockItem((Block)ModBlocks.TALL_LAMP_LED_1.get(), new Properties())
   );
   public static final RegistryObject<Item> TALL_LAMP_LED_2 = ITEMS.register(
      "tall_lamp_led_2", () -> new BlockItem((Block)ModBlocks.TALL_LAMP_LED_2.get(), new Properties())
   );
   public static final RegistryObject<Item> TALL_LAMP_AMBER_1 = ITEMS.register(
      "tall_lamp_amber_1", () -> new BlockItem((Block)ModBlocks.TALL_LAMP_AMBER_1.get(), new Properties())
   );
   public static final RegistryObject<Item> TALL_LAMP_AMBER_2 = ITEMS.register(
      "tall_lamp_amber_2", () -> new BlockItem((Block)ModBlocks.TALL_LAMP_AMBER_2.get(), new Properties())
   );
   public static final RegistryObject<Item> SIGN_STOP = ITEMS.register("sign_stop", () -> new BlockItem((Block)ModBlocks.SIGN_STOP.get(), new Properties()));
   public static final RegistryObject<Item> SIGN_NO_PARKING = ITEMS.register(
      "sign_no_parking", () -> new BlockItem((Block)ModBlocks.SIGN_NO_PARKING.get(), new Properties())
   );
   public static final RegistryObject<Item> SIGN_TURN_LEFT = ITEMS.register(
      "sign_turn_left", () -> new BlockItem((Block)ModBlocks.SIGN_TURN_LEFT.get(), new Properties())
   );
   public static final RegistryObject<Item> SIGN_TURN_RIGHT = ITEMS.register(
      "sign_turn_right", () -> new BlockItem((Block)ModBlocks.SIGN_TURN_RIGHT.get(), new Properties())
   );
   public static final RegistryObject<Item> SIGN_PEDESTRIAN = ITEMS.register(
      "sign_pedestrian", () -> new BlockItem((Block)ModBlocks.SIGN_PEDESTRIAN.get(), new Properties())
   );
   public static final RegistryObject<Item> PLATE_BURGER = ITEMS.register(
      "plate_burger", () -> new BlockItem((Block)ModBlocks.PLATE_BURGER.get(), new Properties())
   );
   public static final RegistryObject<Item> PLATE_HOTDOG = ITEMS.register(
      "plate_hotdog", () -> new BlockItem((Block)ModBlocks.PLATE_HOTDOG.get(), new Properties())
   );
   public static final RegistryObject<Item> PLATE_PIZZA = ITEMS.register(
      "plate_pizza", () -> new BlockItem((Block)ModBlocks.PLATE_PIZZA.get(), new Properties())
   );
   public static final RegistryObject<Item> PLATE_RICE = ITEMS.register("plate_rice", () -> new BlockItem((Block)ModBlocks.PLATE_RICE.get(), new Properties()));
   public static final RegistryObject<Item> PLATE_SUSHI = ITEMS.register(
      "plate_sushi", () -> new BlockItem((Block)ModBlocks.PLATE_SUSHI.get(), new Properties())
   );
   public static final RegistryObject<Item> PLATE_CHICKEN = ITEMS.register(
      "plate_chicken", () -> new BlockItem((Block)ModBlocks.PLATE_CHICKEN.get(), new Properties())
   );
   public static final RegistryObject<Item> PLATE_FRIES = ITEMS.register(
      "plate_fries", () -> new BlockItem((Block)ModBlocks.PLATE_FRIES.get(), new Properties())
   );
   public static final RegistryObject<Item> PRINTER = ITEMS.register("printer", () -> new BlockItem((Block)ModBlocks.PRINTER.get(), new Properties()));
   public static final RegistryObject<Item> MINI_F150 = ITEMS.register("mini_f150", () -> new BlockItem((Block)ModBlocks.MINI_F150.get(), new Properties()));
   public static final RegistryObject<Item> MINI_MUSTANG = ITEMS.register(
      "mini_mustang", () -> new BlockItem((Block)ModBlocks.MINI_MUSTANG.get(), new Properties())
   );
   public static final RegistryObject<Item> BARREL_GASOLINE = ITEMS.register(
      "barrel_gasoline", () -> new BlockItem((Block)ModBlocks.BARREL_GASOLINE.get(), new Properties())
   );
   public static final RegistryObject<Item> BARREL_WATER = ITEMS.register(
      "barrel_water", () -> new BlockItem((Block)ModBlocks.BARREL_WATER.get(), new Properties())
   );
   public static final RegistryObject<Item> BARREL_DIESEL = ITEMS.register(
      "barrel_diesel", () -> new BlockItem((Block)ModBlocks.BARREL_DIESEL.get(), new Properties())
   );
   public static final RegistryObject<Item> BARREL_OIL = ITEMS.register("barrel_oil", () -> new BlockItem((Block)ModBlocks.BARREL_OIL.get(), new Properties()));
   public static final RegistryObject<Item> BARREL_AVIATION = ITEMS.register(
      "barrel_aviation", () -> new BlockItem((Block)ModBlocks.BARREL_AVIATION.get(), new Properties())
   );
   public static final RegistryObject<Item> PIPE_IRON = ITEMS.register("pipe_iron", () -> new BlockItem((Block)ModBlocks.PIPE_IRON.get(), new Properties()));
   public static final RegistryObject<Item> PIPE_STEEL = ITEMS.register("pipe_steel", () -> new BlockItem((Block)ModBlocks.PIPE_STEEL.get(), new Properties()));
   public static final RegistryObject<Item> PIPE_ALUMINUM = ITEMS.register(
      "pipe_aluminum", () -> new BlockItem((Block)ModBlocks.PIPE_ALUMINUM.get(), new Properties())
   );
   public static final RegistryObject<Item> CONVEYOR_BELT = ITEMS.register(
      "conveyor_belt", () -> new BlockItem((Block)ModBlocks.CONVEYOR_BELT.get(), new Properties())
   );
   public static final RegistryObject<Item> XBOX_ONE = ITEMS.register("xbox_one", () -> new BlockItem((Block)ModBlocks.XBOX_ONE.get(), new Properties()));
   public static final RegistryObject<Item> XBOX_360 = ITEMS.register("xbox_360", () -> new BlockItem((Block)ModBlocks.XBOX_360.get(), new Properties()));
   public static final RegistryObject<Item> NINTENDO_SWITCH = ITEMS.register(
      "nintendo_switch", () -> new BlockItem((Block)ModBlocks.NINTENDO_SWITCH.get(), new Properties())
   );
   public static final RegistryObject<Item> KINECT_SENSOR = ITEMS.register(
      "kinect_sensor", () -> new BlockItem((Block)ModBlocks.KINECT_SENSOR.get(), new Properties())
   );
   public static final RegistryObject<Item> HS_LAPTOP = ITEMS.register("hs_laptop", () -> new BlockItem((Block)ModBlocks.HS_LAPTOP.get(), new Properties()));
   public static final RegistryObject<Item> HS_DESKTOP = ITEMS.register("hs_desktop", () -> new BlockItem((Block)ModBlocks.HS_DESKTOP.get(), new Properties()));
   public static final RegistryObject<Item> OFFICE_CHAIR = ITEMS.register(
      "office_chair", () -> new BlockItem((Block)ModBlocks.OFFICE_CHAIR.get(), new Properties())
   );
   public static final RegistryObject<Item> BAR_STOOL = ITEMS.register("bar_stool", () -> new BlockItem((Block)ModBlocks.BAR_STOOL.get(), new Properties()));
   public static final RegistryObject<Item> DRONE_REMOTE = ITEMS.register("drone_remote", () -> new DroneRemoteItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> DRONE = ITEMS.register("drone", () -> new BlockItem((Block)ModBlocks.DRONE.get(), new Properties().stacksTo(16)));
   public static final RegistryObject<Item> RC_CAR_REMOTE = ITEMS.register("rc_car_remote", () -> new RcCarRemoteItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> RC_CAR = ITEMS.register("rc_car", () -> new BlockItem((Block)ModBlocks.RC_CAR.get(), new Properties().stacksTo(16)));
   public static final RegistryObject<Item> MOTORCYCLE = ITEMS.register(
      "motorcycle", () -> new VehicleItem(ModEntities.MOTORCYCLE::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> BICYCLE = ITEMS.register("bicycle", () -> new VehicleItem(ModEntities.BICYCLE::get, new Properties().stacksTo(1)));
   public static final RegistryObject<Item> FORD_F150 = ITEMS.register(
      "ford_f150", () -> new VehicleItem(ModEntities.FORD_F150::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> DELIVERY_TRUCK = ITEMS.register(
      "delivery_truck", () -> new VehicleItem(ModEntities.DELIVERY_TRUCK::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> SEMI_TRUCK = ITEMS.register(
      "semi_truck", () -> new VehicleItem(ModEntities.SEMI_TRUCK::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> TRAILER_CARGO = ITEMS.register("trailer_cargo", () -> new TrailerItem(0, new Properties().stacksTo(1)));
   public static final RegistryObject<Item> TRAILER_LOGS = ITEMS.register("trailer_logs", () -> new TrailerItem(1, new Properties().stacksTo(1)));
   public static final RegistryObject<Item> TRAILER_CARRIER = ITEMS.register("trailer_carrier", () -> new TrailerItem(3, new Properties().stacksTo(1)));
   public static final RegistryObject<Item> TRAILER_TANK = ITEMS.register("trailer_tank", () -> new TrailerItem(2, new Properties().stacksTo(1)));
   public static final RegistryObject<Item> HOSE = ITEMS.register("hose", () -> new HoseItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> FUEL_PUMP = ITEMS.register("fuel_pump", () -> new BlockItem((Block)ModBlocks.FUEL_PUMP.get(), new Properties()));
   public static final RegistryObject<Item> PUMP_NOZZLE_GASOLINE = ITEMS.register(
      "pump_nozzle_gasoline", () -> new PumpNozzleItem(() -> (Fluid)ModFluids.GASOLINE.get())
   );
   public static final RegistryObject<Item> PUMP_NOZZLE_DIESEL = ITEMS.register(
      "pump_nozzle_diesel", () -> new PumpNozzleItem(() -> (Fluid)ModFluids.DIESEL.get())
   );
   public static final RegistryObject<Item> PUMP_NOZZLE_AVIATION = ITEMS.register(
      "pump_nozzle_aviation", () -> new PumpNozzleItem(() -> (Fluid)ModFluids.AVIATION.get())
   );
   public static final RegistryObject<Item> HELICOPTER = ITEMS.register(
      "helicopter", () -> new HelicopterItem(ModEntities.HELICOPTER::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> FURD_NOFIESTA = ITEMS.register(
      "furd_nofiesta", () -> new VehicleItem(ModEntities.FURD_NOFIESTA::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> FURD_TRANSITO = ITEMS.register(
      "furd_transito", () -> new VehicleItem(ModEntities.FURD_TRANSITO::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> TOYOTA_HILU = ITEMS.register(
      "toyota_hilu", () -> new VehicleItem(ModEntities.TOYOTA_HILU::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> TOYOTA_LAND_CRUCERO = ITEMS.register(
      "toyota_land_crucero", () -> new VehicleItem(ModEntities.TOYOTA_LAND_CRUCERO::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> TOWER_CRANE = ITEMS.register("tower_crane", () -> new CraneItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> VOLQUETA = ITEMS.register(
      "volqueta", () -> new VehicleItem(ModEntities.VOLQUETA::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> HORMIGONERA = ITEMS.register(
      "hormigonera", () -> new VehicleItem(ModEntities.HORMIGONERA::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> BULLDOZER = ITEMS.register(
      "bulldozer", () -> new VehicleItem(ModEntities.BULLDOZER::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> BUGOTTI_CHILLON = ITEMS.register(
      "bugotti_chillon", () -> new VehicleItem(ModEntities.BUGOTTI_CHILLON::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> FREIGHT_RAIL = ITEMS.register(
      "freight_rail", () -> new BlockItem((Block)ModBlocks.FREIGHT_RAIL.get(), new Properties())
   );
   public static final RegistryObject<Item> METRO_RAIL = ITEMS.register("metro_rail", () -> new BlockItem((Block)ModBlocks.METRO_RAIL.get(), new Properties()));
   public static final RegistryObject<Item> METRO_HEAD = ITEMS.register(
      "metro_head", () -> new TrainCarItem(TrainCarEntity.Variant.METRO_HEAD, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> METRO_CAR = ITEMS.register(
      "metro_car", () -> new TrainCarItem(TrainCarEntity.Variant.METRO_CAR, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> PASSENGER_RAIL = ITEMS.register(
      "passenger_rail", () -> new BlockItem((Block)ModBlocks.PASSENGER_RAIL.get(), new Properties())
   );
   public static final RegistryObject<Item> STEAM_CLASSIC = ITEMS.register(
      "steam_classic", () -> new TrainCarItem(TrainCarEntity.Variant.STEAM_CLASSIC, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> STEAM_MODERN = ITEMS.register(
      "steam_modern", () -> new TrainCarItem(TrainCarEntity.Variant.STEAM_MODERN, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> COACH_LOW = ITEMS.register(
      "coach_low", () -> new TrainCarItem(TrainCarEntity.Variant.COACH_LOW, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> COACH_MID = ITEMS.register(
      "coach_mid", () -> new TrainCarItem(TrainCarEntity.Variant.COACH_MID, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> COACH_HIGH = ITEMS.register(
      "coach_high", () -> new TrainCarItem(TrainCarEntity.Variant.COACH_HIGH, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> FREIGHT_LOCO = ITEMS.register(
      "freight_loco", () -> new TrainCarItem(TrainCarEntity.Variant.FREIGHT_LOCO, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> COAL_WAGON = ITEMS.register(
      "coal_wagon", () -> new TrainCarItem(TrainCarEntity.Variant.COAL_WAGON, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> FOOD_WAGON = ITEMS.register(
      "food_wagon", () -> new TrainCarItem(TrainCarEntity.Variant.FOOD_WAGON, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> MINERAL_WAGON = ITEMS.register(
      "mineral_wagon", () -> new TrainCarItem(TrainCarEntity.Variant.MINERAL_WAGON, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> AIRLINER = ITEMS.register(
      "airliner", () -> new AirlinerItem(ModEntities.AIRLINER::get, new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> GARAGE_DOOR = ITEMS.register(
      "garage_door", () -> new BlockItem((Block)ModBlocks.GARAGE_DOOR.get(), new Properties())
   );
   public static final Map<String, RegistryObject<Item>> NEON_BARS = new LinkedHashMap<>();
   public static final RegistryObject<Item> MINI_FERRARI;
   public static final RegistryObject<Item> MINI_GOLF;
   public static final RegistryObject<Item> MINI_MUSTANG_CLASSIC;
   public static final RegistryObject<Item> XBOX_SERIES_S;
   public static final RegistryObject<Item> TAB_ICON;
   public static final Map<String, RegistryObject<Item>> SLIDES;
   public static final Map<String, RegistryObject<Item>> EXTRA_ITEMS;
   public static final RegistryObject<Item> COLD_ROOM;
   public static final RegistryObject<Item> SIGN_NO_TRUCKS;
   public static final RegistryObject<Item> MICROPHONE;
   public static final RegistryObject<Item> PA_SPEAKER;
   public static final RegistryObject<Item> RADIO_TABLE;
   public static final RegistryObject<Item> RADIO_SPEAKER;
   public static final RegistryObject<Item> SECURITY_CAMERA_BLACK;
   public static final RegistryObject<Item> SECURITY_CAMERA_WHITE;
   public static final RegistryObject<Item> SECURITY_MONITOR;
   public static final RegistryObject<Item> SECURITY_SCREEN;
   public static final RegistryObject<Item> DEPOT_CONTROLLER;
   public static final RegistryObject<Item> STATION_CONTROLLER;
   public static final RegistryObject<Item> TRAIN_REMOTE;
   public static final RegistryObject<Item> CRANE_REMOTE;
   public static final RegistryObject<Item> PLAN_TOOL;
   public static final Map<String, RegistryObject<Item>> ROAD;
   public static final RegistryObject<Item> ESCALATOR_STEPS_WHITE;
   public static final RegistryObject<Item> ESCALATOR_STEPS_SILVER;
   public static final RegistryObject<Item> ESCALATOR_STEPS_BLACK;
   public static final RegistryObject<Item> ESCALATOR_RAMP_WHITE;
   public static final RegistryObject<Item> ESCALATOR_RAMP_SILVER;
   public static final RegistryObject<Item> ESCALATOR_RAMP_BLACK;
   public static final RegistryObject<Item> ESCALATOR_EDITOR;
   public static final RegistryObject<Item> COIN;
   public static final RegistryObject<Item> EMPTY_CAN;
   public static final RegistryObject<Item> EMPTY_BOTTLE;
   public static final RegistryObject<Item> KOKA_CAN;
   public static final RegistryObject<Item> KOKA_BOTTLE;
   public static final RegistryObject<Item> AZULON_CAN;
   public static final RegistryObject<Item> AZULON_BOTTLE;
   public static final RegistryObject<Item> VENDING_KOKA;
   public static final RegistryObject<Item> VENDING_AZULON;
   public static final RegistryObject<Item> CROSSING_DETECTOR;
   public static final RegistryObject<Item> CROSSING_POST;
   public static final RegistryObject<Item> CROSSING_MECHANISM;
   public static final RegistryObject<Item> CROSSING_LIGHT;
   public static final RegistryObject<Item> CROSSING_BARRIER;
   public static final RegistryObject<Item> TOLL_BOOTH;
   public static final RegistryObject<Item> TOLL_MECHANISM;
   public static final RegistryObject<Item> CARWASH_BUTTON;
   public static final RegistryObject<Item> CARWASH_MOTOR;
   public static final RegistryObject<Item> CARWASH_SPONGE;
   public static final RegistryObject<Item> CARWASH_SPRAYER;
   public static final RegistryObject<Item> MECHANIC_WORKSHOP;
   public static final RegistryObject<Item> ELEVATOR_CONTROLLER;
   public static final RegistryObject<Item> ELEVATOR_DISPLAY;
   public static final RegistryObject<Item> ELEVATOR_DOOR;
   public static final RegistryObject<Item> TOOLBOX_OPEN;
   public static final RegistryObject<Item> DESK_LAMP_FLEXO;

   private static void registerGroup(Map<String, RegistryObject<Block>> group) {
      for (Entry<String, RegistryObject<Block>> entry : group.entrySet()) {
         EXTRA_ITEMS.put(entry.getKey(), ITEMS.register(entry.getKey(), () -> new BlockItem((Block)entry.getValue().get(), new Properties())));
      }
   }

   public static void register(IEventBus eventBus) {
      ITEMS.register(eventBus);
   }

   static {
      for (Entry<String, RegistryObject<Block>> entry : ModBlocks.NEON_BARS.entrySet()) {
         NEON_BARS.put(entry.getKey(), ITEMS.register("neon_bar_" + entry.getKey(), () -> new BlockItem((Block)entry.getValue().get(), new Properties())));
      }

      MINI_FERRARI = ITEMS.register("mini_ferrari", () -> new BlockItem((Block)ModBlocks.MINI_FERRARI.get(), new Properties()));
      MINI_GOLF = ITEMS.register("mini_golf", () -> new BlockItem((Block)ModBlocks.MINI_GOLF.get(), new Properties()));
      MINI_MUSTANG_CLASSIC = ITEMS.register("mini_mustang_classic", () -> new BlockItem((Block)ModBlocks.MINI_MUSTANG_CLASSIC.get(), new Properties()));
      XBOX_SERIES_S = ITEMS.register("xbox_series_s", () -> new BlockItem((Block)ModBlocks.XBOX_SERIES_S.get(), new Properties()));
      TAB_ICON = ITEMS.register("tab_icon", () -> new Item(new Properties()));
      SLIDES = new LinkedHashMap<>();

      for (Entry<String, RegistryObject<Block>> entry : ModBlocks.SLIDES.entrySet()) {
         SLIDES.put(entry.getKey(), ITEMS.register("slide_" + entry.getKey(), () -> new BlockItem((Block)entry.getValue().get(), new Properties())));
      }

      EXTRA_ITEMS = new LinkedHashMap<>();
      registerGroup(ModBlocks.CHAIRS);
      registerGroup(ModBlocks.SOFAS);
      registerGroup(ModBlocks.NIGHTSTANDS);
      registerGroup(ModBlocks.PEDESTAL_TABLES);
      registerGroup(ModBlocks.TABLES);
      registerGroup(ModBlocks.DESKS);
      registerGroup(ModBlocks.SHELF_TABLES);
      registerGroup(ModBlocks.FANS);
      registerGroup(ModBlocks.PEDESTAL_FANS);
      registerGroup(ModBlocks.HS_DESKTOPS);
      registerGroup(ModBlocks.TVS);
      registerGroup(ModBlocks.AD_SCREENS);
      registerGroup(ModBlocks.CEILING_FANS);
      registerGroup(ModBlocks.DOUBLE_BEDS);
      registerGroup(ModBlocks.SHELVES);
      registerGroup(ModBlocks.CARPETS);
      registerGroup(ModBlocks.DOORBELLS);
      registerGroup(ModBlocks.KITCHENWARE);
      registerGroup(ModBlocks.PIANOS);
      registerGroup(ModBlocks.KITCHEN_APPLIANCES);
      registerGroup(ModBlocks.CUTLERY);
      registerGroup(ModBlocks.STAIRS);
      registerGroup(ModBlocks.WASHBASINS);
      registerGroup(ModBlocks.CRATES);
      registerGroup(ModBlocks.KITCHEN_DRAWERS);
      registerGroup(ModBlocks.BUGERATI);
      COLD_ROOM = ITEMS.register("cold_room", () -> new BlockItem((Block)ModBlocks.COLD_ROOM.get(), new Properties()));
      SIGN_NO_TRUCKS = ITEMS.register("sign_no_trucks", () -> new BlockItem((Block)ModBlocks.SIGN_NO_TRUCKS.get(), new Properties()));
      MICROPHONE = ITEMS.register("microphone", () -> new BlockItem((Block)ModBlocks.MICROPHONE.get(), new Properties()));
      PA_SPEAKER = ITEMS.register("pa_speaker", () -> new PaSpeakerItem((Block)ModBlocks.PA_SPEAKER.get(), new Properties()));
      RADIO_TABLE = ITEMS.register("radio_table", () -> new BlockItem((Block)ModBlocks.RADIO_TABLE.get(), new Properties()));
      RADIO_SPEAKER = ITEMS.register("radio_speaker", () -> new RadioSpeakerItem((Block)ModBlocks.RADIO_SPEAKER.get(), new Properties()));
      SECURITY_CAMERA_BLACK = ITEMS.register("security_camera_black", () -> new BlockItem((Block)ModBlocks.SECURITY_CAMERA_BLACK.get(), new Properties()));
      SECURITY_CAMERA_WHITE = ITEMS.register("security_camera_white", () -> new BlockItem((Block)ModBlocks.SECURITY_CAMERA_WHITE.get(), new Properties()));
      SECURITY_MONITOR = ITEMS.register("security_monitor", () -> new BlockItem((Block)ModBlocks.SECURITY_MONITOR.get(), new Properties()));
      SECURITY_SCREEN = ITEMS.register("security_screen", () -> new BlockItem((Block)ModBlocks.SECURITY_SCREEN.get(), new Properties()));
      DEPOT_CONTROLLER = ITEMS.register("depot_controller", () -> new BlockItem((Block)ModBlocks.DEPOT_CONTROLLER.get(), new Properties()));
      STATION_CONTROLLER = ITEMS.register("station_controller", () -> new BlockItem((Block)ModBlocks.STATION_CONTROLLER.get(), new Properties()));
      TRAIN_REMOTE = ITEMS.register("train_remote", () -> new TrainRemoteItem());
      CRANE_REMOTE = ITEMS.register("crane_remote", () -> new CraneRemoteItem());
      PLAN_TOOL = ITEMS.register("plan_tool", () -> new PlanToolItem());
      ROAD = new LinkedHashMap<>();
      ModBlocks.ROAD.forEach((id, block) -> ROAD.put(id, ITEMS.register(id, () -> new BlockItem((Block)block.get(), new Properties()))));
      ESCALATOR_STEPS_WHITE = ITEMS.register("escalator_steps_white", () -> new BlockItem((Block)ModBlocks.ESCALATOR_STEPS_WHITE.get(), new Properties()));
      ESCALATOR_STEPS_SILVER = ITEMS.register("escalator_steps_silver", () -> new BlockItem((Block)ModBlocks.ESCALATOR_STEPS_SILVER.get(), new Properties()));
      ESCALATOR_STEPS_BLACK = ITEMS.register("escalator_steps_black", () -> new BlockItem((Block)ModBlocks.ESCALATOR_STEPS_BLACK.get(), new Properties()));
      ESCALATOR_RAMP_WHITE = ITEMS.register("escalator_ramp_white", () -> new BlockItem((Block)ModBlocks.ESCALATOR_RAMP_WHITE.get(), new Properties()));
      ESCALATOR_RAMP_SILVER = ITEMS.register("escalator_ramp_silver", () -> new BlockItem((Block)ModBlocks.ESCALATOR_RAMP_SILVER.get(), new Properties()));
      ESCALATOR_RAMP_BLACK = ITEMS.register("escalator_ramp_black", () -> new BlockItem((Block)ModBlocks.ESCALATOR_RAMP_BLACK.get(), new Properties()));
      ESCALATOR_EDITOR = ITEMS.register("escalator_editor", () -> new EscalatorEditorItem(new Properties().stacksTo(1)));
      COIN = ITEMS.register("coin", () -> new Item(new Properties()));
      EMPTY_CAN = ITEMS.register("empty_can", () -> new Item(new Properties()));
      EMPTY_BOTTLE = ITEMS.register("empty_bottle", () -> new Item(new Properties()));
      KOKA_CAN = ITEMS.register("koka_can", () -> new SodaItem(() -> MobEffects.MOVEMENT_SPEED, 0, 60, 2, () -> (Item)EMPTY_CAN.get()));
      KOKA_BOTTLE = ITEMS.register("koka_bottle", () -> new SodaItem(() -> MobEffects.MOVEMENT_SPEED, 1, 120, 4, () -> (Item)EMPTY_BOTTLE.get()));
      AZULON_CAN = ITEMS.register("azulon_can", () -> new SodaItem(() -> MobEffects.JUMP, 0, 60, 2, () -> (Item)EMPTY_CAN.get()));
      AZULON_BOTTLE = ITEMS.register("azulon_bottle", () -> new SodaItem(() -> MobEffects.JUMP, 1, 120, 4, () -> (Item)EMPTY_BOTTLE.get()));
      VENDING_KOKA = ITEMS.register("vending_koka", () -> new BlockItem((Block)ModBlocks.VENDING_KOKA.get(), new Properties()));
      VENDING_AZULON = ITEMS.register("vending_azulon", () -> new BlockItem((Block)ModBlocks.VENDING_AZULON.get(), new Properties()));
      CROSSING_DETECTOR = ITEMS.register("crossing_detector", () -> new BlockItem((Block)ModBlocks.CROSSING_DETECTOR.get(), new Properties()));
      CROSSING_POST = ITEMS.register("crossing_post", () -> new BlockItem((Block)ModBlocks.CROSSING_POST.get(), new Properties()));
      CROSSING_MECHANISM = ITEMS.register("crossing_mechanism", () -> new BlockItem((Block)ModBlocks.CROSSING_MECHANISM.get(), new Properties()));
      CROSSING_LIGHT = ITEMS.register("crossing_light", () -> new BlockItem((Block)ModBlocks.CROSSING_LIGHT.get(), new Properties()));
      CROSSING_BARRIER = ITEMS.register("crossing_barrier", () -> new CrossingBarrierItem(new Properties()));
      TOLL_BOOTH = ITEMS.register("toll_booth", () -> new BlockItem((Block)ModBlocks.TOLL_BOOTH.get(), new Properties()));
      TOLL_MECHANISM = ITEMS.register("toll_mechanism", () -> new BlockItem((Block)ModBlocks.TOLL_MECHANISM.get(), new Properties()));
      CARWASH_BUTTON = ITEMS.register("carwash_button", () -> new BlockItem((Block)ModBlocks.CARWASH_BUTTON.get(), new Properties()));
      CARWASH_MOTOR = ITEMS.register("carwash_motor", () -> new BlockItem((Block)ModBlocks.CARWASH_MOTOR.get(), new Properties()));
      CARWASH_SPONGE = ITEMS.register("carwash_sponge", () -> new BlockItem((Block)ModBlocks.CARWASH_SPONGE.get(), new Properties()));
      CARWASH_SPRAYER = ITEMS.register("carwash_sprayer", () -> new BlockItem((Block)ModBlocks.CARWASH_SPRAYER.get(), new Properties()));
      MECHANIC_WORKSHOP = ITEMS.register("mechanic_workshop", () -> new BlockItem((Block)ModBlocks.MECHANIC_WORKSHOP.get(), new Properties()));
      ELEVATOR_CONTROLLER = ITEMS.register("elevator_controller", () -> new BlockItem((Block)ModBlocks.ELEVATOR_CONTROLLER.get(), new Properties()));
      ELEVATOR_DISPLAY = ITEMS.register("elevator_display", () -> new ElevatorLinkBlockItem((Block)ModBlocks.ELEVATOR_DISPLAY.get(), new Properties()));
      ELEVATOR_DOOR = ITEMS.register("elevator_door", () -> new ElevatorLinkBlockItem((Block)ModBlocks.ELEVATOR_DOOR.get(), new Properties()));
      TOOLBOX_OPEN = ITEMS.register("toolbox_open", () -> new BlockItem((Block)ModBlocks.TOOLBOX_OPEN.get(), new Properties()));
      DESK_LAMP_FLEXO = ITEMS.register("desk_lamp_flexo", () -> new BlockItem((Block)ModBlocks.DESK_LAMP_FLEXO.get(), new Properties()));
   }
}
