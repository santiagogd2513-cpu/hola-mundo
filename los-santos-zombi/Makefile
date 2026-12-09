CXX ?= c++
CFLAGS ?= -O2 -Wall -Wextra -Wpedantic -Werror
CXXFLAGS ?= -O2 -Wall -Wextra -Wpedantic -Werror
BUILD_DIR ?= build

.PHONY: test test-sandy test-push

test: $(BUILD_DIR)/survival_test $(BUILD_DIR)/pickup_hold_test $(BUILD_DIR)/parkour_test $(BUILD_DIR)/fuel_test $(BUILD_DIR)/damage_test $(BUILD_DIR)/escape_test $(BUILD_DIR)/effects_test test-sandy
	"$(abspath $(BUILD_DIR)/effects_test)"
	"$(abspath $(BUILD_DIR)/fuel_test)"
	"$(abspath $(BUILD_DIR)/damage_test)"
	"$(abspath $(BUILD_DIR)/escape_test)"
	"$(abspath $(BUILD_DIR)/survival_test)"
	"$(abspath $(BUILD_DIR)/pickup_hold_test)"
	"$(abspath $(BUILD_DIR)/parkour_test)"

test-push:
	test -n "$(XSDK_DIR)"
	mkdir -p "$(BUILD_DIR)"
	$(CC) -std=gnu17 -O2 -Wall -Wextra -Werror -ffunction-sections -fdata-sections \
		-I"$(XSDK_DIR)/include" xbox360/tests/vehicle_push_test.c -Wl,--gc-sections \
		$(LDFLAGS) -o "$(BUILD_DIR)/vehicle_push_test"
	"$(abspath $(BUILD_DIR)/vehicle_push_test)"

$(BUILD_DIR)/parkour_test: xbox360/tests/parkour_test.c xbox360/parkour.h xbox360/phase_one.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=c17 $(CPPFLAGS) $(CFLAGS) $< $(LDFLAGS) -o $@

$(BUILD_DIR)/fuel_test: xbox360/tests/fuel_test.c ../shared/fuel_core.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=gnu17 $(CPPFLAGS) -O2 -Wall -Wextra -Werror $< $(LDFLAGS) -o $@

$(BUILD_DIR)/damage_test: xbox360/tests/damage_test.c ../shared/damage_core.h ../shared/mechanic_core.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=gnu17 $(CPPFLAGS) -O2 -Wall -Wextra -Werror $< $(LDFLAGS) -lm -o $@

$(BUILD_DIR)/escape_test: xbox360/tests/escape_test.c xbox360/escape.c xbox360/phase_one.h xbox360/travel_audio.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=gnu17 $(CPPFLAGS) -O2 -Wall -Wextra -Werror $< $(LDFLAGS) -o $@

$(BUILD_DIR)/effects_test: xbox360/tests/effects_test.c xbox360/effects_mix.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=gnu17 $(CPPFLAGS) -O2 -Wall -Wextra -Werror $< $(LDFLAGS) -o $@

$(BUILD_DIR)/pickup_hold_test: xbox360/tests/pickup_hold_test.c xbox360/pickup_hold.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=c17 $(CPPFLAGS) $(CFLAGS) $< $(LDFLAGS) -o $@

test-sandy: $(BUILD_DIR)/sandy_intro_test $(BUILD_DIR)/sandy_route_test $(BUILD_DIR)/phase_one_test
	"$(abspath $(BUILD_DIR)/sandy_intro_test)"
	"$(abspath $(BUILD_DIR)/sandy_route_test)"
	"$(abspath $(BUILD_DIR)/phase_one_test)"

$(BUILD_DIR)/sandy_route_test: xbox360/tests/sandy_route_test.c xbox360/travel_audio.h xbox360/sandy_route.h xbox360/sandy_camera.h xbox360/phase_one.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=c17 $(CPPFLAGS) $(CFLAGS) $< $(LDFLAGS) -o $@

$(BUILD_DIR)/phase_one_test: xbox360/tests/phase_one_test.c xbox360/phase_one.c xbox360/trace.c xbox360/trace.h xbox360/phase_one.h xbox360/zombie_clips.h xbox360/zombie_variants.h xbox360/travel_audio.h xbox360/tests/include/xsdk/plugin.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=c17 $(CPPFLAGS) $(CFLAGS) -Ixbox360/tests/include -pthread xbox360/tests/phase_one_test.c xbox360/phase_one.c xbox360/trace.c $(LDFLAGS) -o $@

$(BUILD_DIR)/sandy_intro_test: xbox360/tests/sandy_intro_test.c xbox360/sandy_intro.h
	mkdir -p $(BUILD_DIR)
	$(CC) -std=c17 $(CPPFLAGS) $(CFLAGS) $< $(LDFLAGS) -o $@

$(BUILD_DIR)/survival_test: src/survival.cpp src/survival.hpp src/story.cpp src/story.hpp src/salvage.cpp src/salvage.hpp src/traffic.cpp src/traffic.hpp src/controls.cpp src/controls.hpp src/arrival.cpp src/arrival.hpp xbox360/tu0_title.h tests/survival_test.cpp
	mkdir -p $(BUILD_DIR)
	$(CXX) -std=c++17 $(CPPFLAGS) $(CXXFLAGS) -Isrc -Ixbox360 src/survival.cpp src/story.cpp src/salvage.cpp src/traffic.cpp src/controls.cpp src/arrival.cpp tests/survival_test.cpp $(LDFLAGS) -o $@
