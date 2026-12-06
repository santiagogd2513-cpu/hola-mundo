#include "story.hpp"
#include "controls.hpp"
#include "tu0_title.h"
#include "salvage.hpp"

#include <cstdlib>
#include <iostream>
#include <sstream>

using namespace survival;

#define CHECK(expression) do { \
    if (!(expression)) { \
        std::cerr << "Línea " << __LINE__ << ": " << #expression << '\n'; \
        std::exit(EXIT_FAILURE); \
    } \
} while (false)

void outbreak() {
    CHECK(Survival::chooseCharacter(true, true, true) == Character::Trevor);
    CHECK(Survival::chooseCharacter(false, true, true) == Character::Franklin);
    CHECK(Survival::chooseCharacter(false, false, true) == Character::Michael);
    CHECK(Survival::chooseCharacter(false, false, false) == Character::None);
    Survival state;
    CHECK(!state.arriveInSandyShores(Character::Franklin, false));
    CHECK(!state.seed(20));
    CHECK(!state.expose(20, 21, District::SandyShores));
    CHECK(!state.expose(20, 50, District::SandyShores));
    CHECK(state.arriveInSandyShores(Character::Franklin, true));
    state.advance(Survival::introDelaySeconds - 1);
    CHECK(state.trackedPeds().empty());
    CHECK(!state.seed(20));
    state.advance(1);
    CHECK(state.seed(20));
    CHECK(state.trackedPeds().size() == 1);
    CHECK(!state.seed(99));
    CHECK(!state.expose(20, 22, District::LosSantos));
    CHECK(state.expose(20, 21, District::GrandSenora));
    CHECK(!state.districtReached(District::GrandSenora));
    CHECK(!state.expose(21, 22, District::Route68));
    CHECK(!state.expose(20, 21, District::SandyShores));
    CHECK(!state.expose(20, 50, District::SandyShores));
    state.advance(Survival::infectionDelaySeconds - 1);
    CHECK(!state.confirmTurn(21));
    state.advance(1);
    CHECK(state.confirmTurn(21));
    CHECK(state.districtReached(District::GrandSenora));
    CHECK(state.expose(21, 22, District::Route68));
    state.advance(Survival::infectionDelaySeconds);
    CHECK(state.confirmTurn(22));
    CHECK(state.expose(22, 23, District::LosSantos));

    for (Ped ped = 100; state.trackedPeds().size() < Survival::activePedLimit; ++ped) {
        CHECK(state.expose(20, ped, District::SandyShores));
        state.advance(Survival::exposureCooldownSeconds);
    }
    CHECK(!state.expose(20, 200, District::SandyShores));

    std::stringstream saved;
    state.removePed(20, true);
    CHECK(state.write(saved));
    Survival loaded;
    CHECK(loaded.read(saved));
    CHECK(loaded.trackedPeds().empty());
    CHECK(!loaded.seed(70));
    CHECK(!loaded.restoreCarrier(70, District::LosSantos));
    CHECK(loaded.restoreCarrier(70, District::SandyShores));
    CHECK(!loaded.restoreCarrier(71, District::SandyShores));
    CHECK(loaded.restoreCarrier(71, District::GrandSenora));
    CHECK(loaded.restoreCarrier(72, District::Route68));
}

void building() {
    Survival state;
    const Position street{1, 2, 3, 0};
    const Position yard{4, 5, 6, 90};
    CHECK(state.pieces().empty());
    CHECK(!state.place(1, 1, 0, Area::FranklinHome, yard));
    CHECK(state.discover(1, Kind::Fence, street));
    CHECK(!state.discover(1, Kind::Fence, street));
    CHECK(state.discover(2, Kind::ElectricFence, street, {SalvageSite::PoliceStation, true}));
    CHECK(state.discover(3, Kind::Generator, street));
    CHECK(!state.place(1, 1, 0, Area::FranklinHome, yard));
    CHECK(state.collect(1, 1, 0));
    CHECK(!state.collect(1, 1, 0));
    CHECK(!state.place(1, 2, 0, Area::FranklinHome, yard));
    CHECK(state.place(1, 1, 0, Area::FranklinHome, yard));
    CHECK(state.dismantle(1, 1, 0));
    CHECK(state.place(1, 1, 0, Area::MichaelHome, yard));
    CHECK(!state.collect(2, 1, 0));
    CHECK(state.collect(2, 1, 401));
    CHECK(!state.place(2, 1, 402, Area::TrevorHome, yard));
    CHECK(state.place(2, 1, 401, Area::TrevorHome, yard));
    CHECK(state.collect(3, 1, 401));
    CHECK(state.place(3, 1, 401, Area::TrevorHome, {5, 5, 6, 10}));
    CHECK(state.connect(2, 3));
    CHECK(!state.electrified(2));
    CHECK(state.refuel(3, 2));
    CHECK(state.electrified(2));
    CHECK(state.damage(2, 35));
    state.advance(1);
    std::stringstream saved;
    CHECK(state.write(saved));
    Survival loaded;
    CHECK(loaded.read(saved));
    CHECK(loaded.pieces().at(0).area == Area::MichaelHome);
    CHECK(loaded.pieces().at(1).condition == 65);
    CHECK(loaded.electrified(2));
    loaded.advance(1);
    CHECK(!loaded.electrified(2));
    CHECK(loaded.refuel(3, 1));
    CHECK(loaded.dismantle(3, 1, 401));
    CHECK(!loaded.electrified(2));
    CHECK(!loaded.connect(2, 3));
    std::stringstream invalid("LSZ2 0 0 0 0 0 0 0 0 0 0 1");
    CHECK(!loaded.read(invalid));
    CHECK(loaded.pieces().size() == 3);
}

void salvageAndVehicles() {
    Survival state;
    const Position ground{2, 3, 4, 0};
    const Position roadside{6, 7, 8, 125};
    const SalvageSource vehicle{SalvageSite::Vehicle};

    CHECK(!state.discover(1, Kind::CarDoor, ground));
    CHECK(state.discover(1, Kind::CarDoor, ground, vehicle));
    CHECK(state.discover(2, Kind::Hood, ground, vehicle));
    CHECK(state.discover(3, Kind::TrunkLid, ground, vehicle));
    CHECK(state.discover(4, Kind::Wheel, ground, vehicle));
    CHECK(state.discover(5, Kind::LooseTire, ground));
    CHECK(state.discover(6, Kind::MetalGrille, ground));
    CHECK(!state.discover(7, Kind::Brick, ground, {SalvageSite::Construction}));
    CHECK(state.discover(7, Kind::Brick, ground, {SalvageSite::UnfinishedConstruction}));
    CHECK(!state.discover(8, Kind::ElectricFence, ground, {SalvageSite::PoliceStation, false}));
    CHECK(!state.discover(8, Kind::ElectricFence, ground, {SalvageSite::Street, true}));
    CHECK(state.discover(8, Kind::ElectricFence, ground, {SalvageSite::PoliceStation, true}));
    CHECK(state.collect(6, 1, 0));
    CHECK(state.place(6, 1, 0, Area::FranklinHome, roadside));

    DumpLoading animation;
    const DumpSite parked{1, 900, true, true};
    CHECK(state.collect(1, 1, 0));
    CHECK(!animation.begin(state, {2, 900, true, true}, 1));
    CHECK(!animation.begin(state, {1, 900, false, true}, 1));
    CHECK(animation.begin(state, parked, 1) == 1);
    CHECK(!animation.begin(state, parked, 2));
    CHECK(!animation.finish(state, parked, false));
    CHECK(state.pieces().front().location == Location::Hand);
    CHECK(animation.begin(state, parked, 1) == 1);
    CHECK(!animation.finish(state, {1, 902, true, true}, true));
    CHECK(animation.begin(state, parked, 1) == 1);
    CHECK(animation.finish(state, parked, true));
    CHECK(state.pieces().front().location == Location::DumpBed);
    CHECK(!animation.begin(state, parked, 1));
    CHECK(animation.begin(state, parked, 8) == 2);
    CHECK(animation.finish(state, parked, true));
    CHECK(!state.unloadDumpBed(1, 902, roadside));
    CHECK(state.unloadDumpBed(1, 900, roadside));
    CHECK(state.pieces().front().position.heading == 125);
    CHECK(state.pieces().at(7).dumpSlot == 2);
    CHECK(animation.begin(state, parked, 2) == 1);
    CHECK(animation.finish(state, parked, true));
    CHECK(state.place(2, 1, 900, Area::TrevorHome, roadside));

    for (unsigned i = 1; i < Survival::dumpBedCapacity; ++i) {
        CHECK(state.discover(100 + i, Kind::LooseTire, ground));
        CHECK(animation.begin(state, parked, 100 + i) != 0);
        CHECK(animation.finish(state, parked, true));
    }
    CHECK(!animation.begin(state, parked, 7));

    const VehicleSite van{11, Area::World, VehiclePose::LeftSide, true, true, true, false};
    CHECK(canMoveVehicleBarrier(van, VehiclePose::Upright));
    auto moved = van;
    moved.currentPose = VehiclePose::Upright;
    CHECK(!finishVehicleBarrier(state, moved, VehiclePose::Upright, roadside, false));
    CHECK(finishVehicleBarrier(state, moved, VehiclePose::Upright, roadside, true));
    moved.stoppedAndEmpty = false;
    CHECK(!canMoveVehicleBarrier(moved, VehiclePose::RightSide));
    moved.stoppedAndEmpty = true;
    CHECK(canMoveVehicleBarrier(moved, VehiclePose::RightSide));
    moved.currentPose = VehiclePose::RightSide;
    CHECK(finishVehicleBarrier(state, moved, VehiclePose::RightSide, roadside, true));

    std::stringstream save;
    CHECK(state.write(save));
    Survival loaded;
    CHECK(loaded.read(save));
    CHECK(loaded.vehicleBarriers().size() == 1);
    CHECK(loaded.vehicleBarriers().front().pose == VehiclePose::RightSide);
    CHECK(loaded.releaseVehicleBarrier(11));
    CHECK(loaded.vehicleBarriers().empty());
    CHECK(loaded.pieces().at(7).dumpSlot == 2);
    CHECK(loaded.pieces().at(7).holder == 900);
    CHECK(!animation.begin(loaded, parked, 7));
    CHECK(loaded.unloadDumpBed(8, 900, roadside));
    CHECK(animation.begin(loaded, parked, 7) == 2);
    CHECK(animation.finish(loaded, parked, true));

    std::stringstream legacy("LSZ2 0 0 0 0 0 0 0 0 0 0 1\n"
        "8 3 3 0 1 2 3 4 0 100 0 0\n");
    CHECK(loaded.read(legacy));
    CHECK(loaded.pieces().front().kind == Kind::ElectricFence);
    CHECK(loaded.pieces().front().area == Area::FranklinHome);
}

void capacity() {
    Survival state;
    CHECK(state.currentActivePedLimit() == 290);
    CHECK(!state.setActivePedLimit(543));
    CHECK(state.setActivePedLimit(542));
    CHECK(state.arriveInSandyShores(Character::Trevor, true));
    state.advance(Survival::introDelaySeconds);
    CHECK(state.seed(1));
    for (Ped ped = 2; ped <= 542; ++ped) {
        CHECK(state.expose(1, ped, District::SandyShores));
        state.advance(Survival::infectionDelaySeconds);
        CHECK(state.confirmTurn(ped));
    }
    CHECK(state.trackedPeds().size() == 542);
    CHECK(!state.expose(1, 543, District::SandyShores));
    CHECK(state.setActivePedLimit(290));
    CHECK(state.trackedPeds().size() == 542);
    CHECK(!state.expose(1, 543, District::SandyShores));
    std::stringstream save;
    CHECK(state.write(save));
    Survival loaded;
    CHECK(loaded.read(save));
    for (Ped ped = 1; ped <= 290; ++ped) {
        CHECK(loaded.restoreCarrier(ped, District::SandyShores));
    }
    CHECK(!loaded.restoreCarrier(291, District::SandyShores));
    CHECK(loaded.setActivePedLimit(542));
    for (Ped ped = 291; ped <= 542; ++ped) {
        CHECK(loaded.restoreCarrier(ped, District::SandyShores));
    }
    CHECK(!loaded.restoreCarrier(543, District::SandyShores));
}

class FakeGame final : public StoryGame {
public:
    ArrivalStatus advanceArrival(ArrivalStep step, const ArrivalPlan& plan) override {
        lastCharacter = plan.character;
        vehicle = plan.vehicle;
        wantsChop = plan.bringChop;
        arrivalSpeed = plan.speedKph;
        lastStep = step;
        if (!loaded || (step == ArrivalStep::SeatPassengers && wantsChop && !hasChop)) {
            return ArrivalStatus::Waiting;
        }
        return ArrivalStatus::Ready;
    }

    void cancelArrival(const ArrivalPlan&) override { ++cancellations; }
    Ped turnFirstResident() override {
        ++attempts;
        return availableResident;
    }
    bool turnResident(Ped ped) override {
        return ped == availableResident;
    }

    void suppressAmbientPopulation(bool suppress) override { suppressed = suppress; }
    void maintainAbandonedVehicles(const RoadFrame&, const TrafficPlan& plan) override {
        ++maintenanceCalls;
        lastAbandoned = plan.abandonedCount;
    }
    bool startFleeingDriver(const RoadFrame&, unsigned speedKph) override {
        ++escapeCalls;
        lastSpeed = speedKph;
        return canStartDriver;
    }

    bool loaded = false;
    bool hasChop = false;
    bool wantsChop = false;
    ArrivalVehicle vehicle = ArrivalVehicle::MichaelCar;
    unsigned arrivalSpeed = 0;
    unsigned cancellations = 0;
    ArrivalStep lastStep = ArrivalStep::SelectDriver;
    bool suppressed = false;
    bool canStartDriver = true;
    unsigned maintenanceCalls = 0;
    unsigned lastAbandoned = 0;
    unsigned escapeCalls = 0;
    unsigned lastSpeed = 0;
    unsigned attempts = 0;
    Character lastCharacter = Character::None;
    Ped availableResident = 0;
};

void introIntegration() {
    Survival state;
    FakeGame game;
    updateStory(state, game, {false, true, true, true, 0});
    CHECK(game.lastCharacter == Character::None);
    updateStory(state, game, {true, false, true, true, 1});
    CHECK(game.lastCharacter == Character::Franklin);
    CHECK(game.vehicle == ArrivalVehicle::FranklinCar);
    CHECK(game.wantsChop);
    CHECK(state.intro() == Intro::AwaitingArrival);
    game.loaded = true;
    for (unsigned i = 0; i < 3; ++i) {
        updateStory(state, game, {true, true, true, true, 1});
    }
    CHECK(game.lastCharacter == Character::Franklin);
    updateStory(state, game, {true, true, true, true, 1});
    CHECK(game.lastStep == ArrivalStep::SeatPassengers);
    CHECK(state.intro() == Intro::AwaitingArrival);
    game.hasChop = true;
    updateStory(state, game, {false, false, false, false, 0, nullptr, true});
    updateStory(state, game, {true, false, true, true, 1});
    CHECK(state.intro() == Intro::AwaitingArrival);
    updateStory(state, game, {true, false, true, true, 1});
    CHECK(game.lastStep == ArrivalStep::GiveBackControl);
    CHECK(state.intro() == Intro::WatchingTheStorm);
    CHECK(game.attempts == 0);
    updateStory(state, game, {true, false, true, true, Survival::introDelaySeconds});
    CHECK(game.attempts == 1);
    CHECK(state.trackedPeds().empty());
    game.availableResident = 123;
    updateStory(state, game, {true, false, true, true, 1});
    CHECK(state.trackedPeds().size() == 1);
    updateStory(state, game, {true, false, true, true, 1});
    CHECK(game.attempts == 2);

    Survival trevor;
    FakeGame rush;
    updateStory(trevor, rush, {true, true, true, true, SandyShoresArrival::stageTimeoutSeconds});
    CHECK(rush.cancellations == 1);
    rush.loaded = true;
    updateStory(trevor, rush, {true, true, true, true, SandyShoresArrival::retryDelaySeconds});
    for (unsigned i = 0; i < 6; ++i) updateStory(trevor, rush, {true, true, true, true, 0});
    CHECK(rush.lastCharacter == Character::Trevor);
    CHECK(rush.vehicle == ArrivalVehicle::TrevorTruck);
    CHECK(rush.arrivalSpeed > game.arrivalSpeed);
    CHECK(!rush.wantsChop);
    CHECK(trevor.intro() == Intro::WatchingTheStorm);
}

void tu0Titles() {
    LszExecutionInfo candidate{1, 0x10000000, 0x10000000, LSZ_GTA5_TITLE_ID, 0, 0, 2, 2, 0};
    CHECK(lsz_classify_title(&candidate) == LSZ_BASE_TITLE_CANDIDATE);
    LszExecutionInfo other = candidate;
    other.disc_number = 1;
    CHECK(lsz_classify_title(&other) == LSZ_INSTALL_DISC);
    CHECK(!lsz_same_game_build(&candidate, &other));
    other = candidate;
    other.version++;
    CHECK(lsz_classify_title(&other) == LSZ_UPDATED_TITLE);
    other = candidate;
    other.title_id = 1;
    CHECK(lsz_classify_title(&other) == LSZ_OTHER_TITLE);
    CHECK(lsz_same_game_build(&candidate, &candidate));
}

void traffic() {
    Survival state;
    FakeGame game;
    RoadFrame highway{District::LosSantos, RoadKind::Highway, 1, 0};
    CHECK(!planTraffic(state, highway).suppressAmbientPopulation);
    CHECK(state.arriveInSandyShores(Character::Trevor, true));
    state.advance(Survival::introDelaySeconds);
    CHECK(state.seed(1));
    CHECK(!planTraffic(state, highway).suppressAmbientPopulation);
    for (Ped id = 2; id <= 4; ++id) {
        CHECK(state.expose(id - 1, id, static_cast<District>(id - 1)));
        state.advance(Survival::infectionDelaySeconds);
        CHECK(state.confirmTurn(id));
    }

    unsigned totals[3]{};
    bool types[8]{};
    for (unsigned segment = 1; segment <= 500; ++segment) {
        for (unsigned kind = 0; kind < 3; ++kind) {
            const RoadFrame road{District::LosSantos, static_cast<RoadKind>(kind), segment, 0};
            const auto plan = planTraffic(state, road);
            CHECK(plan.suppressAmbientPopulation);
            totals[kind] += plan.abandonedCount;
            if (kind == 0) CHECK(plan.abandonedCount <= 4);
            if (kind == 1) {
                CHECK(plan.abandonedCount == 0 || plan.abandonedCount >= 4);
                CHECK(plan.abandonedCount <= 8);
                for (unsigned i = 0; i < plan.abandonedCount; ++i) {
                    types[static_cast<unsigned>(plan.abandoned[i].type)] = true;
                }
            }
            if (kind == 2) CHECK(plan.abandonedCount <= 1);
        }
    }
    CHECK(totals[1] > totals[0] && totals[0] > totals[2] && totals[2] > 0);
    for (bool present : types) CHECK(present);

    while (planTraffic(state, highway).abandonedCount == 0) ++highway.segment;
    const auto original = planTraffic(state, highway);
    CHECK(state.rememberRecoveredRoadVehicle(original.abandoned[0].id));
    CHECK(state.rememberRecoveredRoadVehicle(original.abandoned[0].id));
    CHECK(!state.rememberRecoveredRoadVehicle(0));
    std::stringstream save;
    CHECK(state.write(save));
    Survival loaded;
    CHECK(loaded.read(save));
    const auto after = planTraffic(loaded, highway);
    CHECK(after.abandonedCount == original.abandonedCount - 1);
    CHECK(after.abandoned[0].id == original.abandoned[1].id);
    CHECK(after.abandoned[0].type == original.abandoned[1].type);
    std::stringstream legacy("LSZ3 0 0 0 0 0 0 0 0 0 0 0\n0\n");
    Survival legacyState;
    CHECK(legacyState.read(legacy));

    updateStory(loaded, game, {true, true, false, false, 0, &highway});
    CHECK(game.suppressed);
    CHECK(game.maintenanceCalls == 1);
    CHECK(game.lastAbandoned == after.abandonedCount);
    CHECK(game.escapeCalls == 1);
    CHECK(game.lastSpeed == 145);
    updateStory(loaded, game, {true, true, false, false, 0, &highway});
    CHECK(game.maintenanceCalls == 1);
    CHECK(game.escapeCalls == 1);
    highway.fleeingDrivers = 2;
    updateStory(loaded, game, {true, true, false, false, 18, &highway});
    CHECK(game.escapeCalls == 1);
    highway.fleeingDrivers = 1;
    updateStory(loaded, game, {true, true, false, false, 0, &highway});
    CHECK(game.escapeCalls == 2);
    updateStory(loaded, game, {false, true, false, false, 1, &highway});
    CHECK(!game.suppressed);
    CHECK(game.escapeCalls == 2);
}

void controls() {
    Survival state;
    Controls pad;
    ControlFrame frame{};
    frame.character = 1;
    frame.canControlOnFoot = true;

    frame.xDown = true;
    CHECK(pad.update(state, frame).action == PlayerAction::JumpOrVault);
    CHECK(pad.update(state, frame).action == PlayerAction::None);
    frame.xDown = false;
    pad.update(state, frame);

    CHECK(state.discover(1, Kind::ElectricFence, {1, 2, 3, 4},
                         {SalvageSite::PoliceStation, true}));
    frame.xDown = true;
    frame.reachablePiece = 1;
    CHECK(pad.update(state, frame).consumeX);
    frame.heldMilliseconds = 499;
    CHECK(pad.update(state, frame).action == PlayerAction::None);
    frame.heldMilliseconds = 1;
    CHECK(pad.update(state, frame).action == PlayerAction::PickUp);
    CHECK(state.heldPiece(1) == 0);
    CHECK(pad.finishPickup(state, 1, 1, true));
    CHECK(state.heldPiece(1) == 1);
    std::stringstream save;
    CHECK(state.write(save));
    Survival loaded;
    CHECK(loaded.read(save));
    CHECK(loaded.heldPiece(1) == 1);

    frame.xDown = false;
    pad.update(state, frame);
    frame.xDown = true;
    frame.reachablePiece = 0;
    frame.dump = {1, 22, true, true};
    CHECK(pad.update(state, frame).consumeX);
    frame.heldMilliseconds = 500;
    const auto load = pad.update(state, frame);
    CHECK(load.action == PlayerAction::ThrowIntoDumpBed);
    CHECK(load.target == 1 && load.dumpSlot == 1);
    CHECK(!pad.finishDump(state, frame.dump, false));
    CHECK(state.heldPiece(1) == 1);
    frame.xDown = false;
    pad.update(state, frame);
    frame.xDown = true;
    pad.update(state, frame);
    CHECK(pad.update(state, frame).action == PlayerAction::ThrowIntoDumpBed);
    CHECK(pad.finishDump(state, frame.dump, true));
    CHECK(state.heldPiece(1) == 0);

    CHECK(state.discover(2, Kind::LooseTire, {1, 2, 3, 4}));
    frame = {};
    frame.character = 1;
    frame.canControlOnFoot = true;
    pad.update(state, frame);
    frame.xDown = true;
    frame.reachablePiece = 2;
    CHECK(pad.update(state, frame).consumeX);
    frame.reachablePiece = 0;
    frame.heldMilliseconds = 1000;
    CHECK(pad.update(state, frame).action == PlayerAction::None);
    CHECK(state.heldPiece(1) == 0);

    frame.xDown = false;
    frame.airborne = true;
    frame.jumpedTowardLedge = true;
    frame.ledge = {17, 43, 240, 80, true, true};
    frame.fallSpeedCmPerSec = 510;
    const auto grab = pad.update(state, frame);
    CHECK(grab.action == PlayerAction::GrabLedge && grab.target == 17);
    frame.ledge.approachDotPercent = 10;
    CHECK(pad.update(state, frame).action == PlayerAction::None);
    frame.ledge.approachDotPercent = 85;
    frame.fallSpeedCmPerSec = 1000;
    CHECK(pad.update(state, frame).action == PlayerAction::None);

    frame.hanging = true;
    frame.xDown = true;
    CHECK(pad.update(state, frame).action == PlayerAction::Climb);
    frame.xDown = false;
    frame.bDown = true;
    CHECK(pad.update(state, frame).action == PlayerAction::Drop);
    frame.hanging = false;
    frame.airborne = false;
    frame.justLandedFeetFirst = true;
    frame.clearRollPath = true;
    frame.impactSpeedCmPerSec = 550;
    CHECK(pad.update(state, frame).action == PlayerAction::Roll);
    frame.impactSpeedCmPerSec = 1010;
    CHECK(pad.update(state, frame).action == PlayerAction::None);
}

int main() {
    introIntegration();
    tu0Titles();
    outbreak();
    building();
    salvageAndVehicles();
    capacity();
    traffic();
    controls();
    std::cout << "Brote, refugios, volqueta, vehículos, tráfico, controles y guardado: OK\n";
}
