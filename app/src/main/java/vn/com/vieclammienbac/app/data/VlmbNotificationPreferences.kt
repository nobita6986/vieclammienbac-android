package vn.com.vieclammienbac.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class VlmbNotificationPrefsState(
    val deviceId: String = "",
    val optInPromo: Boolean = true,
    val optInPersonal: Boolean = true,
    val lastPushToken: String? = null,
    val preferredProvinceCode: String? = null,
    val permissionRationaleDismissed: Boolean = false
)

object VlmbNotificationPreferences {
    private const val PREFS_NAME = "vlmb_notification_prefs"
    private const val KEY_DEVICE_ID = "vlmb_push_device_id"
    private const val KEY_OPT_IN_PROMO = "vlmb_opt_in_promo"
    private const val KEY_OPT_IN_PERSONAL = "vlmb_opt_in_personal"
    private const val KEY_LAST_PUSH_TOKEN = "vlmb_last_push_token"
    private const val KEY_PREFERRED_PROVINCE_CODE = "vlmb_preferred_province_code"
    private const val KEY_RATIONALE_DISMISSED = "vlmb_notif_rationale_dismissed"

    private val lock = Any()
    private val state = MutableStateFlow(VlmbNotificationPrefsState())

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun readSnapshot(p: SharedPreferences): VlmbNotificationPrefsState =
        VlmbNotificationPrefsState(
            deviceId = p.getString(KEY_DEVICE_ID, "").orEmpty(),
            optInPromo = p.getBoolean(KEY_OPT_IN_PROMO, true),
            optInPersonal = p.getBoolean(KEY_OPT_IN_PERSONAL, true),
            lastPushToken = p.getString(KEY_LAST_PUSH_TOKEN, null)?.takeIf { it.isNotBlank() },
            preferredProvinceCode = p.getString(KEY_PREFERRED_PROVINCE_CODE, null)?.takeIf { it.isNotBlank() },
            permissionRationaleDismissed = p.getBoolean(KEY_RATIONALE_DISMISSED, false)
        )

    fun stateFlow(context: Context): Flow<VlmbNotificationPrefsState> {
        synchronized(lock) {
            state.value = readSnapshot(prefs(context))
        }
        return state.asStateFlow()
    }

    fun getOrCreateDeviceId(context: Context): String {
        synchronized(lock) {
            val p = prefs(context)
            val existing = p.getString(KEY_DEVICE_ID, "").orEmpty().trim()
            if (existing.length in 8..128) {
                state.value = readSnapshot(p)
                return existing
            }
            val created = "and-${UUID.randomUUID()}"
            p.edit().putString(KEY_DEVICE_ID, created).apply()
            state.value = readSnapshot(p)
            return created
        }
    }

    fun updateOptIn(
        context: Context,
        optInPromo: Boolean? = null,
        optInPersonal: Boolean? = null
    ) {
        synchronized(lock) {
            val p = prefs(context)
            val editor = p.edit()
            if (optInPromo != null) editor.putBoolean(KEY_OPT_IN_PROMO, optInPromo)
            if (optInPersonal != null) editor.putBoolean(KEY_OPT_IN_PERSONAL, optInPersonal)
            editor.apply()
            state.value = readSnapshot(p)
        }
    }

    fun savePushToken(context: Context, token: String?) {
        val clean = token?.trim().orEmpty()
        synchronized(lock) {
            val p = prefs(context)
            val editor = p.edit()
            if (clean.isEmpty()) {
                editor.remove(KEY_LAST_PUSH_TOKEN)
            } else {
                editor.putString(KEY_LAST_PUSH_TOKEN, clean)
            }
            editor.apply()
            state.value = readSnapshot(p)
        }
    }

    fun savePreferredProvinceCode(context: Context, provinceCode: String?) {
        val clean = provinceCode?.trim().orEmpty()
        synchronized(lock) {
            val p = prefs(context)
            val editor = p.edit()
            if (clean.isEmpty()) {
                editor.remove(KEY_PREFERRED_PROVINCE_CODE)
            } else {
                editor.putString(KEY_PREFERRED_PROVINCE_CODE, clean)
            }
            editor.apply()
            state.value = readSnapshot(p)
        }
    }

    fun setPermissionRationaleDismissed(context: Context, dismissed: Boolean) {
        synchronized(lock) {
            val p = prefs(context)
            p.edit().putBoolean(KEY_RATIONALE_DISMISSED, dismissed).apply()
            state.value = readSnapshot(p)
        }
    }
}
