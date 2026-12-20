package com.github.kr328.clash

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.common.util.ticker
import com.github.kr328.clash.design.MainDesign
import com.github.kr328.clash.design.ui.ToastDuration
import com.github.kr328.clash.service.model.AccessControlMode
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.sendOverrideChanged
import kotlinx.coroutines.launch
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.stopClashService
import com.github.kr328.clash.util.withClash
import com.github.kr328.clash.util.withProfile
import com.github.kr328.clash.core.bridge.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import com.github.kr328.clash.design.R as DesignR

class MainActivity : BaseActivity<MainDesign>() {
    override suspend fun main() {
        val design = MainDesign(this)

        setContentDesign(design)

        design.fetch()
        checkRelease(false)

        val ticker = ticker(TimeUnit.SECONDS.toMillis(1))

        while (isActive) {
            select<Unit> {
                events.onReceive {
                    when (it) {
                        Event.ActivityStart,
                        Event.ServiceRecreated,
                        Event.ClashStop, Event.ClashStart,
                        Event.ProfileLoaded, Event.ProfileChanged -> design.fetch()
                        else -> Unit
                    }
                }
                design.requests.onReceive {
                    when (it) {
                        MainDesign.Request.ToggleStatus -> {
                            if (clashRunning)
                                stopClashService()
                            else
                                design.startClash()
                        }
                        MainDesign.Request.Protection -> {
                            val settings = Intent("android.settings.VPN_SETTINGS")
                            startActivity(if (settings.resolveActivity(packageManager) != null) settings else Intent(android.provider.Settings.ACTION_SETTINGS))
                        }
                        MainDesign.Request.OpenSites -> editSites(design)
                        MainDesign.Request.Update -> checkRelease(true)
                        MainDesign.Request.OpenProxy ->
                            startActivity(ProxyActivity::class.intent)
                        MainDesign.Request.OpenProfiles ->
                            startActivity(ProfilesActivity::class.intent)
                        MainDesign.Request.RussianRouting -> {
                            val store = ServiceStore(this@MainActivity)
                            val mode = withContext(Dispatchers.IO) { store.russianRouting }
                            design.chooseRussianRouting(mode) { selected ->
                                launch {
                                    withContext(Dispatchers.IO) { store.russianRouting = selected }
                                    design.setRussianRouting(selected)
                                    sendOverrideChanged()
                                }
                            }
                        }
                        MainDesign.Request.OpenBypassApps -> {
                            val mode = withContext(Dispatchers.IO) { ServiceStore(this@MainActivity).accessControlMode }
                            if (mode == AccessControlMode.DenySelected) {
                                startActivity(AccessControlActivity::class.intent)
                            } else {
                                androidx.appcompat.app.AlertDialog.Builder(this@MainActivity)
                                    .setTitle(DesignR.string.bypass_apps)
                                    .setMessage(DesignR.string.bypass_change_mode)
                                    .setNegativeButton(android.R.string.cancel, null)
                                    .setPositiveButton(android.R.string.ok) { _, _ ->
                                        launch {
                                            withContext(Dispatchers.IO) {
                                                val store = ServiceStore(this@MainActivity)
                                                store.accessControlMode = AccessControlMode.DenySelected
                                            }
                                            startActivity(AccessControlActivity::class.intent.putExtra("modeChanged", true))
                                        }
                                    }.show()
                            }
                        }
                        MainDesign.Request.OpenProviders ->
                            startActivity(ProvidersActivity::class.intent)
                        MainDesign.Request.OpenLogs -> {
                            if (LogcatService.running) {
                                startActivity(LogcatActivity::class.intent)
                            } else {
                                startActivity(LogsActivity::class.intent)
                            }
                        }
                        MainDesign.Request.OpenSettings ->
                            startActivity(SettingsActivity::class.intent)
                        MainDesign.Request.OpenHelp ->
                            startActivity(HelpActivity::class.intent)
                        MainDesign.Request.OpenAbout ->
                            design.showAbout(queryAppVersionName())
                    }
                }
                if (clashRunning) {
                    ticker.onReceive {
                        design.fetchTraffic()
                        if (android.os.SystemClock.elapsedRealtime() - lastRefresh >= 15000) design.refreshDetails()
                    }
                }
            }
        }
    }

    private suspend fun MainDesign.fetch() {
        setClashRunning(clashRunning)

        val state = withClash {
            queryTunnelState()
        }
        val providers = withClash {
            queryProviders()
        }

        setMode(state.mode)
        refreshDetails()
        setHasProviders(providers.isNotEmpty())

        val bypass = withContext(Dispatchers.IO) {
            val store = ServiceStore(this@MainActivity)
            if (store.accessControlMode == AccessControlMode.DenySelected) store.accessControlPackages.size else -1
        }
        setBypassApps(bypass)
        setRussianRouting(withContext(Dispatchers.IO) { ServiceStore(this@MainActivity).russianRouting })

        withProfile {
            setProfileName(queryActive()?.name)
        }
    }

    private var lastRefresh = 0L
    private suspend fun MainDesign.refreshDetails() {
        lastRefresh = android.os.SystemClock.elapsedRealtime()
        val store = ServiceStore(this@MainActivity)
        val node = if (!clashRunning) "" else runCatching {
            withClash {
                val groups = queryProxyGroupNames(false)
                var current = "VPN"
                var ms = 0
                val seen = mutableSetOf<String>()
                while (current in groups && seen.add(current)) {
                    val group = queryProxyGroup(current, com.github.kr328.clash.core.model.ProxySort.Default)
                    current = group.now
                    ms = group.proxies.firstOrNull { it.name == current }?.delay ?: 0
                }
                current + if (ms in 1..65534) " · $ms ms" else ""
            }
        }.getOrDefault("")
        val info = withContext(Dispatchers.IO) {
            store.siteRules.lines().count { it.isNotBlank() } to if (clashRunning) store.lockdown else -1
        }
        details(node, info.first, info.second)
    }

    private suspend fun editSites(screen: MainDesign) {
        val store = ServiceStore(this)
        val field = android.widget.EditText(this).apply {
            minLines = 4
            maxLines = 8
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        field.setText(withContext(Dispatchers.IO) { store.siteRules })
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(DesignR.string.site_title).setMessage(DesignR.string.site_help)
            .setView(field).setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok, null).show()
        dialog.getButton(-1).setOnClickListener {
            val rules = linkedSetOf<String>()
            for (line in field.text.lines().map { it.trim() }.filter { it.isNotEmpty() }) {
                val prefix = when {
                    line.startsWith("vpn:") -> "vpn:"
                    line.startsWith("*.") -> "*."
                    else -> ""
                }
                val host = runCatching {
                    val value = line.removePrefix(prefix)
                    val url = java.net.URL(if ("://" in value) value else "https://$value")
                    require(url.protocol in listOf("https", "http") && url.userInfo == null)
                    java.net.IDN.toASCII(url.host, java.net.IDN.USE_STD3_ASCII_RULES).lowercase()
                }.getOrNull()
                if (host == null || !host.contains('.') || host.length > 253 || host.endsWith('.') || host.substringAfterLast('.').none { it.isLetter() }) {
                    field.error = getString(DesignR.string.bad_domain)
                    return@setOnClickListener
                }
                rules.add(prefix + host)
            }
            val forced = rules.filter { it.startsWith("vpn:") }.map { it.removePrefix("vpn:") }.toSet()
            for (rule in rules.filterNot { it.startsWith("vpn:") }) {
                val name = rule.removePrefix("*.")
                if (forced.any { name == it || name.endsWith(".$it") }) {
                    field.error = getString(DesignR.string.site_conflict, name)
                    return@setOnClickListener
                }
            }
            launch {
                withContext(Dispatchers.IO) { store.siteRules = rules.joinToString("\n") }
                sendOverrideChanged()
                screen.refreshDetails()
            }
            dialog.dismiss()
        }
    }

    private fun checkRelease(manual: Boolean) {
        val prefs = getSharedPreferences("updates", MODE_PRIVATE)
        if (!manual && System.currentTimeMillis() - prefs.getLong("checked", 0) < 86400000L) return
        launch {
            val tag = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = java.net.URL("https://api.github.com/repos/IKrasnodymov/lightvpn-android/releases/latest").openConnection()
                    conn.connectTimeout = 6000
                    conn.readTimeout = 6000
                    conn.setRequestProperty("User-Agent", "LightVPN-Android")
                    val json = conn.getInputStream().bufferedReader().use { it.readText() }
                    org.json.JSONObject(json).getString("tag_name").removePrefix("v")
                }.getOrNull()
            }
            if (tag != null) prefs.edit().putLong("checked", System.currentTimeMillis()).apply()
            val parts = tag?.split('.')?.mapNotNull { it.toIntOrNull() }.orEmpty()
            val newer = parts.size == 3 && parts[0]*100000+parts[1]*1000+parts[2] > packageManager.getPackageInfo(packageName,0).versionCode
            if (manual || newer) {
                val msg = when {
                    tag == null -> getString(DesignR.string.update_failed)
                    newer -> getString(DesignR.string.new_release, tag)
                    else -> getString(DesignR.string.up_to_date)
                }
                androidx.appcompat.app.AlertDialog.Builder(this@MainActivity).setMessage(msg)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton("GitHub") { _, _ ->
                        val link = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/IKrasnodymov/lightvpn-android/releases/latest"))
                        if (link.resolveActivity(packageManager) != null) startActivity(link)
                    }.show()
            }
        }
    }

    private suspend fun MainDesign.fetchTraffic() {
        withClash {
            setForwarded(queryTrafficTotal())
        }
    }

    private suspend fun MainDesign.startClash() {
        val active = withProfile { queryActive() }

        if (active == null || !active.imported) {
            showToast(DesignR.string.no_profile_selected, ToastDuration.Long) {
                setAction(DesignR.string.profiles) {
                    startActivity(ProfilesActivity::class.intent)
                }
            }

            return
        }

        val vpnRequest = startClashService()

        try {
            if (vpnRequest != null) {
                val result = startActivityForResult(
                    ActivityResultContracts.StartActivityForResult(),
                    vpnRequest
                )

                if (result.resultCode == RESULT_OK)
                    startClashService()
            }
        } catch (e: Exception) {
            design?.showToast(DesignR.string.unable_to_start_vpn, ToastDuration.Long)
        }
    }

    private suspend fun queryAppVersionName(): String {
        return withContext(Dispatchers.IO) {
            packageManager.getPackageInfo(packageName, 0).versionName + "\n" + Bridge.nativeCoreVersion().replace("_", "-")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val requestPermissionLauncher =
                registerForActivityResult(RequestPermission()
                ) { isGranted: Boolean ->
                }
            if (ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        setupShortcuts()
    }

    private fun setupShortcuts() {
        // Skip dynamic shortcut setup when the app icon is hidden.
        if (uiStore.hideAppIcon) return

        val flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
            Intent.FLAG_ACTIVITY_NO_ANIMATION

        val toggle = ShortcutInfoCompat.Builder(this, "toggle_clash")
            .setShortLabel(getString(DesignR.string.shortcut_toggle_short))
            .setLongLabel(getString(DesignR.string.shortcut_toggle_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_toggle_all))
            .setIntent(
                Intent(Intents.ACTION_TOGGLE_CLASH)
                    .setClassName(this, ExternalControlActivity::class.java.name)
                    .addFlags(flags)
            )
            .setRank(0)
            .build()

        val start = ShortcutInfoCompat.Builder(this, "start_clash")
            .setShortLabel(getString(DesignR.string.shortcut_start_short))
            .setLongLabel(getString(DesignR.string.shortcut_start_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_toggle_on))
            .setIntent(
                Intent(Intents.ACTION_START_CLASH)
                    .setClassName(this, ExternalControlActivity::class.java.name)
                    .addFlags(flags)
            )
            .setRank(1)
            .build()

        val stop = ShortcutInfoCompat.Builder(this, "stop_clash")
            .setShortLabel(getString(DesignR.string.shortcut_stop_short))
            .setLongLabel(getString(DesignR.string.shortcut_stop_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_toggle_off))
            .setIntent(
                Intent(Intents.ACTION_STOP_CLASH)
                    .setClassName(this, ExternalControlActivity::class.java.name)
                    .addFlags(flags)
            )
            .setRank(2)
            .build()

        ShortcutManagerCompat.setDynamicShortcuts(this, listOf(toggle, start, stop))
    }
}
