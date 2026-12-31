XSDK_DIR ?=
XSDK_TOOLCHAIN ?=
# Entre los módulos del sistema y LSZ (0x91540000) y Aether (0x91600000): no se pisan.
PLUGIN_BASE ?= 0x91500000
PLUGIN_LIMIT ?= 0x91540000
BUILD_DIR ?= build
PYTHON ?= python3
NAME ?= FTP360-V2.4.1

XSDK_DIR_ABS := $(abspath $(XSDK_DIR))
TOOLCHAIN_PREFIX := $(abspath $(XSDK_TOOLCHAIN))/bin/powerpc-xsdk-elf-
C_COMPILER := $(TOOLCHAIN_PREFIX)gcc
OBJDUMP := $(TOOLCHAIN_PREFIX)objdump
RUNTIME := $(XSDK_DIR_ABS)/build/libxsdk_plugin.a
LINK_SCRIPT := $(XSDK_DIR_ABS)/src/xsdk_plugin.ld
PACKER := $(XSDK_DIR_ABS)/tools/elf2xex.py
CHECKER := $(XSDK_DIR_ABS)/tools/check_plugin.py
FLAGS := -mcpu=cell -fno-pic -msoft-float -mno-altivec -fno-tree-loop-distribute-patterns -ffreestanding \
	-std=gnu17 -O2 -Wall -Wextra -Werror -I"$(XSDK_DIR_ABS)/include"
OBJECTS := $(BUILD_DIR)/ftp.o $(BUILD_DIR)/capture.o $(BUILD_DIR)/jpeg.o $(BUILD_DIR)/xbox.o $(BUILD_DIR)/sled.o

.PHONY: all check-tools host test

all: $(BUILD_DIR)/$(NAME).xex

check-tools:
	@test -n "$(XSDK_DIR)" && test -r "$(PACKER)" || { printf '%s\n' 'Indica la ruta de xsdk en XSDK_DIR.'; exit 1; }
	@test -n "$(XSDK_TOOLCHAIN)" && test -x "$(C_COMPILER)" || { printf '%s\n' 'Indica la ruta del compilador de xsdk en XSDK_TOOLCHAIN.'; exit 1; }

$(RUNTIME): | check-tools
	$(MAKE) -C "$(XSDK_DIR_ABS)" TOOLCHAIN="$(TOOLCHAIN_PREFIX)" build/libxsdk_plugin.a

$(BUILD_DIR)/%.o: %.c ftp.h platform.h capture.h jpeg.h | check-tools
	mkdir -p "$(BUILD_DIR)"
	"$(C_COMPILER)" $(FLAGS) -c "$<" -o "$@"

$(BUILD_DIR)/sled.o: sled.S | check-tools
	mkdir -p "$(BUILD_DIR)"
	"$(C_COMPILER)" -mcpu=cell -c "$<" -o "$@"

$(BUILD_DIR)/$(NAME).elf: $(OBJECTS) $(RUNTIME) $(LINK_SCRIPT)
	"$(C_COMPILER)" -static -nostdlib -T "$(LINK_SCRIPT)" \
		-Wl,--defsym=xsdk_plugin_base=$(PLUGIN_BASE) $(OBJECTS) "$(RUNTIME)" -lgcc -o "$@"

$(BUILD_DIR)/$(NAME).xex: $(BUILD_DIR)/$(NAME).elf $(PACKER) $(CHECKER)
	"$(OBJDUMP)" -d "$<" > "$(BUILD_DIR)/$(NAME).asm"
	$(PYTHON) "$(CHECKER)" < "$(BUILD_DIR)/$(NAME).asm"
	$(PYTHON) "../shared/check_plugin_span.py" "$<" "$(PLUGIN_LIMIT)"
	$(PYTHON) "$(PACKER)" --dll "$(PLUGIN_BASE)" "$<" "$@"

# La versión de Linux y las pruebas con ftplib (no hace falta xsdk).
host: $(BUILD_DIR)/ftp-host

$(BUILD_DIR)/ftp-host: ftp.c capture.c jpeg.c host.c ftp.h platform.h capture.h jpeg.h
	mkdir -p "$(BUILD_DIR)"
	cc -std=gnu11 -O2 -Wall -Wextra -Werror -fsanitize=address,undefined -o "$@" ftp.c capture.c jpeg.c host.c -lpthread

test: host
	$(PYTHON) tests/test_ftp.py
