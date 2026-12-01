package com.libertyv.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract

/**
 * Si el selector de archivos de Android se cuelga o se cae, LibertyV puede pedirle los archivos y carpetas
 * a BD Files (la otra app, mismo autor) en vez de usar el del sistema.
 */
object BdPicker {
    const val PKG = "com.bdfiles"
    private const val PREF = "bdpicker"

    fun installed(c: Context): Boolean = runCatching { c.packageManager.getPackageInfo(PKG, 0); true }.getOrDefault(false)

    /** Se usa BD Files si está instalado y no se ha desactivado. */
    fun enabled(c: Context): Boolean = installed(c) && c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("use", true)

    fun setEnabled(c: Context, v: Boolean) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("use", v).apply()

    private const val RW = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    /** true si BD Files tiene una pantalla que atienda esta petición (la de carpetas puede estar desactivada en sus Ajustes). */
    fun canHandle(c: Context, intent: Intent): Boolean =
        runCatching { intent.setPackage(PKG).resolveActivity(c.packageManager) != null }.getOrDefault(false)

    fun fileIntent(c: Context, mimes: Array<String>): Intent {
        val bd = Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE)
            .setPackage(PKG).putExtra(Intent.EXTRA_MIME_TYPES, mimes).addFlags(RW)
        return if (enabled(c) && canHandle(c, bd)) {
            bd
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES, mimes)
        }
    }
}

/** Avisos de errores al abrir un selector (los pone la pantalla principal). */
object LaunchErrors {
    var report: ((String) -> Unit)? = null
}

/** Lanza un selector sin que la app se cierre si no hay ninguna pantalla que lo atienda. */
fun <I> androidx.activity.result.ActivityResultLauncher<I>.safe(input: I) {
    try {
        launch(input)
    } catch (e: android.content.ActivityNotFoundException) {
        LaunchErrors.report?.invoke(
            "No hay ningún gestor de archivos que pueda abrir esto (${e.message?.substringAfter("intent=")?.take(60) ?: "sin detalles"}). " +
                "Prueba a activar o desactivar «Usar BD Files» en Ajustes, o revisa que el gestor de archivos de Android esté activado.",
        )
    } catch (e: SecurityException) {
        LaunchErrors.report?.invoke("Android no dejó abrir el selector: ${e.message}")
    }
}

/** Elegir un archivo: con BD Files si está, y si no con el selector de Android. */
class PickDocument : ActivityResultContract<Array<String>, Uri?>() {
    override fun createIntent(context: Context, input: Array<String>): Intent = BdPicker.fileIntent(context, input)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = if (resultCode == Activity.RESULT_OK) intent?.data else null
}

/** Elegir varios archivos. Con BD Files se elige de uno en uno. */
class PickDocuments : ActivityResultContract<Array<String>, List<Uri>>() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        BdPicker.fileIntent(context, input).apply { if (!BdPicker.enabled(context)) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true) }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val out = ArrayList<Uri>()
        intent.data?.let { out.add(it) }
        val clip = intent.clipData
        if (clip != null) for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { if (it !in out) out.add(it) }
        return out
    }
}

/** Elegir una carpeta. Con BD Files se pide una de las que ya tiene con permiso (experimental). */
class PickTree : ActivityResultContract<Uri?, Uri?>() {
    override fun createIntent(context: Context, input: Uri?): Intent {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
        // BD Files solo si está activado y tiene la pantalla de carpetas encendida; si no, el selector de Android.
        if (BdPicker.enabled(context) && BdPicker.canHandle(context, Intent(i))) i.setPackage(BdPicker.PKG)
        else if (input != null && android.os.Build.VERSION.SDK_INT >= 26) i.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, input)
        return i
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = if (resultCode == Activity.RESULT_OK) intent?.data else null
}
