package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.GarageColors;
import com.example.beautifuldecor.block.GarageDoorBlock;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.init.ModEntities;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ClientEvents {
   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         EntityRenderers.m_174036_((EntityType)ModEntities.SEAT.get(), NoopRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.DRONE.get(), DroneRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.RC_CAR.get(), RcCarRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.MOTORCYCLE.get(), MotorcycleRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.BICYCLE.get(), BicycleRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.FORD_F150.get(), PickupRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.FURD_NOFIESTA.get(), FurdNoFiestaRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.FURD_TRANSITO.get(), FurdTransitoRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.TOYOTA_HILU.get(), ToyotaHiluRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.TOYOTA_LAND_CRUCERO.get(), ToyotaLandCruceroRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.TOWER_CRANE.get(), CraneRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.VOLQUETA.get(), VolquetaRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.HORMIGONERA.get(), HormigoneraRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.BULLDOZER.get(), BulldozerRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.DELIVERY_TRUCK.get(), DeliveryTruckRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.SEMI_TRUCK.get(), SemiTruckRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.TRAILER.get(), TrailerRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.HOSE.get(), HoseRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.BUGOTTI_CHILLON.get(), SupercarRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.HELICOPTER.get(), HelicopterRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.AIRLINER.get(), AirlinerRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.TRAIN_CAR.get(), TrainCarRenderer::new);
         EntityRenderers.m_174036_((EntityType)ModEntities.ELEVATOR_CABIN.get(), ElevatorCabinRenderer::new);
         ItemBlockRenderTypes.setRenderLayer((Block)ModBlocks.MINI_FERRARI.get(), RenderType.m_110466_());
         ItemBlockRenderTypes.setRenderLayer((Block)ModBlocks.MINI_GOLF.get(), RenderType.m_110466_());
         ItemBlockRenderTypes.setRenderLayer((Block)ModBlocks.MINI_MUSTANG_CLASSIC.get(), RenderType.m_110466_());
         ItemBlockRenderTypes.setRenderLayer((Block)ModBlocks.GARAGE_DOOR.get(), RenderType.m_110463_());
         ItemBlockRenderTypes.setRenderLayer((Block)ModBlocks.RC_CAR.get(), RenderType.m_110463_());
      });
   }

   @SubscribeEvent
   public static void registerDroneLayer(RegisterLayerDefinitions event) {
      event.registerLayerDefinition(DroneModel.LAYER, DroneModel::createBodyLayer);
      event.registerLayerDefinition(RcCarModel.LAYER, RcCarModel::createBodyLayer);
      event.registerLayerDefinition(MotorcycleModel.LAYER, MotorcycleModel::createBodyLayer);
      event.registerLayerDefinition(BicycleModel.LAYER, BicycleModel::createBodyLayer);
      event.registerLayerDefinition(PickupModel.LAYER, PickupModel::createBodyLayer);
      event.registerLayerDefinition(FurdNoFiestaModel.LAYER, FurdNoFiestaModel::createBodyLayer);
      event.registerLayerDefinition(FurdTransitoModel.LAYER, FurdTransitoModel::createBodyLayer);
      event.registerLayerDefinition(ToyotaHiluModel.LAYER, ToyotaHiluModel::createBodyLayer);
      event.registerLayerDefinition(ToyotaLandCruceroModel.LAYER, ToyotaLandCruceroModel::createBodyLayer);
      event.registerLayerDefinition(CraneModel.LAYER, CraneModel::createBodyLayer);
      event.registerLayerDefinition(VolquetaModel.LAYER, VolquetaModel::createBodyLayer);
      event.registerLayerDefinition(HormigoneraModel.LAYER, HormigoneraModel::createBodyLayer);
      event.registerLayerDefinition(BulldozerModel.LAYER, BulldozerModel::createBodyLayer);
      event.registerLayerDefinition(CranePartsModel.LAYER, CranePartsModel::createBodyLayer);
      event.registerLayerDefinition(DeliveryTruckModel.LAYER, DeliveryTruckModel::createBodyLayer);
      event.registerLayerDefinition(SemiTruckModel.LAYER, SemiTruckModel::createBodyLayer);
      event.registerLayerDefinition(TrailerCargoModel.LAYER, TrailerCargoModel::createBodyLayer);
      event.registerLayerDefinition(TrailerLogsModel.LAYER, TrailerLogsModel::createBodyLayer);
      event.registerLayerDefinition(TrailerTankModel.LAYER, TrailerTankModel::createBodyLayer);
      event.registerLayerDefinition(TrailerCarrierModel.LAYER, TrailerCarrierModel::createBodyLayer);
      event.registerLayerDefinition(SupercarModel.LAYER, SupercarModel::createBodyLayer);
      event.registerLayerDefinition(HelicopterModel.LAYER, HelicopterModel::createBodyLayer);
      event.registerLayerDefinition(AirlinerModel.LAYER, AirlinerModel::createBodyLayer);

      for (TrainCarEntity.Variant tv : TrainCarEntity.Variant.values()) {
         event.registerLayerDefinition(TrainCarModel.layer(tv.id), () -> TrainCarModel.create(tv.id));
      }

      event.registerLayerDefinition(SecurityCameraModel.LAYER, SecurityCameraModel::createLayer);
   }

   @SubscribeEvent
   public static void registerBlockEntityRenderers(RegisterRenderers event) {
      event.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.TELEVISION.get(), TelevisionRenderer::new);
      event.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.AD_SCREEN.get(), AdScreenRenderer::new);
      event.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.SECURITY_CAMERA.get(), SecurityCameraRenderer::new);
      event.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.SECURITY_MONITOR.get(), SecurityMonitorRenderer::new);
      event.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.WIDE_RAIL.get(), WideRailRenderer::new);
   }

   @SubscribeEvent
   public static void registerKeys(RegisterKeyMappingsEvent event) {
      event.register(VehicleKeys.LIGHT);
      event.register(VehicleKeys.HORN);
      event.register(VehicleKeys.RADIO);
      event.register(GarageKeys.COLORS);
      event.register(HelicopterKeys.EXIT);
      event.register(AirlinerKeys.GEAR);
      event.register(PlanKeys.CONFIRM);
      event.register(PlanKeys.CANCEL);
      event.register(PlanKeys.MENU);
   }

   @SubscribeEvent
   public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> VehiclePaintTextures.reset());
   }

   @SubscribeEvent
   public static void registerBlockColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) {
      event.register((state, level, pos, tintIndex) -> {
         int[] colors = level != null && pos != null ? GarageDoorBlock.colorsAt(level, pos, state) : GarageColors.defaults();
         return GarageColors.tint(tintIndex, colors);
      }, new Block[]{(Block)ModBlocks.GARAGE_DOOR.get()});
   }
}
