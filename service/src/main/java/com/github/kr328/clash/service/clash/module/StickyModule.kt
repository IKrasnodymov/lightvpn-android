package com.github.kr328.clash.service.clash.module

import android.app.Service
import android.os.PowerManager
import androidx.core.content.getSystemService
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.service.data.SelectionDao
import com.github.kr328.clash.service.store.ServiceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * LightVPN's sticky primary, as the Mac's guard does it. A LightVPN profile has a selector `VPN` (Auto, then every
 * rung) and a fallback `Auto` over the rungs. mihomo's fallback leaves the first rung on a single failed check, so a
 * primary provider with one flaky entry server would bounce the traffic to another provider and country.
 *
 * Unless the person picked something in `VPN` themselves (a pin), VPN points straight at the first rung. 3 failed
 * checks in a row hand the traffic to Auto (the backups), 3 good ones bring it back. While the screen is off the
 * core is suspended, so nothing is checked then. Profiles without these groups are left alone.
 */
class StickyModule(service: Service) : Module<Unit>(service) {
    private val store = ServiceStore(service)

    override suspend fun run() {
        val power = service.getSystemService<PowerManager>()
        var fails = 0
        var oks = 0
        var started = false

        while (true) {
            delay(if (started) INTERVAL else 3_000)

            if (power?.isInteractive == false) continue

            withContext(Dispatchers.IO) {
                runCatching {
                    val groups = Clash.queryGroupNames(false)
                    if (SELECTOR !in groups || FALLBACK !in groups) return@runCatching

                    val pinned = store.activeProfile?.let { uuid ->
                        SelectionDao().querySelections(uuid).firstOrNull { it.proxy == SELECTOR }?.selected
                    }
                    if (pinned != null && pinned != FALLBACK) return@runCatching

                    val primary = Clash.queryGroup(FALLBACK, ProxySort.Default).proxies.firstOrNull()?.name
                        ?: return@runCatching
                    val now = Clash.queryGroup(SELECTOR, ProxySort.Default).now

                    val ok = Clash.urlTest(primary, CHECK_URL, 5_000) >= 0
                    if (ok) { oks += 1; fails = 0 } else { fails += 1; oks = 0 }

                    if (now == primary && fails >= 3) {
                        if (Clash.patchSelector(SELECTOR, FALLBACK))
                            Log.i("LightVPN: $primary failed 3 checks in a row, traffic to the backups")
                    } else if (now != primary && (oks >= 3 || (!started && ok))) {
                        // At start the first good check is enough: the profile loads with VPN on Auto.
                        if (Clash.patchSelector(SELECTOR, primary))
                            Log.i("LightVPN: traffic on $primary")
                    }
                    started = true
                }.onFailure { Log.w("LightVPN sticky primary: ${it.message}") }
            }
        }
    }

    companion object {
        const val SELECTOR = "VPN"
        const val FALLBACK = "Auto"
        const val CHECK_URL = "https://www.gstatic.com/generate_204"
        const val INTERVAL = 15_000L
    }
}
