package com.bdfiles.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build

/** Descubrir memorias USB y pedir el permiso de acceso. */
object UsbHost {
    private const val ACTION = "com.bdfiles.USB_PERMISSION"

    fun devices(c: Context): List<UsbDevice> {
        val m = c.getSystemService(Context.USB_SERVICE) as UsbManager
        return m.deviceList.values.filter { UsbMassStorage.isMassStorage(it) }.sortedBy { it.deviceName }
    }

    fun hasPermission(c: Context, d: UsbDevice): Boolean =
        runCatching { (c.getSystemService(Context.USB_SERVICE) as UsbManager).hasPermission(d) }.getOrDefault(false)

    /** Abre la memoria como disco de sectores. Las pruebas ponen aquí un disco de mentira. */
    internal var opener: (Context, UsbDevice) -> BlockDevice = { c, d ->
        UsbMassStorage.open(c.getSystemService(Context.USB_SERVICE) as UsbManager, d, readyMs = 15_000)
    }

    /** Avisa cada vez que se conecta o se desconecta algo por USB. Devuelve cómo dejar de avisar. */
    fun watch(c: Context, onChange: () -> Unit): () -> Unit {
        val app = c.applicationContext
        val r = object : BroadcastReceiver() { override fun onReceive(ctx: Context, intent: Intent) = onChange() }
        val f = IntentFilter(UsbManager.ACTION_USB_DEVICE_ATTACHED).apply { addAction(UsbManager.ACTION_USB_DEVICE_DETACHED) }
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED) else app.registerReceiver(r, f)
        return { runCatching { app.unregisterReceiver(r) } }
    }

    /** Prende o apaga que Android pregunte, al conectar una memoria, si la abre con BD Files (UsbAttachActivity). */
    fun askOnConnect(c: Context, on: Boolean) {
        runCatching {
            c.packageManager.setComponentEnabledSetting(
                ComponentName(c, UsbAttachActivity::class.java),
                if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    /** Pide el permiso del sistema («¿Permitir que BD Files acceda a este USB?»). */
    fun requestPermission(c: Context, d: UsbDevice, onResult: (Boolean) -> Unit) {
        val m = c.getSystemService(Context.USB_SERVICE) as UsbManager
        if (m.hasPermission(d)) { onResult(true); return }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                runCatching { c.applicationContext.unregisterReceiver(this) }
                onResult(intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false) || hasPermission(c, d))
            }
        }
        val filter = IntentFilter(ACTION)
        if (Build.VERSION.SDK_INT >= 33) c.applicationContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else c.applicationContext.registerReceiver(receiver, filter)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val pi = PendingIntent.getBroadcast(c, 0, Intent(ACTION).setPackage(c.packageName), flags)
        // Si Android se niega de una vez, es un «no», no una app cerrada.
        try { m.requestPermission(d, pi) } catch (_: RuntimeException) {
            runCatching { c.applicationContext.unregisterReceiver(receiver) }
            onResult(false)
        }
    }

    /** Fabricantes habituales por su identificador USB. */
    private val VENDORS = mapOf(
        0x0951 to "Kingston", 0x0781 to "SanDisk", 0x04E8 to "Samsung", 0x05DC to "Lexar", 0x154B to "PNY",
        0x0930 to "Toshiba", 0x8564 to "Transcend", 0x13FE to "Kingston (genérico)", 0x090C to "Silicon Motion (chip genérico)",
        0x058F to "Alcor Micro (chip genérico)", 0x1307 to "USBest (chip genérico)", 0x0D7D to "Phison (chip genérico)",
        0x18A5 to "Verbatim", 0x03F0 to "HP", 0x1005 to "Apacer", 0x125F to "ADATA", 0x1B1C to "Corsair",
        0x0EA0 to "Ours Technology (chip genérico)", 0x1F75 to "Innostor (chip genérico)", 0x048D to "ITE (chip genérico)",
        0x0BC2 to "Seagate", 0x1058 to "Western Digital", 0x174C to "ASMedia", 0x152D to "JMicron", 0x0424 to "Microchip/SMSC",
        0x1A86 to "QinHeng (chip genérico)", 0x090A to "Trans-Industries", 0x3538 to "Power Quotient (PQI)", 0x0718 to "Imation",
    )

    fun vendorName(id: Int): String? = VENDORS[id]
    fun isGenericChip(id: Int): Boolean = VENDORS[id]?.contains("genérico") == true

    /** Texto con todo lo que se sabe de la memoria. Sin permiso solo salen los datos básicos. */
    fun describe(c: Context, d: UsbDevice): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        val vid = d.vendorId
        out += "Fabricante (por su código)" to ("%04X".format(vid) + (vendorName(vid)?.let { " · $it" } ?: " · desconocido"))
        out += "Producto (código)" to "%04X".format(d.productId)
        val perm = hasPermission(c, d)
        fun safe(f: () -> String?): String? = try { f() } catch (_: SecurityException) { null }
        val man = safe { d.manufacturerName }
        val prod = safe { d.productName }
        val serial = safe { d.serialNumber }
        if (man != null) out += "Fabricante (texto)" to man
        if (prod != null) out += "Nombre del producto" to prod
        if (serial != null) out += "Número de serie" to serial
        if (!perm && man == null && prod == null && serial == null) {
            out += "Nombre y número de serie" to "Solo se ven si le das permiso (se pide al tocar «Formatear…»)"
        }
        if (Build.VERSION.SDK_INT >= 23) out += "Versión USB" to (d.version ?: "—")
        out += "Conexión" to d.deviceName
        if (isGenericChip(vid)) {
            out += "Aviso" to "Es un chip genérico: lo usan marcas baratas y también memorias falsas. No prueba nada por sí solo, usa «Detectar tamaño real»."
        }
        return out
    }
}
