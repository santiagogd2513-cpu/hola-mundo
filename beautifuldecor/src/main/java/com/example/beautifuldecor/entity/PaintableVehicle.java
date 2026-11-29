package com.example.beautifuldecor.entity;

import javax.annotation.Nullable;

public interface PaintableVehicle {
   VehiclePaint.Kind paintKind();

   int getPaintRaw(int var1);

   void setPaintRaw(int var1, int var2);

   @Nullable
   int[] getPaintPreview();

   void setPaintPreview(@Nullable int[] var1);
}
