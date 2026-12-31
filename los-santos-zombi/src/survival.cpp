#include "survival.hpp"

#include <algorithm>
#include <cmath>
#include <iomanip>
#include <istream>
#include <limits>
#include <ostream>
#include <string>
#include <utility>

namespace survival {
namespace {

constexpr unsigned maxFuelSeconds = 3600;
constexpr double cableLength = 25.0;
constexpr std::size_t truckCapacity = 4;
constexpr std::size_t vehicleBarrierLimit = 64;
constexpr std::size_t recoveredRoadVehicleLimit = 4096;

bool validPosition(Position p) {
    return std::isfinite(p.x) && std::isfinite(p.y) &&
           std::isfinite(p.z) && std::isfinite(p.heading);
}

bool refuge(Area a) {
    return a == Area::FranklinHome || a == Area::MichaelHome || a == Area::TrevorHome;
}

bool heavy(Kind k) {
    return k == Kind::ElectricFence || k == Kind::Generator || k == Kind::Scrap;
}

bool validSalvage(Kind kind, SalvageSource source) {
    switch (kind) {
    case Kind::CarDoor:
    case Kind::Hood:
    case Kind::TrunkLid:
    case Kind::Wheel:
        return source.site == SalvageSite::Vehicle;
    case Kind::LooseTire:
    case Kind::MetalGrille:
        return source.site == SalvageSite::Street;
    case Kind::Brick:
        return source.site == SalvageSite::UnfinishedConstruction;
    case Kind::ElectricFence:
        return source.site == SalvageSite::PoliceStation && source.abandoned;
    case Kind::Fence:
    case Kind::Barricade:
    case Kind::Scrap:
    case Kind::Generator:
        return source.site == SalvageSite::Street || source.site == SalvageSite::Construction ||
               source.site == SalvageSite::UnfinishedConstruction;
    }
    return false;
}

bool validBarrier(const VehicleBarrier& barrier) {
    return barrier.id != 0 && (barrier.area == Area::World || refuge(barrier.area)) &&
           validPosition(barrier.position) &&
           static_cast<unsigned>(barrier.pose) <= static_cast<unsigned>(VehiclePose::RightSide);
}

bool withinCableRange(Position a, Position b) {
    const double dx = static_cast<double>(a.x) - b.x;
    const double dy = static_cast<double>(a.y) - b.y;
    const double dz = static_cast<double>(a.z) - b.z;
    return dx * dx + dy * dy + dz * dz <= cableLength * cableLength;
}

bool validLink(const Piece& fence, const Piece& generator) {
    return fence.kind == Kind::ElectricFence && generator.kind == Kind::Generator &&
           fence.location == Location::Placed && generator.location == Location::Placed &&
           fence.area == generator.area && withinCableRange(fence.position, generator.position);
}

}  // namespace

Character Survival::chooseCharacter(bool trevor, bool franklin, bool michael) {
    if (trevor) return Character::Trevor;
    if (franklin) return Character::Franklin;
    if (michael) return Character::Michael;
    return Character::None;
}

bool Survival::arriveInSandyShores(Character character, bool stormReady) {
    if (!stormReady || character == Character::None || intro_ != Intro::AwaitingArrival) {
        return false;
    }
    intro_ = Intro::WatchingTheStorm;
    return true;
}

void Survival::advance(unsigned storySeconds) {
    if (storySeconds == 0) return;
    clock_ += storySeconds;
    if (intro_ == Intro::WatchingTheStorm) {
        introSeconds_ += std::min(storySeconds, introDelaySeconds - introSeconds_);
        if (introSeconds_ == introDelaySeconds) intro_ = Intro::SeedPending;
    }

    for (Piece& generator : pieces_) {
        if (generator.kind != Kind::Generator || generator.location != Location::Placed ||
            generator.condition == 0 || generator.fuelSeconds == 0) continue;
        const bool supplying = std::any_of(pieces_.begin(), pieces_.end(),
            [&](const Piece& p) { return p.generator == generator.id && p.condition != 0; });
        if (supplying) generator.fuelSeconds -= std::min(storySeconds, generator.fuelSeconds);
    }
}

bool Survival::seed(Ped firstPed) {
    if (intro_ != Intro::SeedPending || firstPed == 0) return false;
    peds_.push_back({firstPed, District::SandyShores, clock_, true, clock_});
    reached_[0] = true;
    intro_ = Intro::Complete;
    return true;
}

bool Survival::expose(Ped source, Ped victim, District area) {
    if (intro_ != Intro::Complete || victim == 0 || peds_.size() >= activeLimit_ ||
        static_cast<unsigned>(area) >= reached_.size()) return false;
    const auto carrier = std::find_if(peds_.begin(), peds_.end(),
        [source](const TurningPed& ped) { return ped.id == source && ped.turned; });
    if (carrier == peds_.end() || clock_ < carrier->nextExposureAt) return false;

    // An infected NPC may carry the outbreak to its own district or the next one.
    const unsigned from = static_cast<unsigned>(carrier->district);
    const unsigned to = static_cast<unsigned>(area);
    if (to > from + 1 || from > to + 1 ||
        std::any_of(peds_.begin(), peds_.end(),
            [victim](const TurningPed& ped) { return ped.id == victim; })) return false;

    const auto carrierIndex = static_cast<std::size_t>(carrier - peds_.begin());
    peds_.push_back({victim, area, clock_ + infectionDelaySeconds, false, 0});
    peds_[carrierIndex].nextExposureAt = clock_ + exposureCooldownSeconds;
    return true;
}

bool Survival::setActivePedLimit(std::size_t limit) {
    if (limit == 0 || limit > maximumActivePedLimit) return false;
    activeLimit_ = limit;
    return true;
}

bool Survival::readyToTurn(const TurningPed& ped) const {
    return !ped.turned && ped.readyAt <= clock_;
}

bool Survival::readyToTurn(Ped id) const {
    return std::any_of(peds_.begin(), peds_.end(), [&](const TurningPed& ped) {
        return ped.id == id && readyToTurn(ped);
    });
}

bool Survival::confirmTurn(Ped id) {
    auto ped = std::find_if(peds_.begin(), peds_.end(),
        [id](const TurningPed& candidate) { return candidate.id == id; });
    if (ped == peds_.end() || !readyToTurn(*ped)) return false;
    ped->turned = true;
    reached_[static_cast<unsigned>(ped->district)] = true;
    return true;
}

void Survival::removePed(Ped id, bool leftStreamingArea) {
    const auto entry = std::find_if(peds_.begin(), peds_.end(),
        [id](const TurningPed& ped) { return ped.id == id; });
    if (entry == peds_.end()) return;
    if (leftStreamingArea && entry->turned) {
        auto& dormant = dormantCarriers_[static_cast<unsigned>(entry->district)];
        if (dormant < maximumActivePedLimit) ++dormant;
    }
    peds_.erase(entry);
}

bool Survival::restoreCarrier(Ped id, District area) {
    const auto index = static_cast<unsigned>(area);
    if (intro_ != Intro::Complete || !id || index >= dormantCarriers_.size() ||
        dormantCarriers_[index] == 0 || peds_.size() >= activeLimit_ ||
        std::any_of(peds_.begin(), peds_.end(),
            [id](const TurningPed& ped) { return ped.id == id; })) return false;
    peds_.push_back({id, area, clock_, true, clock_});
    --dormantCarriers_[index];
    return true;
}

bool Survival::districtReached(District district) const {
    const auto index = static_cast<unsigned>(district);
    return index < reached_.size() && reached_[index];
}

bool Survival::roadVehicleRecovered(std::uint64_t id) const {
    return std::binary_search(recoveredRoadVehicles_.begin(), recoveredRoadVehicles_.end(), id);
}

bool Survival::rememberRecoveredRoadVehicle(std::uint64_t id) {
    const auto slot = id & 15u;
    const auto segment = id >> 4;
    if (slot == 0 || slot > 8 || segment == 0 ||
        segment > std::numeric_limits<std::uint32_t>::max()) return false;
    const auto found = std::lower_bound(recoveredRoadVehicles_.begin(),
                                        recoveredRoadVehicles_.end(), id);
    if (found != recoveredRoadVehicles_.end() && *found == id) return true;
    if (recoveredRoadVehicles_.size() == recoveredRoadVehicleLimit) return false;
    recoveredRoadVehicles_.insert(found, id);
    return true;
}

const Piece* Survival::find(unsigned id) const {
    const auto piece = std::find_if(pieces_.begin(), pieces_.end(),
        [id](const Piece& candidate) { return candidate.id == id; });
    return piece == pieces_.end() ? nullptr : &*piece;
}

Piece* Survival::find(unsigned id) {
    return const_cast<Piece*>(static_cast<const Survival&>(*this).find(id));
}

bool Survival::discover(unsigned id, Kind kind, Position position, SalvageSource source) {
    if (!id || find(id) || pieces_.size() == pieceLimit || !validPosition(position) ||
        !validSalvage(kind, source)) return false;
    pieces_.push_back({id, kind, Location::World, 0, Area::World, position, 100, 0, 0, 0});
    return true;
}

unsigned Survival::heldPiece(unsigned character) const {
    if (character == 0) return 0;
    const auto held = std::find_if(pieces_.begin(), pieces_.end(), [character](const Piece& piece) {
        return piece.location == Location::Hand && piece.holder == character;
    });
    return held == pieces_.end() ? 0 : held->id;
}

bool Survival::canPickUp(unsigned id, unsigned character) const {
    const Piece* const piece = id && character ? find(id) : nullptr;
    return piece && piece->location == Location::World && heldPiece(character) == 0;
}

bool Survival::pickUp(unsigned id, unsigned character) {
    if (!canPickUp(id, character)) return false;
    Piece& piece = *find(id);
    piece.location = Location::Hand;
    piece.holder = character;
    return true;
}

bool Survival::loadCargo(Piece& piece, unsigned character, unsigned truck) {
    if (!heavy(piece.kind) && character && heldPiece(character) == 0) {
        piece.location = Location::Hand;
        piece.holder = character;
    } else if (truck && std::count_if(pieces_.begin(), pieces_.end(), [truck](const Piece& entry) {
        return entry.location == Location::Truck && entry.holder == truck;
    }) < static_cast<std::ptrdiff_t>(truckCapacity)) {
        piece.location = Location::Truck;
        piece.holder = truck;
    } else {
        return false;
    }
    piece.area = Area::World;
    return true;
}

bool Survival::collect(unsigned id, unsigned character, unsigned nearbyTruck) {
    Piece* const piece = find(id);
    return piece && piece->location == Location::World && loadCargo(*piece, character, nearbyTruck);
}

bool Survival::place(unsigned id, unsigned character, unsigned truck, Area area, Position position) {
    Piece* const piece = find(id);
    if (!piece || !refuge(area) || !validPosition(position)) return false;
    const bool carried = piece->location == Location::Hand && piece->holder == character;
    const bool transported = (piece->location == Location::Truck ||
        piece->location == Location::DumpBed) && piece->holder == truck;
    if (!carried && !transported) return false;
    piece->location = Location::Placed;
    piece->holder = 0;
    piece->area = area;
    piece->position = position;
    piece->dumpSlot = 0;
    return true;
}

void Survival::disconnect(unsigned id) {
    for (Piece& entry : pieces_) {
        if (entry.id == id || entry.generator == id) entry.generator = 0;
    }
}

bool Survival::dismantle(unsigned id, unsigned character, unsigned nearbyTruck) {
    Piece* const piece = find(id);
    if (!piece || piece->location != Location::Placed || !loadCargo(*piece, character, nearbyTruck)) {
        return false;
    }
    disconnect(id);
    return true;
}

unsigned Survival::nextDumpSlot(DumpLoad load) const {
    const Piece* const piece = find(load.piece);
    if (!piece || !load.character || !load.truck) return 0;
    const bool canLift = piece->location == Location::World ||
        (piece->location == Location::Hand && piece->holder == load.character);
    if (!canLift) return 0;

    std::array<bool, dumpBedCapacity + 1> occupied{};
    for (const Piece& cargo : pieces_) {
        if (cargo.location == Location::DumpBed && cargo.holder == load.truck) {
            occupied[cargo.dumpSlot] = true;
        }
    }
    const auto slot = std::find(occupied.begin() + 1, occupied.end(), false);
    return slot == occupied.end() ? 0 : static_cast<unsigned>(slot - occupied.begin());
}

bool Survival::loadDumpBed(DumpLoad load, unsigned slot) {
    if (slot == 0 || slot > dumpBedCapacity || nextDumpSlot(load) == 0 ||
        std::any_of(pieces_.begin(), pieces_.end(), [&](const Piece& cargo) {
            return cargo.location == Location::DumpBed && cargo.holder == load.truck &&
                   cargo.dumpSlot == slot;
        })) return false;
    Piece& piece = *find(load.piece);
    piece.location = Location::DumpBed;
    piece.holder = load.truck;
    piece.dumpSlot = slot;
    return true;
}

bool Survival::unloadDumpBed(unsigned id, unsigned truck, Position ground) {
    Piece* const piece = find(id);
    if (!piece || piece->location != Location::DumpBed || piece->holder != truck ||
        !validPosition(ground)) return false;
    piece->location = Location::World;
    piece->holder = 0;
    piece->position = ground;
    piece->dumpSlot = 0;
    return true;
}

bool Survival::setVehicleBarrier(unsigned id, Area area, Position position, VehiclePose pose) {
    const VehicleBarrier value{id, area, position, pose};
    if (!validBarrier(value)) return false;
    const auto existing = std::find_if(barriers_.begin(), barriers_.end(),
        [id](const VehicleBarrier& barrier) { return barrier.id == id; });
    if (existing != barriers_.end()) {
        *existing = value;
        return true;
    }
    if (barriers_.size() >= vehicleBarrierLimit) return false;
    barriers_.push_back(value);
    return true;
}

bool Survival::releaseVehicleBarrier(unsigned id) {
    const auto existing = std::find_if(barriers_.begin(), barriers_.end(),
        [id](const VehicleBarrier& barrier) { return barrier.id == id; });
    if (existing == barriers_.end()) return false;
    barriers_.erase(existing);
    return true;
}

bool Survival::connect(unsigned fence, unsigned generator) {
    Piece* const target = find(fence);
    const Piece* const source = find(generator);
    if (!target || !source || !validLink(*target, *source)) return false;
    target->generator = generator;
    return true;
}

bool Survival::refuel(unsigned id, unsigned amount) {
    Piece* const p = find(id);
    if (!p || p->kind != Kind::Generator || p->location != Location::Placed || amount == 0 ||
        p->fuelSeconds == maxFuelSeconds) return false;
    p->fuelSeconds += std::min(amount, maxFuelSeconds - p->fuelSeconds);
    return true;
}

bool Survival::damage(unsigned id, unsigned amount) {
    Piece* const p = find(id);
    if (!p || p->location != Location::Placed || p->condition == 0 || amount == 0) return false;
    p->condition -= std::min(amount, p->condition);
    return true;
}

bool Survival::electrified(unsigned id) const {
    const Piece* const fence = find(id);
    if (!fence || fence->condition == 0 || !fence->generator) return false;
    const Piece* const generator = find(fence->generator);
    return generator && generator->condition != 0 && generator->fuelSeconds != 0 &&
           validLink(*fence, *generator);
}

bool Survival::write(std::ostream& output) const {
    output << "LSZ4 " << static_cast<unsigned>(intro_) << ' ' << introSeconds_;
    for (bool reached : reached_) output << ' ' << static_cast<unsigned>(reached);
    auto carriers = dormantCarriers_;
    for (const TurningPed& ped : peds_) {
        if (ped.turned) {
            auto& count = carriers[static_cast<unsigned>(ped.district)];
            if (count < maximumActivePedLimit) ++count;
        }
    }
    for (unsigned count : carriers) output << ' ' << count;
    output << ' ' << pieces_.size() << '\n' << std::setprecision(
        std::numeric_limits<float>::max_digits10);
    for (const Piece& p : pieces_) {
        output << p.id << ' ' << static_cast<unsigned>(p.kind) << ' '
               << static_cast<unsigned>(p.location) << ' ' << p.holder << ' '
               << static_cast<unsigned>(p.area) << ' ' << p.position.x << ' ' << p.position.y
               << ' ' << p.position.z << ' ' << p.position.heading << ' ' << p.condition
               << ' ' << p.fuelSeconds << ' ' << p.generator << ' ' << p.dumpSlot << '\n';
    }
    output << barriers_.size() << '\n';
    for (const VehicleBarrier& vehicle : barriers_) {
        output << vehicle.id << ' ' << static_cast<unsigned>(vehicle.area) << ' '
               << vehicle.position.x << ' ' << vehicle.position.y << ' ' << vehicle.position.z
               << ' ' << vehicle.position.heading << ' ' << static_cast<unsigned>(vehicle.pose) << '\n';
    }
    output << recoveredRoadVehicles_.size();
    for (const auto id : recoveredRoadVehicles_) output << ' ' << id;
    output << '\n';
    return static_cast<bool>(output);
}

bool Survival::read(std::istream& input) {
    Survival snapshot;
    snapshot.activeLimit_ = activeLimit_;
    std::string magic;
    unsigned stage;
    if (!(input >> magic >> stage >> snapshot.introSeconds_) ||
        (magic != "LSZ2" && magic != "LSZ3" && magic != "LSZ4") ||
        stage > static_cast<unsigned>(Intro::Complete) ||
        snapshot.introSeconds_ > introDelaySeconds) return false;
    const bool legacy = magic == "LSZ2";
    snapshot.intro_ = static_cast<Intro>(stage);
    if ((snapshot.intro_ == Intro::AwaitingArrival && snapshot.introSeconds_ != 0) ||
        (snapshot.intro_ == Intro::WatchingTheStorm && snapshot.introSeconds_ >= introDelaySeconds) ||
        (stage >= static_cast<unsigned>(Intro::SeedPending) &&
         snapshot.introSeconds_ != introDelaySeconds)) return false;
    for (bool& reached : snapshot.reached_) {
        unsigned flag;
        if (!(input >> flag) || flag > 1) return false;
        reached = flag == 1;
    }
    for (std::size_t i = 0; i < snapshot.dormantCarriers_.size(); ++i) {
        auto& carriers = snapshot.dormantCarriers_[i];
        if (!(input >> carriers) || carriers > maximumActivePedLimit ||
            (carriers != 0 && (snapshot.intro_ != Intro::Complete || !snapshot.reached_[i]))) {
            return false;
        }
    }
    std::size_t count;
    if (!(input >> count) || count > pieceLimit) return false;
    for (std::size_t i = 0; i < count; ++i) {
        Piece p{};
        unsigned kind, location, area;
        if (!(input >> p.id >> kind >> location >> p.holder >> area >> p.position.x
              >> p.position.y >> p.position.z >> p.position.heading >> p.condition
              >> p.fuelSeconds >> p.generator) || (!legacy && !(input >> p.dumpSlot)) ||
            kind > static_cast<unsigned>(legacy ? Kind::Generator : Kind::Brick) ||
            location > static_cast<unsigned>(legacy ? Location::Placed : Location::DumpBed) ||
            area > static_cast<unsigned>(Area::TrevorHome) ||
            p.condition > 100 || p.fuelSeconds > maxFuelSeconds ||
            !p.id || snapshot.find(p.id) || !validPosition(p.position)) return false;
        p.kind = static_cast<Kind>(kind);
        p.location = static_cast<Location>(location);
        p.area = static_cast<Area>(area);
        const bool carried = p.location == Location::Hand || p.location == Location::Truck ||
                             p.location == Location::DumpBed;
        if ((p.holder != 0) != carried || (p.location == Location::Placed) != refuge(p.area) ||
            (p.fuelSeconds != 0 && p.kind != Kind::Generator) ||
            (p.location == Location::DumpBed) != (p.dumpSlot != 0) ||
            p.dumpSlot > dumpBedCapacity) return false;
        if (p.location == Location::DumpBed && std::any_of(snapshot.pieces_.begin(),
            snapshot.pieces_.end(), [&](const Piece& other) {
                return other.location == Location::DumpBed && other.holder == p.holder &&
                       other.dumpSlot == p.dumpSlot;
            })) return false;
        if (carried) {
            const auto used = std::count_if(snapshot.pieces_.begin(), snapshot.pieces_.end(),
                [&](const Piece& other) { return other.location == p.location && other.holder == p.holder; });
            std::size_t capacity = 1;
            if (p.location == Location::Truck) capacity = truckCapacity;
            if (p.location == Location::DumpBed) capacity = dumpBedCapacity;
            if (static_cast<std::size_t>(used) >= capacity) return false;
        }
        snapshot.pieces_.push_back(p);
    }
    for (const Piece& p : snapshot.pieces_) {
        if (p.generator) {
            const Piece* const generator = snapshot.find(p.generator);
            if (!generator || !validLink(p, *generator)) return false;
        }
    }
    if (!legacy) {
        std::size_t vehicles;
        if (!(input >> vehicles) || vehicles > vehicleBarrierLimit) return false;
        for (std::size_t i = 0; i < vehicles; ++i) {
            VehicleBarrier barrier{};
            unsigned area, pose;
            if (!(input >> barrier.id >> area >> barrier.position.x >> barrier.position.y
                        >> barrier.position.z >> barrier.position.heading >> pose) ||
                area > static_cast<unsigned>(Area::TrevorHome) ||
                pose > static_cast<unsigned>(VehiclePose::RightSide) ||
                !snapshot.setVehicleBarrier(barrier.id, static_cast<Area>(area), barrier.position,
                                            static_cast<VehiclePose>(pose)) ||
                snapshot.barriers_.size() != i + 1) return false;
        }
    }
    if (magic == "LSZ4") {
        std::size_t recovered;
        if (!(input >> recovered) || recovered > recoveredRoadVehicleLimit) return false;
        for (std::size_t i = 0; i < recovered; ++i) {
            std::uint64_t id;
            if (!(input >> id) ||
                (!snapshot.recoveredRoadVehicles_.empty() &&
                 id <= snapshot.recoveredRoadVehicles_.back()) ||
                !snapshot.rememberRecoveredRoadVehicle(id)) return false;
        }
    }
    input >> std::ws;
    if (!input.eof() || input.bad()) return false;
    *this = std::move(snapshot);
    return true;
}

}  // namespace survival
