package com.example.aiassistant.control

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Text/voice command ko action me badalta hai. null = normal chat, AI ko bhejo. */
object CommandRouter {
    fun handle(ctx: Context, text: String): String? {
        val t = text.trim().lowercase()
        return when {
            t.startsWith("open ") -> openApp(ctx, t.removePrefix("open ").trim())
            t.endsWith(" kholo") -> openApp(ctx, t.removeSuffix(" kholo").trim())
            t.startsWith("call ") -> dial(ctx, t.removePrefix("call ").trim())
            else -> null
        }
    }

    private fun openApp(ctx: Context, name: String): String {
        val pm = ctx.packageManager
        val app = pm.getInstalledApplications(0)
            .firstOrNull { pm.getApplicationLabel(it).toString().lowercase().contains(name) }
        val intent = app?.let { pm.getLaunchIntentForPackage(it.packageName) }
            ?: return "'$name' naam ka app nahi mila."
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        return "✅ $name khol diya."
    }

    private fun dial(ctx: Context, who: String): String {
        if (!Regex("[0-9+ ]{5,}").matches(who)) return "Contact naam se call Phase 3 me aayega. Abhi number likho."
        val i = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + who.replace(" ", "")))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return "📞 Dialer khul gaya."
    }
}
