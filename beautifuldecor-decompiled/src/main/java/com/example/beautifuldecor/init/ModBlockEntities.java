package com.example.beautifuldecor.init;

import com.example.beautifuldecor.block.entity.AdScreenBlockEntity;
import com.example.beautifuldecor.block.entity.CarWashButtonBlockEntity;
import com.example.beautifuldecor.block.entity.CrossingDetectorBlockEntity;
import com.example.beautifuldecor.block.entity.CrossingLightBlockEntity;
import com.example.beautifuldecor.block.entity.CrossingMechanismBlockEntity;
import com.example.beautifuldecor.block.entity.DogBedBlockEntity;
import com.example.beautifuldecor.block.entity.ElevatorControllerBlockEntity;
import com.example.beautifuldecor.block.entity.ElevatorDisplayBlockEntity;
import com.example.beautifuldecor.block.entity.ElevatorDoorBlockEntity;
import com.example.beautifuldecor.block.entity.FuelBarrelBlockEntity;
import com.example.beautifuldecor.block.entity.FuelPumpBlockEntity;
import com.example.beautifuldecor.block.entity.GarageDoorBlockEntity;
import com.example.beautifuldecor.block.entity.KitchenDrawersBlockEntity;
import com.example.beautifuldecor.block.entity.LightSwitchBlockEntity;
import com.example.beautifuldecor.block.entity.MicrophoneBlockEntity;
import com.example.beautifuldecor.block.entity.PaSpeakerBlockEntity;
import com.example.beautifuldecor.block.entity.PrinterBlockEntity;
import com.example.beautifuldecor.block.entity.RadioSpeakerBlockEntity;
import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import com.example.beautifuldecor.block.entity.SecurityMonitorBlockEntity;
import com.example.beautifuldecor.block.entity.StationControllerBlockEntity;
import com.example.beautifuldecor.block.entity.TelevisionBlockEntity;
import com.example.beautifuldecor.block.entity.TollBoothBlockEntity;
import com.example.beautifuldecor.block.entity.TollMechanismBlockEntity;
import com.example.beautifuldecor.block.entity.TrafficLightBlockEntity;
import com.example.beautifuldecor.block.entity.VendingMachineBlockEntity;
import com.example.beautifuldecor.block.entity.WideRailBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "beautifuldecor");
   public static final RegistryObject<BlockEntityType<TrafficLightBlockEntity>> TRAFFIC_LIGHT = BLOCK_ENTITIES.register(
      "traffic_light", () -> Builder.m_155273_(TrafficLightBlockEntity::new, new Block[]{(Block)ModBlocks.TRAFFIC_LIGHT.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<MicrophoneBlockEntity>> MICROPHONE = BLOCK_ENTITIES.register(
      "microphone", () -> Builder.m_155273_(MicrophoneBlockEntity::new, new Block[]{(Block)ModBlocks.MICROPHONE.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<PaSpeakerBlockEntity>> PA_SPEAKER = BLOCK_ENTITIES.register(
      "pa_speaker", () -> Builder.m_155273_(PaSpeakerBlockEntity::new, new Block[]{(Block)ModBlocks.PA_SPEAKER.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<RadioSpeakerBlockEntity>> RADIO_SPEAKER = BLOCK_ENTITIES.register(
      "radio_speaker", () -> Builder.m_155273_(RadioSpeakerBlockEntity::new, new Block[]{(Block)ModBlocks.RADIO_SPEAKER.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<SecurityCameraBlockEntity>> SECURITY_CAMERA = BLOCK_ENTITIES.register(
      "security_camera",
      () -> Builder.m_155273_(
            SecurityCameraBlockEntity::new, new Block[]{(Block)ModBlocks.SECURITY_CAMERA_BLACK.get(), (Block)ModBlocks.SECURITY_CAMERA_WHITE.get()}
         )
         .m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<SecurityMonitorBlockEntity>> SECURITY_MONITOR = BLOCK_ENTITIES.register(
      "security_monitor",
      () -> Builder.m_155273_(SecurityMonitorBlockEntity::new, new Block[]{(Block)ModBlocks.SECURITY_MONITOR.get(), (Block)ModBlocks.SECURITY_SCREEN.get()})
         .m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<AdScreenBlockEntity>> AD_SCREEN = BLOCK_ENTITIES.register(
      "ad_screen",
      () -> Builder.m_155273_(AdScreenBlockEntity::new, ModBlocks.AD_SCREENS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<VendingMachineBlockEntity>> VENDING_MACHINE = BLOCK_ENTITIES.register(
      "vending_machine",
      () -> Builder.m_155273_(VendingMachineBlockEntity::new, new Block[]{(Block)ModBlocks.VENDING_KOKA.get(), (Block)ModBlocks.VENDING_AZULON.get()})
         .m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<PrinterBlockEntity>> PRINTER = BLOCK_ENTITIES.register(
      "printer", () -> Builder.m_155273_(PrinterBlockEntity::new, new Block[]{(Block)ModBlocks.PRINTER.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<TelevisionBlockEntity>> TELEVISION = BLOCK_ENTITIES.register(
      "television", () -> Builder.m_155273_(TelevisionBlockEntity::new, televisionBlocks()).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<DogBedBlockEntity>> DOG_BED = BLOCK_ENTITIES.register(
      "dog_bed",
      () -> Builder.m_155273_(
            DogBedBlockEntity::new, new Block[]{(Block)ModBlocks.DOG_BED_PINK.get(), (Block)ModBlocks.DOG_BED_BLUE.get(), (Block)ModBlocks.DOG_BED_GRAY.get()}
         )
         .m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<LightSwitchBlockEntity>> LIGHT_SWITCH = BLOCK_ENTITIES.register(
      "light_switch", () -> Builder.m_155273_(LightSwitchBlockEntity::new, new Block[]{(Block)ModBlocks.WALL_SWITCH.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<KitchenDrawersBlockEntity>> KITCHEN_DRAWERS = BLOCK_ENTITIES.register(
      "kitchen_drawers", () -> Builder.m_155273_(KitchenDrawersBlockEntity::new, kitchenDrawersBlocks()).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<ElevatorControllerBlockEntity>> ELEVATOR_CONTROLLER = BLOCK_ENTITIES.register(
      "elevator_controller",
      () -> Builder.m_155273_(ElevatorControllerBlockEntity::new, new Block[]{(Block)ModBlocks.ELEVATOR_CONTROLLER.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<StationControllerBlockEntity>> STATION_CONTROLLER = BLOCK_ENTITIES.register(
      "station_controller",
      () -> Builder.m_155273_(
            StationControllerBlockEntity::new, new Block[]{(Block)ModBlocks.STATION_CONTROLLER.get(), (Block)ModBlocks.DEPOT_CONTROLLER.get()}
         )
         .m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<CrossingDetectorBlockEntity>> CROSSING_DETECTOR = BLOCK_ENTITIES.register(
      "crossing_detector", () -> Builder.m_155273_(CrossingDetectorBlockEntity::new, new Block[]{(Block)ModBlocks.CROSSING_DETECTOR.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<CrossingMechanismBlockEntity>> CROSSING_MECHANISM = BLOCK_ENTITIES.register(
      "crossing_mechanism", () -> Builder.m_155273_(CrossingMechanismBlockEntity::new, new Block[]{(Block)ModBlocks.CROSSING_MECHANISM.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<CrossingLightBlockEntity>> CROSSING_LIGHT = BLOCK_ENTITIES.register(
      "crossing_light", () -> Builder.m_155273_(CrossingLightBlockEntity::new, new Block[]{(Block)ModBlocks.CROSSING_LIGHT.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<TollBoothBlockEntity>> TOLL_BOOTH = BLOCK_ENTITIES.register(
      "toll_booth", () -> Builder.m_155273_(TollBoothBlockEntity::new, new Block[]{(Block)ModBlocks.TOLL_BOOTH.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<TollMechanismBlockEntity>> TOLL_MECHANISM = BLOCK_ENTITIES.register(
      "toll_mechanism", () -> Builder.m_155273_(TollMechanismBlockEntity::new, new Block[]{(Block)ModBlocks.TOLL_MECHANISM.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<CarWashButtonBlockEntity>> CARWASH_BUTTON = BLOCK_ENTITIES.register(
      "carwash_button", () -> Builder.m_155273_(CarWashButtonBlockEntity::new, new Block[]{(Block)ModBlocks.CARWASH_BUTTON.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<WideRailBlockEntity>> WIDE_RAIL = BLOCK_ENTITIES.register(
      "wide_rail",
      () -> Builder.m_155273_(
            WideRailBlockEntity::new,
            new Block[]{(Block)ModBlocks.WIDE_FREIGHT_RAIL.get(), (Block)ModBlocks.WIDE_PASSENGER_RAIL.get(), (Block)ModBlocks.WIDE_METRO_RAIL.get()}
         )
         .m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<ElevatorDisplayBlockEntity>> ELEVATOR_DISPLAY = BLOCK_ENTITIES.register(
      "elevator_display", () -> Builder.m_155273_(ElevatorDisplayBlockEntity::new, new Block[]{(Block)ModBlocks.ELEVATOR_DISPLAY.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<ElevatorDoorBlockEntity>> ELEVATOR_DOOR = BLOCK_ENTITIES.register(
      "elevator_door", () -> Builder.m_155273_(ElevatorDoorBlockEntity::new, new Block[]{(Block)ModBlocks.ELEVATOR_DOOR.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<GarageDoorBlockEntity>> GARAGE_DOOR = BLOCK_ENTITIES.register(
      "garage_door", () -> Builder.m_155273_(GarageDoorBlockEntity::new, new Block[]{(Block)ModBlocks.GARAGE_DOOR.get()}).m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<FuelBarrelBlockEntity>> FUEL_BARREL = BLOCK_ENTITIES.register(
      "fuel_barrel",
      () -> Builder.m_155273_(
            FuelBarrelBlockEntity::new,
            new Block[]{
               (Block)ModBlocks.BARREL_GASOLINE.get(),
               (Block)ModBlocks.BARREL_WATER.get(),
               (Block)ModBlocks.BARREL_DIESEL.get(),
               (Block)ModBlocks.BARREL_OIL.get(),
               (Block)ModBlocks.BARREL_AVIATION.get()
            }
         )
         .m_58966_(null)
   );
   public static final RegistryObject<BlockEntityType<FuelPumpBlockEntity>> FUEL_PUMP = BLOCK_ENTITIES.register(
      "fuel_pump", () -> Builder.m_155273_(FuelPumpBlockEntity::new, new Block[]{(Block)ModBlocks.FUEL_PUMP.get()}).m_58966_(null)
   );

   private static Block[] kitchenDrawersBlocks() {
      return ModBlocks.KITCHEN_DRAWERS.values().stream().map(RegistryObject::get).toArray(Block[]::new);
   }

   private static Block[] televisionBlocks() {
      List<Block> list = new ArrayList<>();
      list.add((Block)ModBlocks.TELEVISION.get());
      ModBlocks.TVS.values().forEach(tv -> list.add((Block)tv.get()));
      return list.toArray(new Block[0]);
   }

   public static void register(IEventBus eventBus) {
      BLOCK_ENTITIES.register(eventBus);
   }
}
