#include "controls.hpp"

#include <algorithm>

namespace survival {
namespace {

bool canGrab(const ControlFrame& frame) {
    const auto& ledge = frame.ledge;
    return frame.airborne && frame.jumpedTowardLedge && ledge.anchor != 0 &&
           ledge.reachableWall && ledge.clearGripAndExit && ledge.approachDotPercent >= 65 &&
           ledge.handGapCm <= 80 && ledge.dropFromLaunchCm <= 400 &&
           frame.fallSpeedCmPerSec <= 850;
}

}  // namespace

ControlResult Controls::update(const Survival& state, const ControlFrame& f) {
    const bool xPressed = f.xDown && !xWasDown_;
    const bool bPressed = f.bDown && !bWasDown_;
    xWasDown_ = f.xDown;
    bWasDown_ = f.bDown;
    if (!f.xDown) hold_ = Hold::None;
    if (!f.canControlOnFoot || !f.character) {
        hold_ = f.xDown ? Hold::Interrupted : Hold::None;
        pendingPiece_ = 0;
        dumping_ = false;
        dump_.cancel();
        return {};
    }

    if (f.hanging) {
        if (bPressed) return {PlayerAction::Drop, 0, 0, f.xDown, true};
        if (xPressed) return {PlayerAction::Climb, 0, 0, true};
        return {PlayerAction::None, 0, 0, f.xDown, f.bDown};
    }

    if (pendingPiece_ || dumping_) return {PlayerAction::None, 0, 0, f.xDown};

    const unsigned held = state.heldPiece(f.character);
    const bool dumpReady = held && f.dump.character == f.character && f.dump.stoppedDumpTruck &&
        f.dump.canReachBedAndPiece && state.nextDumpSlot({held, f.character, f.dump.truck});
    const bool pickupReady = state.canPickUp(f.reachablePiece, f.character);
    if (xPressed && !f.airborne) {
        if (!dumpReady && !pickupReady) return {PlayerAction::JumpOrVault, 0, 0, true};
        actor_ = f.character;
        target_ = dumpReady ? held : f.reachablePiece;
        truck_ = dumpReady ? f.dump.truck : 0;
        hold_ = dumpReady ? Hold::Dump : Hold::Pickup;
        holdMs_ = 0;
        return {PlayerAction::None, target_, 0, true};
    }

    if (f.xDown && hold_ != Hold::None) {
        if (hold_ != Hold::Interrupted) {
            const bool samePickup = hold_ == Hold::Pickup && pickupReady && target_ == f.reachablePiece;
            const bool sameDump = hold_ == Hold::Dump && dumpReady && target_ == held &&
                                  truck_ == f.dump.truck;
            if (f.airborne || actor_ != f.character || (!samePickup && !sameDump)) {
                hold_ = Hold::Interrupted;
            } else {
                holdMs_ += std::min(holdThresholdMs - holdMs_, f.heldMilliseconds);
                if (holdMs_ == holdThresholdMs) {
                    hold_ = Hold::Interrupted;
                    if (samePickup) {
                        pendingPiece_ = target_;
                        pendingActor_ = actor_;
                        return {PlayerAction::PickUp, target_, 0, true};
                    }
                    const unsigned slot = dump_.begin(state, f.dump, target_);
                    if (slot) {
                        dumping_ = true;
                        return {PlayerAction::ThrowIntoDumpBed, target_, slot, true};
                    }
                }
            }
        }
        return {PlayerAction::None, 0, 0, true};
    }

    if (!held && canGrab(f)) return {PlayerAction::GrabLedge, f.ledge.anchor};
    if (!held && !f.airborne && f.justLandedFeetFirst && f.clearRollPath &&
        f.impactSpeedCmPerSec >= 430 && f.impactSpeedCmPerSec <= 720) {
        return {PlayerAction::Roll};
    }
    return {};
}

bool Controls::finishPickup(Survival& state, unsigned character, unsigned piece, bool animationHeld) {
    const bool matches = pendingPiece_ != 0 && pendingPiece_ == piece && pendingActor_ == character;
    pendingPiece_ = 0;
    return matches && animationHeld && state.pickUp(piece, character);
}

bool Controls::finishDump(Survival& state, DumpSite site, bool animationLanded) {
    if (!dumping_) return false;
    dumping_ = false;
    return dump_.finish(state, site, animationLanded);
}

}  // namespace survival
