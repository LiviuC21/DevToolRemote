package com.devtool.remote

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import com.devtool.remote.data.ComputerRepository
import com.devtool.remote.databinding.ActivityMainBinding
import com.devtool.remote.model.Computer
import com.devtool.remote.model.LogsResponse
import com.devtool.remote.model.ServerStatus
import com.devtool.remote.network.ApiClient
import com.devtool.remote.utils.VibrationHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Telecomandă Android pentru AutoDev de pe laptop, prin Tailscale.
 * Serverul (remote_api.py, port 8765) trebuie pornit manual din AutoDev,
 * cu bifa „API :8765". Telefonul nu alege proiectul — comenzile merg
 * spre proiectul selectat pe laptop.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var computerRepository: ComputerRepository
    private lateinit var vibrationHelper: VibrationHelper

    private val apiClient = ApiClient()
    private val handler = Handler(Looper.getMainLooper())

    private var activeComputer: Computer? = null

    /** Id-uri de meniu generate la popularea drawer-ului → computerul corespunzător. */
    private val menuComputers = mutableMapOf<Int, Computer>()

    private val pollingRunnable = object : Runnable {
        override fun run() {
            refreshFromServer()
            handler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        computerRepository = ComputerRepository(this)
        vibrationHelper = VibrationHelper(this)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setHomeAsUpIndicator(R.drawable.ic_menu)
        supportActionBar?.title = "DevTool Remote"

        binding.refreshButton.setOnClickListener { refreshFromServer() }
        binding.stopButton.setOnClickListener { sendStop() }
        binding.resumeButton.setOnClickListener { sendResume() }
        binding.sendFeedbackButton.setOnClickListener { sendFeedback() }
        binding.resumeButton.isEnabled = false

        populateDrawerMenu()
        restoreActiveComputer()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(pollingRunnable)
        handler.post(pollingRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(pollingRunnable)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                binding.drawerLayout.openDrawer(GravityCompat.START)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // ------------------------------------------------------------------ #
    // Drawer: lista de PC-uri                                             #
    // ------------------------------------------------------------------ #

    private fun populateDrawerMenu() {
        val menu = binding.navView.menu
        menu.clear()
        menuComputers.clear()
        menu.add(Menu.NONE, R.id.nav_add_computer, Menu.NONE, "+ Add Computer")

        val computers = computerRepository.getComputers()
        computers.forEachIndexed { index, computer ->
            val itemId = MENU_ID_BASE + index
            menuComputers[itemId] = computer
            menu.add(Menu.NONE, itemId, Menu.NONE, computer.name)
        }

        binding.navView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_add_computer -> {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    showAddPcDialog()
                    true
                }
                else -> {
                    val selected = menuComputers[item.itemId]
                    if (selected != null) {
                        setActiveComputer(selected)
                    }
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
            }
        }
    }

    private fun showAddPcDialog() {
        val customView = layoutInflater.inflate(R.layout.dialog_add_edit_pc, null)
        MaterialAlertDialogBuilder(this)
            .setTitle("Adaugă PC")
            .setView(customView)
            .setPositiveButton("Salvează") { _, _ ->
                val name = customView.findViewById<EditText>(R.id.pc_name)?.text?.toString()?.trim().orEmpty()
                val ip = customView.findViewById<EditText>(R.id.tailscale_ip)?.text?.toString()?.trim().orEmpty()
                val port = customView.findViewById<EditText>(R.id.port)?.text?.toString()?.trim()?.toIntOrNull() ?: 8765
                if (name.isEmpty() || ip.isEmpty()) {
                    toast("Completează numele și IP-ul Tailscale.")
                    return@setPositiveButton
                }
                val computer = Computer(name = name, ip = ip, port = port)
                computerRepository.saveComputer(computer)
                populateDrawerMenu()
                setActiveComputer(computer)
            }
            .setNegativeButton("Anulează") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun restoreActiveComputer() {
        val savedId = computerRepository.getActiveComputerId()
        val computers = computerRepository.getComputers()
        val restored = computers.firstOrNull { it.id == savedId } ?: computers.firstOrNull()
        if (restored != null) {
            setActiveComputer(restored)
        } else {
            showNoComputer()
        }
    }

    private fun setActiveComputer(computer: Computer) {
        activeComputer = computer
        computerRepository.setActiveComputerId(computer.id)
        binding.statusIndicator.text = "PC activ: ${computer.name}"
        binding.statusIndicator.setTextColor(color(R.color.text_secondary))
        binding.projectDetailsTextView.text = "Se încarcă starea de la ${computer.ip}:${computer.port}…"
        binding.progressBar.progress = 0
        binding.cpuTempTextView.text = "CPU: —"
        binding.logTextView.text = "Se încarcă jurnalele…"
        refreshFromServer()
    }

    private fun showNoComputer() {
        activeComputer = null
        binding.statusIndicator.text = "Niciun PC activ"
        binding.statusIndicator.setTextColor(color(R.color.status_offline))
        binding.projectDetailsTextView.text =
            "Adaugă un PC din meniul lateral (☰ → + Add Computer), cu IP-ul Tailscale al laptopului."
        binding.progressBar.progress = 0
        binding.cpuTempTextView.text = "CPU: —"
        binding.logTextView.text = "Jurnalele apar aici după conectare."
        binding.resumeButton.isEnabled = false
    }

    // ------------------------------------------------------------------ #
    // Comunicare cu serverul AutoDev                                      #
    // ------------------------------------------------------------------ #

    private fun refreshFromServer() {
        val computer = activeComputer ?: return

        apiClient.fetchStatus(computer.ip, computer.port) { result ->
            runOnUiThread {
                if (activeComputer?.id != computer.id) return@runOnUiThread
                result.onSuccess { status -> showStatus(computer, status) }
                    .onFailure { showOffline(computer, it) }
            }
        }

        apiClient.fetchLogs(computer.ip, computer.port) { result ->
            runOnUiThread {
                if (activeComputer?.id != computer.id) return@runOnUiThread
                result.onSuccess { logs -> showLogs(logs) }
            }
        }
    }

    private fun sendStop() {
        val computer = activeComputer ?: return toast("Alege mai întâi un PC.")
        apiClient.sendStop(computer.ip, computer.port) { result ->
            runOnUiThread {
                result.onSuccess {
                    toast("Comanda Stop a fost trimisă.")
                    refreshFromServer()
                }.onFailure { toast("Stop a eșuat: ${it.message}") }
            }
        }
    }

    private fun sendResume() {
        val computer = activeComputer ?: return toast("Alege mai întâi un PC.")
        apiClient.sendResume(computer.ip, computer.port) { result ->
            runOnUiThread {
                result.onSuccess {
                    toast("Comanda Continuă a fost trimisă.")
                    refreshFromServer()
                }.onFailure { toast("Continuă a eșuat: ${it.message}") }
            }
        }
    }

    private fun sendFeedback() {
        val computer = activeComputer ?: return toast("Alege mai întâi un PC.")
        val text = binding.geminiFeedback.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) {
            toast("Scrie mai întâi feedbackul.")
            return
        }
        apiClient.sendFeedback(computer.ip, computer.port, text) { result ->
            runOnUiThread {
                result.onSuccess {
                    binding.geminiFeedback.text?.clear()
                    toast("Feedback trimis.")
                }.onFailure { toast("Feedbackul a eșuat: ${it.message}") }
            }
        }
    }

    // ------------------------------------------------------------------ #
    // Afișare                                                             #
    // ------------------------------------------------------------------ #

    private fun showStatus(computer: Computer, status: ServerStatus) {
        val stateLabel = if (status.running) "rulează" else "oprit"
        binding.statusIndicator.text = "PC activ: ${computer.name} • online • $stateLabel"
        binding.statusIndicator.setTextColor(color(R.color.status_online))

        val projectName = status.projectDir.substringAfterLast('/').substringAfterLast('\\')
        val details = StringBuilder()
        details.append(
            if (projectName.isNotBlank()) "Proiect: $projectName"
            else "Niciun proiect selectat pe laptop"
        )
        if (status.projectType.isNotBlank()) details.append(" (${status.projectType})")
        if (status.currentFile.isNotBlank()) details.append("\nFișier curent: ${status.currentFile}")
        if (status.progressTotal > 0) {
            details.append("\nProgres: ${status.progressDone}/${status.progressTotal} pași")
        }
        if (status.ollamaModel.isNotBlank()) details.append("\nModel local: ${status.ollamaModel}")
        if (status.geminiModel.isNotBlank()) details.append("\nModel Gemini: ${status.geminiModel}")
        binding.projectDetailsTextView.text = details.toString()

        binding.progressBar.progress = if (status.progressTotal > 0) {
            (status.progressDone * 100 / status.progressTotal).coerceIn(0, 100)
        } else {
            0
        }

        showCpuTemp(status)
        binding.resumeButton.isEnabled = status.canResume
    }

    private fun showCpuTemp(status: ServerStatus) {
        val temp = status.cpuTemp
        if (temp == null) {
            binding.cpuTempTextView.text = "CPU: temperatură indisponibilă"
            binding.cpuTempCard.setCardBackgroundColor(color(R.color.surface))
            return
        }
        val fans = buildString {
            status.cpuFanRpm?.let { append(" • ventilator CPU $it RPM") }
            status.gpuFanRpm?.let { append(" • ventilator GPU $it RPM") }
        }
        binding.cpuTempTextView.text = "CPU: ${"%.1f".format(temp)} °C$fans"

        val cardColor = when {
            temp >= 85f -> R.color.temp_critical
            temp >= 70f -> R.color.temp_warning
            else -> R.color.cpu_temp_green
        }
        binding.cpuTempCard.setCardBackgroundColor(color(cardColor))
        vibrationHelper.triggerCriticalTempVibration(temp.toInt())
    }

    private fun showLogs(logs: LogsResponse) {
        val text = buildString {
            if (logs.agent.isNotEmpty()) {
                append("— Agent —\n")
                append(logs.agent.joinToString("\n"))
            }
            if (logs.console.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append("— Consolă —\n")
                append(logs.console.joinToString("\n"))
            }
        }
        binding.logTextView.text = text.ifBlank { "Încă niciun jurnal." }
        binding.logScrollView.post {
            binding.logScrollView.fullScroll(android.view.View.FOCUS_DOWN)
        }
    }

    private fun showOffline(computer: Computer, error: Throwable) {
        binding.statusIndicator.text = "PC activ: ${computer.name} • offline"
        binding.statusIndicator.setTextColor(color(R.color.status_offline))
        binding.projectDetailsTextView.text =
            "Nu pot ajunge la ${computer.ip}:${computer.port}. Verifică: Tailscale pornit pe telefon și laptop, " +
                "AutoDev deschis pe laptop cu bifa „API :8765” activă.\n(${error.message ?: "eroare de rețea"})"
        binding.resumeButton.isEnabled = false
    }

    private fun color(resId: Int): Int = ContextCompat.getColor(this, resId)

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val POLL_INTERVAL_MS = 2500L
        private const val MENU_ID_BASE = 1000
    }
}
