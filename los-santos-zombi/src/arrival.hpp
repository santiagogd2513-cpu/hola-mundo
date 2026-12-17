#pragma once

#include "survival.hpp"

namespace survival {

enum class ArrivalVehicle { TrevorTruck, FranklinCar, MichaelCar };

struct ArrivalPlan {
    Character character;
    ArrivalVehicle vehicle;
    bool bringChop;
    unsigned speedKph;
};

enum class ArrivalStep {
    SelectDriver, StreamRoadAndModels, PrepareStorm, SeatPassengers,
    DriveToHandoff, GiveBackControl
};

enum class ArrivalStatus { Waiting, Ready, Failed };

class ArrivalPort {
public:
    virtual ~ArrivalPort() = default;
    // Each step can span several game frames. Report ready only when it actually completed.
    virtual ArrivalStatus advanceArrival(ArrivalStep step, const ArrivalPlan& plan) = 0;
    // Release control and restore state acquired by this attempt, including any temporary cast.
    virtual void cancelArrival(const ArrivalPlan& plan) = 0;
};

class SandyShoresArrival {
public:
    static constexpr unsigned stageTimeoutSeconds = 30;
    static constexpr unsigned retryDelaySeconds = 5;

    bool update(ArrivalPort& game, const ArrivalPlan& plan, unsigned elapsedSeconds);
    void cancel(ArrivalPort& game);

private:
    void fail(ArrivalPort& game);

    ArrivalPlan plan_{Character::None, ArrivalVehicle::TrevorTruck, false, 0};
    ArrivalStep step_ = ArrivalStep::SelectDriver;
    unsigned stageSeconds_ = 0;
    unsigned retrySeconds_ = 0;
};

}  // namespace survival
