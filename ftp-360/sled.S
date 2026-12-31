/*
 * V1.8 (xbox.c, «congelar el juego para la captura»): 64 KB seguidos de saltos a ftp_swap_trampoline. El atajo del
 * juego a VdSwap se cambia solo en su parte alta y conserva la baja; en 64 KB seguidos hay exactamente una palabra con
 * cada parte baja posible, y todas saltan al mismo sitio.
 */
    .section .text.ftp_sled, "ax"
    .balign 4
    .globl ftp_swap_sled
ftp_swap_sled:
    .rept 16384
    b ftp_swap_trampoline
    .endr
ftp_swap_trampoline:
    lis 11, ftp_swap_hook@h
    ori 11, 11, ftp_swap_hook@l
    mtctr 11
    bctr
