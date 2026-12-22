/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.plugins.ui.components

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.exteragram.messenger.plugins.PluginsConstants
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.messenger.Utilities
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BackDrawable
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView
import java.io.File

object PluginFileViewer {
    private const val MAX_FILE_SIZE = 512 * 1024
    private const val LINES_PER_BLOCK = 40
    private const val SNIFF_LENGTH = 8192

    @JvmStatic
    fun canOpen(file: File?): Boolean {
        if (file == null || !file.exists() || !file.isFile || file.length() > MAX_FILE_SIZE) {
            return false
        }
        return isText(file)
    }

    private fun isText(file: File): Boolean {
        return try {
            file.inputStream().use { stream ->
                val buffer = ByteArray(SNIFF_LENGTH)
                val read = stream.read(buffer)
                read > 0 && buffer.take(read).none { it == 0.toByte() }
            }
        } catch (t: Throwable) {
            FileLog.e(t)
            false
        }
    }

    @JvmStatic
    fun openExternally(fragment: BaseFragment?, file: File?, fileName: String? = null): Boolean {
        val activity = fragment?.parentActivity ?: return false
        if (file == null || !file.exists() || !file.isFile) {
            return false
        }

        val zip = isZip(file)
        val text = !zip && isText(file)
        var name = fileName?.takeIf { it.isNotBlank() } ?: file.name
        if (!name.contains('.')) {
            name += when {
                zip -> ".zip"
                text -> ".txt"
                else -> ".bin"
            }
        }

        return try {
            AndroidUtilities.openForView(
                file,
                name,
                when {
                    zip -> "application/zip"
                    text -> "text/plain"
                    else -> "application/octet-stream"
                },
                activity,
                fragment.resourceProvider,
                false
            )
        } catch (t: Throwable) {
            FileLog.e(t)
            BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                .show()
            false
        }
    }

    private fun isZip(file: File): Boolean {
        return try {
            file.inputStream().use { stream ->
                val header = ByteArray(4)
                if (stream.read(header) != 4) {
                    return false
                }
                header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                        (header[2] == 0x03.toByte() || header[2] == 0x05.toByte() || header[2] == 0x07.toByte())
            }
        } catch (t: Throwable) {
            FileLog.e(t)
            false
        }
    }

    fun open(fragment: BaseFragment?, file: File?, fileName: String? = null): Boolean {
        val activity = fragment?.parentActivity ?: return false
        if (file == null || !file.exists() || !file.isFile) {
            return false
        }
        if (!canOpen(file)) {
            return openExternally(fragment, file, fileName)
        }

        val progress = AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER, fragment.resourceProvider)
        progress.setCanceledOnTouchOutside(false)
        val cancelled = booleanArrayOf(false)
        progress.setOnCancelListener { cancelled[0] = true }
        progress.showDelayed(150)

        Utilities.globalQueue.postRunnable {
            val blocks = try {
                file.readText(Charsets.UTF_8).lines().chunked(LINES_PER_BLOCK) { it.joinToString("\n") }
            } catch (t: Throwable) {
                FileLog.e(t)
                null
            }

            AndroidUtilities.runOnUIThread {
                try {
                    progress.dismiss()
                } catch (_: Throwable) {
                }
                if (cancelled[0]) {
                    return@runOnUIThread
                }
                if (blocks != null) {
                    fragment.presentFragment(PluginSourceActivity(normalizeFileName(file, fileName), blocks))
                } else {
                    BulletinFactory.of(fragment)
                        .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                        .show()
                }
            }
        }

        return true
    }

    private fun normalizeFileName(file: File, fileName: String?): String {
        val name = fileName?.takeIf { it.isNotBlank() } ?: file.name
        return if (name.contains('.')) name else name + PluginsConstants.PLUGINS_EXT
    }
}

// MurkaGram: exteraGram opens the code in its article viewer, here it is a plain list with the text
private class PluginSourceActivity(
    private val name: String,
    private val blocks: List<String>,
) : BaseFragment() {
    override fun createView(context: Context): View {
        actionBar.setBackButtonDrawable(BackDrawable(false))
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(name)
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) {
                    finishFragment()
                }
            }
        })

        val listView = RecyclerListView(context, resourceProvider)
        listView.layoutManager = LinearLayoutManager(context)
        listView.isVerticalScrollBarEnabled = true
        listView.clipToPadding = false
        listView.setPadding(0, AndroidUtilities.dp(8f), 0, AndroidUtilities.dp(8f) + AndroidUtilities.navigationBarHeight)
        listView.adapter = object : RecyclerListView.SelectionAdapter() {
            override fun getItemCount(): Int = blocks.size

            override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean = false

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val textView = TextView(context).apply {
                    typeface = Typeface.MONOSPACE
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                    setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText))
                    setPadding(AndroidUtilities.dp(12f), 0, AndroidUtilities.dp(12f), 0)
                    setTextIsSelectable(true)
                    layoutParams = RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
                }
                return RecyclerListView.Holder(textView)
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                (holder.itemView as TextView).text = blocks[position]
            }
        }

        return FrameLayout(context).apply {
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite))
            addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        }.also { fragmentView = it }
    }
}
