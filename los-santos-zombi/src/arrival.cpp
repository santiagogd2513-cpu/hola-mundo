#include "arrival.hpp"

#include <algorithm>

namespace survival {

bool SandyShoresArrival::update(ArrivalPort& game, const ArrivalPlan& plan, unsigned elapsedSeconds) {
    if (retrySeconds_ != 0) {
        retrySeconds_ -= std::min(retrySeconds_, elapsedSeconds);
        return false;
    }
    if (plan_.character == Character::None) plan_ = plan;

    const auto result = game.advanceArrival(step_, plan_);
    if (result == ArrivalStatus::Ready) {
        if (step_ == ArrivalStep::GiveBackControl) {
            plan_.character = Character::None;
            step_ = ArrivalStep::SelectDriver;
            stageSeconds_ = 0;
            return true;
        }
        step_ = static_cast<ArrivalStep>(static_cast<unsigned>(step_) + 1u);
        stageSeconds_ = 0;
        return false;
    }

    stageSeconds_ += std::min(elapsedSeconds, stageTimeoutSeconds - stageSeconds_);
    if (result == ArrivalStatus::Failed || stageSeconds_ == stageTimeoutSeconds) fail(game);
    return false;
}

void SandyShoresArrival::cancel(ArrivalPort& game) {
    if (plan_.character != Character::None) game.cancelArrival(plan_);
    plan_.character = Character::None;
    step_ = ArrivalStep::SelectDriver;
    stageSeconds_ = 0;
    retrySeconds_ = 0;
}

void SandyShoresArrival::fail(ArrivalPort& game) {
    cancel(game);
    retrySeconds_ = retryDelaySeconds;
}

}  // namespace survival
