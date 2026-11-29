package com.example.beautifuldecor.init;

import com.example.beautifuldecor.block.AdScreenBlock;
import com.example.beautifuldecor.block.AdTvBlock;
import com.example.beautifuldecor.block.ApplianceDoorBlock;
import com.example.beautifuldecor.block.BigTelevisionBlock;
import com.example.beautifuldecor.block.BugeratiLampBlock;
import com.example.beautifuldecor.block.BurguerCounterBlock;
import com.example.beautifuldecor.block.CarWashButtonBlock;
import com.example.beautifuldecor.block.CarWashMotorBlock;
import com.example.beautifuldecor.block.CarWashSpongeBlock;
import com.example.beautifuldecor.block.CarWashSprayerBlock;
import com.example.beautifuldecor.block.CashRegisterBlock;
import com.example.beautifuldecor.block.CeilingFanBlock;
import com.example.beautifuldecor.block.CeilingShowerBlock;
import com.example.beautifuldecor.block.ColdRoomBlock;
import com.example.beautifuldecor.block.ConcreteRampBlock;
import com.example.beautifuldecor.block.ConveyorBeltBlock;
import com.example.beautifuldecor.block.CrossingBarrierBlock;
import com.example.beautifuldecor.block.CrossingDetectorBlock;
import com.example.beautifuldecor.block.CrossingLightBlock;
import com.example.beautifuldecor.block.CrossingMechanismBlock;
import com.example.beautifuldecor.block.CrossingPostBlock;
import com.example.beautifuldecor.block.DivingBoardBlock;
import com.example.beautifuldecor.block.DogBedBlock;
import com.example.beautifuldecor.block.DoorbellBlock;
import com.example.beautifuldecor.block.DoubleBedBlock;
import com.example.beautifuldecor.block.DroneBlock;
import com.example.beautifuldecor.block.ElevatorControllerBlock;
import com.example.beautifuldecor.block.ElevatorDisplayBlock;
import com.example.beautifuldecor.block.ElevatorDoorBlock;
import com.example.beautifuldecor.block.EscalatorBlock;
import com.example.beautifuldecor.block.FanBlock;
import com.example.beautifuldecor.block.FreightRailBlock;
import com.example.beautifuldecor.block.FuelBarrelBlock;
import com.example.beautifuldecor.block.FuelPumpBlock;
import com.example.beautifuldecor.block.GarageDoorBlock;
import com.example.beautifuldecor.block.HingedDoorBlock;
import com.example.beautifuldecor.block.HorizontalConsoleBlock;
import com.example.beautifuldecor.block.HsDesktopBlock;
import com.example.beautifuldecor.block.KitchenDrawersBlock;
import com.example.beautifuldecor.block.LaptopBlock;
import com.example.beautifuldecor.block.LightSwitchBlock;
import com.example.beautifuldecor.block.LotteryBoothBlock;
import com.example.beautifuldecor.block.MechanicWorkshopBlock;
import com.example.beautifuldecor.block.MetalMeshBlock;
import com.example.beautifuldecor.block.MetroRailBlock;
import com.example.beautifuldecor.block.MicrophoneBlock;
import com.example.beautifuldecor.block.ModBlock;
import com.example.beautifuldecor.block.MountedLightBlock;
import com.example.beautifuldecor.block.NeonLightBlock;
import com.example.beautifuldecor.block.NeonPanelBlock;
import com.example.beautifuldecor.block.NightstandBlock;
import com.example.beautifuldecor.block.PaSpeakerBlock;
import com.example.beautifuldecor.block.PassengerRailBlock;
import com.example.beautifuldecor.block.PedestalFanBlock;
import com.example.beautifuldecor.block.PianoBlock;
import com.example.beautifuldecor.block.PianoStandBlock;
import com.example.beautifuldecor.block.PictureBlock;
import com.example.beautifuldecor.block.PipeBlock;
import com.example.beautifuldecor.block.PrinterBlock;
import com.example.beautifuldecor.block.RadioSpeakerBlock;
import com.example.beautifuldecor.block.RadioTableBlock;
import com.example.beautifuldecor.block.RadiolaBlock;
import com.example.beautifuldecor.block.RcCarBlock;
import com.example.beautifuldecor.block.RojoToroMinibarBlock;
import com.example.beautifuldecor.block.RotatingDecorativeBlock;
import com.example.beautifuldecor.block.SecurityCameraBlock;
import com.example.beautifuldecor.block.SecurityMonitorBlock;
import com.example.beautifuldecor.block.ShapedFacingBlock;
import com.example.beautifuldecor.block.SignPostBlock;
import com.example.beautifuldecor.block.SlideRampBlock;
import com.example.beautifuldecor.block.SofaBlock;
import com.example.beautifuldecor.block.StationControllerBlock;
import com.example.beautifuldecor.block.TableBlock;
import com.example.beautifuldecor.block.TallLampBlock;
import com.example.beautifuldecor.block.TelevisionBlock;
import com.example.beautifuldecor.block.ToggleBlock;
import com.example.beautifuldecor.block.ToiletPaperBlock;
import com.example.beautifuldecor.block.TollBoothBlock;
import com.example.beautifuldecor.block.TollMechanismBlock;
import com.example.beautifuldecor.block.TrafficLightBlock;
import com.example.beautifuldecor.block.VehicleLightBlock;
import com.example.beautifuldecor.block.VendingMachineBlock;
import com.example.beautifuldecor.block.WideRailBlock;
import com.example.beautifuldecor.block.WiiConsoleBlock;
import com.example.beautifuldecor.block.WritingDeskBlock;
import com.example.beautifuldecor.block.XboxSeriesSBlock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "beautifuldecor");
   public static final RegistryObject<Block> WOODEN_TABLE = BLOCKS.register(
      "wooden_table", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> WOODEN_CHAIR = BLOCKS.register(
      "wooden_chair",
      () -> new ModBlock(
         Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_(),
         Shapes.m_83048_(0.1, 0.0, 0.1, 0.9, 0.6, 0.9),
         true,
         0.45
      )
   );
   public static final RegistryObject<Block> SOFA_RED = BLOCKS.register(
      "sofa_red", () -> new SofaBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(1.5F).m_60918_(SoundType.f_56745_).m_60955_())
   );
   public static final RegistryObject<Block> SOFA_BLUE = BLOCKS.register(
      "sofa_blue", () -> new SofaBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(1.5F).m_60918_(SoundType.f_56745_).m_60955_())
   );
   public static final RegistryObject<Block> CEILING_LIGHT = BLOCKS.register(
      "ceiling_light",
      () -> new ModBlock(
         Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60953_(state -> 15).m_60955_(),
         Shapes.m_83048_(0.125, 0.625, 0.125, 0.875, 1.0, 0.875)
      )
   );
   public static final RegistryObject<Block> WALL_LIGHT = BLOCKS.register(
      "wall_light",
      () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60953_(state -> 12).m_60955_())
   );
   public static final RegistryObject<Block> FLOOR_LAMP = BLOCKS.register(
      "floor_lamp",
      () -> new ModBlock(
         Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60953_(state -> 14).m_60955_(),
         Shapes.m_83048_(0.1875, 0.0, 0.1875, 0.8125, 0.953125, 0.8125)
      )
   );
   public static final RegistryObject<Block> TELEVISION = BLOCKS.register(
      "television",
      () -> new TelevisionBlock(
         Properties.m_284310_()
            .m_284180_(MapColor.f_283906_)
            .m_60978_(2.5F)
            .m_60918_(SoundType.f_56743_)
            .m_60953_(state -> state.m_61143_(TelevisionBlock.ON) ? 4 : 0)
            .m_60955_()
      )
   );
   public static final RegistryObject<Block> WII_CONSOLE = BLOCKS.register(
      "wii_console",
      () -> new WiiConsoleBlock(
         Properties.m_284310_()
            .m_284180_(MapColor.f_283906_)
            .m_60978_(2.0F)
            .m_60918_(SoundType.f_56743_)
            .m_60953_(state -> state.m_61143_(WiiConsoleBlock.PHASE) == 2 ? 8 : (state.m_61143_(WiiConsoleBlock.PHASE) == 1 ? 3 : 0))
            .m_60955_()
      )
   );
   public static final RegistryObject<Block> KITCHEN_COUNTER = BLOCKS.register(
      "kitchen_counter", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(3.0F).m_60918_(SoundType.f_56742_).m_60955_())
   );
   public static final RegistryObject<Block> SINK = BLOCKS.register(
      "sink",
      () -> new ModBlock(
         Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(2.0F).m_60918_(SoundType.f_56742_).m_60955_(),
         Shapes.m_83124_(
            Shapes.m_83048_(0.25, 0.0, 0.25, 0.75, 0.5, 0.75),
            new VoxelShape[]{Shapes.m_83048_(0.0625, 0.4375, 0.0625, 0.9375, 0.625, 0.9375), Shapes.m_83048_(0.375, 0.625, 0.6875, 0.625, 0.875, 0.9375)}
         )
      )
   );
   public static final RegistryObject<Block> SHOWER = BLOCKS.register(
      "shower",
      () -> new ModBlock(
         Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
         Shapes.m_83048_(0.1, 0.0, 0.1, 0.9, 1.5, 0.9),
         true,
         0.05
      )
   );
   public static final RegistryObject<Block> CEILING_SHOWER = BLOCKS.register(
      "ceiling_shower",
      () -> new CeilingShowerBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
   );
   public static final RegistryObject<Block> TOILET_PAPER = BLOCKS.register(
      "toilet_paper", () -> new ToiletPaperBlock(Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(0.5F).m_60918_(SoundType.f_56745_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_VALLEY_DAWN = BLOCKS.register(
      "painting_valley_dawn",
      () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_POLICE_CHASE = BLOCKS.register(
      "painting_police_chase",
      () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_CIRCUIT_AERIAL = BLOCKS.register(
      "painting_circuit_aerial",
      () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_ROJOTORO = BLOCKS.register(
      "painting_rojotoro", () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_POLISIA = BLOCKS.register(
      "painting_polisia", () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_AGUACERO = BLOCKS.register(
      "painting_aguacero", () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_HSNEWS = BLOCKS.register(
      "painting_hsnews", () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> ROJOTORO_MINIBAR = BLOCKS.register(
      "rojotoro_minibar",
      () -> new RojoToroMinibarBlock(Properties.m_284310_().m_284180_(MapColor.f_283913_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_SPOTIFLY = BLOCKS.register(
      "painting_spotifly", () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> RADIOLA = BLOCKS.register(
      "radiola", () -> new RadiolaBlock(Properties.m_284310_().m_284180_(MapColor.f_283889_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_LOTERIA = BLOCKS.register(
      "painting_loteria", () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> LOTTERY_BOOTH = BLOCKS.register(
      "lottery_booth", () -> new LotteryBoothBlock(Properties.m_284310_().m_284180_(MapColor.f_283784_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
   );
   public static final RegistryObject<Block> CASH_REGISTER = BLOCKS.register(
      "cash_register", () -> new CashRegisterBlock(Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
   );
   public static final RegistryObject<Block> PAINTING_BURGUERREINO = BLOCKS.register(
      "painting_burguerreino",
      () -> new PictureBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.5F).m_60918_(SoundType.f_56736_).m_60955_())
   );
   public static final RegistryObject<Block> BURGUER_COUNTER = BLOCKS.register(
      "burguer_counter",
      () -> new BurguerCounterBlock(Properties.m_284310_().m_284180_(MapColor.f_283750_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
   );
   public static final RegistryObject<Block> BURGUER_CROWN = BLOCKS.register(
      "burguer_crown",
      () -> new ModBlock(
         Properties.m_284310_().m_284180_(MapColor.f_283757_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60955_(),
         ModBlock.m_49796_(1.0, 0.0, 5.0, 15.0, 13.0, 11.0)
      )
   );
   public static final Map<String, RegistryObject<Block>> ROAD = new LinkedHashMap<>();
   public static final String[] ROAD_BASES = new String[]{"black", "dark_gray", "light_gray"};
   public static final String[] ROAD_MARKS = new String[]{"crosswalk", "line_double_yellow", "line_yellow", "line_white", "bus_stop"};
   public static final RegistryObject<Block> ESCALATOR_STEPS_WHITE;
   public static final RegistryObject<Block> ESCALATOR_STEPS_SILVER;
   public static final RegistryObject<Block> ESCALATOR_STEPS_BLACK;
   public static final RegistryObject<Block> ESCALATOR_RAMP_WHITE;
   public static final RegistryObject<Block> ESCALATOR_RAMP_SILVER;
   public static final RegistryObject<Block> ESCALATOR_RAMP_BLACK;
   public static final RegistryObject<Block> VENDING_KOKA;
   public static final RegistryObject<Block> VENDING_AZULON;
   public static final RegistryObject<Block> PLANT_POT;
   public static final RegistryObject<Block> DECORATIVE_VASE;
   public static final RegistryObject<Block> BOOKSHELF_DECOR;
   public static final RegistryObject<Block> ROUND_BULB;
   public static final RegistryObject<Block> NIGHT_LAMP;
   public static final RegistryObject<Block> DESK_LAMP;
   public static final RegistryObject<Block> NIGHTSTAND;
   public static final RegistryObject<Block> BED_WHITE;
   public static final RegistryObject<Block> BED_BLUE;
   public static final RegistryObject<Block> BATHTUB;
   public static final RegistryObject<Block> MODERN_CHAIR;
   public static final RegistryObject<Block> BED_PINK;
   public static final RegistryObject<Block> BED_GREEN;
   public static final RegistryObject<Block> PICNIC_RUG;
   public static final RegistryObject<Block> DISHWASHER;
   public static final RegistryObject<Block> WASHING_MACHINE;
   public static final RegistryObject<Block> MICROWAVE;
   public static final RegistryObject<Block> STOVE;
   public static final RegistryObject<Block> PICNIC_BASKET;
   public static final RegistryObject<Block> GLASS_RED;
   public static final RegistryObject<Block> GLASS_BLUE;
   public static final RegistryObject<Block> GLASS_GREEN;
   public static final RegistryObject<Block> GLASS_YELLOW;
   public static final RegistryObject<Block> GLASS_SLIDING_DOOR;
   public static final RegistryObject<Block> WOODEN_DOOR_METAL;
   public static final RegistryObject<Block> GLASS_DOOR;
   public static final RegistryObject<Block> METAL_DOOR_BLACK;
   public static final RegistryObject<Block> CIRCULAR_BULB;
   public static final RegistryObject<Block> CEILING_LIGHT_SQUARE;
   public static final RegistryObject<Block> CEILING_LIGHT_ROUND;
   public static final RegistryObject<Block> CEILING_BULB;
   public static final RegistryObject<Block> OFFICE_LED_PANEL;
   public static final RegistryObject<Block> ROUND_LED_PANEL;
   public static final RegistryObject<Block> WAREHOUSE_LIGHT;
   public static final RegistryObject<Block> WALL_SWITCH;
   public static final RegistryObject<Block> TRAFFIC_LIGHT;
   public static final RegistryObject<Block> STREET_LAMP;
   public static final RegistryObject<Block> TALL_LAMP_LED_1;
   public static final RegistryObject<Block> TALL_LAMP_LED_2;
   public static final RegistryObject<Block> TALL_LAMP_AMBER_1;
   public static final RegistryObject<Block> TALL_LAMP_AMBER_2;
   public static final RegistryObject<Block> DIVING_BOARD;
   public static final RegistryObject<Block> METAL_MESH;
   public static final RegistryObject<Block> EMPANADA_CART;
   public static final RegistryObject<Block> FLOWER_VASE;
   public static final RegistryObject<Block> TOILET;
   public static final RegistryObject<Block> CURTAIN_RED;
   public static final RegistryObject<Block> CURTAIN_BLUE;
   public static final RegistryObject<Block> CURTAIN_WHITE;
   public static final RegistryObject<Block> CURTAIN_GREEN;
   public static final RegistryObject<Block> WINDOW_CLEAR;
   public static final RegistryObject<Block> WINDOW_BLUE;
   public static final RegistryObject<Block> WINDOW_TINTED;
   public static final RegistryObject<Block> WINDOW_GREEN;
   public static final RegistryObject<Block> WINDOW_DARK;
   public static final RegistryObject<Block> REFINED_OAK_PLANKS;
   public static final RegistryObject<Block> OAK_PARQUET;
   public static final RegistryObject<Block> MINI_FIESTA;
   public static final RegistryObject<Block> DOG_DOOR;
   public static final RegistryObject<Block> CONCRETE_RAMP_WHITE;
   public static final RegistryObject<Block> CONCRETE_RAMP_ORANGE;
   public static final RegistryObject<Block> CONCRETE_RAMP_MAGENTA;
   public static final RegistryObject<Block> CONCRETE_RAMP_LIGHT_BLUE;
   public static final RegistryObject<Block> CONCRETE_RAMP_YELLOW;
   public static final RegistryObject<Block> CONCRETE_RAMP_LIME;
   public static final RegistryObject<Block> CONCRETE_RAMP_PINK;
   public static final RegistryObject<Block> CONCRETE_RAMP_GRAY;
   public static final RegistryObject<Block> CONCRETE_RAMP_LIGHT_GRAY;
   public static final RegistryObject<Block> CONCRETE_RAMP_CYAN;
   public static final RegistryObject<Block> CONCRETE_RAMP_PURPLE;
   public static final RegistryObject<Block> CONCRETE_RAMP_BLUE;
   public static final RegistryObject<Block> CONCRETE_RAMP_BROWN;
   public static final RegistryObject<Block> CONCRETE_RAMP_GREEN;
   public static final RegistryObject<Block> CONCRETE_RAMP_RED;
   public static final RegistryObject<Block> CONCRETE_RAMP_BLACK;
   public static final RegistryObject<Block> FENCE_METAL;
   public static final RegistryObject<Block> FENCE_ALUMINUM;
   public static final RegistryObject<Block> FENCE_CARBON;
   public static final RegistryObject<Block> FENCE_STEEL;
   public static final RegistryObject<Block> FENCE_GOLD;
   public static final RegistryObject<Block> SIGN_STOP;
   public static final RegistryObject<Block> SIGN_NO_PARKING;
   public static final RegistryObject<Block> SIGN_TURN_LEFT;
   public static final RegistryObject<Block> SIGN_TURN_RIGHT;
   public static final RegistryObject<Block> SIGN_PEDESTRIAN;
   public static final RegistryObject<Block> PLATE_BURGER;
   public static final RegistryObject<Block> PLATE_HOTDOG;
   public static final RegistryObject<Block> PLATE_PIZZA;
   public static final RegistryObject<Block> PLATE_RICE;
   public static final RegistryObject<Block> PLATE_SUSHI;
   public static final RegistryObject<Block> PLATE_CHICKEN;
   public static final RegistryObject<Block> PLATE_FRIES;
   public static final RegistryObject<Block> PRINTER;
   public static final RegistryObject<Block> DOG_BED_PINK;
   public static final RegistryObject<Block> DOG_BED_BLUE;
   public static final RegistryObject<Block> DOG_BED_GRAY;
   public static final RegistryObject<Block> MINI_F150;
   public static final RegistryObject<Block> MINI_MUSTANG;
   public static final RegistryObject<Block> XBOX_360;
   public static final RegistryObject<Block> NINTENDO_SWITCH;
   public static final RegistryObject<Block> BARREL_GASOLINE;
   public static final RegistryObject<Block> BARREL_WATER;
   public static final RegistryObject<Block> BARREL_DIESEL;
   public static final RegistryObject<Block> BARREL_OIL;
   public static final RegistryObject<Block> BARREL_AVIATION;
   public static final RegistryObject<Block> FUEL_PUMP;
   public static final RegistryObject<Block> PIPE_IRON;
   public static final RegistryObject<Block> PIPE_STEEL;
   public static final RegistryObject<Block> PIPE_ALUMINUM;
   public static final RegistryObject<Block> CONVEYOR_BELT;
   public static final RegistryObject<Block> XBOX_ONE;
   public static final RegistryObject<Block> KINECT_SENSOR;
   public static final RegistryObject<Block> HS_LAPTOP;
   public static final RegistryObject<Block> HS_DESKTOP;
   public static final Map<String, RegistryObject<Block>> HS_DESKTOPS;
   public static final RegistryObject<Block> DRONE;
   public static final RegistryObject<Block> RC_CAR;
   public static final RegistryObject<Block> OFFICE_CHAIR;
   public static final RegistryObject<Block> BAR_STOOL;
   public static final Map<String, RegistryObject<Block>> NEON_BARS;
   public static final RegistryObject<Block> MINI_FERRARI;
   public static final RegistryObject<Block> MINI_GOLF;
   public static final RegistryObject<Block> MINI_MUSTANG_CLASSIC;
   public static final RegistryObject<Block> XBOX_SERIES_S;
   public static final String[] SLIDE_COLORS;
   public static final Map<String, RegistryObject<Block>> SLIDES;
   public static final String[] WOODS;
   public static final Map<String, RegistryObject<Block>> CHAIRS;
   public static final Map<String, RegistryObject<Block>> SOFAS;
   public static final Map<String, RegistryObject<Block>> NIGHTSTANDS;
   public static final Map<String, RegistryObject<Block>> PEDESTAL_TABLES;
   public static final Map<String, RegistryObject<Block>> TABLES;
   public static final Map<String, RegistryObject<Block>> DESKS;
   public static final Map<String, RegistryObject<Block>> SHELF_TABLES;
   public static final Map<String, RegistryObject<Block>> FANS;
   public static final Map<String, RegistryObject<Block>> PEDESTAL_FANS;
   public static final Map<String, RegistryObject<Block>> TVS;
   public static final RegistryObject<Block> DESK_LAMP_FLEXO;
   public static final Map<String, RegistryObject<Block>> CEILING_FANS;
   public static final String[][] BED_COMBOS;
   public static final Map<String, RegistryObject<Block>> DOUBLE_BEDS;
   public static final String[] METAL_SHELF_TYPES;
   public static final Map<String, RegistryObject<Block>> SHELVES;
   public static final RegistryObject<Block> SIGN_NO_TRUCKS;
   public static final String[] CARPET_STRIPES;
   public static final String[] CARPET_CHECKERS;
   public static final Map<String, RegistryObject<Block>> CARPETS;
   public static final String[] DOORBELL_COLORS;
   public static final Map<String, RegistryObject<Block>> DOORBELLS;
   public static final Map<String, RegistryObject<Block>> KITCHENWARE;
   public static final String[] STOVE_COLORS;
   public static final String[] MICROWAVE_COLORS;
   public static final String[] KITCHEN_SINK_COLORS;
   public static final Map<String, RegistryObject<Block>> KITCHEN_APPLIANCES;
   public static final Map<String, RegistryObject<Block>> CUTLERY;
   public static final Map<String, RegistryObject<Block>> PIANOS;
   public static final String[] CONCRETE_COLORS;
   public static final Map<String, RegistryObject<Block>> STAIRS;
   public static final String[] WASHBASIN_COLORS;
   public static final String[] WASHBASIN_DESIGNS;
   public static final Map<String, RegistryObject<Block>> WASHBASINS;
   public static final Map<String, RegistryObject<Block>> CRATES;
   public static final Map<String, RegistryObject<Block>> BUGERATI;
   public static final String[] CRATE_IDS;
   public static final String[] BUGERATI_NEON_SHAPES;
   public static final String[] BUGERATI_NEON_COLORS;
   public static final String[] BUGERATI_CHANDELIER_FINISHES;
   public static final RegistryObject<Block> COLD_ROOM;
   public static final RegistryObject<Block> GARAGE_DOOR;
   public static final Map<String, RegistryObject<Block>> KITCHEN_DRAWERS;
   public static final RegistryObject<Block> TOOLBOX_OPEN;
   public static final Map<String, RegistryObject<Block>> AD_SCREENS;
   public static final RegistryObject<Block> MICROPHONE;
   public static final RegistryObject<Block> PA_SPEAKER;
   public static final RegistryObject<Block> RADIO_TABLE;
   public static final RegistryObject<Block> RADIO_SPEAKER;
   public static final RegistryObject<Block> SECURITY_CAMERA_BLACK;
   public static final RegistryObject<Block> SECURITY_CAMERA_WHITE;
   public static final RegistryObject<Block> SECURITY_MONITOR;
   public static final RegistryObject<Block> SECURITY_SCREEN;
   public static final RegistryObject<Block> FREIGHT_RAIL;
   public static final RegistryObject<Block> METRO_RAIL;
   public static final RegistryObject<Block> PASSENGER_RAIL;
   public static final RegistryObject<Block> ELEVATOR_CONTROLLER;
   public static final RegistryObject<Block> WIDE_FREIGHT_RAIL;
   public static final RegistryObject<Block> WIDE_PASSENGER_RAIL;
   public static final RegistryObject<Block> WIDE_METRO_RAIL;
   public static final RegistryObject<Block> VEHICLE_LIGHT;
   public static final RegistryObject<Block> DEPOT_CONTROLLER;
   public static final RegistryObject<Block> STATION_CONTROLLER;
   public static final RegistryObject<Block> CROSSING_DETECTOR;
   public static final RegistryObject<Block> CROSSING_POST;
   public static final RegistryObject<Block> CROSSING_MECHANISM;
   public static final RegistryObject<Block> CROSSING_LIGHT;
   public static final RegistryObject<Block> CROSSING_BARRIER;
   public static final RegistryObject<Block> TOLL_BOOTH;
   public static final RegistryObject<Block> TOLL_MECHANISM;
   public static final RegistryObject<Block> CARWASH_BUTTON;
   public static final RegistryObject<Block> CARWASH_MOTOR;
   public static final RegistryObject<Block> CARWASH_SPONGE;
   public static final RegistryObject<Block> CARWASH_SPRAYER;
   public static final RegistryObject<Block> MECHANIC_WORKSHOP;
   public static final RegistryObject<Block> ELEVATOR_DISPLAY;
   public static final RegistryObject<Block> ELEVATOR_DOOR;

   private static void registerDoubleBed(String name) {
      DOUBLE_BEDS.put(
         name,
         BLOCKS.register(
            name, () -> new DoubleBedBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(1.5F).m_60918_(SoundType.f_56745_).m_60955_())
         )
      );
   }

   private static void registerShelf(String name, SoundType sound, MapColor color, float strength) {
      SHELVES.put(
         name,
         BLOCKS.register(
            name,
            () -> new ShapedFacingBlock(
               Properties.m_284310_().m_284180_(color).m_60913_(strength, 3.0F).m_60918_(sound).m_60955_(), Shapes.m_83048_(0.0, 0.0, 0.25, 1.0, 1.0, 1.0)
            )
         )
      );
   }

   private static void registerCarpet(String name) {
      CARPETS.put(
         name,
         BLOCKS.register(
            name,
            () -> new ShapedFacingBlock(
               Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.1F).m_60918_(SoundType.f_56745_).m_60955_(),
               Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.0625, 1.0)
            )
         )
      );
   }

   private static void registerKitchenware(String name, VoxelShape northShape, SoundType sound) {
      KITCHENWARE.put(
         name,
         BLOCKS.register(
            name, () -> new ShapedFacingBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60913_(1.0F, 2.0F).m_60918_(sound).m_60955_(), northShape)
         )
      );
   }

   private static Properties applianceProps() {
      return Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60913_(3.0F, 4.0F).m_60918_(SoundType.f_56743_).m_60955_();
   }

   private static void registerOpenable(String name, VoxelShape northShape, float pitch) {
      KITCHEN_APPLIANCES.put(name, BLOCKS.register(name, () -> new ApplianceDoorBlock(applianceProps(), northShape, pitch)));
   }

   private static void registerCutlery(String name, VoxelShape northShape) {
      CUTLERY.put(
         name,
         BLOCKS.register(
            name,
            () -> new ShapedFacingBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(0.2F).m_60918_(SoundType.f_56743_).m_60955_(), northShape)
         )
      );
   }

   private static Block vanillaBlock(String path) {
      return (Block)BuiltInRegistries.f_256975_.m_7745_(new ResourceLocation("minecraft", path));
   }

   private static void registerStairs(String name, String vanillaBase) {
      STAIRS.put(name, BLOCKS.register(name, () -> new StairBlock(() -> vanillaBlock(vanillaBase).m_49966_(), Properties.m_60926_(vanillaBlock(vanillaBase)))));
   }

   private static VoxelShape washbasinShape(String design) {
      return switch (design) {
         case "pedestal" -> Shapes.m_83110_(ModBlock.m_49796_(4.5, 0.0, 5.5, 11.5, 9.0, 12.5), ModBlock.m_49796_(2.0, 8.5, 2.5, 14.0, 15.8, 15.0));
         case "wall" -> ModBlock.m_49796_(2.0, 4.5, 5.0, 14.0, 16.0, 16.0);
         default -> Shapes.m_83110_(ModBlock.m_49796_(0.0, 0.0, 2.0, 16.0, 13.0, 16.0), ModBlock.m_49796_(4.0, 13.0, 5.0, 12.0, 16.0, 15.5));
      };
   }

   private static Properties bugeratiLampProps() {
      return Properties.m_284310_()
         .m_284180_(MapColor.f_283906_)
         .m_60978_(1.0F)
         .m_60918_(SoundType.f_56743_)
         .m_60953_(state -> state.m_61143_(ToggleBlock.OPEN) ? 14 : 0)
         .m_60955_();
   }

   private static void registerBugeratiLamp(String name, VoxelShape northShape) {
      BUGERATI.put(name, BLOCKS.register(name, () -> new BugeratiLampBlock(bugeratiLampProps(), northShape)));
   }

   private static void registerBugeratiNeon(String name) {
      BUGERATI.put(
         name,
         BLOCKS.register(
            name,
            () -> new NeonPanelBlock(
               Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(0.5F).m_60918_(SoundType.f_56744_).m_60953_(state -> 13).m_60955_()
            )
         )
      );
   }

   public static void register(IEventBus eventBus) {
      BLOCKS.register(eventBus);
   }

   static {
      for (String mark : ROAD_MARKS) {
         for (String base : ROAD_BASES) {
            String id = "road_" + mark + "_" + base;
            ROAD.put(
               id,
               BLOCKS.register(
                  id,
                  () -> new ShapedFacingBlock(
                     Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60913_(1.8F, 6.0F).m_60918_(SoundType.f_56742_).m_60999_(), Shapes.m_83144_()
                  )
               )
            );
         }
      }

      ESCALATOR_STEPS_WHITE = BLOCKS.register(
         "escalator_steps_white",
         () -> new EscalatorBlock(Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      ESCALATOR_STEPS_SILVER = BLOCKS.register(
         "escalator_steps_silver",
         () -> new EscalatorBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      ESCALATOR_STEPS_BLACK = BLOCKS.register(
         "escalator_steps_black",
         () -> new EscalatorBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      ESCALATOR_RAMP_WHITE = BLOCKS.register(
         "escalator_ramp_white",
         () -> new EscalatorBlock(Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      ESCALATOR_RAMP_SILVER = BLOCKS.register(
         "escalator_ramp_silver",
         () -> new EscalatorBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      ESCALATOR_RAMP_BLACK = BLOCKS.register(
         "escalator_ramp_black",
         () -> new EscalatorBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      VENDING_KOKA = BLOCKS.register(
         "vending_koka",
         () -> new VendingMachineBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283913_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(s -> 9),
            "koka",
            List.of(
               new VendingMachineBlock.Product(() -> (Item)ModItems.KOKA_CAN.get(), 1, "item.beautifuldecor.koka_can"),
               new VendingMachineBlock.Product(() -> (Item)ModItems.KOKA_BOTTLE.get(), 2, "item.beautifuldecor.koka_bottle")
            )
         )
      );
      VENDING_AZULON = BLOCKS.register(
         "vending_azulon",
         () -> new VendingMachineBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283743_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(s -> 9),
            "azulon",
            List.of(
               new VendingMachineBlock.Product(() -> (Item)ModItems.AZULON_CAN.get(), 1, "item.beautifuldecor.azulon_can"),
               new VendingMachineBlock.Product(() -> (Item)ModItems.AZULON_BOTTLE.get(), 2, "item.beautifuldecor.azulon_bottle")
            )
         )
      );
      PLANT_POT = BLOCKS.register(
         "plant_pot", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(1.0F).m_60918_(SoundType.f_56742_).m_60955_())
      );
      DECORATIVE_VASE = BLOCKS.register(
         "decorative_vase", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(1.0F).m_60918_(SoundType.f_56742_).m_60955_())
      );
      BOOKSHELF_DECOR = BLOCKS.register(
         "bookshelf_decor", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(2.0F).m_60918_(SoundType.f_56736_).m_60955_())
      );
      ROUND_BULB = BLOCKS.register(
         "round_bulb",
         () -> new MountedLightBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283808_)
               .m_60978_(0.5F)
               .m_60918_(SoundType.f_56744_)
               .m_60953_(state -> state.m_61143_(ToggleBlock.OPEN) ? 15 : 0)
               .m_60955_(),
            new AABB(0.28125, 0.25, 0.28125, 0.71875, 1.0, 0.71875),
            true
         )
      );
      NIGHT_LAMP = BLOCKS.register(
         "night_lamp",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60953_(state -> 12).m_60955_(),
            Shapes.m_83048_(0.1875, 0.0, 0.1875, 0.8125, 0.875, 0.8125)
         )
      );
      DESK_LAMP = BLOCKS.register(
         "desk_lamp",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60953_(state -> 13).m_60955_(),
            Shapes.m_83048_(0.125, 0.0, 0.125, 0.875, 0.875, 0.875)
         )
      );
      NIGHTSTAND = BLOCKS.register(
         "nightstand", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
      );
      BED_WHITE = BLOCKS.register(
         "bed_white",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(1.5F).m_60918_(SoundType.f_56745_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.5625, 2.0),
            true,
            0.5
         )
      );
      BED_BLUE = BLOCKS.register(
         "bed_blue",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(1.5F).m_60918_(SoundType.f_56745_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.5625, 2.0),
            true,
            0.5
         )
      );
      BATHTUB = BLOCKS.register(
         "bathtub",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(2.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83124_(
               ModBlock.m_49796_(0.5, 0.0, 1.0, 15.5, 1.5, 31.0),
               new VoxelShape[]{
                  ModBlock.m_49796_(0.5, 1.5, 1.0, 15.5, 8.0, 2.5),
                  ModBlock.m_49796_(0.5, 1.5, 29.5, 15.5, 8.0, 31.0),
                  ModBlock.m_49796_(0.5, 1.5, 2.5, 2.5, 8.0, 29.5),
                  ModBlock.m_49796_(13.5, 1.5, 2.5, 15.5, 8.0, 29.5)
               }
            )
         )
      );
      MODERN_CHAIR = BLOCKS.register(
         "modern_chair", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
      );
      BED_PINK = BLOCKS.register(
         "bed_pink",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(1.5F).m_60918_(SoundType.f_56745_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.5625, 2.0),
            true,
            0.5
         )
      );
      BED_GREEN = BLOCKS.register(
         "bed_green",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(1.5F).m_60918_(SoundType.f_56745_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.5625, 2.0),
            true,
            0.5
         )
      );
      PICNIC_RUG = BLOCKS.register(
         "picnic_rug",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.5F).m_60918_(SoundType.f_56745_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.0625, 1.0)
         )
      );
      DISHWASHER = BLOCKS.register(
         "dishwasher", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      WASHING_MACHINE = BLOCKS.register(
         "washing_machine",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0625, 0.0, 0.0625, 0.9375, 1.0, 0.9375)
         )
      );
      MICROWAVE = BLOCKS.register(
         "microwave",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.125, 0.0, 0.125, 0.875, 0.625, 0.875)
         )
      );
      STOVE = BLOCKS.register(
         "stove",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)
         )
      );
      PICNIC_BASKET = BLOCKS.register(
         "picnic_basket", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(1.0F).m_60918_(SoundType.f_56736_).m_60955_())
      );
      GLASS_RED = BLOCKS.register(
         "glass_red", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(0.3F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      GLASS_BLUE = BLOCKS.register(
         "glass_blue", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(0.3F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      GLASS_GREEN = BLOCKS.register(
         "glass_green", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(0.3F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      GLASS_YELLOW = BLOCKS.register(
         "glass_yellow", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(0.3F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      GLASS_SLIDING_DOOR = BLOCKS.register(
         "glass_sliding_door",
         () -> new ToggleBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(1.5F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      WOODEN_DOOR_METAL = BLOCKS.register(
         "wooden_door_metal",
         () -> new HingedDoorBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(2.5F).m_60918_(SoundType.f_56736_).m_60955_(), false)
      );
      GLASS_DOOR = BLOCKS.register(
         "glass_door",
         () -> new HingedDoorBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(1.5F).m_60918_(SoundType.f_56744_).m_60955_(), false)
      );
      METAL_DOOR_BLACK = BLOCKS.register(
         "metal_door_black",
         () -> new HingedDoorBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(), true)
      );
      CIRCULAR_BULB = BLOCKS.register(
         "circular_bulb",
         () -> new ToggleBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283808_)
               .m_60978_(0.5F)
               .m_60918_(SoundType.f_56744_)
               .m_60953_(s -> s.m_61143_(ToggleBlock.OPEN) ? 15 : 0)
               .m_60955_(),
            Shapes.m_83048_(0.25, 0.25, 0.25, 0.75, 1.0, 0.75),
            true
         )
      );
      CEILING_LIGHT_SQUARE = BLOCKS.register(
         "ceiling_light_square",
         () -> new ToggleBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(1.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60953_(s -> s.m_61143_(ToggleBlock.OPEN) ? 14 : 0)
               .m_60955_(),
            Shapes.m_83048_(0.125, 0.625, 0.125, 0.875, 1.0, 0.875),
            true
         )
      );
      CEILING_LIGHT_ROUND = BLOCKS.register(
         "ceiling_light_round",
         () -> new ToggleBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(1.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60953_(s -> s.m_61143_(ToggleBlock.OPEN) ? 14 : 0)
               .m_60955_(),
            Shapes.m_83048_(0.125, 0.625, 0.125, 0.875, 1.0, 0.875),
            true
         )
      );
      CEILING_BULB = BLOCKS.register(
         "ceiling_bulb",
         () -> new ToggleBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283808_)
               .m_60978_(0.5F)
               .m_60918_(SoundType.f_56744_)
               .m_60953_(state -> state.m_61143_(ToggleBlock.OPEN) ? 15 : 0)
               .m_60955_(),
            Shapes.m_83048_(0.25, 0.25, 0.25, 0.75, 1.0, 0.75),
            true
         )
      );
      OFFICE_LED_PANEL = BLOCKS.register(
         "office_led_panel",
         () -> new MountedLightBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(1.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60953_(state -> state.m_61143_(ToggleBlock.OPEN) ? 15 : 0)
               .m_60955_(),
            new AABB(0.0625, 0.6875, 0.0625, 0.9375, 1.0, 0.9375),
            false
         )
      );
      ROUND_LED_PANEL = BLOCKS.register(
         "round_led_panel",
         () -> new MountedLightBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(1.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60953_(state -> state.m_61143_(ToggleBlock.OPEN) ? 15 : 0)
               .m_60955_(),
            new AABB(0.0625, 0.75, 0.0625, 0.9375, 1.0, 0.9375),
            false
         )
      );
      WAREHOUSE_LIGHT = BLOCKS.register(
         "warehouse_light",
         () -> new MountedLightBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(1.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60953_(state -> state.m_61143_(ToggleBlock.OPEN) ? 15 : 0)
               .m_60955_(),
            new AABB(0.0, 0.78125, 0.25, 1.0, 1.0, 0.75),
            false
         )
      );
      WALL_SWITCH = BLOCKS.register(
         "wall_switch", () -> new LightSwitchBlock(Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(0.4F).m_60918_(SoundType.f_56742_).m_60955_())
      );
      TRAFFIC_LIGHT = BLOCKS.register(
         "traffic_light",
         () -> new TrafficLightBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(state -> {
               TrafficLightBlock.LightColor c = (TrafficLightBlock.LightColor)state.m_61143_(TrafficLightBlock.COLOR);
               return c == TrafficLightBlock.LightColor.RED ? 8 : (c == TrafficLightBlock.LightColor.YELLOW ? 10 : 12);
            })
         )
      );
      STREET_LAMP = BLOCKS.register(
         "street_lamp",
         () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(state -> 15))
      );
      TALL_LAMP_LED_1 = BLOCKS.register(
         "tall_lamp_led_1",
         () -> new TallLampBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(2.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(
                  state -> !state.m_61143_(TallLampBlock.LIT) || state.m_61143_(TallLampBlock.PART) != 6 && state.m_61143_(TallLampBlock.PART) != 8 ? 0 : 15
               ),
            false
         )
      );
      TALL_LAMP_LED_2 = BLOCKS.register(
         "tall_lamp_led_2",
         () -> new TallLampBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(2.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(
                  state -> !state.m_61143_(TallLampBlock.LIT) || state.m_61143_(TallLampBlock.PART) != 6 && state.m_61143_(TallLampBlock.PART) != 8 ? 0 : 15
               ),
            true
         )
      );
      TALL_LAMP_AMBER_1 = BLOCKS.register(
         "tall_lamp_amber_1",
         () -> new TallLampBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(2.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(
                  state -> !state.m_61143_(TallLampBlock.LIT) || state.m_61143_(TallLampBlock.PART) != 6 && state.m_61143_(TallLampBlock.PART) != 8 ? 0 : 15
               ),
            false
         )
      );
      TALL_LAMP_AMBER_2 = BLOCKS.register(
         "tall_lamp_amber_2",
         () -> new TallLampBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(2.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(
                  state -> !state.m_61143_(TallLampBlock.LIT) || state.m_61143_(TallLampBlock.PART) != 6 && state.m_61143_(TallLampBlock.PART) != 8 ? 0 : 15
               ),
            true
         )
      );
      DIVING_BOARD = BLOCKS.register(
         "diving_board",
         () -> new DivingBoardBlock(Properties.m_284310_().m_284180_(MapColor.f_283772_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      METAL_MESH = BLOCKS.register(
         "metal_mesh", () -> new MetalMeshBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      EMPANADA_CART = BLOCKS.register(
         "empanada_cart",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(2.5F).m_60918_(SoundType.f_56736_).m_60955_(),
            Shapes.m_83048_(-0.625, 0.0, 0.09375, 1.625, 1.875, 1.40625)
         )
      );
      FLOWER_VASE = BLOCKS.register(
         "flower_vase", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(1.0F).m_60918_(SoundType.f_56742_).m_60955_())
      );
      TOILET = BLOCKS.register(
         "toilet", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(2.0F).m_60918_(SoundType.f_56742_).m_60955_())
      );
      CURTAIN_RED = BLOCKS.register(
         "curtain_red", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.5F).m_60918_(SoundType.f_56745_).m_60955_())
      );
      CURTAIN_BLUE = BLOCKS.register(
         "curtain_blue", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.5F).m_60918_(SoundType.f_56745_).m_60955_())
      );
      CURTAIN_WHITE = BLOCKS.register(
         "curtain_white", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.5F).m_60918_(SoundType.f_56745_).m_60955_())
      );
      CURTAIN_GREEN = BLOCKS.register(
         "curtain_green", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.5F).m_60918_(SoundType.f_56745_).m_60955_())
      );
      WINDOW_CLEAR = BLOCKS.register(
         "window_clear", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(1.0F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      WINDOW_BLUE = BLOCKS.register(
         "window_blue", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(1.0F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      WINDOW_TINTED = BLOCKS.register(
         "window_tinted", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(1.0F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      WINDOW_GREEN = BLOCKS.register(
         "window_green", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(1.0F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      WINDOW_DARK = BLOCKS.register(
         "window_dark", () -> new ModBlock(Properties.m_284310_().m_284180_(MapColor.f_283808_).m_60978_(1.0F).m_60918_(SoundType.f_56744_).m_60955_())
      );
      REFINED_OAK_PLANKS = BLOCKS.register(
         "refined_oak_planks",
         () -> new RotatingDecorativeBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_))
      );
      OAK_PARQUET = BLOCKS.register(
         "oak_parquet",
         () -> new RotatingDecorativeBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_))
      );
      MINI_FIESTA = BLOCKS.register(
         "mini_fiesta",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.15625, 0.0, 0.10625, 0.84375, 0.40625, 0.89375)
         )
      );
      DOG_DOOR = BLOCKS.register(
         "dog_door",
         () -> new ToggleBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(1.5F).m_60918_(SoundType.f_56736_).m_60955_(), ToggleBlock.DOG_DOOR_SHAPE, false
         )
      );
      CONCRETE_RAMP_WHITE = BLOCKS.register(
         "concrete_ramp_white",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_ORANGE = BLOCKS.register(
         "concrete_ramp_orange",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_MAGENTA = BLOCKS.register(
         "concrete_ramp_magenta",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_LIGHT_BLUE = BLOCKS.register(
         "concrete_ramp_light_blue",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_YELLOW = BLOCKS.register(
         "concrete_ramp_yellow",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_LIME = BLOCKS.register(
         "concrete_ramp_lime",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_PINK = BLOCKS.register(
         "concrete_ramp_pink",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_GRAY = BLOCKS.register(
         "concrete_ramp_gray",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_LIGHT_GRAY = BLOCKS.register(
         "concrete_ramp_light_gray",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_CYAN = BLOCKS.register(
         "concrete_ramp_cyan",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_PURPLE = BLOCKS.register(
         "concrete_ramp_purple",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_BLUE = BLOCKS.register(
         "concrete_ramp_blue",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_BROWN = BLOCKS.register(
         "concrete_ramp_brown",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_GREEN = BLOCKS.register(
         "concrete_ramp_green",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_RED = BLOCKS.register(
         "concrete_ramp_red",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      CONCRETE_RAMP_BLACK = BLOCKS.register(
         "concrete_ramp_black",
         () -> new ConcreteRampBlock(Properties.m_284310_().m_284180_(MapColor.f_283947_).m_60978_(1.8F).m_60918_(SoundType.f_56742_).m_60999_())
      );
      FENCE_METAL = BLOCKS.register(
         "fence_metal",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03125, 0.0, 0.40625, 0.96875, 1.15625, 0.59375)
         )
      );
      FENCE_ALUMINUM = BLOCKS.register(
         "fence_aluminum",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03125, 0.0, 0.40625, 0.96875, 1.15625, 0.59375)
         )
      );
      FENCE_CARBON = BLOCKS.register(
         "fence_carbon",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03125, 0.0, 0.40625, 0.96875, 1.15625, 0.59375)
         )
      );
      FENCE_STEEL = BLOCKS.register(
         "fence_steel",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03125, 0.0, 0.40625, 0.96875, 1.15625, 0.59375)
         )
      );
      FENCE_GOLD = BLOCKS.register(
         "fence_gold",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03125, 0.0, 0.40625, 0.96875, 1.15625, 0.59375)
         )
      );
      SIGN_STOP = BLOCKS.register(
         "sign_stop", () -> new SignPostBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      SIGN_NO_PARKING = BLOCKS.register(
         "sign_no_parking",
         () -> new SignPostBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      SIGN_TURN_LEFT = BLOCKS.register(
         "sign_turn_left", () -> new SignPostBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      SIGN_TURN_RIGHT = BLOCKS.register(
         "sign_turn_right",
         () -> new SignPostBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      SIGN_PEDESTRIAN = BLOCKS.register(
         "sign_pedestrian",
         () -> new SignPostBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      PLATE_BURGER = BLOCKS.register(
         "plate_burger",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(0.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83048_(0.09375, 0.0, 0.09375, 0.90625, 0.25, 0.90625)
         )
      );
      PLATE_HOTDOG = BLOCKS.register(
         "plate_hotdog",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(0.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83048_(0.09375, 0.0, 0.09375, 0.90625, 0.25, 0.90625)
         )
      );
      PLATE_PIZZA = BLOCKS.register(
         "plate_pizza",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(0.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83048_(0.09375, 0.0, 0.09375, 0.90625, 0.25, 0.90625)
         )
      );
      PLATE_RICE = BLOCKS.register(
         "plate_rice",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(0.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83048_(0.09375, 0.0, 0.09375, 0.90625, 0.25, 0.90625)
         )
      );
      PLATE_SUSHI = BLOCKS.register(
         "plate_sushi",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(0.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83048_(0.09375, 0.0, 0.09375, 0.90625, 0.25, 0.90625)
         )
      );
      PLATE_CHICKEN = BLOCKS.register(
         "plate_chicken",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(0.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83048_(0.09375, 0.0, 0.09375, 0.90625, 0.25, 0.90625)
         )
      );
      PLATE_FRIES = BLOCKS.register(
         "plate_fries",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283744_).m_60978_(0.5F).m_60918_(SoundType.f_56742_).m_60955_(),
            Shapes.m_83048_(0.09375, 0.0, 0.09375, 0.90625, 0.25, 0.90625)
         )
      );
      PRINTER = BLOCKS.register(
         "printer", () -> new PrinterBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      DOG_BED_PINK = BLOCKS.register(
         "dog_bed_pink", () -> new DogBedBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.8F).m_60918_(SoundType.f_56745_).m_60955_())
      );
      DOG_BED_BLUE = BLOCKS.register(
         "dog_bed_blue", () -> new DogBedBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.8F).m_60918_(SoundType.f_56745_).m_60955_())
      );
      DOG_BED_GRAY = BLOCKS.register(
         "dog_bed_gray", () -> new DogBedBlock(Properties.m_284310_().m_284180_(MapColor.f_283930_).m_60978_(0.8F).m_60918_(SoundType.f_56745_).m_60955_())
      );
      MINI_F150 = BLOCKS.register(
         "mini_f150",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.2F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.5, 1.0)
         )
      );
      MINI_MUSTANG = BLOCKS.register(
         "mini_mustang",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.2F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.5, 1.0)
         )
      );
      XBOX_360 = BLOCKS.register(
         "xbox_360",
         () -> new HorizontalConsoleBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0625, 0.0, 0.0625, 0.9375, 0.4375, 0.9375),
            Shapes.m_83048_(0.0625, 0.0, 0.0625, 0.9375, 0.4375, 0.9375)
         )
      );
      NINTENDO_SWITCH = BLOCKS.register(
         "nintendo_switch",
         () -> new HorizontalConsoleBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.025, 0.0, 0.34375, 0.975, 0.40625, 0.65625),
            Shapes.m_83048_(0.34375, 0.0, 0.025, 0.65625, 0.40625, 0.975)
         )
      );
      BARREL_GASOLINE = BLOCKS.register(
         "barrel_gasoline",
         () -> new FuelBarrelBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0875, 0.0, 0.0875, 0.9125, 1.0, 0.9125),
            () -> (Fluid)ModFluids.GASOLINE.get()
         )
      );
      BARREL_WATER = BLOCKS.register(
         "barrel_water",
         () -> new FuelBarrelBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0875, 0.0, 0.0875, 0.9125, 1.0, 0.9125),
            () -> Fluids.f_76193_
         )
      );
      BARREL_DIESEL = BLOCKS.register(
         "barrel_diesel",
         () -> new FuelBarrelBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0875, 0.0, 0.0875, 0.9125, 1.0, 0.9125),
            () -> (Fluid)ModFluids.DIESEL.get()
         )
      );
      BARREL_OIL = BLOCKS.register(
         "barrel_oil",
         () -> new FuelBarrelBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0875, 0.0, 0.0875, 0.9125, 1.0, 0.9125),
            () -> (Fluid)ModFluids.OIL.get()
         )
      );
      BARREL_AVIATION = BLOCKS.register(
         "barrel_aviation",
         () -> new FuelBarrelBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0875, 0.0, 0.0875, 0.9125, 1.0, 0.9125),
            () -> (Fluid)ModFluids.AVIATION.get()
         )
      );
      FUEL_PUMP = BLOCKS.register(
         "fuel_pump", () -> new FuelPumpBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(3.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      PIPE_IRON = BLOCKS.register(
         "pipe_iron", () -> new PipeBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      PIPE_STEEL = BLOCKS.register(
         "pipe_steel", () -> new PipeBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      PIPE_ALUMINUM = BLOCKS.register(
         "pipe_aluminum", () -> new PipeBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      CONVEYOR_BELT = BLOCKS.register(
         "conveyor_belt",
         () -> new ConveyorBeltBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      XBOX_ONE = BLOCKS.register(
         "xbox_one",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.3, 1.0)
         )
      );
      KINECT_SENSOR = BLOCKS.register(
         "kinect_sensor",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.2F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.0, 0.2, 0.2, 1.0, 0.8, 0.8)
         )
      );
      HS_LAPTOP = BLOCKS.register(
         "hs_laptop", () -> new LaptopBlock(Properties.m_284310_().m_284180_(MapColor.f_283743_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      HS_DESKTOP = BLOCKS.register(
         "hs_desktop",
         () -> new HsDesktopBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283927_)
               .m_60978_(1.5F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(HsDesktopBlock.ON) ? 5 : 0)
         )
      );
      HS_DESKTOPS = new LinkedHashMap<>();

      for (String id : new String[]{"hs_desktop_retro", "hs_desktop_compact", "hs_desktop_amber", "hs_desktop_slim", "hs_desktop_gaming", "hs_desktop_dual"}) {
         HS_DESKTOPS.put(
            id,
            BLOCKS.register(
               id,
               () -> new HsDesktopBlock(
                  Properties.m_284310_()
                     .m_284180_(MapColor.f_283927_)
                     .m_60978_(1.5F)
                     .m_60918_(SoundType.f_56743_)
                     .m_60955_()
                     .m_60953_(state -> state.m_61143_(HsDesktopBlock.ON) ? 5 : 0),
                  HsDesktopBlock.variantShape(id)
               )
            )
         );
      }

      DRONE = BLOCKS.register("drone", DroneBlock::new);
      RC_CAR = BLOCKS.register("rc_car", RcCarBlock::new);
      OFFICE_CHAIR = BLOCKS.register(
         "office_chair",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283743_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.125, 0.0, 0.125, 0.875, 0.9375, 0.875),
            true,
            0.48
         )
      );
      BAR_STOOL = BLOCKS.register(
         "bar_stool",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283748_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83124_(
               ModBlock.m_49796_(2.0, 12.0, 2.0, 14.0, 15.0, 14.0),
               new VoxelShape[]{
                  ModBlock.m_49796_(3.0, 11.0, 3.0, 13.0, 13.0, 13.0),
                  ModBlock.m_49796_(7.0, 5.0, 7.0, 9.0, 12.0, 9.0),
                  ModBlock.m_49796_(2.0, 1.0, 2.0, 4.0, 12.0, 4.0),
                  ModBlock.m_49796_(12.0, 1.0, 2.0, 14.0, 12.0, 4.0),
                  ModBlock.m_49796_(2.0, 1.0, 12.0, 4.0, 12.0, 14.0),
                  ModBlock.m_49796_(12.0, 1.0, 12.0, 14.0, 12.0, 14.0),
                  ModBlock.m_49796_(3.0, 4.0, 2.0, 13.0, 5.0, 4.0),
                  ModBlock.m_49796_(3.0, 4.0, 12.0, 13.0, 5.0, 14.0),
                  ModBlock.m_49796_(2.0, 4.0, 3.0, 4.0, 5.0, 13.0),
                  ModBlock.m_49796_(12.0, 4.0, 3.0, 14.0, 5.0, 13.0)
               }
            ),
            true,
            0.76
         )
      );
      NEON_BARS = new LinkedHashMap<>();

      for (String color : NeonLightBlock.COLORS) {
         NEON_BARS.put(
            color,
            BLOCKS.register(
               "neon_bar_" + color,
               () -> new NeonLightBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(0.5F).m_60918_(SoundType.f_56744_).m_60953_(state -> 14).m_60955_()
               )
            )
         );
      }

      MINI_FERRARI = BLOCKS.register(
         "mini_ferrari",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.2F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03, 0.0, 0.0, 0.97, 0.4, 1.0)
         )
      );
      MINI_GOLF = BLOCKS.register(
         "mini_golf",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.2F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03, 0.0, 0.0, 0.97, 0.5, 1.0)
         )
      );
      MINI_MUSTANG_CLASSIC = BLOCKS.register(
         "mini_mustang_classic",
         () -> new ModBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.2F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83048_(0.03, 0.0, 0.0, 0.97, 0.45, 1.0)
         )
      );
      XBOX_SERIES_S = BLOCKS.register(
         "xbox_series_s",
         () -> new XboxSeriesSBlock(Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      SLIDE_COLORS = new String[]{
         "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
      };
      SLIDES = new LinkedHashMap<>();

      for (String color : SLIDE_COLORS) {
         SLIDES.put(
            color,
            BLOCKS.register(
               "slide_" + color,
               () -> new SlideRampBlock(
                  Properties.m_284310_()
                     .m_284180_(DyeColor.m_41057_(color, DyeColor.WHITE).m_284406_())
                     .m_60978_(1.5F)
                     .m_60918_(SoundType.f_56742_)
                     .m_60911_(0.98F)
                     .m_60955_()
               )
            )
         );
      }

      WOODS = new String[]{"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped"};
      CHAIRS = new LinkedHashMap<>();
      SOFAS = new LinkedHashMap<>();
      NIGHTSTANDS = new LinkedHashMap<>();

      for (String wood : WOODS) {
         CHAIRS.put(
            "chair_" + wood,
            BLOCKS.register(
               "chair_" + wood,
               () -> new ModBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_(),
                  Shapes.m_83048_(0.1, 0.0, 0.1, 0.9, 0.6, 0.9),
                  true,
                  0.52
               )
            )
         );
         SOFAS.put(
            "sofa_" + wood,
            BLOCKS.register(
               "sofa_" + wood, () -> new SofaBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(1.5F).m_60918_(SoundType.f_56736_).m_60955_())
            )
         );
         NIGHTSTANDS.put(
            "nightstand_" + wood,
            BLOCKS.register(
               "nightstand_" + wood,
               () -> new NightstandBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
            )
         );
      }

      PEDESTAL_TABLES = new LinkedHashMap<>();
      TABLES = new LinkedHashMap<>();
      DESKS = new LinkedHashMap<>();
      SHELF_TABLES = new LinkedHashMap<>();

      for (String wood : WOODS) {
         PEDESTAL_TABLES.put(
            "pedestal_table_" + wood,
            BLOCKS.register(
               "pedestal_table_" + wood,
               () -> new ModBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_(),
                  Shapes.m_83124_(
                     ModBlock.m_49796_(0.0, 13.0, 1.0, 16.0, 16.0, 15.0),
                     new VoxelShape[]{ModBlock.m_49796_(6.5, 1.5, 6.5, 9.5, 13.0, 9.5), ModBlock.m_49796_(3.0, 0.0, 3.0, 13.0, 1.5, 13.0)}
                  )
               )
            )
         );
         TABLES.put(
            "table_" + wood,
            BLOCKS.register(
               "table_" + wood,
               () -> new TableBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
            )
         );
         DESKS.put(
            "writing_desk_" + wood,
            BLOCKS.register(
               "writing_desk_" + wood,
               () -> new WritingDeskBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
            )
         );
         SHELF_TABLES.put(
            "shelf_table_" + wood,
            BLOCKS.register(
               "shelf_table_" + wood,
               () -> new ShapedFacingBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_(), Shapes.m_83144_()
               )
            )
         );
      }

      FANS = new LinkedHashMap<>();
      FANS.put(
         "fan_small",
         BLOCKS.register(
            "fan_small",
            () -> new FanBlock(
               Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60955_(),
               ModBlock.m_49796_(4.0, 0.0, 4.0, 12.0, 11.4, 11.0),
               1.6F
            )
         )
      );
      FANS.put(
         "fan_medium",
         BLOCKS.register(
            "fan_medium",
            () -> new FanBlock(
               Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(),
               ModBlock.m_49796_(3.5, 0.0, 3.5, 12.5, 16.0, 12.5),
               1.3F
            )
         )
      );
      FANS.put(
         "fan_large",
         BLOCKS.register(
            "fan_large",
            () -> new FanBlock(
               Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
               ModBlock.m_49796_(0.4, 0.0, 2.5, 15.6, 16.0, 13.5),
               0.9F
            )
         )
      );
      PEDESTAL_FANS = new LinkedHashMap<>();

      for (String id : new String[]{"pedestal_fan_white", "pedestal_fan_black", "pedestal_fan_retro"}) {
         PEDESTAL_FANS.put(
            id,
            BLOCKS.register(
               id, () -> new PedestalFanBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
            )
         );
      }

      TVS = new LinkedHashMap<>();
      TVS.put(
         "tv_modern",
         BLOCKS.register(
            "tv_modern",
            () -> new TelevisionBlock(
               Properties.m_284310_()
                  .m_284180_(MapColor.f_283906_)
                  .m_60978_(2.5F)
                  .m_60918_(SoundType.f_56743_)
                  .m_60953_(state -> state.m_61143_(TelevisionBlock.ON) ? 5 : 0)
                  .m_60955_(),
               Shapes.m_83110_(ModBlock.m_49796_(0.0, 4.5, 7.0, 16.0, 13.5, 9.2), ModBlock.m_49796_(3.0, 0.0, 6.0, 13.0, 4.5, 10.0))
            )
         )
      );
      TVS.put(
         "tv_crt",
         BLOCKS.register(
            "tv_crt",
            () -> new TelevisionBlock(
               Properties.m_284310_()
                  .m_284180_(MapColor.f_283906_)
                  .m_60978_(2.5F)
                  .m_60918_(SoundType.f_56743_)
                  .m_60953_(state -> state.m_61143_(TelevisionBlock.ON) ? 4 : 0)
                  .m_60955_(),
               Shapes.m_83124_(
                  ModBlock.m_49796_(1.0, 1.5, 3.0, 15.0, 13.5, 10.0),
                  new VoxelShape[]{ModBlock.m_49796_(3.0, 3.0, 10.0, 13.0, 12.0, 15.0), ModBlock.m_49796_(2.0, 0.0, 4.0, 14.0, 1.5, 12.0)}
               )
            )
         )
      );
      TVS.put(
         "tv_retro",
         BLOCKS.register(
            "tv_retro",
            () -> new TelevisionBlock(
               Properties.m_284310_()
                  .m_284180_(MapColor.f_283825_)
                  .m_60978_(2.5F)
                  .m_60918_(SoundType.f_56736_)
                  .m_60953_(state -> state.m_61143_(TelevisionBlock.ON) ? 3 : 0)
                  .m_60955_(),
               Shapes.m_83110_(ModBlock.m_49796_(1.0, 3.0, 3.0, 15.0, 14.0, 12.0), ModBlock.m_49796_(1.5, 0.0, 4.0, 14.5, 3.0, 11.5))
            )
         )
      );
      TVS.put(
         "tv_big",
         BLOCKS.register(
            "tv_big",
            () -> new BigTelevisionBlock(
               Properties.m_284310_()
                  .m_284180_(MapColor.f_283906_)
                  .m_60978_(3.0F)
                  .m_60918_(SoundType.f_56743_)
                  .m_60953_(state -> state.m_61143_(TelevisionBlock.ON) ? 6 : 0)
                  .m_60955_(),
               3,
               2
            )
         )
      );
      TVS.put(
         "tv_cinema",
         BLOCKS.register(
            "tv_cinema",
            () -> new BigTelevisionBlock(
               Properties.m_284310_()
                  .m_284180_(MapColor.f_283906_)
                  .m_60978_(3.0F)
                  .m_60918_(SoundType.f_56743_)
                  .m_60953_(state -> state.m_61143_(TelevisionBlock.ON) ? 6 : 0)
                  .m_60955_(),
               4,
               2
            )
         )
      );
      DESK_LAMP_FLEXO = BLOCKS.register(
         "desk_lamp_flexo",
         () -> new ToggleBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60978_(1.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60953_(s -> s.m_61143_(ToggleBlock.OPEN) ? 14 : 0)
               .m_60955_(),
            ModBlock.m_49796_(3.0, 0.0, 3.0, 12.0, 14.0, 11.0),
            true
         )
      );
      CEILING_FANS = new LinkedHashMap<>();

      for (String type : new String[]{"wood", "white", "black"}) {
         CEILING_FANS.put(
            "ceiling_fan_" + type,
            BLOCKS.register(
               "ceiling_fan_" + type,
               () -> new CeilingFanBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.0F).m_60918_(SoundType.f_56743_).m_60955_())
            )
         );
      }

      BED_COMBOS = new String[][]{
         {"red", "white"},
         {"blue", "white"},
         {"green", "white"},
         {"black", "white"},
         {"gray", "white"},
         {"pink", "white"},
         {"purple", "white"},
         {"light_blue", "white"},
         {"black", "red"},
         {"blue", "yellow"},
         {"red", "black"},
         {"gray", "light_gray"},
         {"lime", "green"},
         {"orange", "brown"},
         {"cyan", "blue"},
         {"magenta", "purple"}
      };
      DOUBLE_BEDS = new LinkedHashMap<>();

      for (String color : SLIDE_COLORS) {
         registerDoubleBed("bed_double_" + color);
      }

      for (String[] combo : BED_COMBOS) {
         registerDoubleBed("bed_double_" + combo[0] + "_" + combo[1]);
      }

      METAL_SHELF_TYPES = new String[]{"iron", "black", "gold", "copper"};
      SHELVES = new LinkedHashMap<>();

      for (String wood : WOODS) {
         registerShelf("shelf_" + wood, SoundType.f_56736_, MapColor.f_283825_, 2.0F);
      }

      for (String metal : METAL_SHELF_TYPES) {
         registerShelf("shelf_metal_" + metal, SoundType.f_56743_, MapColor.f_283906_, 2.5F);
      }

      SIGN_NO_TRUCKS = BLOCKS.register(
         "sign_no_trucks", () -> new SignPostBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      CARPET_STRIPES = new String[]{"blue", "pink", "mono"};
      CARPET_CHECKERS = new String[]{
         "white_black",
         "lightblue_darkblue",
         "red_white",
         "red_black",
         "pink_purple",
         "green_lime",
         "yellow_orange",
         "gray_lightgray",
         "cyan_blue",
         "brown_beige"
      };
      CARPETS = new LinkedHashMap<>();

      for (String key : CARPET_STRIPES) {
         registerCarpet("carpet_stripes_" + key);
      }

      for (String key : CARPET_CHECKERS) {
         registerCarpet("carpet_checker_" + key);
      }

      DOORBELL_COLORS = new String[]{"white", "light_gray", "dark_gray"};
      DOORBELLS = new LinkedHashMap<>();

      for (String color : DOORBELL_COLORS) {
         DOORBELLS.put(
            "doorbell_" + color,
            BLOCKS.register(
               "doorbell_" + color,
               () -> new DoorbellBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60978_(0.8F).m_60918_(SoundType.f_56743_).m_60955_(),
                  ModBlock.m_49796_(5.5, 4.0, 14.5, 10.5, 12.0, 16.0)
               )
            )
         );
      }

      KITCHENWARE = new LinkedHashMap<>();
      registerKitchenware("dish_rack_empty", ModBlock.m_49796_(1.0, 0.0, 3.0, 15.0, 5.6, 13.0), SoundType.f_56743_);
      registerKitchenware("dish_rack_plates", ModBlock.m_49796_(1.0, 0.0, 3.0, 15.0, 8.5, 13.0), SoundType.f_56743_);
      registerKitchenware("coffee_maker", ModBlock.m_49796_(2.5, 0.0, 3.0, 13.5, 13.5, 14.5), SoundType.f_56743_);
      registerKitchenware("orange_juicer", ModBlock.m_49796_(3.0, 0.0, 2.2, 13.0, 9.6, 13.0), SoundType.f_56743_);

      for (String pan : new String[]{"cast_iron", "stainless", "copper", "nonstick", "red"}) {
         registerKitchenware("frying_pan_" + pan, ModBlock.m_49796_(2.0, 0.0, 3.0, 16.0, 2.4, 13.0), SoundType.f_56743_);
         registerKitchenware(
            "pan_lid_" + pan.replace("nonstick", "glass"),
            ModBlock.m_49796_(2.5, 0.0, 2.5, 13.5, 4.3, 13.5),
            pan.equals("nonstick") ? SoundType.f_56744_ : SoundType.f_56743_
         );
      }

      STOVE_COLORS = new String[]{"light_gray", "dark_gray", "black", "white"};
      MICROWAVE_COLORS = new String[]{"white", "gray", "dark_gray", "black"};
      KITCHEN_SINK_COLORS = new String[]{"white", "light_gray", "dark_gray", "black"};
      KITCHEN_APPLIANCES = new LinkedHashMap<>();
      CUTLERY = new LinkedHashMap<>();

      for (String color : STOVE_COLORS) {
         registerOpenable("stove_oven_" + color, ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 14.0, 16.0), 0.9F);
         KITCHEN_APPLIANCES.put(
            "stove_cabinet_" + color,
            BLOCKS.register("stove_cabinet_" + color, () -> new ShapedFacingBlock(applianceProps(), ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 14.0, 16.0)))
         );
      }

      for (String color : KITCHEN_SINK_COLORS) {
         KITCHEN_APPLIANCES.put(
            "kitchen_sink_" + color,
            BLOCKS.register("kitchen_sink_" + color, () -> new ShapedFacingBlock(applianceProps(), ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 13.0, 16.0)))
         );
      }

      registerOpenable("kitchen_oven", ModBlock.m_49796_(0.0, 0.0, 0.0, 16.0, 16.0, 16.0), 0.8F);

      for (String color : MICROWAVE_COLORS) {
         registerOpenable("microwave_" + color, ModBlock.m_49796_(1.0, 0.0, 2.0, 15.0, 9.0, 14.0), 1.4F);
      }

      registerCutlery("cutlery_fork", ModBlock.m_49796_(6.0, 0.0, 1.0, 10.0, 1.0, 13.0));
      registerCutlery("cutlery_knife", ModBlock.m_49796_(6.5, 0.0, 1.5, 9.5, 1.0, 13.0));
      registerCutlery("cutlery_spoon", ModBlock.m_49796_(6.0, 0.0, 1.5, 10.0, 1.0, 13.0));
      registerCutlery("cutlery_set", ModBlock.m_49796_(2.5, 0.0, 1.0, 13.5, 1.0, 13.0));
      registerCutlery("cutlery_pack", ModBlock.m_49796_(5.0, 0.0, 2.4, 11.0, 2.0, 14.0));
      PIANOS = new LinkedHashMap<>();
      PIANOS.put(
         "piano",
         BLOCKS.register(
            "piano", () -> new PianoBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
         )
      );
      PIANOS.put(
         "piano_stand",
         BLOCKS.register(
            "piano_stand",
            () -> new PianoStandBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_).m_60955_())
         )
      );
      CONCRETE_COLORS = new String[]{
         "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
      };
      STAIRS = new LinkedHashMap<>();

      for (String wood : WOODS) {
         registerStairs("stairs_" + wood, wood + "_planks");
      }

      for (String color : CONCRETE_COLORS) {
         registerStairs("stairs_concrete_" + color, color + "_concrete");
      }

      registerStairs("stairs_smooth_quartz", "smooth_quartz");
      WASHBASIN_COLORS = new String[]{"white", "light_gray", "dark_gray", "black"};
      WASHBASIN_DESIGNS = new String[]{"pedestal", "wall", "vanity"};
      WASHBASINS = new LinkedHashMap<>();

      for (String design : WASHBASIN_DESIGNS) {
         for (String color : WASHBASIN_COLORS) {
            String name = "washbasin_" + design + "_" + color;
            WASHBASINS.put(
               name,
               BLOCKS.register(
                  name,
                  () -> new ShapedFacingBlock(
                     Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(2.0F).m_60918_(SoundType.f_56742_).m_60955_(), washbasinShape(design)
                  )
               )
            );
         }
      }

      CRATES = new LinkedHashMap<>();
      BUGERATI = new LinkedHashMap<>();
      CRATE_IDS = new String[]{"crate_empty", "crate_fries", "crate_ribs", "crate_balls"};
      BUGERATI_NEON_SHAPES = new String[]{"ring", "heart", "star", "bolt", "moon", "arrow"};
      BUGERATI_NEON_COLORS = new String[]{"pink", "cyan", "yellow", "red"};
      BUGERATI_CHANDELIER_FINISHES = new String[]{"gold", "silver", "black"};
      COLD_ROOM = BLOCKS.register(
         "cold_room",
         () -> new ColdRoomBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283906_)
               .m_60913_(3.0F, 4.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(ColdRoomBlock.PART) == 16 ? 14 : 0)
         )
      );
      GARAGE_DOOR = BLOCKS.register(
         "garage_door",
         () -> new GarageDoorBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60913_(3.0F, 5.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      KITCHEN_DRAWERS = new LinkedHashMap<>();

      for (String wood : WOODS) {
         KITCHEN_DRAWERS.put(
            "kitchen_drawers_" + wood,
            BLOCKS.register(
               "kitchen_drawers_" + wood,
               () -> new KitchenDrawersBlock(Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60913_(2.0F, 3.0F).m_60918_(SoundType.f_56736_))
            )
         );
      }

      TOOLBOX_OPEN = BLOCKS.register(
         "toolbox_open",
         () -> new ShapedFacingBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283913_).m_60913_(1.0F, 2.0F).m_60918_(SoundType.f_56743_).m_60955_(),
            Shapes.m_83110_(ModBlock.m_49796_(1.0, 0.0, 3.0, 15.0, 6.5, 12.0), ModBlock.m_49796_(1.0, 6.5, 11.0, 15.0, 15.0, 16.0))
         )
      );
      AD_SCREENS = new LinkedHashMap<>();
      int[] sizes = new int[]{4, 8, 12};
      String[] names = new String[]{"ad_screen_small", "ad_screen_medium", "ad_screen_large"};

      for (int i = 0; i < sizes.length; i++) {
         int size = sizes[i];
         AD_SCREENS.put(
            names[i],
            BLOCKS.register(
               names[i],
               () -> new AdScreenBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(state -> 7), size
               )
            )
         );
      }

      AD_SCREENS.put(
         "ad_tv",
         BLOCKS.register(
            "ad_tv",
            () -> new AdTvBlock(
               Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(state -> 7)
            )
         )
      );
      int[][] tvs = new int[][]{{3, 2}, {4, 2}, {6, 4}};

      for (int[] tv : tvs) {
         int tw = tv[0];
         int th = tv[1];
         String name = "ad_tv_" + tw + "x" + th;
         AD_SCREENS.put(
            name,
            BLOCKS.register(
               name,
               () -> new AdTvBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(2.0F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(state -> 7), tw, th
               )
            )
         );
      }

      MICROPHONE = BLOCKS.register(
         "microphone",
         () -> new MicrophoneBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283927_)
               .m_60978_(0.8F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(MicrophoneBlock.TALKING) ? 4 : 0)
         )
      );
      PA_SPEAKER = BLOCKS.register(
         "pa_speaker", () -> new PaSpeakerBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      RADIO_TABLE = BLOCKS.register(
         "radio_table",
         () -> new RadioTableBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283748_)
               .m_60978_(1.0F)
               .m_60918_(SoundType.f_56736_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(RadioTableBlock.ON) ? 3 : 0)
         )
      );
      RADIO_SPEAKER = BLOCKS.register(
         "radio_speaker",
         () -> new RadioSpeakerBlock(Properties.m_284310_().m_284180_(MapColor.f_283748_).m_60978_(1.2F).m_60918_(SoundType.f_56736_).m_60955_())
      );
      SECURITY_CAMERA_BLACK = BLOCKS.register(
         "security_camera_black",
         () -> new SecurityCameraBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(), false)
      );
      SECURITY_CAMERA_WHITE = BLOCKS.register(
         "security_camera_white",
         () -> new SecurityCameraBlock(Properties.m_284310_().m_284180_(MapColor.f_283811_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(), true)
      );
      SECURITY_MONITOR = BLOCKS.register(
         "security_monitor",
         () -> new SecurityMonitorBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(), false)
      );
      SECURITY_SCREEN = BLOCKS.register(
         "security_screen",
         () -> new SecurityMonitorBlock(Properties.m_284310_().m_284180_(MapColor.f_283927_).m_60978_(1.5F).m_60918_(SoundType.f_56743_).m_60955_(), true)
      );
      FREIGHT_RAIL = BLOCKS.register(
         "freight_rail",
         () -> new FreightRailBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60910_().m_60978_(0.7F).m_60918_(SoundType.f_56743_))
      );
      METRO_RAIL = BLOCKS.register(
         "metro_rail", () -> new MetroRailBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60910_().m_60978_(0.7F).m_60918_(SoundType.f_56743_))
      );
      PASSENGER_RAIL = BLOCKS.register(
         "passenger_rail",
         () -> new PassengerRailBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60910_().m_60978_(0.7F).m_60918_(SoundType.f_56743_))
      );
      ELEVATOR_CONTROLLER = BLOCKS.register(
         "elevator_controller",
         () -> new ElevatorControllerBlock(Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60913_(3.0F, 6.0F).m_60918_(SoundType.f_56743_))
      );
      WIDE_FREIGHT_RAIL = BLOCKS.register(
         "wide_freight_rail",
         () -> new WideRailBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60910_().m_60955_().m_60978_(0.7F).m_60918_(SoundType.f_56743_), 0)
      );
      WIDE_PASSENGER_RAIL = BLOCKS.register(
         "wide_passenger_rail",
         () -> new WideRailBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60910_().m_60955_().m_60978_(0.7F).m_60918_(SoundType.f_56743_), 1)
      );
      WIDE_METRO_RAIL = BLOCKS.register(
         "wide_metro_rail",
         () -> new WideRailBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60910_().m_60955_().m_60978_(0.7F).m_60918_(SoundType.f_56743_), 2)
      );
      VEHICLE_LIGHT = BLOCKS.register(
         "vehicle_light",
         () -> new VehicleLightBlock(
            Properties.m_284310_()
               .m_280170_()
               .m_60910_()
               .m_60955_()
               .m_222994_()
               .m_60913_(-1.0F, 3600000.0F)
               .m_278166_(PushReaction.DESTROY)
               .m_60953_(state -> (Integer)state.m_61143_(VehicleLightBlock.LEVEL))
         )
      );
      DEPOT_CONTROLLER = BLOCKS.register(
         "depot_controller",
         () -> new StationControllerBlock(Properties.m_284310_().m_284180_(MapColor.f_283750_).m_60913_(2.0F, 6.0F).m_60918_(SoundType.f_56743_), true)
      );
      STATION_CONTROLLER = BLOCKS.register(
         "station_controller",
         () -> new StationControllerBlock(Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60913_(2.0F, 6.0F).m_60918_(SoundType.f_56743_))
      );
      CROSSING_DETECTOR = BLOCKS.register(
         "crossing_detector",
         () -> new CrossingDetectorBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283832_)
               .m_60913_(2.0F, 6.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(CrossingDetectorBlock.POWERED) ? 4 : 0)
         )
      );
      CROSSING_POST = BLOCKS.register(
         "crossing_post",
         () -> new CrossingPostBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60913_(2.0F, 6.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      CROSSING_MECHANISM = BLOCKS.register(
         "crossing_mechanism",
         () -> new CrossingMechanismBlock(Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60913_(2.0F, 6.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      CROSSING_LIGHT = BLOCKS.register(
         "crossing_light",
         () -> new CrossingLightBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283913_)
               .m_60913_(2.0F, 6.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(CrossingLightBlock.LAMP) > 0 ? 7 : 0)
         )
      );
      CROSSING_BARRIER = BLOCKS.register(
         "crossing_barrier",
         () -> new CrossingBarrierBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283913_)
               .m_60913_(1.5F, 6.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_222994_()
               .m_60953_(state -> state.m_61143_(CrossingBarrierBlock.PART) == 2 && state.m_61143_(CrossingBarrierBlock.ARM) >= 2 ? 5 : 0)
         )
      );
      TOLL_BOOTH = BLOCKS.register(
         "toll_booth",
         () -> new TollBoothBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283832_)
               .m_60913_(2.0F, 6.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(TollBoothBlock.OPEN) ? 8 : 6)
         )
      );
      TOLL_MECHANISM = BLOCKS.register(
         "toll_mechanism",
         () -> new TollMechanismBlock(Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60913_(2.0F, 6.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      CARWASH_BUTTON = BLOCKS.register(
         "carwash_button",
         () -> new CarWashButtonBlock(
            Properties.m_284310_()
               .m_284180_(MapColor.f_283913_)
               .m_60913_(2.0F, 6.0F)
               .m_60918_(SoundType.f_56743_)
               .m_60955_()
               .m_60953_(state -> state.m_61143_(CarWashButtonBlock.RUNNING) ? 6 : 0)
         )
      );
      CARWASH_MOTOR = BLOCKS.register(
         "carwash_motor", () -> new CarWashMotorBlock(Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60913_(2.0F, 6.0F).m_60918_(SoundType.f_56743_))
      );
      CARWASH_SPONGE = BLOCKS.register(
         "carwash_sponge", () -> new CarWashSpongeBlock(Properties.m_284310_().m_284180_(MapColor.f_283832_).m_60913_(0.6F, 3.0F).m_60918_(SoundType.f_56745_))
      );
      CARWASH_SPRAYER = BLOCKS.register(
         "carwash_sprayer",
         () -> new CarWashSprayerBlock(Properties.m_284310_().m_284180_(MapColor.f_283869_).m_60913_(1.0F, 4.0F).m_60918_(SoundType.f_56743_))
      );
      MECHANIC_WORKSHOP = BLOCKS.register(
         "mechanic_workshop",
         () -> new MechanicWorkshopBlock(Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60913_(3.0F, 6.0F).m_60918_(SoundType.f_56743_))
      );
      ELEVATOR_DISPLAY = BLOCKS.register(
         "elevator_display",
         () -> new ElevatorDisplayBlock(
            Properties.m_284310_().m_284180_(MapColor.f_283818_).m_60913_(1.0F, 2.0F).m_60918_(SoundType.f_56743_).m_60955_().m_60953_(state -> 6)
         )
      );
      ELEVATOR_DOOR = BLOCKS.register(
         "elevator_door",
         () -> new ElevatorDoorBlock(Properties.m_284310_().m_284180_(MapColor.f_283906_).m_60913_(3.0F, 6.0F).m_60918_(SoundType.f_56743_).m_60955_())
      );
      registerOpenable("freezer_chest", ModBlock.m_49796_(0.0, 0.0, 1.0, 16.0, 14.0, 15.0), 0.7F);

      for (String id : CRATE_IDS) {
         CRATES.put(
            id,
            BLOCKS.register(
               id,
               () -> new ShapedFacingBlock(
                  Properties.m_284310_().m_284180_(MapColor.f_283825_).m_60978_(0.8F).m_60918_(SoundType.f_56736_).m_60955_(),
                  ModBlock.m_49796_(1.0, 0.0, 1.0, 15.0, 12.0, 15.0)
               )
            )
         );
      }

      registerBugeratiLamp("bugerati_floor_lamp", ModBlock.m_49796_(4.0, 0.0, 4.0, 12.0, 15.6, 12.0));
      registerBugeratiLamp("bugerati_arc_lamp", ModBlock.m_49796_(3.0, 0.0, 3.0, 13.0, 13.5, 13.0));
      registerBugeratiLamp("bugerati_table_lamp", ModBlock.m_49796_(4.0, 0.0, 4.0, 12.0, 15.6, 12.0));
      registerBugeratiLamp("bugerati_orb_lamp", ModBlock.m_49796_(4.0, 0.0, 4.0, 12.0, 13.3, 12.0));
      registerBugeratiLamp("bugerati_pendant_lamp", ModBlock.m_49796_(4.0, 1.0, 4.0, 12.0, 16.0, 12.0));
      registerBugeratiLamp("bugerati_wall_sconce", ModBlock.m_49796_(5.6, 3.2, 9.4, 10.4, 12.8, 16.0));

      for (String finish : BUGERATI_CHANDELIER_FINISHES) {
         registerBugeratiLamp("bugerati_chandelier_" + finish, ModBlock.m_49796_(1.0, 1.4, 1.0, 15.0, 16.0, 15.0));
      }

      for (String shape : BUGERATI_NEON_SHAPES) {
         for (String color : BUGERATI_NEON_COLORS) {
            registerBugeratiNeon("bugerati_neon_" + shape + "_" + color);
         }
      }

      registerBugeratiNeon("bugerati_neon_logo");
   }
}
