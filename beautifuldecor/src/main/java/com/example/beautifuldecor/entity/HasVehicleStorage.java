package com.example.beautifuldecor.entity;

import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;

public interface HasVehicleStorage {
   int storageRows();

   @Nullable
   SimpleContainer getStorage();

   Component storageTitle();

   default boolean hasStorage() {
      return this.storageRows() > 0 && this.getStorage() != null;
   }
}
