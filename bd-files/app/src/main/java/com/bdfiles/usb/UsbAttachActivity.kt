package com.bdfiles.usb

import android.app.Activity
import android.os.Bundle

/**
 * El otro camino para el permiso del USB: al conectar una memoria, Android pregunta si la abre con BD Files, y decir que sí ya es dar el permiso.
 * Está apagada; [UsbHost.askOnConnect] la prende solo mientras se espera la memoria, para que Android no pregunte cada vez que se conecta una.
 */
class UsbAttachActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UsbHost.askOnConnect(this, false)
        finish()
    }
}
