// Copyright 2021, Qualcomm Innovation Center, Inc.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.runtime_broker.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.pm.PackageInfoCompat
import androidx.preference.PreferenceManager
import java.util.Base64
import javax.inject.Inject
import org.khronos.openxr.broker_lib.OpenXRLoaderUtils
import org.khronos.openxr.runtime_broker.utils.RuntimeData

class RuntimeRepositoryImpl @Inject constructor(private val context: Context) : RuntimeRepository {
    override fun getInstalledRuntimes(): List<RuntimeInformation> {
        val runtimes = OpenXRLoaderUtils.findOpenXRRuntimes(context)
        return if (!runtimes.isNullOrEmpty()) {
            val runtimeInfoList = mutableListOf<RuntimeInformation>()
            for (runtime in runtimes) {
                runtimeInfoList.add(runtime.toRuntimeInformation(context))
            }

            // Sorted by version then last update time
            runtimeInfoList.sortWith(
                compareByDescending<RuntimeInformation> { it.majorVersion }
                    .thenByDescending { it.lastUpdateTime }
            )
            runtimeInfoList
        } else listOf()
    }

    private fun RuntimeData.toRuntimeInformation(context: Context): RuntimeInformation {
        val applicationName =
            context.packageManager.getApplicationInfo(packageName, 0).let { info ->
                context.packageManager.getApplicationLabel(info)
            }
        val icon = context.packageManager.getApplicationIcon(packageName)
        val packageInfo = context.packageManager.getPackageInfo(packageName, 0)
        return RuntimeInformation(
            applicationName as String,
            packageName,
            icon,
            majorVersion,
            packageInfo.firstInstallTime,
            packageInfo.lastUpdateTime,
            isSelected(packageName)
        )
    }

    override fun isSelected(packageName: String): Boolean {
        if (getPreference(context).getString(PREFERENCE_KEY_SELECTED, "") != packageName) {
            return false
        }
        // package name matches, now check signature
        val selectedSignatures =
            getPreference(context)
                .getStringSet(PREFERENCE_KEY_SELECTED_SIGS, setOf())!!
                .associate { sigString ->
                    Base64.getDecoder().decode(sigString) to 0 /* CERT_INPUT_RAW_X509 */
                }
        if (selectedSignatures.isEmpty()) {
            return false
        }

        return PackageInfoCompat.hasSignatures(
            context.packageManager,
            packageName,
            selectedSignatures,
            false
        )
    }

    override fun getSelectedRuntime(): String {
        return getPreference(context).getString(PREFERENCE_KEY_SELECTED, "")!!
    }

    override fun updateRuntimeSelection(packageName: String, selected: Boolean) {
        val editor = getPreference(context).edit()
        if (selected) {
            val signatures =
                PackageInfoCompat.getSignatures(context.packageManager, packageName)
                    .map { sig -> Base64.getEncoder().encode(sig.toByteArray()).toString() }
                    .toSet()
            editor.putString(PREFERENCE_KEY_SELECTED, packageName)
            editor.putStringSet(PREFERENCE_KEY_SELECTED_SIGS, signatures)
        } else {
            editor.remove(PREFERENCE_KEY_SELECTED)
            editor.remove(PREFERENCE_KEY_SELECTED_SIGS)
        }
        editor.apply()
    }

    private fun getPreference(context: Context): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(context)
    }

    companion object {
        private const val PREFERENCE_KEY_SELECTED = "selected_runtime"
        private const val PREFERENCE_KEY_SELECTED_SIGS = "selected_runtime_signatures"
    }
}
