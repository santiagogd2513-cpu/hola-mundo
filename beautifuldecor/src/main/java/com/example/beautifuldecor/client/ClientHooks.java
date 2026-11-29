package com.example.beautifuldecor.client;

import com.example.beautifuldecor.elevator.ElevatorZone;
import com.example.beautifuldecor.megaphone.client.MicrophoneScreen;
import com.example.beautifuldecor.network.ElevatorControllerPacket;
import com.example.beautifuldecor.network.ElevatorDisplayPacket;
import com.example.beautifuldecor.network.StationOpenPacket;
import com.example.beautifuldecor.network.TrainMenuOpenPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class ClientHooks {
   public static void openEscalatorScreen(BlockPos pos) {
      Minecraft.getInstance().setScreen(new EscalatorScreen(pos));
   }

   public static void openVendingScreen(BlockPos lowerPos) {
      Minecraft.getInstance().setScreen(new VendingScreen(lowerPos));
   }

   public static void openPlanScreen() {
      Minecraft.getInstance().setScreen(new PlanScreen());
   }

   public static void openMicrophoneScreen(BlockPos pos) {
      Minecraft.getInstance().setScreen(new MicrophoneScreen(pos));
   }

   public static void openRadioScreen(BlockPos pos) {
      Minecraft.getInstance().setScreen(new VehicleRadioScreen(new RadioBlockClient.TableSource(pos)));
   }

   public static void openCameraListScreen(BlockPos monitor) {
      Minecraft.getInstance().setScreen(new CameraListScreen(monitor));
   }

   public static void openCameraEditScreen(BlockPos camera) {
      Minecraft.getInstance().setScreen(new CameraEditScreen(camera));
   }

   public static void openTelevisionScreen(BlockPos pos) {
      Minecraft.getInstance().setScreen(new TelevisionScreen(pos));
   }

   public static void openElevatorController(ElevatorControllerPacket packet) {
      ElevatorOverlay.show(ElevatorZone.of(packet.pos, packet.facing, packet.width, packet.depth, packet.height, packet.offX, packet.offY, packet.offZ));
      if (packet.openMenu) {
         Minecraft.getInstance().setScreen(new ElevatorControllerScreen(packet));
      }
   }

   public static void openElevatorDisplay(ElevatorDisplayPacket packet) {
      Minecraft.getInstance().setScreen(new ElevatorDisplayScreen(packet));
   }

   public static void openTrainMenu(TrainMenuOpenPacket packet) {
      Minecraft.getInstance().setScreen(new TrainRemoteScreen(packet));
   }

   public static void openStation(StationOpenPacket packet) {
      Minecraft.getInstance().setScreen(new StationScreen(packet));
   }
}
