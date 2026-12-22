package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

enum class ExternalPlayerTarget(
    val displayName: String,
    val primaryPackage: String?,
    val fallbackPackage: String? = null,
) {
    VLC("VLC", "org.videolan.vlc"),
    MX_PLAYER("MX Player", "com.mxtech.videoplayer.pro", "com.mxtech.videoplayer.ad"),
    SYSTEM_CHOOSER("مشغل آخر", null),
}

object ExternalPlayerLauncher {

    const val VLC_USER_AGENT = "VLC/3.0.21 LibVLC/3.0.21"
    private const val VLC_PACKAGE = "org.videolan.vlc"
    private const val VLC_VIDEO_ACTIVITY = "org.videolan.vlc.gui.video.VideoPlayerActivity"

    fun isInstalled(context: Context, target: ExternalPlayerTarget): Boolean {
        val pm = context.packageManager
        val primary = target.primaryPackage ?: return true
        val fallback = target.fallbackPackage
        return isPackagePresent(pm, primary) || (fallback != null && isPackagePresent(pm, fallback))
    }

    private fun isPackagePresent(pm: PackageManager, packageName: String): Boolean {
        return try {
            pm.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launch(context: Context, stream: StreamSource, target: ExternalPlayerTarget): Boolean {
        val rawUrl = stream.url.trim()
        if (rawUrl.isEmpty()) {
            Toast.makeText(context, "رابط البث غير صالح", Toast.LENGTH_SHORT).show()
            return false
        }
        val uri = Uri.parse(rawUrl)
        val isContentOrFile = uri.scheme.equals("content", true) || uri.scheme.equals("file", true)

        return when (target) {
            ExternalPlayerTarget.VLC -> launchVlc(context, uri, stream, isContentOrFile)
            ExternalPlayerTarget.MX_PLAYER -> launchMxPlayer(context, uri, stream, isContentOrFile)
            ExternalPlayerTarget.SYSTEM_CHOOSER -> launchChooser(context, uri, stream, isContentOrFile)
        }
    }

    private fun launchVlc(
        context: Context,
        uri: Uri,
        stream: StreamSource,
        isContentOrFile: Boolean,
    ): Boolean {
        val vlcInstalled = isPackagePresent(context.packageManager, VLC_PACKAGE)

        fun applyVlcExtras(intent: Intent) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (isContentOrFile) {
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            intent.putExtra("title", stream.title)
            intent.putExtra("from_start", true)
            if (!stream.userAgent.isNullOrBlank()) {
                intent.putExtra("user-agent", stream.userAgent)
            }
            if (!stream.referrer.isNullOrBlank()) {
                intent.putExtra("referer", stream.referrer)
                intent.putExtra("http_referrer", stream.referrer)
            }
        }

        // Try multiple progressively broader intent shapes because VLC versions differ
        // on whether they match explicit component, video/*, HLS mime, or URI-only.
        val attempts = buildList {
            // 1. Explicit VideoPlayerActivity with video/*
            add(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(VLC_PACKAGE, VLC_VIDEO_ACTIVITY)
                    setDataAndTypeAndNormalize(uri, "video/*")
                    applyVlcExtras(this)
                }
            )
            // 2. Explicit VideoPlayerActivity with URI only (best for HLS/RTSP/RTMP/TS links)
            add(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(VLC_PACKAGE, VLC_VIDEO_ACTIVITY)
                    data = uri
                    applyVlcExtras(this)
                }
            )
            // 3. Package-scoped ACTION_VIEW with video/*
            add(
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(VLC_PACKAGE)
                    setDataAndTypeAndNormalize(uri, "video/*")
                    applyVlcExtras(this)
                }
            )
            // 4. Package-scoped ACTION_VIEW with URI only (bypasses strict MIME rejections)
            add(
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(VLC_PACKAGE)
                    data = uri
                    applyVlcExtras(this)
                }
            )
            // 5. Package-scoped ACTION_VIEW with stream's exact MIME type if available
            stream.format.mimeType?.let { mime ->
                add(
                    Intent(Intent.ACTION_VIEW).apply {
                        setPackage(VLC_PACKAGE)
                        setDataAndTypeAndNormalize(uri, mime)
                        applyVlcExtras(this)
                    }
                )
            }
        }

        for (candidate in attempts) {
            try {
                context.startActivity(candidate)
                return true
            } catch (_: Exception) {
                // Try next VLC intent shape
            }
        }

        if (!vlcInstalled) {
            Toast.makeText(
                context,
                "تطبيق VLC غير مثبت — جاري فتح المتجر…",
                Toast.LENGTH_SHORT,
            ).show()
            openPlayStore(context, VLC_PACKAGE)
        } else {
            Toast.makeText(
                context,
                "تعذر فتح هذا الرابط في VLC — جرّب مشغل LibVLC المدمج داخل التطبيق",
                Toast.LENGTH_LONG,
            ).show()
        }
        return false
    }

    private fun launchMxPlayer(
        context: Context,
        uri: Uri,
        stream: StreamSource,
        isContentOrFile: Boolean,
    ): Boolean {
        val pm = context.packageManager
        val pkg = when {
            isPackagePresent(pm, "com.mxtech.videoplayer.pro") -> "com.mxtech.videoplayer.pro"
            isPackagePresent(pm, "com.mxtech.videoplayer.ad") -> "com.mxtech.videoplayer.ad"
            else -> null
        }

        if (pkg == null) {
            Toast.makeText(
                context,
                "تطبيق MX Player غير مثبت — جاري فتح المتجر…",
                Toast.LENGTH_SHORT,
            ).show()
            openPlayStore(context, "com.mxtech.videoplayer.ad")
            return false
        }

        val headers = ArrayList<String>()
        if (!stream.userAgent.isNullOrBlank()) {
            headers.add("User-Agent")
            headers.add(stream.userAgent)
        }
        if (!stream.referrer.isNullOrBlank()) {
            headers.add("Referer")
            headers.add(stream.referrer)
        }

        val attempts = listOf(
            Intent(Intent.ACTION_VIEW).apply {
                setPackage(pkg)
                setDataAndTypeAndNormalize(uri, "video/*")
            },
            Intent(Intent.ACTION_VIEW).apply {
                setPackage(pkg)
                data = uri
            },
        )

        for (intent in attempts) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (isContentOrFile) intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.putExtra("title", stream.title)
            intent.putExtra("decode_mode", 2)
            if (headers.isNotEmpty()) intent.putExtra("headers", headers.toTypedArray())
            try {
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // Try fallback shape
            }
        }

        Toast.makeText(context, "تعذر تشغيل الرابط في MX Player", Toast.LENGTH_SHORT).show()
        return false
    }

    private fun launchChooser(
        context: Context,
        uri: Uri,
        stream: StreamSource,
        isContentOrFile: Boolean,
    ): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndTypeAndNormalize(uri, "video/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (isContentOrFile) addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra("title", stream.title)
        }
        val chooser = Intent.createChooser(intent, "فتح البث بواسطة…").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            Toast.makeText(context, "لا يوجد مشغل فيديو خارجي متاح على الجهاز", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun openPlayStore(context: Context, packageName: String) {
        try {
            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(market)
        } catch (_: Exception) {
            try {
                val web = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(web)
            } catch (_: Exception) {
                // Ignore if no browser/store installed
            }
        }
    }
}
