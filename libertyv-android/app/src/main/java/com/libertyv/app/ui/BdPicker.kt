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

    /** true si BD Files tiene una pantalla que atienda esta petición (una versión vieja puede no tenerla). */
    fun canHandle(c: Context, intent: Intent): Boolean =
        runCatching { Intent(intent).setPackage(PKG).resolveActivity(c.packageManager) != null }.getOrDefault(false)

    private fun systemCanHandle(c: Context, intent: Intent): Boolean =
        runCatching { Intent(intent).setPackage(null).resolveActivity(c.packageManager) != null }.getOrDefault(false)

    /**
     * Decide quién atiende [intent]: BD Files si está activado en Ajustes y lo sabe hacer; si no, el selector de
     * Android; y si el de Android está desactivado en el móvil (pasa al desactivar la app «Archivos»), BD Files
     * aunque el interruptor esté apagado, antes que dejar al usuario sin poder guardar.
     */
    fun route(c: Context, intent: Intent): Intent {
        val viaBd = canHandle(c, intent)
        return when {
            enabled(c) && viaBd -> intent.setPackage(PKG)
            systemCanHandle(c, intent) -> intent
            viaBd -> intent.setPackage(PKG)
            else -> intent
        }
    }

    fun fileIntent(c: Context, mimes: Array<String>): Intent {
        val bd = Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE)
            .setPackage(PKG).putExtra(Intent.EXTRA_MIME_TYPES, mimes).addFlags(RW)
        val system = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, mimes)
        return when {
            enabled(c) && canHandle(c, bd) -> bd
            systemCanHandle(c, system) -> system
            canHandle(c, bd) -> bd
            else -> system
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
                "Instala o actualiza BD Files, o activa la app «Archivos» de Android (Ajustes → Aplicaciones → mostrar las del sistema).",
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

/**
 * Elegir varios archivos. Se pide siempre con EXTRA_ALLOW_MULTIPLE: BD Files nuevo deja marcar varios y los
 * devuelve todos (clipData); uno viejo lo ignora y devuelve uno solo, que también se recibe bien.
 */
class PickDocuments : ActivityResultContract<Array<String>, List<Uri>>() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        BdPicker.fileIntent(context, input).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val out = ArrayList<Uri>()
        intent.data?.let { out.add(it) }
        val clip = intent.clipData
        if (clip != null) for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { if (it !in out) out.add(it) }
        return out
    }
}

/** Elegir una carpeta: con BD Files (su propio explorador) o con el selector de Android. */
class PickTree : ActivityResultContract<Uri?, Uri?>() {
    override fun createIntent(context: Context, input: Uri?): Intent {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
        val routed = BdPicker.route(context, i)
        if (routed.`package` == null && input != null && android.os.Build.VERSION.SDK_INT >= 26) {
            routed.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, input)
        }
        return routed
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = if (resultCode == Activity.RESULT_OK) intent?.data else null
}

/** «Guardar como»: el nombre propuesto entra y sale el archivo nuevo. Con BD Files o con el selector de Android. */
class SaveDocument(private val mime: String) : ActivityResultContract<String, Uri?>() {
    override fun createIntent(context: Context, input: String): Intent = BdPicker.route(
        context,
        Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime)
            .putExtra(Intent.EXTRA_TITLE, input),
    )

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = if (resultCode == Activity.RESULT_OK) intent?.data else null
}
