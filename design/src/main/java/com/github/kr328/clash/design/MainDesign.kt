package com.github.kr328.clash.design

import android.content.Context
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.github.kr328.clash.core.model.TunnelState
import com.github.kr328.clash.core.util.trafficTotal
import com.github.kr328.clash.design.databinding.DesignAboutBinding
import com.github.kr328.clash.design.databinding.DesignMainBinding
import com.github.kr328.clash.design.util.layoutInflater
import com.github.kr328.clash.design.util.resolveThemedColor
import com.github.kr328.clash.design.util.root
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainDesign(context: Context) : Design<MainDesign.Request>(context) {
    enum class Request {
        ToggleStatus,
        OpenProxy,
        OpenProfiles,
        OpenBypassApps, OpenSites, Protection, Update,
        RussianRouting,
        OpenProviders,
        OpenLogs,
        OpenSettings,
        OpenHelp,
        OpenAbout,
    }

    private val binding = DesignMainBinding
        .inflate(context.layoutInflater, context.root, false)

    override val root: View
        get() = binding.root

    suspend fun setProfileName(name: String?) {
        withContext(Dispatchers.Main) {
            binding.profileName = name
        }
    }

    suspend fun setClashRunning(running: Boolean) {
        withContext(Dispatchers.Main) {
            binding.clashRunning = running
        }
    }

    suspend fun setForwarded(value: Long) {
        withContext(Dispatchers.Main) {
            binding.forwarded = value.trafficTotal()
        }
    }

    fun details(node: String, sites: Int, lockdown: Int) {
        binding.server = node
        binding.sites = context.getString(R.string.site_count, sites)
        binding.protection = context.getString(when (lockdown) {
            1 -> R.string.lock_on
            0 -> R.string.lock_off
            else -> R.string.lock_unknown
        })
    }

    suspend fun setMode(mode: TunnelState.Mode) {
        withContext(Dispatchers.Main) {
            binding.mode = when (mode) {
                TunnelState.Mode.Direct -> context.getString(R.string.direct_mode)
                TunnelState.Mode.Global -> context.getString(R.string.global_mode)
                TunnelState.Mode.Rule -> context.getString(R.string.rule_mode)
                else -> context.getString(R.string.rule_mode)
            }
        }
    }

    private val routingLabels get() = context.resources.getStringArray(R.array.ru_routing_choices)

    fun setRussianRouting(mode: Int) {
        binding.russianRouting = routingLabels[mode]
    }

    fun chooseRussianRouting(mode: Int, onChoice: (Int) -> Unit) {
        AlertDialog.Builder(context)
            .setTitle(R.string.ru_routing_title)
            .setSingleChoiceItems(routingLabels, mode) { dialog, selected ->
                dialog.dismiss()
                if (selected != mode) onChoice(selected)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    suspend fun setBypassApps(count: Int) {
        withContext(Dispatchers.Main) {
            binding.bypassApps = if (count < 0) context.getString(R.string.bypass_inactive) else if (count == 0) context.getString(R.string.bypass_apps_none)
            else context.resources.getQuantityString(R.plurals.format_bypass_apps, count, count)
        }
    }

    suspend fun setHasProviders(has: Boolean) {
        withContext(Dispatchers.Main) {
            binding.hasProviders = has
        }
    }

    suspend fun showAbout(versionName: String) {
        withContext(Dispatchers.Main) {
            val binding = DesignAboutBinding.inflate(context.layoutInflater).apply {
                this.versionName = versionName
            }

            AlertDialog.Builder(context)
                .setView(binding.root)
                .show()
        }
    }

    init {
        binding.self = this

        binding.colorClashStarted = context.resolveThemedColor(com.google.android.material.R.attr.colorPrimary)
        binding.colorClashStopped = context.resolveThemedColor(R.attr.colorClashStopped)
    }

    fun request(request: Request) {
        requests.trySend(request)
    }
}