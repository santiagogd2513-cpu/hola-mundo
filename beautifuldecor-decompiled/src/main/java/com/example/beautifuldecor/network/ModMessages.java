package com.example.beautifuldecor.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkRegistry.ChannelBuilder;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModMessages {
   private static final String PROTOCOL = "37";
   public static final SimpleChannel CHANNEL = ChannelBuilder.named(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "main"))
      .networkProtocolVersion(() -> "37")
      .clientAcceptedVersions("37"::equals)
      .serverAcceptedVersions("37"::equals)
      .simpleChannel();
   private static int id = 0;

   public static void register() {
      CHANNEL.messageBuilder(TelevisionPathPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(TelevisionPathPacket::new)
         .encoder(TelevisionPathPacket::encode)
         .consumerMainThread(TelevisionPathPacket::handle)
         .add();
      CHANNEL.messageBuilder(OfficeChairTurnPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(OfficeChairTurnPacket::decode)
         .encoder(OfficeChairTurnPacket::encode)
         .consumerMainThread(OfficeChairTurnPacket::handle)
         .add();
      CHANNEL.messageBuilder(DroneControlPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(DroneControlPacket::decode)
         .encoder(DroneControlPacket::encode)
         .consumerMainThread(DroneControlPacket::handle)
         .add();
      CHANNEL.messageBuilder(VehicleActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(VehicleActionPacket::decode)
         .encoder(VehicleActionPacket::encode)
         .consumerMainThread(VehicleActionPacket::handle)
         .add();
      CHANNEL.messageBuilder(NewsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(NewsPacket::encode)
         .decoder(NewsPacket::decode)
         .consumerMainThread(NewsPacket::handle)
         .add();
      CHANNEL.messageBuilder(LotteryPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(LotteryPacket::encode)
         .decoder(LotteryPacket::decode)
         .consumerMainThread(LotteryPacket::handle)
         .add();
      CHANNEL.messageBuilder(CraneButtonPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(CraneButtonPacket::encode)
         .decoder(CraneButtonPacket::decode)
         .consumerMainThread(CraneButtonPacket::handle)
         .add();
      CHANNEL.messageBuilder(CraneCargoPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(CraneCargoPacket::encode)
         .decoder(CraneCargoPacket::decode)
         .consumerMainThread(CraneCargoPacket::handle)
         .add();
      CHANNEL.messageBuilder(VehicleSkinPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(VehicleSkinPacket::decode)
         .encoder(VehicleSkinPacket::encode)
         .consumerMainThread(VehicleSkinPacket::handle)
         .add();
      CHANNEL.messageBuilder(TrainInputPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(TrainInputPacket::decode)
         .encoder(TrainInputPacket::encode)
         .consumerMainThread(TrainInputPacket::handle)
         .add();
      CHANNEL.messageBuilder(TrainMenuOpenPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(TrainMenuOpenPacket::decode)
         .encoder(TrainMenuOpenPacket::encode)
         .consumerMainThread(TrainMenuOpenPacket::handle)
         .add();
      CHANNEL.messageBuilder(TrainMenuSavePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(TrainMenuSavePacket::decode)
         .encoder(TrainMenuSavePacket::encode)
         .consumerMainThread(TrainMenuSavePacket::handle)
         .add();
      CHANNEL.messageBuilder(StationOpenPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(StationOpenPacket::decode)
         .encoder(StationOpenPacket::encode)
         .consumerMainThread(StationOpenPacket::handle)
         .add();
      CHANNEL.messageBuilder(StationSavePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(StationSavePacket::decode)
         .encoder(StationSavePacket::encode)
         .consumerMainThread(StationSavePacket::handle)
         .add();
      CHANNEL.messageBuilder(ElevatorControllerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(ElevatorControllerPacket::decode)
         .encoder(ElevatorControllerPacket::encode)
         .consumerMainThread(ElevatorControllerPacket::handle)
         .add();
      CHANNEL.messageBuilder(ElevatorDisplayPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(ElevatorDisplayPacket::decode)
         .encoder(ElevatorDisplayPacket::encode)
         .consumerMainThread(ElevatorDisplayPacket::handle)
         .add();
      CHANNEL.messageBuilder(ElevatorSavePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(ElevatorSavePacket::decode)
         .encoder(ElevatorSavePacket::encode)
         .consumerMainThread(ElevatorSavePacket::handle)
         .add();
      CHANNEL.messageBuilder(ElevatorCallPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(ElevatorCallPacket::decode)
         .encoder(ElevatorCallPacket::encode)
         .consumerMainThread(ElevatorCallPacket::handle)
         .add();
      CHANNEL.messageBuilder(GarageColorPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(GarageColorPacket::decode)
         .encoder(GarageColorPacket::encode)
         .consumerMainThread(GarageColorPacket::handle)
         .add();
      CHANNEL.messageBuilder(HelicopterActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(HelicopterActionPacket::decode)
         .encoder(HelicopterActionPacket::encode)
         .consumerMainThread(HelicopterActionPacket::handle)
         .add();
      CHANNEL.messageBuilder(AirlinerActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(AirlinerActionPacket::decode)
         .encoder(AirlinerActionPacket::encode)
         .consumerMainThread(AirlinerActionPacket::handle)
         .add();
      CHANNEL.messageBuilder(MicControlPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(MicControlPacket::decode)
         .encoder(MicControlPacket::encode)
         .consumerMainThread(MicControlPacket::handle)
         .add();
      CHANNEL.messageBuilder(MicAudioPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(MicAudioPacket::decode)
         .encoder(MicAudioPacket::encode)
         .consumerMainThread(MicAudioPacket::handle)
         .add();
      CHANNEL.messageBuilder(MicStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(MicStatePacket::decode)
         .encoder(MicStatePacket::encode)
         .consumerMainThread(MicStatePacket::handle)
         .add();
      CHANNEL.messageBuilder(SpeakerAudioPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(SpeakerAudioPacket::decode)
         .encoder(SpeakerAudioPacket::encode)
         .consumerMainThread(SpeakerAudioPacket::handle)
         .add();
      CHANNEL.messageBuilder(OpenVehicleStoragePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(OpenVehicleStoragePacket::decode)
         .encoder(OpenVehicleStoragePacket::encode)
         .consumerMainThread(OpenVehicleStoragePacket::handle)
         .add();
      CHANNEL.messageBuilder(RcCarControlPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(RcCarControlPacket::decode)
         .encoder(RcCarControlPacket::encode)
         .consumerMainThread(RcCarControlPacket::handle)
         .add();
      CHANNEL.messageBuilder(VehiclePaintPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(VehiclePaintPacket::decode)
         .encoder(VehiclePaintPacket::encode)
         .consumerMainThread(VehiclePaintPacket::handle)
         .add();
      CHANNEL.messageBuilder(VehicleRadioPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(VehicleRadioPacket::decode)
         .encoder(VehicleRadioPacket::encode)
         .consumerMainThread(VehicleRadioPacket::handle)
         .add();
      CHANNEL.messageBuilder(RadioBlockPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(RadioBlockPacket::decode)
         .encoder(RadioBlockPacket::encode)
         .consumerMainThread(RadioBlockPacket::handle)
         .add();
      CHANNEL.messageBuilder(RadioStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(RadioStatePacket::decode)
         .encoder(RadioStatePacket::encode)
         .consumerMainThread(RadioStatePacket::handle)
         .add();
      CHANNEL.messageBuilder(CameraEditPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(CameraEditPacket::decode)
         .encoder(CameraEditPacket::encode)
         .consumerMainThread(CameraEditPacket::handle)
         .add();
      CHANNEL.messageBuilder(MonitorSelectPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(MonitorSelectPacket::decode)
         .encoder(MonitorSelectPacket::encode)
         .consumerMainThread(MonitorSelectPacket::handle)
         .add();
      CHANNEL.messageBuilder(CameraListPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(CameraListPacket::decode)
         .encoder(CameraListPacket::encode)
         .consumerMainThread(CameraListPacket::handle)
         .add();
      CHANNEL.messageBuilder(OpenCameraEditPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(OpenCameraEditPacket::decode)
         .encoder(OpenCameraEditPacket::encode)
         .consumerMainThread(OpenCameraEditPacket::handle)
         .add();
      CHANNEL.messageBuilder(PlanActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(PlanActionPacket::decode)
         .encoder(PlanActionPacket::encode)
         .consumerMainThread(PlanActionPacket::handle)
         .add();
      CHANNEL.messageBuilder(PlanSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(PlanSyncPacket::decode)
         .encoder(PlanSyncPacket::encode)
         .consumerMainThread(PlanSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(PlanClipboardChunkPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(PlanClipboardChunkPacket::decode)
         .encoder(PlanClipboardChunkPacket::encode)
         .consumerMainThread(PlanClipboardChunkPacket::handle)
         .add();
      CHANNEL.messageBuilder(PlanListPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(PlanListPacket::decode)
         .encoder(PlanListPacket::encode)
         .consumerMainThread(PlanListPacket::handle)
         .add();
      CHANNEL.messageBuilder(VendingBuyPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(VendingBuyPacket::decode)
         .encoder(VendingBuyPacket::encode)
         .consumerMainThread(VendingBuyPacket::handle)
         .add();
      CHANNEL.messageBuilder(EscalatorEditPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .decoder(EscalatorEditPacket::decode)
         .encoder(EscalatorEditPacket::encode)
         .consumerMainThread(EscalatorEditPacket::handle)
         .add();
      CHANNEL.messageBuilder(WeatherPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(WeatherPacket::decode)
         .encoder(WeatherPacket::encode)
         .consumerMainThread(WeatherPacket::handle)
         .add();
      CHANNEL.messageBuilder(NameColorPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
         .decoder(NameColorPacket::decode)
         .encoder(NameColorPacket::encode)
         .consumerMainThread(NameColorPacket::handle)
         .add();
   }

   public static void sendToServer(Object msg) {
      CHANNEL.sendToServer(msg);
   }

   public static void sendToPlayer(ServerPlayer player, Object msg) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
   }
}
