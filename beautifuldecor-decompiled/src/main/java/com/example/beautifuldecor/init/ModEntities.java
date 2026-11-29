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
      "seat", () -> Builder.m_20704_(SeatEntity::new, MobCategory.MISC).m_20699_(0.0F, 0.0F).m_20702_(10).m_20712_("beautifuldecor:seat")
   );
   public static final RegistryObject<EntityType<DroneEntity>> DRONE = ENTITIES.register(
      "drone", () -> Builder.m_20704_(DroneEntity::new, MobCategory.MISC).m_20699_(0.8F, 0.5F).m_20702_(64).m_20717_(1).m_20712_("beautifuldecor:drone")
   );
   public static final RegistryObject<EntityType<MotorcycleEntity>> MOTORCYCLE = ENTITIES.register(
      "motorcycle",
      () -> Builder.m_20704_(MotorcycleEntity::new, MobCategory.MISC)
         .m_20699_(1.1F, 1.1F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:motorcycle")
   );
   public static final RegistryObject<EntityType<BicycleEntity>> BICYCLE = ENTITIES.register(
      "bicycle",
      () -> Builder.m_20704_(BicycleEntity::new, MobCategory.MISC).m_20699_(0.8F, 1.2F).m_20702_(16).m_20717_(1).m_20719_().m_20712_("beautifuldecor:bicycle")
   );
   public static final RegistryObject<EntityType<PickupEntity>> FORD_F150 = ENTITIES.register(
      "ford_f150",
      () -> Builder.m_20704_(PickupEntity::new, MobCategory.MISC).m_20699_(2.2F, 1.9F).m_20702_(16).m_20717_(1).m_20719_().m_20712_("beautifuldecor:ford_f150")
   );
   public static final RegistryObject<EntityType<FurdNoFiestaEntity>> FURD_NOFIESTA = ENTITIES.register(
      "furd_nofiesta",
      () -> Builder.m_20704_(FurdNoFiestaEntity::new, MobCategory.MISC)
         .m_20699_(1.8F, 1.6F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:furd_nofiesta")
   );
   public static final RegistryObject<EntityType<FurdTransitoEntity>> FURD_TRANSITO = ENTITIES.register(
      "furd_transito",
      () -> Builder.m_20704_(FurdTransitoEntity::new, MobCategory.MISC)
         .m_20699_(2.0F, 2.0F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:furd_transito")
   );
   public static final RegistryObject<EntityType<ToyotaHiluEntity>> TOYOTA_HILU = ENTITIES.register(
      "toyota_hilu",
      () -> Builder.m_20704_(ToyotaHiluEntity::new, MobCategory.MISC)
         .m_20699_(1.9F, 1.9F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:toyota_hilu")
   );
   public static final RegistryObject<EntityType<ToyotaLandCruceroEntity>> TOYOTA_LAND_CRUCERO = ENTITIES.register(
      "toyota_land_crucero",
      () -> Builder.m_20704_(ToyotaLandCruceroEntity::new, MobCategory.MISC)
         .m_20699_(1.95F, 2.05F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:toyota_land_crucero")
   );
   public static final RegistryObject<EntityType<VolquetaEntity>> VOLQUETA = ENTITIES.register(
      "volqueta",
      () -> Builder.m_20704_(VolquetaEntity::new, MobCategory.MISC)
         .m_20699_(2.2F, 2.6F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:volqueta")
   );
   public static final RegistryObject<EntityType<HormigoneraEntity>> HORMIGONERA = ENTITIES.register(
      "hormigonera",
      () -> Builder.m_20704_(HormigoneraEntity::new, MobCategory.MISC)
         .m_20699_(2.2F, 3.0F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:hormigonera")
   );
   public static final RegistryObject<EntityType<BulldozerEntity>> BULLDOZER = ENTITIES.register(
      "bulldozer",
      () -> Builder.m_20704_(BulldozerEntity::new, MobCategory.MISC)
         .m_20699_(2.2F, 2.6F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:bulldozer")
   );
   public static final RegistryObject<EntityType<CraneEntity>> TOWER_CRANE = ENTITIES.register(
      "tower_crane",
      () -> Builder.m_20704_(CraneEntity::new, MobCategory.MISC)
         .m_20699_(5.0F, 52.0F)
         .m_20702_(24)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:tower_crane")
   );
   public static final RegistryObject<EntityType<ElevatorCabinEntity>> ELEVATOR_CABIN = ENTITIES.register(
      "elevator_cabin",
      () -> Builder.m_20704_(ElevatorCabinEntity::new, MobCategory.MISC)
         .m_20699_(0.1F, 0.1F)
         .m_20702_(10)
         .m_20717_(2147483647)
         .m_20719_()
         .m_20712_("beautifuldecor:elevator_cabin")
   );
   public static final RegistryObject<EntityType<DeliveryTruckEntity>> DELIVERY_TRUCK = ENTITIES.register(
      "delivery_truck",
      () -> Builder.m_20704_(DeliveryTruckEntity::new, MobCategory.MISC)
         .m_20699_(2.4F, 2.8F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:delivery_truck")
   );
   public static final RegistryObject<EntityType<SemiTruckEntity>> SEMI_TRUCK = ENTITIES.register(
      "semi_truck",
      () -> Builder.m_20704_(SemiTruckEntity::new, MobCategory.MISC)
         .m_20699_(2.8F, 3.5F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:semi_truck")
   );
   public static final RegistryObject<EntityType<TrailerEntity>> TRAILER = ENTITIES.register(
      "trailer",
      () -> Builder.m_20704_(TrailerEntity::new, MobCategory.MISC).m_20699_(2.6F, 3.0F).m_20702_(16).m_20717_(1).m_20719_().m_20712_("beautifuldecor:trailer")
   );
   public static final RegistryObject<EntityType<HoseEntity>> HOSE = ENTITIES.register(
      "hose",
      () -> Builder.m_20704_(HoseEntity::new, MobCategory.MISC).m_20699_(0.4F, 0.4F).m_20702_(16).m_20717_(20).m_20719_().m_20712_("beautifuldecor:hose")
   );
   public static final RegistryObject<EntityType<SupercarEntity>> BUGOTTI_CHILLON = ENTITIES.register(
      "bugotti_chillon",
      () -> Builder.m_20704_(SupercarEntity::new, MobCategory.MISC)
         .m_20699_(2.1F, 1.3F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:bugotti_chillon")
   );
   public static final RegistryObject<EntityType<HelicopterEntity>> HELICOPTER = ENTITIES.register(
      "helicopter",
      () -> Builder.m_20704_(HelicopterEntity::new, MobCategory.MISC)
         .m_20699_(2.4F, 2.9F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:helicopter")
   );
   public static final RegistryObject<EntityType<TrainCarEntity>> TRAIN_CAR = ENTITIES.register(
      "train_car",
      () -> Builder.m_20704_(TrainCarEntity::new, MobCategory.MISC)
         .m_20699_(5.5F, 4.8F)
         .m_20702_(16)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:train_car")
   );
   public static final RegistryObject<EntityType<AirlinerEntity>> AIRLINER = ENTITIES.register(
      "airliner",
      () -> Builder.m_20704_(AirlinerEntity::new, MobCategory.MISC)
         .m_20699_(7.0F, 7.5F)
         .m_20702_(24)
         .m_20717_(1)
         .m_20719_()
         .m_20712_("beautifuldecor:airliner")
   );
   public static final RegistryObject<EntityType<RcCarEntity>> RC_CAR = ENTITIES.register(
      "rc_car",
      () -> Builder.m_20704_(RcCarEntity::new, MobCategory.MISC).m_20699_(0.7F, 0.3F).m_20702_(32).m_20717_(1).m_20719_().m_20712_("beautifuldecor:rc_car")
   );

   public static void register(IEventBus eventBus) {
      ENTITIES.register(eventBus);
   }
}
