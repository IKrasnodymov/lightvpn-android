package com.github.kr328.clash.service.store

import android.content.Context
import com.github.kr328.clash.common.store.Store
import com.github.kr328.clash.common.store.asStoreProvider
import com.github.kr328.clash.service.PreferenceProvider
import com.github.kr328.clash.service.model.AccessControlMode
import java.util.*

class ServiceStore(context: Context) {
    private val store = Store(
        PreferenceProvider
            .createSharedPreferencesFromContext(context)
            .asStoreProvider()
    )

    var activeProfile: UUID? by store.typedString(
        key = "active_profile",
        from = { if (it.isBlank()) null else UUID.fromString(it) },
        to = { it?.toString() ?: "" }
    )

    // 0 follows the Mac profile, 1 routes Russian sites directly, 2 uses the VPN.
    var siteRules by store.string("site_rules", "")
    var lockdown by store.int("lockdown", -1)
    var russianRouting by store.int("lightvpn_ru_routing", 0)

    var bypassPrivateNetwork: Boolean by store.boolean(
        key = "bypass_private_network",
        defaultValue = true
    )

    var accessControlMode: AccessControlMode by store.enum(
        key = "access_control_mode",
        defaultValue = AccessControlMode.DenySelected,
        values = AccessControlMode.values()
    )

    // Preserve the legacy list under the mode that owned it on upgrade.
    private var originalMode by store.string("legacy_packages_mode", "")
    init {
        if (originalMode.isEmpty()) originalMode = if (accessControlMode == AccessControlMode.AcceptSelected) AccessControlMode.AcceptSelected.name else AccessControlMode.DenySelected.name
    }
    private var otherPackages by store.stringSet("alternate_packages", emptySet())
    var accessControlPackages: Set<String>
        get() = if (accessControlMode.name == originalMode) legacyPackages else otherPackages
        set(value) {
            if (accessControlMode.name == originalMode) legacyPackages = value else otherPackages = value
        }

    private var legacyPackages by store.stringSet(
        key = "access_control_packages",
        defaultValue = emptySet()
    )

    var dnsHijacking by store.boolean(
        key = "dns_hijacking",
        defaultValue = true
    )

    var systemProxy by store.boolean(
        key = "system_proxy",
        defaultValue = true
    )

    var allowBypass by store.boolean(
        key = "allow_bypass",
        defaultValue = true
    )

    var allowIpv6 by store.boolean(
        key = "allow_ipv6",
        defaultValue = false
    )

    var tunStackMode by store.string(
        key = "tun_stack_mode",
        defaultValue = "mips"
    )

    var dynamicNotification by store.boolean(
        key = "dynamic_notification",
        defaultValue = true
    )
}