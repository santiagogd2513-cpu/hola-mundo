#pragma once

#include "survival.hpp"

#include <array>
#include <cstdint>

namespace survival {

enum class RoadKind { CityStreet, Highway, Mountain };
enum class RoadVehicle { Car, Van, Pickup, Bus, Truck, Tractor, Trailer, DumpTruck };

struct RoadFrame {
    District district;
    RoadKind kind;
    // Stable map segment key, shared by all directions of traffic on this segment.
    std::uint32_t segment;
    // Include nearby fleeing drivers from adjoining segments.
    unsigned fleeingDrivers;
};

struct AbandonedVehicle {
    std::uint64_t id;
    RoadVehicle type;
    unsigned slot;
};

struct TrafficPlan {
    bool suppressAmbientPopulation = false;
    unsigned fleeingDriverLimit = 0;
    unsigned escapeSpeedKph = 0;
    static constexpr unsigned maxAbandoned = 8;
    std::array<AbandonedVehicle, maxAbandoned> abandoned{};
    unsigned abandonedCount = 0;
};

TrafficPlan planTraffic(const Survival& state, const RoadFrame& road);

}  // namespace survival
