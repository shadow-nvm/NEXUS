package com.agcst.nexus.core

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.TextUtils
import android.util.Patterns
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.agcst.nexus.R
import com.google.android.material.snackbar.Snackbar
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

fun Context.dpf(value: Float): Float = value * resources.displayMetrics.density

fun View.visibleIf(condition: Boolean, invisibleInstead: Boolean = false) {
    visibility = when {
        condition -> View.VISIBLE
        invisibleInstead -> View.INVISIBLE
        else -> View.GONE
    }
}

fun View.fadeIn(duration: Long = 220) {
    if (isVisible && alpha == 1f) return
    animate().cancel()
    alpha = 0f
    isVisible = true
    animate().alpha(1f).setDuration(duration).start()
}

fun View.fadeOut(duration: Long = 180) {
    if (!isVisible) return
    animate().cancel()
    animate().alpha(0f).setDuration(duration).withEndAction {
        isVisible = false
        alpha = 1f
    }.start()
}

fun TextView.setTextOrGone(text: CharSequence?) {
    if (text.isNullOrBlank()) {
        isVisible = false
    } else {
        this.text = text
        isVisible = true
    }
}

fun String?.orDash(): String = if (this.isNullOrBlank()) "—" else this

fun String?.asInitial(): String =
    this?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

fun String.isValidEmail(): Boolean =
    !TextUtils.isEmpty(this) && Patterns.EMAIL_ADDRESS.matcher(trim()).matches()

fun String.isValidPhone(): Boolean {
    val trimmed = trim()
    if (trimmed.length !in 7..20) return false
    if (!trimmed.matches(Regex("^[+]?[0-9\\s\\-()]+$"))) return false
    return trimmed.count { it.isDigit() } in 7..15
}

fun String.digitsOnly(): String = filter { it.isDigit() || it == '+' }

fun Long.relativeTime(context: Context): String {
    val diff = (System.currentTimeMillis() - this).coerceAtLeast(0L)
    val minutes = diff / 60_000
    val hours = diff / 3_600_000
    val days = diff / 86_400_000
    return when {
        minutes < 1 -> context.getString(R.string.time_just_now)
        minutes < 60 -> context.getString(R.string.time_minutes, minutes.toInt())
        hours < 24 -> context.getString(R.string.time_hours, hours.toInt())
        else -> context.getString(R.string.time_days, days.toInt())
    }
}

fun Long.asDateLabel(): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(this))

fun View.setDebouncedClickListener(intervalMs: Long = 600, action: (View) -> Unit) {
    var lastClick = 0L
    setOnClickListener { view ->
        val now = SystemClock.elapsedRealtime()
        if (now - lastClick >= intervalMs) {
            lastClick = now
            action(view)
        }
    }
}

fun Fragment.snack(
    message: String,
    @StringRes actionLabel: Int? = null,
    action: (() -> Unit)? = null,
) {
    // A fragment can still be added while its view is already destroyed (back stack).
    // Snackbar.make(requireView()) would throw in that state.
    val root = view ?: return
    if (!isAdded) return
    val bar = Snackbar.make(root, message, Snackbar.LENGTH_LONG)
    if (actionLabel != null && action != null) {
        bar.setAction(actionLabel) { action() }
    }
    bar.show()
}

fun Activity.hideKeyboard() {
    val view = currentFocus ?: return
    val manager = getSystemService(InputMethodManager::class.java)
    manager?.hideSoftInputFromWindow(view.windowToken, 0)
    view.clearFocus()
}

fun Context.dial(phone: String): Boolean {
    if (phone.isBlank()) return false
    return try {
        startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.digitsOnly()}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

fun Context.message(phone: String, body: String? = null): Boolean {
    if (phone.isBlank()) return false
    val uri = Uri.parse("smsto:${phone.digitsOnly()}")
    return try {
        startActivity(
            Intent(Intent.ACTION_SENDTO, uri)
                .putExtra("sms_body", body.orEmpty())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

fun Context.shareText(text: String, title: String? = null): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(
            Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

fun Context.openUrl(url: String): Boolean {
    return try {
        startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

fun Context.openMaps(query: String, latitude: Double? = null, longitude: Double? = null): Boolean {
    val encoded = Uri.encode(query)
    val uri = if (latitude != null && longitude != null) {
        Uri.parse("geo:$latitude,$longitude?q=$encoded")
    } else {
        Uri.parse("geo:0,0?q=$encoded")
    }
    return try {
        startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        openUrl("https://www.google.com/maps/search/?api=1&query=$encoded")
    }
}

fun Context.vibrate(pattern: LongArray = longArrayOf(0, 180, 80, 180)) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = getSystemService(VibratorManager::class.java)
        val vibrator = manager?.defaultVibrator ?: return
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    } else {
        @Suppress("DEPRECATION")
        val vibrator = getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        @Suppress("DEPRECATION")
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }
}

fun ImageView.loadAvatar(path: String?, maxPx: Int = 512) {
    val file = path?.let(::File)
    if (file == null || !file.exists()) {
        setImageResource(R.drawable.ic_profile)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(24, 24, 24, 24)
        return
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, options)
    var sample = 1
    while (options.outWidth / sample > maxPx || options.outHeight / sample > maxPx) {
        sample *= 2
    }
    val bitmap = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sample },
    )
    if (bitmap == null) {
        setImageResource(R.drawable.ic_profile)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(24, 24, 24, 24)
    } else {
        setPadding(0, 0, 0, 0)
        scaleType = ImageView.ScaleType.CENTER_CROP
        setImageBitmap(bitmap)
    }
}

fun Context.greetingRes(): Int {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> R.string.home_greeting_morning
        in 12..16 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
}
