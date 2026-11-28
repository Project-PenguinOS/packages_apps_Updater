/*
 * SPDX-FileCopyrightText: The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.penguinos.updater.misc

import android.content.Context
import androidx.preference.PreferenceManager

/** Incremental packages update_engine refused; the full package is offered instead. */
object IncrementalBlocklist {

    @JvmStatic
    fun get(context: Context): Set<String> =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getStringSet(Constants.PREF_BLOCKED_INCREMENTAL_IDS, null)
            ?.toSet()
            .orEmpty()

    @JvmStatic
    fun add(context: Context, downloadId: String) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit()
            .putStringSet(Constants.PREF_BLOCKED_INCREMENTAL_IDS, get(context) + downloadId)
            .apply()
    }
}
