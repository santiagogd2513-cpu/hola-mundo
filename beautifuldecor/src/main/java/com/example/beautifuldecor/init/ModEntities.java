package com.example.beautifuldecor.init;

import com.example.beautifuldecor.entity.AirlinerEntity;
import com.example.beautifuldecor.entity.BicycleEntity;
import com.example.beautifuldecor.entity.BulldozerEntity;
import com.example.beautifuldecor.entity.CraneEntity;
import com.example.beautifuldecor.entity.DeliveryTruckEntity;
import com.example.beautifuldecor.entity.DroneEntity;
import com.example.beautifuldecor.entity.ElevatorCabinEntity;
import com.example.beautifuldecor.entity.FurdNoFiestaEntity;
import com.example.beautifuldecor.entity.FurdTransitoEntity;
import com.example.beautifuldecor.entity.HelicopterEntity;
import com.example.beautifuldecor.entity.HormigoneraEntity;
import com.example.beautifuldecor.entity.HoseEntity;
import com.example.beautifuldecor.entity.MotorcycleEntity;
import com.example.beautifuldecor.entity.PickupEntity;
import com.example.beautifuldecor.entity.RcCarEntity;
import com.example.beautifuldecor.entity.SeatEntity;
import com.example.beautifuldecor.entity.SemiTruckEntity;
import com.example.beautifuldecor.entity.SupercarEntity;
import com.example.beautifuldecor.entity.ToyotaHiluEntity;
import com.example.beautifuldecor.entity.ToyotaLandCruceroEntity;
import com.example.beautifuldecor.entity.TrailerEntity;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.entity.VolquetaEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "beautifuldecor");
   public static final RegistryObject<EntityType<SeatEntity>> SEAT = ENTITIES.register(
      "seat", () -> Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).sized(0.0F, 0.0F).clientTrackingRange(10).build("beautifuldecor:seat")
   );
   public static final RegistryObject<EntityType<DroneEntity>> DRONE = ENTITIES.register(
      "drone", () -> Builder.of(DroneEntity::new, MobCategory.MISC).sized(0.8F, 0.5F).clientTrackingRange(64).updateInterval(1).build("beautifuldecor:drone")
   );
   public static final RegistryObject<EntityType<MotorcycleEntity>> MOTORCYCLE = ENTITIES.register(
      "motorcycle",
      () -> Builder.of(MotorcycleEntity::new, MobCategory.MISC)
         .sized(1.1F, 1.1F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:motorcycle")
   );
   public static final RegistryObject<EntityType<BicycleEntity>> BICYCLE = ENTITIES.register(
      "bicycle",
      () -> Builder.of(BicycleEntity::new, MobCategory.MISC).sized(0.8F, 1.2F).clientTrackingRange(16).updateInterval(1).fireImmune().build("beautifuldecor:bicycle")
   );
   public static final RegistryObject<EntityType<PickupEntity>> FORD_F150 = ENTITIES.register(
      "ford_f150",
      () -> Builder.of(PickupEntity::new, MobCategory.MISC).sized(2.2F, 1.9F).clientTrackingRange(16).updateInterval(1).fireImmune().build("beautifuldecor:ford_f150")
   );
   public static final RegistryObject<EntityType<FurdNoFiestaEntity>> FURD_NOFIESTA = ENTITIES.register(
      "furd_nofiesta",
      () -> Builder.of(FurdNoFiestaEntity::new, MobCategory.MISC)
         .sized(1.8F, 1.6F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:furd_nofiesta")
   );
   public static final RegistryObject<EntityType<FurdTransitoEntity>> FURD_TRANSITO = ENTITIES.register(
      "furd_transito",
      () -> Builder.of(FurdTransitoEntity::new, MobCategory.MISC)
         .sized(2.0F, 2.0F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:furd_transito")
   );
   public static final RegistryObject<EntityType<ToyotaHiluEntity>> TOYOTA_HILU = ENTITIES.register(
      "toyota_hilu",
      () -> Builder.of(ToyotaHiluEntity::new, MobCategory.MISC)
         .sized(1.9F, 1.9F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:toyota_hilu")
   );
   public static final RegistryObject<EntityType<ToyotaLandCruceroEntity>> TOYOTA_LAND_CRUCERO = ENTITIES.register(
      "toyota_land_crucero",
      () -> Builder.of(ToyotaLandCruceroEntity::new, MobCategory.MISC)
         .sized(1.95F, 2.05F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:toyota_land_crucero")
   );
   public static final RegistryObject<EntityType<VolquetaEntity>> VOLQUETA = ENTITIES.register(
      "volqueta",
      () -> Builder.of(VolquetaEntity::new, MobCategory.MISC)
         .sized(2.2F, 2.6F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:volqueta")
   );
   public static final RegistryObject<EntityType<HormigoneraEntity>> HORMIGONERA = ENTITIES.register(
      "hormigonera",
      () -> Builder.of(HormigoneraEntity::new, MobCategory.MISC)
         .sized(2.2F, 3.0F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:hormigonera")
   );
   public static final RegistryObject<EntityType<BulldozerEntity>> BULLDOZER = ENTITIES.register(
      "bulldozer",
      () -> Builder.of(BulldozerEntity::new, MobCategory.MISC)
         .sized(2.2F, 2.6F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:bulldozer")
   );
   public static final RegistryObject<EntityType<CraneEntity>> TOWER_CRANE = ENTITIES.register(
      "tower_crane",
      () -> Builder.of(CraneEntity::new, MobCategory.MISC)
         .sized(5.0F, 52.0F)
         .clientTrackingRange(24)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:tower_crane")
   );
   public static final RegistryObject<EntityType<ElevatorCabinEntity>> ELEVATOR_CABIN = ENTITIES.register(
      "elevator_cabin",
      () -> Builder.of(ElevatorCabinEntity::new, MobCategory.MISC)
         .sized(0.1F, 0.1F)
         .clientTrackingRange(10)
         .updateInterval(2147483647)
         .fireImmune()
         .build("beautifuldecor:elevator_cabin")
   );
   public static final RegistryObject<EntityType<DeliveryTruckEntity>> DELIVERY_TRUCK = ENTITIES.register(
      "delivery_truck",
      () -> Builder.of(DeliveryTruckEntity::new, MobCategory.MISC)
         .sized(2.4F, 2.8F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:delivery_truck")
   );
   public static final RegistryObject<EntityType<SemiTruckEntity>> SEMI_TRUCK = ENTITIES.register(
      "semi_truck",
      () -> Builder.of(SemiTruckEntity::new, MobCategory.MISC)
         .sized(2.8F, 3.5F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:semi_truck")
   );
   public static final RegistryObject<EntityType<TrailerEntity>> TRAILER = ENTITIES.register(
      "trailer",
      () -> Builder.of(TrailerEntity::new, MobCategory.MISC).sized(2.6F, 3.0F).clientTrackingRange(16).updateInterval(1).fireImmune().build("beautifuldecor:trailer")
   );
   public static final RegistryObject<EntityType<HoseEntity>> HOSE = ENTITIES.register(
      "hose",
      () -> Builder.of(HoseEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(16).updateInterval(20).fireImmune().build("beautifuldecor:hose")
   );
   public static final RegistryObject<EntityType<SupercarEntity>> BUGOTTI_CHILLON = ENTITIES.register(
      "bugotti_chillon",
      () -> Builder.of(SupercarEntity::new, MobCategory.MISC)
         .sized(2.1F, 1.3F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:bugotti_chillon")
   );
   public static final RegistryObject<EntityType<HelicopterEntity>> HELICOPTER = ENTITIES.register(
      "helicopter",
      () -> Builder.of(HelicopterEntity::new, MobCategory.MISC)
         .sized(2.4F, 2.9F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:helicopter")
   );
   public static final RegistryObject<EntityType<TrainCarEntity>> TRAIN_CAR = ENTITIES.register(
      "train_car",
      () -> Builder.of(TrainCarEntity::new, MobCategory.MISC)
         .sized(5.5F, 4.8F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:train_car")
   );
   public static final RegistryObject<EntityType<AirlinerEntity>> AIRLINER = ENTITIES.register(
      "airliner",
      () -> Builder.of(AirlinerEntity::new, MobCategory.MISC)
         .sized(7.0F, 7.5F)
         .clientTrackingRange(24)
         .updateInterval(1)
         .fireImmune()
         .build("beautifuldecor:airliner")
   );
   public static final RegistryObject<EntityType<RcCarEntity>> RC_CAR = ENTITIES.register(
      "rc_car",
      () -> Builder.of(RcCarEntity::new, MobCategory.MISC).sized(0.7F, 0.3F).clientTrackingRange(32).updateInterval(1).fireImmune().build("beautifuldecor:rc_car")
   );

   public static void register(IEventBus eventBus) {
      ENTITIES.register(eventBus);
   }
}
