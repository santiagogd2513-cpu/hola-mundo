package com.bdfiles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Cuando BD Files lanza el selector de carpetas del sistema, hay que mandarlo EXPLÍCITAMENTE al del sistema:
 * si no, Android podría resolverlo con el propio BD Files (que también se ofrece como selector) y se quedaría
 * dando vueltas sin hacer nada.
 */
object SystemPicker {
    fun route(context: Context, intent: Intent): Intent {
        if (intent.component != null) return intent
        val others = runCatching {
            context.packageManager.queryIntentActivities(Intent(intent).apply { setPackage(null) }, 0)
        }.getOrDefault(emptyList())
            .filter { it.activityInfo.packageName != context.packageName }
        val best = others.firstOrNull { it.activityInfo.packageName.contains("documentsui") } ?: others.firstOrNull()
        if (best != null) intent.component = ComponentName(best.activityInfo.packageName, best.activityInfo.name)
        return intent
    }
}
