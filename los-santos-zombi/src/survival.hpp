#pragma once

#include <array>
#include <cstddef>
#include <cstdint>
#include <iosfwd>
#include <vector>

namespace survival {

enum class Character { Trevor, Franklin, Michael, None };
enum class District { SandyShores, GrandSenora, Route68, LosSantos };
enum class Area { World, FranklinHome, MichaelHome, TrevorHome };
enum class Kind {
    Fence, Barricade, Scrap, ElectricFence, Generator,
    CarDoor, Hood, TrunkLid, Wheel, LooseTire, MetalGrille, Brick
};
enum class SalvageSite { Street, Vehicle, Construction, UnfinishedConstruction, PoliceStation };
enum class VehiclePose { Upright, LeftSide, RightSide };
enum class Location { World, Hand, Truck, Placed, DumpBed };
enum class Intro { AwaitingArrival, WatchingTheStorm, SeedPending, Complete };

struct Position {
    float x, y, z, heading;
};

struct SalvageSource {
    SalvageSite site = SalvageSite::Street;
    bool abandoned = false;
};

struct DumpLoad {
    unsigned piece;
    unsigned character;
    unsigned truck;
};

struct VehicleBarrier {
    unsigned id;
    Area area;
    Position position;
    VehiclePose pose;
};

struct Piece {
    unsigned id;
    Kind kind;
    Location location;
    unsigned holder;
    Area area;
    Position position;
    unsigned condition;
    unsigned fuelSeconds;
    unsigned generator;
    unsigned dumpSlot;
};

using Ped = std::uint32_t;

struct TurningPed {
    Ped id;
    District district;
    std::uint64_t readyAt;
    bool turned;
    std::uint64_t nextExposureAt;
};

class Survival {
public:
    static constexpr unsigned introDelaySeconds = 45;
    static constexpr unsigned infectionDelaySeconds = 25;
    static constexpr unsigned exposureCooldownSeconds = 15;
    static constexpr std::size_t activePedLimit = 290;
    static constexpr std::size_t maximumActivePedLimit = 542;
    static constexpr std::size_t dumpBedCapacity = 24;
    static constexpr std::size_t pieceLimit = 256;

    static Character chooseCharacter(bool trevor, bool franklin, bool michael);
    bool arriveInSandyShores(Character character, bool stormReady);
    void advance(unsigned storySeconds);
    bool seed(Ped firstPed);
    bool expose(Ped source, Ped victim, District area);
    bool readyToTurn(Ped id) const;
    bool readyToTurn(const TurningPed& ped) const;
    bool setActivePedLimit(std::size_t limit);
    std::size_t currentActivePedLimit() const { return activeLimit_; }
    bool confirmTurn(Ped id);
    void removePed(Ped id, bool leftStreamingArea = false);
    bool restoreCarrier(Ped id, District area);
    bool districtReached(District district) const;
    bool roadVehicleRecovered(std::uint64_t id) const;
    bool rememberRecoveredRoadVehicle(std::uint64_t id);

    // Call only after the adapter verifies a physical salvage prop and reachability.
    bool discover(unsigned id, Kind kind, Position position, SalvageSource source = {});
    bool collect(unsigned id, unsigned character, unsigned nearbyTruck);
    unsigned heldPiece(unsigned character) const;
    bool canPickUp(unsigned id, unsigned character) const;
    bool pickUp(unsigned id, unsigned character);
    // Call only after valid refuge placement and a successful game-world action.
    bool place(unsigned id, unsigned character, unsigned truck, Area refuge, Position position);
    bool dismantle(unsigned id, unsigned character, unsigned nearbyTruck);
    unsigned nextDumpSlot(DumpLoad load) const;
    bool loadDumpBed(DumpLoad load, unsigned slot);
    bool unloadDumpBed(unsigned id, unsigned truck, Position ground);
    // Call after the game validates the move and reaches the requested pose.
    bool setVehicleBarrier(unsigned id, Area area, Position position, VehiclePose pose);
    bool releaseVehicleBarrier(unsigned id);
    bool connect(unsigned fence, unsigned generator);
    bool refuel(unsigned generator, unsigned amount);
    bool damage(unsigned id, unsigned amount);
    bool electrified(unsigned id) const;

    bool write(std::ostream& output) const;
    bool read(std::istream& input);

    Intro intro() const { return intro_; }
    const std::vector<Piece>& pieces() const { return pieces_; }
    const std::vector<TurningPed>& trackedPeds() const { return peds_; }
    const std::vector<VehicleBarrier>& vehicleBarriers() const { return barriers_; }

private:
    Piece* find(unsigned id);
    const Piece* find(unsigned id) const;
    bool loadCargo(Piece& piece, unsigned character, unsigned truck);
    void disconnect(unsigned id);

    Intro intro_ = Intro::AwaitingArrival;
    unsigned introSeconds_ = 0;
    std::uint64_t clock_ = 0;
    std::array<bool, 4> reached_{};
    std::array<unsigned, 4> dormantCarriers_{};
    std::size_t activeLimit_ = activePedLimit;
    std::vector<Piece> pieces_;
    std::vector<VehicleBarrier> barriers_;
    std::vector<std::uint64_t> recoveredRoadVehicles_;
    std::vector<TurningPed> peds_;
};

}  // namespace survival
