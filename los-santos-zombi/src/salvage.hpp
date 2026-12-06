#pragma once

#include "survival.hpp"

#include <optional>

namespace survival {

struct DumpSite {
    unsigned character;
    unsigned truck;
    bool stoppedDumpTruck;
    bool canReachBedAndPiece;
};

class DumpLoading {
public:
    // Start climbing and throwing only when begin returns a bed slot.
    unsigned begin(const Survival& state, DumpSite site, unsigned piece);
    // Call when the throw lands. A failed or interrupted animation leaves the piece in place.
    bool finish(Survival& state, DumpSite site, bool animationLanded);
    void cancel() { pending_.reset(); }

private:
    struct Pending {
        DumpLoad load;
        unsigned slot;
    };

    std::optional<Pending> pending_;
};

struct VehicleSite {
    unsigned id;
    Area area;
    VehiclePose currentPose;
    bool stoppedAndEmpty;
    bool playerInReach;
    bool clearanceForPose;
    bool missionVehicle;
};

bool canMoveVehicleBarrier(const VehicleSite& site, VehiclePose goal);
bool finishVehicleBarrier(Survival& state, const VehicleSite& site, VehiclePose goal,
                          Position finalPosition, bool physicsSettled);

}  // namespace survival
