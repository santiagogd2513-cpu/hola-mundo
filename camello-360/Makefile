XSDK_DIR ?=
XSDK_TOOLCHAIN ?=
PLUGIN_BASE ?= 0x91480000
# La imagen no puede pasar de aquí: ahí empieza el siguiente plugin (../shared/check_plugin_span.py).
PLUGIN_LIMIT ?= 0x91500000
BUILD_DIR ?= build
PYTHON ?= python3
EXTRA_CFLAGS ?=

XSDK_DIR_ABS := $(abspath $(XSDK_DIR))
TOOLCHAIN_PREFIX := $(abspath $(XSDK_TOOLCHAIN))/bin/powerpc-xsdk-elf-
C_COMPILER := $(TOOLCHAIN_PREFIX)gcc
OBJDUMP := $(TOOLCHAIN_PREFIX)objdump
RUNTIME := $(XSDK_DIR_ABS)/build/libxsdk_plugin.a
LINK_SCRIPT := $(XSDK_DIR_ABS)/src/xsdk_plugin.ld
PACKER := $(XSDK_DIR_ABS)/tools/elf2xex.py
CHECKER := $(XSDK_DIR_ABS)/tools/check_plugin.py
NAME ?= Camello360-V1.16-TU0
SOURCE := plugin.c
HEADERS := pasajero.h camello.h camello_natives.h jobs.h firstperson.h gps.h metro.h metro_track.h bidon.h carro.h ../shared/fuel_core.h ../shared/damage_core.h ../shared/mechanic_core.h tu0_title.h tu0_programs.h radiador.h gasolinero.h clima.h atmos_model.h atmosfera.h guardia.h multas.h carga.h carga_track.h seno.h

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
		$(EXTRA_CFLAGS) -I"$(XSDK_DIR_ABS)/include" -c "$<" -o "$@"

$(BUILD_DIR)/$(NAME).elf: $(BUILD_DIR)/$(NAME).o $(RUNTIME) $(LINK_SCRIPT)
	"$(C_COMPILER)" -static -nostdlib -T "$(LINK_SCRIPT)" \
		-Wl,--defsym=xsdk_plugin_base=$(PLUGIN_BASE) "$<" "$(RUNTIME)" -o "$@"

$(BUILD_DIR)/$(NAME).xex: $(BUILD_DIR)/$(NAME).elf $(PACKER) $(CHECKER)
	"$(OBJDUMP)" -d "$<" > "$(BUILD_DIR)/$(NAME).asm"
	$(PYTHON) "$(CHECKER)" < "$(BUILD_DIR)/$(NAME).asm"
	$(PYTHON) "../shared/check_plugin_span.py" "$<" "$(PLUGIN_LIMIT)"
	$(PYTHON) "$(PACKER)" --dll "$(PLUGIN_BASE)" "$<" "$@"
