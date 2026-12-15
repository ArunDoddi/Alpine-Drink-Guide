package com.alpinelodge.drinkguide

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Holds the drink list.
 *
 * The bundled menu (assets/menu.json) is always available, so the guide works with no
 * internet and no setup. When the app is built with the Bar Guide Firebase config, it also
 * listens to the Firestore collection `drinkGuide`: anything an admin adds, edits or
 * removes there shows up on every phone (Firestore keeps an offline copy too).
 *
 * Staff never sign in. Only an admin signs in, with an email/password account that has a
 * document admins/{uid} in the Bar Guide Firebase project; the Firestore rules in
 * firebase/firestore.rules enforce the same thing on the server.
 */
class DrinkStore(context: Context) {
    private val app = context.applicationContext
    private val base: List<Drink> = Drink.parseMenu(app.assets.open("menu.json").bufferedReader().use { it.readText() })
    private var cloud: Map<String, Drink> = emptyMap()
    private var registration: ListenerRegistration? = null

    private val _drinks = MutableStateFlow(mergeMenu(base, cloud))
    val drinks: StateFlow<List<Drink>> = _drinks.asStateFlow()

    private val _admin = MutableStateFlow<String?>(null)
    /** Email of the signed-in admin, or null. */
    val admin: StateFlow<String?> = _admin.asStateFlow()

    private val prefs = app.getSharedPreferences("guide", Context.MODE_PRIVATE)
    private val _spanish = MutableStateFlow(
        prefs.getString("lang", null)?.let { it == "es" } ?: (java.util.Locale.getDefault().language == "es"),
    )
    /** True when the guide is shown in Spanish. Each device remembers its own choice. */
    val spanish: StateFlow<Boolean> = _spanish.asStateFlow()

    fun setSpanish(on: Boolean) {
        _spanish.value = on
        prefs.edit().putString("lang", if (on) "es" else "en").apply()
    }

    private val _syncStatus = MutableStateFlow(SyncStatus.OFFLINE_ONLY)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    /** True when this build contains the Firebase config (app/google-services.json). */
    val cloudEnabled: Boolean = runCatching {
        FirebaseApp.getApps(app).isNotEmpty() || FirebaseApp.initializeApp(app) != null
    }.getOrDefault(false)

    private val db get() = FirebaseFirestore.getInstance()
    private val auth get() = FirebaseAuth.getInstance()

    fun start() {
        if (!cloudEnabled || registration != null) return
        _syncStatus.value = SyncStatus.CONNECTING
        registration = db.collection(COLLECTION).addSnapshotListener { snap, error ->
            if (error != null || snap == null) {
                _syncStatus.value = SyncStatus.ERROR
                return@addSnapshotListener
            }
            cloud = snap.documents.associate { it.id to Drink.fromMap(it.id, it.data.orEmpty()) }
            _drinks.value = mergeMenu(base, cloud)
            _syncStatus.value = if (snap.metadata.isFromCache) SyncStatus.CACHED else SyncStatus.LIVE
        }
        // Admin access is per launch: a session left over from last time is dropped, so a
        // tablet left on the bar never stays in edit mode.
        auth.signOut()
    }

    fun find(id: String): Drink? = _drinks.value.firstOrNull { it.id == id }

    fun isBundled(id: String) = base.any { it.id == id }

    /**
     * Signs in with an admin account. An account is an admin when the Bar Guide project has a
     * document admins/{uid} for it (added by the owner in the Firebase console). Throws with a
     * readable message when refused.
     */
    suspend fun signIn(email: String, password: String) {
        check(cloudEnabled) { "Cloud is not set up in this build." }
        auth.signOut()
        try {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = auth.currentUser?.uid ?: error("Sign-in failed.")
            // The rules let each signed-in user read only their own admins/{uid} document.
            val adminDoc = FirebaseFirestore.getInstance().collection("admins").document(uid).get().await()
            if (!adminDoc.exists() || adminDoc.getBoolean("disabled") == true) error("This account is not an admin.")
            _admin.value = auth.currentUser?.email ?: email.trim()
        } catch (e: Exception) {
            auth.signOut()
            _admin.value = null
            throw IllegalStateException(friendly(e), e)
        }
    }

    fun signOut() {
        if (cloudEnabled) auth.signOut()
        _admin.value = null
    }

    /** Creates or replaces a drink for everyone. */
    suspend fun save(drink: Drink): Drink {
        val saved = if (drink.id.isBlank()) drink.copy(id = "custom-" + UUID.randomUUID().toString().take(8)) else drink
        write(saved.id, saved.toMap())
        return saved
    }

    /** Hides a drink for everyone (bundled drinks are kept as a tombstone so they stay hidden). */
    suspend fun delete(id: String) {
        val d = find(id) ?: return
        write(id, d.copy(deleted = true).toMap())
    }

    private suspend fun write(id: String, fields: Map<String, Any?>) {
        check(_admin.value != null) { "Sign in as admin first." }
        val doc = fields + mapOf("updatedAt" to FieldValue.serverTimestamp(), "updatedBy" to (_admin.value ?: ""))
        try {
            db.collection(COLLECTION).document(id).set(doc, SetOptions.merge()).await()
        } catch (e: Exception) {
            throw IllegalStateException(friendly(e), e)
        }
    }

    private fun friendly(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            e is IllegalStateException && msg.isNotBlank() -> msg
            "PERMISSION_DENIED" in msg || "permission" in msg.lowercase() -> "Not allowed. Check the admin account and the Firestore rules."
            "password" in msg.lowercase() || "credential" in msg.lowercase() || "no user record" in msg.lowercase() ->
                "Email or password is wrong."
            "network" in msg.lowercase() || "UNAVAILABLE" in msg -> "No internet connection. Try again."
            else -> msg.ifBlank { "Something went wrong. Try again." }
        }
    }

    enum class SyncStatus { OFFLINE_ONLY, CONNECTING, CACHED, LIVE, ERROR }

    companion object {
        const val COLLECTION = "drinkGuide"
    }
}
