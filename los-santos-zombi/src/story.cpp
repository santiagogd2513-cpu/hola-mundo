#include "story.hpp"

#include <algorithm>

namespace survival {
namespace {

ArrivalPlan arrivalFor(Character character) {
    if (character == Character::Trevor) return {character, ArrivalVehicle::TrevorTruck, false, 105};
    if (character == Character::Franklin) return {character, ArrivalVehicle::FranklinCar, true, 40};
    return {character, ArrivalVehicle::MichaelCar, false, 40};
}

}  // namespace

void updateStory(Survival& state, StoryGame& game, StoryFrame frame) {
    TrafficPlan traffic;
    if (frame.freeRoam && frame.road) traffic = planTraffic(state, *frame.road);
    game.suppressAmbientPopulation(traffic.suppressAmbientPopulation);
    if (state.intro() == Intro::AwaitingArrival) {
        if (!frame.freeRoam && !frame.arrivalInProgressAllowed) {
            game.arrival_.cancel(game);
            game.arrivalCharacter_ = Character::None;
            return;
        }
        if (game.arrivalCharacter_ == Character::None && frame.freeRoam) {
            game.arrivalCharacter_ = Survival::chooseCharacter(
                frame.trevorAvailable, frame.franklinAvailable, frame.michaelAvailable);
        }
        if (game.arrivalCharacter_ == Character::None) return;
        const auto plan = arrivalFor(game.arrivalCharacter_);
        if (game.arrival_.update(game, plan, frame.elapsedStorySeconds)) {
            state.arriveInSandyShores(plan.character, true);
            game.arrivalCharacter_ = Character::None;
        }
        return;
    }

    if (!frame.freeRoam) {
        game.lastRoadSegment_ = 0;
        return;
    }
    game.escapeCooldown_ -= std::min(game.escapeCooldown_, frame.elapsedStorySeconds);
    if (traffic.suppressAmbientPopulation && frame.road->segment != 0) {
        const RoadFrame& road = *frame.road;
        if (road.segment != game.lastRoadSegment_ || frame.elapsedStorySeconds != 0) {
            game.maintainAbandonedVehicles(road, traffic);
        }
        if (game.escapeCooldown_ == 0 && road.fleeingDrivers < traffic.fleeingDriverLimit) {
            const bool started = game.startFleeingDriver(road, traffic.escapeSpeedKph);
            game.escapeCooldown_ = started ? 18 : 3;
        }
        game.lastRoadSegment_ = road.segment;
    } else {
        game.lastRoadSegment_ = 0;
    }

    state.advance(frame.elapsedStorySeconds);
    if (state.intro() == Intro::SeedPending) {
        state.seed(game.turnFirstResident());
        return;
    }

    const auto& peds = state.trackedPeds();
    unsigned attempts = 0;
    for (std::size_t checked = 0; checked < peds.size(); ++checked) {
        game.nextPedCheck_ %= peds.size();
        const TurningPed& ped = peds[game.nextPedCheck_++];
        if (!state.readyToTurn(ped)) continue;
        if (game.turnResident(ped.id)) state.confirmTurn(ped.id);
        if (++attempts == 8) break;
    }
}

}  // namespace survival
