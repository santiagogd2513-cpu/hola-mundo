/* Certificados raiz de Mozilla (deps/out/data/cacert.pem), embebidos. */
	.section .rodata
	.global cacert_pem
	.global cacert_pem_end
cacert_pem:
	.incbin "cacert.pem"
	.byte 0
cacert_pem_end:
