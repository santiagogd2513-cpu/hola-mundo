#pragma once

#include "salvage.hpp"

namespace survival {

enum class PlayerAction { None, JumpOrVault, PickUp, ThrowIntoDumpBed, GrabLedge, Climb, Drop, Roll };

struct LedgeProbe {
    unsigned anchor = 0;
    unsigned handGapCm = 0;
    unsigned dropFromLaunchCm = 0;
    unsigned approachDotPercent = 0;
    bool reachableWall = false;
    bool clearGripAndExit = false;
};

struct ControlFrame {
    unsigned heldMilliseconds = 0;
    unsigned character = 0;
    bool canControlOnFoot = false;
    bool xDown = false;
    bool bDown = false;
    unsigned reachablePiece = 0;
    DumpSite dump{};
    bool hanging = false;
    bool airborne = false;
    bool jumpedTowardLedge = false;
    unsigned fallSpeedCmPerSec = 0;
    LedgeProbe ledge{};
    bool justLandedFeetFirst = false;
    unsigned impactSpeedCmPerSec = 0;
    bool clearRollPath = false;
};

struct ControlResult {
    PlayerAction action = PlayerAction::None;
    unsigned target = 0;
    unsigned dumpSlot = 0;
    bool consumeX = false;
    bool consumeB = false;
};

class Controls {
public:
    static constexpr unsigned holdThresholdMs = 500;

    ControlResult update(const Survival& state, const ControlFrame& frame);
    bool finishPickup(Survival& state, unsigned character, unsigned reachablePiece, bool animationHeld);
    bool finishDump(Survival& state, DumpSite site, bool animationLanded);

private:
    enum class Hold { None, Pickup, Dump, Interrupted };
    bool xWasDown_ = false;
    bool bWasDown_ = false;
    Hold hold_ = Hold::None;
    unsigned holdMs_ = 0;
    unsigned target_ = 0;
    unsigned actor_ = 0;
    unsigned truck_ = 0;
    unsigned pendingPiece_ = 0;
    unsigned pendingActor_ = 0;
    bool dumping_ = false;
    DumpLoading dump_;
};

}  // namespace survival
