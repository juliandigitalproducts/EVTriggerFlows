package de.juliandigitalproducts.evtriggerflows.ui

import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlin.coroutines.resume
import de.juliandigitalproducts.evtriggerflows.R

object BiometricGate {
  private const val AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or
      BiometricManager.Authenticators.DEVICE_CREDENTIAL

  fun isDeviceSecure(context: Context): Boolean {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    return km?.isDeviceSecure == true
  }

  fun available(activity: FragmentActivity): Boolean =
    isDeviceSecure(activity) &&
      BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS) ==
        BiometricManager.BIOMETRIC_SUCCESS

  fun authenticate(activity: FragmentActivity, title: String, onSuccess: () -> Unit, onFailure: () -> Unit) {
    if (!available(activity)) {
      Toast.makeText(activity, R.string.biometric_or_screen_lock_required, Toast.LENGTH_LONG).show()
      onFailure()
      return
    }
    val prompt = BiometricPrompt(
      activity,
      ContextCompat.getMainExecutor(activity),
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFailure()
      },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setAllowedAuthenticators(AUTHENTICATORS)
      .build()
    prompt.authenticate(info)
  }

  suspend fun authenticateSuspend(activity: FragmentActivity, title: String): Boolean =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
      kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        if (!available(activity)) {
          Toast.makeText(activity, R.string.biometric_or_screen_lock_required, Toast.LENGTH_LONG).show()
          if (cont.isActive) cont.resume(false)
          return@suspendCancellableCoroutine
        }
        val prompt = BiometricPrompt(
          activity,
          ContextCompat.getMainExecutor(activity),
          object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
              if (cont.isActive) cont.resume(true)
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
              if (cont.isActive) cont.resume(false)
            }
          },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
          .setTitle(title)
          .setAllowedAuthenticators(AUTHENTICATORS)
          .build()
        prompt.authenticate(info)
      }
    }
}
