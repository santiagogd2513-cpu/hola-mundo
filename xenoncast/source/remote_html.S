/* La pagina del control remoto (web/remote.html), embebida en el .xex. */
	.section .rodata
	.global remote_html
	.global remote_html_end
remote_html:
	.incbin "remote.html"
	.byte 0
remote_html_end:
