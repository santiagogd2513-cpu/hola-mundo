package com.example.beautifuldecor.entity;

public final class VehiclePaintExtras {
   public static final int MAX = 14;
   private static final String[] NONE_KEYS = new String[0];
   private static final int[] NONE_REFS = new int[0];

   private VehiclePaintExtras() {
   }

   public static String[] keys(String texture) {
      return switch (texture) {
         case "motorcycle" -> new String[]{"black", "engine", "brakes", "chrome", "glass", "headlight", "taillight", "seat", "dash", "plate", "details"};
         case "bicycle" -> new String[]{"chrome", "black", "saddle", "chain", "headlight", "taillight", "bell", "details"};
         case "ford_f150" -> new String[]{"black", "chrome", "bed", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "details"};
         case "delivery_truck" -> new String[]{
            "black", "chrome", "tank", "bumper", "interior", "dash", "seat", "grille", "headlight", "taillight", "marker", "glass", "details"
         };
         case "helicopter" -> new String[]{"skid", "interior", "dash", "seat", "accent", "black", "glass", "details"};
         case "bugotti_chillon" -> new String[]{
            "black", "carbon", "chrome", "interior", "dash", "seat", "intake", "headlight", "taillight", "glass", "details"
         };
         case "airliner" -> new String[]{"accent", "black", "chrome", "glass", "seat", "interior", "dash", "headlight", "taillight", "details"};
         case "furd_nofiesta" -> new String[]{"black", "chrome", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "plate", "details"};
         case "furd_transito" -> new String[]{
            "black", "chrome", "bed", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "plate", "details"
         };
         case "toyota_hilu" -> new String[]{
            "black", "chrome", "bed", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "plate", "details"
         };
         case "toyota_land_crucero" -> new String[]{
            "black", "chrome", "bed", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "plate", "details"
         };
         case "volqueta" -> new String[]{"black", "chrome", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "plate", "details"};
         case "hormigonera" -> new String[]{
            "drum", "black", "chrome", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "plate", "details"
         };
         case "bulldozer" -> new String[]{
            "blade", "track", "black", "chrome", "interior", "dash", "seat", "grille", "headlight", "taillight", "glass", "plate", "details"
         };
         case "freight_loco" -> new String[]{"accent", "black", "chrome", "glass", "interior", "headlight", "taillight", "details"};
         case "coal_wagon", "food_wagon", "mineral_wagon" -> new String[]{"accent", "black", "interior", "details"};
         case "steam_classic", "steam_modern", "metro_head" -> new String[]{
            "accent", "black", "chrome", "glass", "interior", "headlight", "taillight", "details"
         };
         case "coach_low", "coach_mid", "coach_high", "metro_car" -> new String[]{"accent", "black", "glass", "interior", "seat", "details"};
         default -> NONE_KEYS;
      };
   }

   public static int[] refs(String texture) {
      return switch (texture) {
         case "motorcycle" -> new int[]{1579037, 3287857, 7698819, 11515071, 1976643, 5067354, 9047567, 2432032, 1712160, 7763578, 1970968};
         case "bicycle" -> new int[]{11317950, 1842208, 7094050, 3355448, 4014408, 9244178, 13883615, 15791352};
         case "ford_f150" -> new int[]{1447707, 11910086, 2369067, 2895412, 1711139, 3816517, 4079428, 6317422, 6753552, 2174785, 4934996};
         case "delivery_truck" -> new int[]{
            1381915, 10133419, 9475229, 8159370, 3487550, 1974309, 3619396, 2039589, 5988457, 7147025, 15111710, 2240579, 5262426
         };
         case "helicopter" -> new int[]{5264479, 2961205, 2105893, 3751241, 2635907, 1513501, 2240578, 5264234};
         case "bugotti_chillon" -> new int[]{1578522, 2039844, 10001317, 2829104, 2039843, 3881277, 1512984, 4014409, 8785169, 2175817, 3946551};
         case "airliner" -> new int[]{3227522, 1579294, 11448765, 2043199, 2965626, 5396592, 2236965, 16184546, 11031860, 8095138};
         case "furd_nofiesta" -> new int[]{1381915, 12304845, 3026998, 1908516, 3750723, 2829362, 6053993, 8195088, 1978438, 5133417, 4145481};
         case "furd_transito" -> new int[]{1381915, 12239052, 9466184, 3487550, 1908516, 3750723, 2434604, 5922151, 7670543, 2110025, 4935779, 5000791};
         case "toyota_hilu" -> new int[]{1381914, 12304845, 9334855, 3092791, 1908516, 3750723, 2303017, 5922407, 7801615, 2044488, 4869987, 4408653};
         case "toyota_land_crucero" -> new int[]{1447450, 12304845, 9400648, 2895412, 1908516, 3750723, 2303017, 5856614, 7998224, 2110024, 4935779, 4736843};
         case "volqueta" -> new int[]{1381914, 12304845, 2829619, 1908516, 3684931, 2237224, 5922151, 7998224, 2044231, 4935779, 8288623};
         case "hormigonera" -> new int[]{13597489, 1316122, 12239051, 2829619, 1908516, 3750723, 2237224, 5856615, 7998224, 2044231, 4935779, 4737100};
         case "bulldozer" -> new int[]{6909303, 2829104, 1250328, 12173259, 2829619, 1908517, 3684931, 2434860, 5461856, 7473678, 2044488, 5133158, 4408393};
         case "freight_loco" -> new int[]{15777824, 1842466, 12106952, 2768984, 6969928, 16184024, 13115946, 3816774};
         case "coal_wagon" -> new int[]{13125150, 1842466, 2763826, 5264478};
         case "food_wagon" -> new int[]{15921124, 1842466, 10122312, 7031594};
         case "mineral_wagon" -> new int[]{14725168, 1842466, 4869720, 6961694};
         case "steam_classic" -> new int[]{14068280, 1579293, 12106952, 2768984, 6969928, 16184024, 13115946, 9843752};
         case "steam_modern" -> new int[]{15527152, 1579293, 12106952, 2768984, 6969928, 16184024, 13115946, 4606548};
         case "coach_low" -> new int[]{14466656, 1842466, 2768984, 6311998, 9594942, 4600870};
         case "coach_mid" -> new int[]{15790324, 1842466, 2768984, 9866366, 3426428, 5264992};
         case "metro_head" -> new int[]{1865938, 1579293, 12106952, 2768984, 6317680, 16184024, 13115946, 7896714};
         case "metro_car" -> new int[]{1865938, 1842466, 2768984, 9870502, 1989280, 7896714};
         case "coach_high" -> new int[]{14858818, 1842466, 2768984, 7623736, 9185332, 3942430};
         default -> NONE_REFS;
      };
   }
}
