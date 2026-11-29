package com.example.beautifuldecor.radio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class RadioPicker {
   public static final int MAX_PLAYING = 3;
   public static final double RANGE = 40.0;

   private RadioPicker() {
   }

   public static List<Integer> pick(List<RadioPicker.Candidate> candidates, int max) {
      List<RadioPicker.Candidate> sorted = new ArrayList<>();

      for (RadioPicker.Candidate c : candidates) {
         if (c.own() || c.distance() <= 40.0) {
            sorted.add(c);
         }
      }

      sorted.sort(
         Comparator.<RadioPicker.Candidate, Boolean>comparing(cx -> !cx.own())
            .thenComparingDouble(RadioPicker.Candidate::distance)
            .thenComparingInt(RadioPicker.Candidate::id)
      );
      List<Integer> out = new ArrayList<>();

      for (RadioPicker.Candidate cx : sorted) {
         if (out.size() >= Math.max(0, max)) {
            break;
         }

         if (!out.contains(cx.id())) {
            out.add(cx.id());
         }
      }

      return out;
   }

   public record Candidate(int id, double distance, boolean own) {
   }
}
