#include "salvage.hpp"

namespace survival {
namespace {

bool readyToLoad(DumpSite site) {
    return site.stoppedDumpTruck && site.canReachBedAndPiece;
}

bool validPose(VehiclePose pose) {
    return pose == VehiclePose::Upright || pose == VehiclePose::LeftSide ||
           pose == VehiclePose::RightSide;
}

}  // namespace

unsigned DumpLoading::begin(const Survival& state, DumpSite site, unsigned piece) {
    if (pending_ || !readyToLoad(site)) return 0;
    const DumpLoad load{piece, site.character, site.truck};
    const unsigned slot = state.nextDumpSlot(load);
    if (slot) pending_ = Pending{load, slot};
    return slot;
}

bool DumpLoading::finish(Survival& state, DumpSite site, bool animationLanded) {
    if (!pending_) return false;
    const Pending action = *pending_;
    cancel();
    return animationLanded && readyToLoad(site) && site.character == action.load.character &&
           site.truck == action.load.truck && state.loadDumpBed(action.load, action.slot);
}

bool canMoveVehicleBarrier(const VehicleSite& site, VehiclePose goal) {
    return site.id != 0 && validPose(site.currentPose) && validPose(goal) &&
           site.currentPose != goal && site.stoppedAndEmpty && site.playerInReach &&
           site.clearanceForPose && !site.missionVehicle;
}

bool finishVehicleBarrier(Survival& state, const VehicleSite& site, VehiclePose goal,
                          Position finalPosition, bool physicsSettled) {
    if (!physicsSettled || site.currentPose != goal || !site.stoppedAndEmpty ||
        site.missionVehicle) return false;
    return state.setVehicleBarrier(site.id, site.area, finalPosition, goal);
}

}  // namespace survival
