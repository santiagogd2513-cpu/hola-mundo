XSDK_DIR ?=
XSDK_TOOLCHAIN ?=
PLUGIN_BASE ?= 0x91540000
# La imagen no puede pasar de aquí: ahí empieza el siguiente plugin (../../shared/check_plugin_span.py).
PLUGIN_LIMIT ?= 0x91600000
BUILD_DIR ?= build
PYTHON ?= python3

XSDK_DIR_ABS := $(abspath $(XSDK_DIR))
TOOLCHAIN_PREFIX := $(abspath $(XSDK_TOOLCHAIN))/bin/powerpc-xsdk-elf-
C_COMPILER := $(TOOLCHAIN_PREFIX)gcc
OBJDUMP := $(TOOLCHAIN_PREFIX)objdump
RUNTIME := $(XSDK_DIR_ABS)/build/libxsdk_plugin.a
LINK_SCRIPT := $(XSDK_DIR_ABS)/src/xsdk_plugin.ld
PACKER := $(XSDK_DIR_ABS)/tools/elf2xex.py
CHECKER := $(XSDK_DIR_ABS)/tools/check_plugin.py
NAME ?= LosSantosZombi-PruebaDashLaunch-v2
SOURCE ?= dashlaunch_probe.c
HEADERS ?=
ifeq ($(SOURCE),sandy_tu0.c)
override HEADERS += sandy_intro.h tu0_programs.h
endif
EXTRA_CFLAGS ?=
PHASE_ONE ?= 0
TRAVEL_PCM ?= 0
ifeq ($(TRAVEL_PCM),1)
TRAVEL_AUDIO_DEFINE := -DLSZ_ENABLE_TRAVEL_PCM
endif
ifeq ($(PHASE_ONE),1)
PHASE_PARTS := $(BUILD_DIR)/phase_one.o $(BUILD_DIR)/refuges.o $(BUILD_DIR)/storage.o $(BUILD_DIR)/travel_audio.o $(BUILD_DIR)/trace.o $(BUILD_DIR)/fuel.o $(BUILD_DIR)/damage.o $(BUILD_DIR)/escape.o
PHASE_DEFINE := -DLSZ_PHASE_ONE
override HEADERS += phase_one.h storage.h travel_audio.h sandy_route.h sandy_camera.h trace.h
endif

.PHONY: all check-tools

all: $(BUILD_DIR)/$(NAME).xex

check-tools:
	@test -n "$(XSDK_DIR)" && test -r "$(PACKER)" || { printf '%s\n' 'Indica la ruta de xsdk en XSDK_DIR.'; exit 1; }
	@test -n "$(XSDK_TOOLCHAIN)" && test -x "$(C_COMPILER)" || { printf '%s\n' 'Indica la ruta del compilador de xsdk en XSDK_TOOLCHAIN.'; exit 1; }

$(RUNTIME): | check-tools
	$(MAKE) -C "$(XSDK_DIR_ABS)" TOOLCHAIN="$(TOOLCHAIN_PREFIX)" build/libxsdk_plugin.a

$(BUILD_DIR)/$(NAME).o: $(SOURCE) $(HEADERS) | check-tools
	mkdir -p "$(BUILD_DIR)"
	"$(C_COMPILER)" -mcpu=cell -fno-pic -msoft-float -mno-altivec \
		-fno-tree-loop-distribute-patterns -std=gnu17 -O2 -Wall -Wextra -Werror \
		$(PHASE_DEFINE) $(EXTRA_CFLAGS) -I"$(XSDK_DIR_ABS)/include" -c "$<" -o "$@"

$(BUILD_DIR)/phase_one.o $(BUILD_DIR)/refuges.o $(BUILD_DIR)/storage.o $(BUILD_DIR)/travel_audio.o $(BUILD_DIR)/trace.o $(BUILD_DIR)/fuel.o $(BUILD_DIR)/damage.o $(BUILD_DIR)/escape.o: $(BUILD_DIR)/%.o: %.c phase_one.h storage.h travel_audio.h effects_mix.h pickup_hold.h parkour.h zombie_clips.h zombie_variants.h trace.h ../../shared/fuel_core.h ../../shared/damage_core.h ../../shared/mechanic_core.h | check-tools
	mkdir -p "$(BUILD_DIR)"
	"$(C_COMPILER)" -mcpu=cell -fno-pic -msoft-float -mno-altivec \
		-fno-tree-loop-distribute-patterns -std=gnu17 -Os -Wall -Wextra -Werror \
		$(TRAVEL_AUDIO_DEFINE) -I"$(XSDK_DIR_ABS)/include" -c "$<" -o "$@"

$(BUILD_DIR)/$(NAME).elf: $(BUILD_DIR)/$(NAME).o $(PHASE_PARTS) $(RUNTIME) $(LINK_SCRIPT)
	"$(C_COMPILER)" -static -nostdlib -T "$(LINK_SCRIPT)" \
		-Wl,--defsym=xsdk_plugin_base=$(PLUGIN_BASE) "$<" $(PHASE_PARTS) "$(RUNTIME)" -o "$@"

$(BUILD_DIR)/$(NAME).xex: $(BUILD_DIR)/$(NAME).elf $(PACKER) $(CHECKER)
	"$(OBJDUMP)" -d "$<" > "$(BUILD_DIR)/$(NAME).asm"
	$(PYTHON) "$(CHECKER)" < "$(BUILD_DIR)/$(NAME).asm"
	$(PYTHON) "../../shared/check_plugin_span.py" "$<" "$(PLUGIN_LIMIT)"
	$(PYTHON) "$(PACKER)" --dll "$(PLUGIN_BASE)" "$<" "$@"
