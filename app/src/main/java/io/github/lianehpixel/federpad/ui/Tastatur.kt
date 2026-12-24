package io.github.lianehpixel.federpad.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsAnimationControlListenerCompat
import androidx.core.view.WindowInsetsAnimationControllerCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt

private fun Context.aktivitaet(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.aktivitaet()
    else -> null
}

/**
 * Schiebt die Tastatur selbst langsam und weich nach unten (statt des schnellen
 * System-Ausblendens) und ruft danach [danach] auf. Ist keine Tastatur offen, sofort.
 */
fun tastaturSanftWeg(view: View, dauer: Long = 420, danach: () -> Unit) {
    var fertig = false
    fun ende() { if (!fertig) { fertig = true; danach() } }
    val offen = ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true
    val fenster = view.context.aktivitaet()?.window
    if (!offen || fenster == null) { ende(); return }
    val steuerung = WindowCompat.getInsetsController(fenster, view)
    steuerung.controlWindowInsetsAnimation(
        WindowInsetsCompat.Type.ime(), -1, null, null,
        object : WindowInsetsAnimationControlListenerCompat {
            override fun onReady(c: WindowInsetsAnimationControllerCompat, types: Int) {
                val von = c.shownStateInsets.bottom
                val bis = c.hiddenStateInsets.bottom
                ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = dauer
                    interpolator = PathInterpolator(0.33f, 0f, 0.2f, 1f)
                    addUpdateListener { a ->
                        val f = a.animatedValue as Float
                        if (c.isReady) c.setInsetsAndAlpha(Insets.of(0, 0, 0, (von + (bis - von) * f).roundToInt()), 1f - f * 0.3f, f)
                    }
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            if (c.isReady) c.finish(false)
                            ende()
                        }
                    })
                    start()
                }
            }
            override fun onFinished(c: WindowInsetsAnimationControllerCompat) { ende() }
            override fun onCancelled(c: WindowInsetsAnimationControllerCompat?) {
                if (!fertig) steuerung.hide(WindowInsetsCompat.Type.ime())
                ende()
            }
        },
    )
    // Sicherheitsnetz, falls das System nicht antwortet
    view.postDelayed({ if (!fertig) { steuerung.hide(WindowInsetsCompat.Type.ime()); ende() } }, dauer + 600)
}
