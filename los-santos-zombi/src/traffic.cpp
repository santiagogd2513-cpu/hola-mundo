#include "traffic.hpp"

namespace survival {
namespace {

std::uint32_t mix(std::uint32_t key) {
    key ^= key >> 16;
    key *= 0x7feb352du;
    key ^= key >> 15;
    key *= 0x846ca68bu;
    return key ^ (key >> 16);
}

unsigned wreckCount(RoadKind kind, std::uint32_t key) {
    const unsigned roll = key % 100;
    switch (kind) {
    case RoadKind::Highway:
        return roll < 34 ? 4 + (key >> 8) % 5 : 0;
    case RoadKind::CityStreet:
        return roll < 22 ? 2 + (key >> 8) % 3 : 0;
    case RoadKind::Mountain:
        return roll < 10 ? 1 : 0;
    }
    return 0;
}

RoadVehicle wreckType(RoadKind kind, std::uint32_t key) {
    constexpr RoadVehicle highway[] = {
        RoadVehicle::Car, RoadVehicle::Car, RoadVehicle::Van, RoadVehicle::Pickup,
        RoadVehicle::Bus, RoadVehicle::Truck, RoadVehicle::Tractor, RoadVehicle::Trailer,
        RoadVehicle::DumpTruck
    };
    constexpr RoadVehicle city[] = {
        RoadVehicle::Car, RoadVehicle::Car, RoadVehicle::Van, RoadVehicle::Pickup,
        RoadVehicle::Bus, RoadVehicle::Truck, RoadVehicle::DumpTruck
    };
    constexpr RoadVehicle mountain[] = {
        RoadVehicle::Car, RoadVehicle::Van, RoadVehicle::Pickup, RoadVehicle::Truck
    };
    if (kind == RoadKind::Highway) return highway[key % (sizeof(highway) / sizeof(*highway))];
    if (kind == RoadKind::Mountain) return mountain[key % (sizeof(mountain) / sizeof(*mountain))];
    return city[key % (sizeof(city) / sizeof(*city))];
}

}  // namespace

TrafficPlan planTraffic(const Survival& state, const RoadFrame& road) {
    TrafficPlan plan;
    if (state.intro() != Intro::Complete || !state.districtReached(road.district)) return plan;

    plan.suppressAmbientPopulation = true;
    switch (road.kind) {
    case RoadKind::Highway:
        plan.fleeingDriverLimit = 2;
        plan.escapeSpeedKph = 145;
        break;
    case RoadKind::CityStreet:
        plan.fleeingDriverLimit = 1;
        plan.escapeSpeedKph = 105;
        break;
    case RoadKind::Mountain:
        plan.fleeingDriverLimit = 1;
        plan.escapeSpeedKph = 80;
        break;
    }
    if (road.segment == 0) return plan;
    const auto key = mix(road.segment);
    const auto count = wreckCount(road.kind, key);
    for (unsigned slot = 0; slot < count; ++slot) {
        const auto id = (static_cast<std::uint64_t>(road.segment) << 4) | (slot + 1);
        if (state.roadVehicleRecovered(id)) continue;
        const auto type = wreckType(road.kind, mix(key + slot + 1));
        plan.abandoned[plan.abandonedCount++] = {id, type, slot};
    }
    return plan;
}

}  // namespace survival
