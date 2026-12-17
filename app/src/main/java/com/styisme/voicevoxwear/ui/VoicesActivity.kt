package com.styisme.voicevoxwear.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.styisme.voicevoxwear.R
import com.styisme.voicevoxwear.engine.Engine
import com.styisme.voicevoxwear.net.VoicebankRepo
import org.uikit.UikitFullConfirmActivity
import org.uikit.UikitListItem
import org.uikit.UikitProgressBar
import org.uikit.UikitUi
import org.uikit.WearHardwareUtils
import java.io.File

/**
 * 音源页：上面是已装的，下面是能联网下回来的。
 *
 * 俊达萌之外的角色（四国めたん、春日部つむぎ、雨晴はう 除外的那批）全在
 * voicevox_vvm 的 release 里，一个个 60MB 上下，手表上只按需下。
 * 下载完直接热装载进正在跑的合成器，不用重启应用。
 */
class VoicesActivity : BaseActivity() {

    private companion object {
        const val REQ_DELETE = 21
        const val REQ_IMPORT = 22
    }

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var column: LinearLayout
    private lateinit var statusView: TextView
    private lateinit var progressView: UikitProgressBar

    private var remote: List<VoicebankRepo.Asset> = emptyList()
    private var pendingDelete: File? = null
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(14))
        }
        scroll.addView(column)
        setContentView(scroll)
        UikitUi.applyRoundPadding(this, column)
        WearHardwareUtils.bindRotaryEncoder(scroll)

        statusView = TextView(this).apply {
            textSize = 11f
            setTextColor(0xFF9AA79A.toInt())
            setPadding(dp(6), 0, dp(6), dp(4))
            visibility = View.GONE
        }
        progressView = UikitProgressBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6))
            visibility = View.GONE
        }

        build()
        loadRemote()
    }

    // ------------------------------------------------------------------

    private fun build() {
        column.removeAllViews()
        column.addView(statusView)
        column.addView(progressView)

        val models = Engine.modelsDir()?.listFiles { f -> f.extension.equals("vvm", true) }
            ?.sortedBy { it.name }
            .orEmpty()

        addSection(getString(R.string.installed_count, models.size))
        models.forEach { file ->
            val builtin = file.name in Engine.builtinModelNames()
            val characters = charactersOf(file)
            val row = UikitListItem(
                this,
                characters.ifEmpty { file.name },
                "%s · %s".format(sizeText(file), if (builtin) getString(R.string.builtin) else getString(R.string.installed)),
            )
            if (builtin) {
                row.setOnClickListener { toast(getString(R.string.builtin_locked)) }
            } else {
                row.setArrow()
                row.setOnClickListener {
                    pendingDelete = file
                    UikitFullConfirmActivity.show(
                        this,
                        getString(R.string.delete),
                        getString(R.string.delete_confirm, characters.ifEmpty { file.name }),
                        REQ_DELETE,
                    )
                }
            }
            column.addView(row)
        }

        // 本地 .vvm：从「文件」里挑一个拷进音源目录，路径不通网也能加角色
        val importRow = UikitListItem(this, getString(R.string.import_vvm), ".vvm")
        importRow.setArrow()
        importRow.setOnClickListener { pickVvm() }
        column.addView(importRow)

        addSection(getString(R.string.downloadable, VoicebankRepo.VVM_VERSION))
        if (remote.isEmpty()) {
            column.addView(hint(getString(R.string.loading_list)))
            return
        }
        val installedNames = models.map { it.name }.toSet()
        val pending = remote.filter { it.name !in installedNames }
        if (pending.isEmpty()) {
            column.addView(hint(getString(R.string.all_installed)))
            return
        }
        pending.forEach { asset ->
            val row = UikitListItem(this, getString(R.string.voice_pack, asset.name.removeSuffix(".vvm")), asset.sizeText)
            row.setArrow()
            row.setOnClickListener { startDownload(asset) }
            column.addView(row)
        }
    }

    private fun loadRemote() {
        Thread {
            val result = runCatching { VoicebankRepo.list() }
            ui.post {
                result.onSuccess {
                    remote = it
                    build()
                }.onFailure {
                    column.addView(hint(getString(R.string.read_failed, it.message)))
                }
                if (remote.isNotEmpty()) build()
            }
        }.start()
    }

    private fun startDownload(asset: VoicebankRepo.Asset) {
        if (busy) return
        val dir = Engine.modelsDir() ?: run {
            toast(getString(R.string.engine_dir_missing))
            return
        }
        busy = true
        statusView.visibility = View.VISIBLE
        progressView.visibility = View.VISIBLE
        statusView.text = getString(R.string.downloading, asset.name)

        Thread {
            val dest = File(dir, asset.name)
            val result = runCatching {
                VoicebankRepo.download(asset, dest) { percent ->
                    ui.post {
                        progressView.setProgress(percent / 100f)
                        statusView.text = getString(R.string.downloading_percent, asset.name, percent)
                    }
                }
                ui.post { statusView.text = getString(R.string.loading_model, asset.name) }
                Engine.loadModel(dest)
            }
            ui.post {
                busy = false
                progressView.visibility = View.GONE
                statusView.visibility = View.GONE
                result.onSuccess { loaded ->
                    if (!loaded) toast(getString(R.string.model_load_failed))
                    if (!loaded) dest.delete()
                }.onFailure {
                    toast(getString(R.string.download_failed, it.message))
                    dest.delete()
                }
                build()
            }
        }.start()
    }

    private fun pickVvm() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        val ok = runCatching { startActivityForResult(intent, REQ_IMPORT) }.isSuccess
        if (!ok) toast(getString(R.string.read_failed, ""))
    }

    private fun importVvm(uri: android.net.Uri) {
        val dir = Engine.modelsDir() ?: run {
            toast(getString(R.string.engine_dir_missing))
            return
        }
        if (busy) return
        busy = true
        statusView.visibility = View.VISIBLE
        statusView.text = getString(R.string.loading_model, "")
        Thread {
            val result = runCatching {
                val name = queryName(uri)?.takeIf { it.endsWith(".vvm", true) }
                    ?: "imported-${System.currentTimeMillis()}.vvm"
                val dest = File(dir, name)
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
                } ?: error("打不开文件")
                var loaded = Engine.loadModel(dest)
                if (!loaded) {
                    // 有些机型拿到的流是加密目录里的，重拷一次再试
                    loaded = Engine.loadModel(dest)
                }
                if (!loaded) dest.delete()
                loaded
            }
            ui.post {
                busy = false
                statusView.visibility = View.GONE
                result.onSuccess { loaded ->
                    if (loaded) toast(getString(R.string.import_done))
                    else toast(getString(R.string.import_failed, "cannot load"))
                }.onFailure { toast(getString(R.string.import_failed, it.message.orEmpty())) }
                build()
            }
        }.start()
    }

    private fun queryName(uri: android.net.Uri): String? = runCatching {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_IMPORT && resultCode == RESULT_OK && data?.data != null) {
            importVvm(data.data!!)
            return
        }
        if (requestCode == REQ_DELETE && resultCode == RESULT_OK) {
            pendingDelete?.let { file ->
                Thread {
                    Engine.removeModel(file)
                    ui.post {
                        toast(getString(R.string.deleted))
                        build()
                    }
                }.start()
            }
            pendingDelete = null
        }
    }

    // ------------------------------------------------------------------

    /** 读一个 .vvm 里有哪些角色（只解析文件头，不装载）。 */
    private fun charactersOf(file: File): String = runCatching {
        jp.hiroshiba.voicevoxcore.blocking.VoiceModelFile(file.absolutePath).use { model ->
            model.metas.joinToString(" / ") { it.name }
        }
    }.getOrDefault("")

    private fun sizeText(file: File): String = "%.1f MB".format(file.length() / 1024.0 / 1024.0)

    private fun addSection(title: String) {
        column.addView(
            TextView(this).apply {
                text = title
                textSize = 11f
                setTextColor(0xFF9AA79A.toInt())
                setPadding(dp(6), dp(12), dp(6), dp(4))
            },
        )
    }

    private fun hint(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(0xFF7C8A7C.toInt())
        setPadding(dp(8), dp(6), dp(8), dp(6))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
