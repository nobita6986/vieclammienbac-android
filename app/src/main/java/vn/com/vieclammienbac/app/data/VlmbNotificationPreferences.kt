package vn.com.vieclammienbac.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.vlmbNotifDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vlmb_notification_prefs"
)

data class VlmbNotificationPrefsState(
    val deviceId: String = "",
    val optInPromo: Boolean = true,
    val optInPersonal: Boolean = true,
    val lastPushToken: String? = null,
    val preferredProvinceCode: String? = null,
    val permissionRationaleDismissed: Boolean = false
)

object VlmbNotificationPreferences {
    private val KEY_DEVICE_ID = stringPreferencesKey("vlmb_push_device_id")
    private val KEY_OPT_IN_PROMO = booleanPreferencesKey("vlmb_opt_in_promo")
    private val KEY_OPT_IN_PERSONAL = booleanPreferencesKey("vlmb_opt_in_personal")
    private val KEY_LAST_PUSH_TOKEN = stringPreferencesKey("vlmb_last_push_token")
    private val KEY_PREFERRED_PROVINCE_CODE = stringPreferencesKey("vlmb_preferred_province_code")
    private val KEY_RATIONALE_DISMISSED = booleanPreferencesKey("vlmb_notif_rationale_dismissed")

    fun stateFlow(context: Context): Flow<VlmbNotificationPrefsState> =
        context.applicationContext.vlmbNotifDataStore.data.map { prefs ->
            VlmbNotificationPrefsState(
                deviceId = prefs[KEY_DEVICE_ID].orEmpty(),
                optInPromo = prefs[KEY_OPT_IN_PROMO] ?: true,
                optInPersonal = prefs[KEY_OPT_IN_PERSONAL] ?: true,
                lastPushToken = prefs[KEY_LAST_PUSH_TOKEN]?.takeIf { it.isNotBlank() },
                preferredProvinceCode = prefs[KEY_PREFERRED_PROVINCE_CODE]?.takeIf { it.isNotBlank() },
                permissionRationaleDismissed = prefs[KEY_RATIONALE_DISMISSED] ?: false
            )
        }

    suspend fun getOrCreateDeviceId(context: Context): String {
        val store = context.applicationContext.vlmbNotifDataStore
        val existing = store.data.first()[KEY_DEVICE_ID]?.trim().orEmpty()
        if (existing.length in 8..128) return existing
        val created = "and-${UUID.randomUUID()}"
        store.edit { prefs ->
            val current = prefs[KEY_DEVICE_ID]?.trim().orEmpty()
            if (current.length !in 8..128) {
                prefs[KEY_DEVICE_ID] = created
            }
        }
        return store.data.first()[KEY_DEVICE_ID]?.trim().takeIf { !it.isNullOrBlank() } ?: created
    }

    suspend fun updateOptIn(
        context: Context,
        optInPromo: Boolean? = null,
        optInPersonal: Boolean? = null
    ) {
        context.applicationContext.vlmbNotifDataStore.edit { prefs ->
            if (optInPromo != null) prefs[KEY_OPT_IN_PROMO] = optInPromo
            if (optInPersonal != null) prefs[KEY_OPT_IN_PERSONAL] = optInPersonal
        }
    }

    suspend fun savePushToken(context: Context, token: String?) {
        val clean = token?.trim().orEmpty()
        context.applicationContext.vlmbNotifDataStore.edit { prefs ->
            if (clean.isEmpty()) {
                prefs.remove(KEY_LAST_PUSH_TOKEN)
            } else {
                prefs[KEY_LAST_PUSH_TOKEN] = clean
            }
        }
    }

    suspend fun savePreferredProvinceCode(context: Context, provinceCode: String?) {
        val clean = provinceCode?.trim().orEmpty()
        context.applicationContext.vlmbNotifDataStore.edit { prefs ->
            if (clean.isEmpty()) {
                prefs.remove(KEY_PREFERRED_PROVINCE_CODE)
            } else {
                prefs[KEY_PREFERRED_PROVINCE_CODE] = clean
            }
        }
    }

    suspend fun setPermissionRationaleDismissed(context: Context, dismissed: Boolean) {
        context.applicationContext.vlmbNotifDataStore.edit { prefs ->
            prefs[KEY_RATIONALE_DISMISSED] = dismissed
        }
    }
}
