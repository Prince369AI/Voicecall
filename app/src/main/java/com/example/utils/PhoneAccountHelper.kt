package com.example.utils

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.util.Log

class PhoneAccountHelper(private val context: Context) {
    companion object {
        private const val TAG = "PhoneAccountHelper"
    }

    private val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager

    data class SimInfo(
        val handle: PhoneAccountHandle,
        val label: String,
        val id: String
    )

    fun getAvailableSims(): List<SimInfo> {
        val sims = mutableListOf<SimInfo>()
        try {
            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_PHONE_STATE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                val accounts = telecomManager.callCapablePhoneAccounts
                for (handle in accounts) {
                    // Filter out any custom SIP/VOIP accounts, strictly use actual Carrier SIMs
                    val account = telecomManager.getPhoneAccount(handle)
                    if (account != null && account.hasCapabilities(android.telecom.PhoneAccount.CAPABILITY_SIM_SUBSCRIPTION)) {
                        val label = account.label?.toString() ?: account.shortDescription?.toString() ?: "SIM (${sims.size + 1})"
                        sims.add(SimInfo(handle, label, handle.id))
                    }
                }
            } else {
                Log.w(TAG, "Missing READ_PHONE_STATE permission to query SIMs")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting SIM accounts", e)
        }
        return sims
    }

    fun isDefaultDialer(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            } else {
                val defaultDialer = telecomManager.defaultDialerPackage
                defaultDialer == context.packageName
            }
        } catch (e: Exception) {
            false
        }
    }

    fun promptToSetDefaultDialerIntent(): Intent? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                if (!roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                } else null
            } else {
                val defaultDialer = telecomManager.defaultDialerPackage
                if (defaultDialer != context.packageName) {
                    Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                        putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
                    }
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }
}
