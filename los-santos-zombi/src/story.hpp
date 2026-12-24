#pragma once

#include "traffic.hpp"
#include "arrival.hpp"

namespace survival {

struct StoryFrame {
    bool freeRoam;
    bool trevorAvailable;
    bool franklinAvailable;
    bool michaelAvailable;
    unsigned elapsedStorySeconds;
    const RoadFrame* road = nullptr;
    // Scripted character switching may temporarily suppress free roam.
    bool arrivalInProgressAllowed = false;
};

class StoryGame : public ArrivalPort {
public:
    virtual ~StoryGame() = default;
    // Convert one eligible existing ambient NPC in Sandy Shores. Return 0 to retry.
    virtual Ped turnFirstResident() = 0;
    // Confirm the original NPC is still valid and its in-game conversion succeeded.
    virtual bool turnResident(Ped ped) = 0;
    // Suppress new normal traffic and pedestrians. Preserve missions, players and infected NPCs.
    virtual void suppressAmbientPopulation(bool suppress) = 0;
    // Keep at most one entity per planned ID. Use offscreen placement on a clear shoulder.
    virtual void maintainAbandonedVehicles(const RoadFrame& road, const TrafficPlan& plan) = 0;
    // Return true after starting an eligible driver on an outbound route.
    virtual bool startFleeingDriver(const RoadFrame& road, unsigned speedKph) = 0;

private:
    friend void updateStory(Survival&, StoryGame&, StoryFrame);
    std::size_t nextPedCheck_ = 0;
    std::uint32_t lastRoadSegment_ = 0;
    unsigned escapeCooldown_ = 0;
    Character arrivalCharacter_ = Character::None;
    SandyShoresArrival arrival_;
};

void updateStory(Survival& state, StoryGame& game, StoryFrame frame);

}  // namespace survival
