package com.example.beautifuldecor.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class VehiclePaint {
   public static final int BODY = 0;
   public static final int HANDLE = 1;
   public static final int RIM = 2;
   public static final int MAIN = 3;
   public static final int EXTRA_FIRST = 3;
   public static final int CHANNELS = 17;
   public static final int ORIGINAL = -1;
   private static final String TAG = "VehiclePaint";

   private VehiclePaint() {
   }

   public static int clean(VehiclePaint.Kind kind, int channel, int rgb) {
      return kind.has(channel) && rgb != -1 && (rgb & 16777215) != kind.reference(channel) ? rgb & 16777215 : -1;
   }

   public static int[] colors(PaintableVehicle vehicle) {
      VehiclePaint.Kind kind = vehicle.paintKind();
      int[] preview = vehicle.getPaintPreview();
      int[] out = new int[17];

      for (int ch = 0; ch < 17; ch++) {
         if (!kind.has(ch)) {
            out[ch] = -1;
         } else {
            int raw = preview != null && ch < preview.length ? preview[ch] : vehicle.getPaintRaw(ch);
            out[ch] = raw < 0 ? kind.reference(ch) : raw & 16777215;
         }
      }

      return out;
   }

   public static boolean isCustom(PaintableVehicle vehicle) {
      for (int ch = 0; ch < 17; ch++) {
         if (vehicle.getPaintRaw(ch) >= 0) {
            return true;
         }
      }

      return false;
   }

   public static ItemStack carry(PaintableVehicle vehicle, ItemStack stack) {
      if (isCustom(vehicle)) {
         int[] raw = new int[17];

         for (int ch = 0; ch < 17; ch++) {
            raw[ch] = vehicle.getPaintRaw(ch);
         }

         stack.getOrCreateTag().putIntArray("VehiclePaint", raw);
      }

      return stack;
   }

   public static void restore(PaintableVehicle vehicle, ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null) {
         read(vehicle, tag);
      }
   }

   public static void write(PaintableVehicle vehicle, CompoundTag tag) {
      int[] raw = new int[17];

      for (int ch = 0; ch < 17; ch++) {
         raw[ch] = vehicle.getPaintRaw(ch);
      }

      tag.putIntArray("VehiclePaint", raw);
   }

   public static void read(PaintableVehicle vehicle, CompoundTag tag) {
      if (tag.contains("VehiclePaint")) {
         int[] raw = tag.getIntArray("VehiclePaint");
         VehiclePaint.Kind kind = vehicle.paintKind();

         for (int ch = 0; ch < 17; ch++) {
            vehicle.setPaintRaw(ch, ch < raw.length ? clean(kind, ch, raw[ch]) : -1);
         }
      }
   }

   public static enum Kind {
      MOTORCYCLE("motorcycle", 13111320, -1, 13505050),
      BICYCLE("bicycle", 2533560, -1, 12896464),
      PICKUP("ford_f150", 1189476, 11581122, 13554394),
      DELIVERY_TRUCK("delivery_truck", 15527668, 11581122, 13554394),
      HELICOPTER("helicopter", 15396082, 11581122, -1),
      SUPERCAR("bugotti_chillon", 1594582, 2632242, 15504920),
      AIRLINER("airliner", 15396082, 11581122, -1),
      FREIGHT_LOCO("freight_loco", 13125150, 15253536, 9080472),
      COAL_WAGON("coal_wagon", 3817030, 15253536, 9080472),
      FOOD_WAGON("food_wagon", 4161592, 15253536, 9080472),
      MINERAL_WAGON("mineral_wagon", 10835499, 15253536, 9080472),
      SEMI_TRUCK("semi_truck", 11866651, 11581122, 13554394),
      STEAM_CLASSIC("steam_classic", 2381886, 15253536, 9080472),
      STEAM_MODERN("steam_modern", 2244214, 15253536, 9080472),
      COACH_LOW("coach_low", 8015922, 15253536, 9080472),
      COACH_MID("coach_mid", 3039886, 15253536, 9080472),
      COACH_HIGH("coach_high", 7347242, 15253536, 9080472),
      METRO_HEAD("metro_head", 15264496, 15253536, 9080472),
      METRO_CAR("metro_car", 15264496, 15253536, 9080472),
      FURD_NOFIESTA("furd_nofiesta", 12853798, 2500654, 13422810),
      FURD_TRANSITO("furd_transito", 15132910, 3290170, 12896466),
      TOYOTA_HILU("toyota_hilu", 9212574, 2895412, 12501708),
      TOYOTA_LAND_CRUCERO("toyota_land_crucero", 2642492, 2895412, 12501708),
      VOLQUETA("volqueta", 15513628, 2895412, 12370122),
      HORMIGONERA("hormigonera", 14869738, 2895412, 12370122),
      BULLDOZER("bulldozer", 16040984, -1, 7633026);

      private final String texture;
      private final int[] reference;
      private final String[] extraKeys;
      private final int[] extraRefs;

      private Kind(String texture, int body, int handle, int rim) {
         this.texture = texture;
         this.reference = new int[]{body, handle, rim};
         this.extraKeys = VehiclePaintExtras.keys(texture);
         this.extraRefs = VehiclePaintExtras.refs(texture);
      }

      public String texture() {
         return this.texture;
      }

      public boolean has(int channel) {
         if (channel >= 0 && channel < 17) {
            return channel < 3 ? this.reference[channel] >= 0 : channel - 3 < this.extraKeys.length;
         } else {
            return false;
         }
      }

      public int reference(int channel) {
         if (!this.has(channel)) {
            return -1;
         } else {
            return channel < 3 ? this.reference[channel] : this.extraRefs[channel - 3];
         }
      }

      public int extraCount() {
         return this.extraKeys.length;
      }

      public String extraKey(int index) {
         return this.extraKeys[index];
      }
   }
}
