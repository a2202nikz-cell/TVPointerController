package com.freedstudio.tvpointer

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.flyfishxu.kadb.Kadb
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.runBlocking

class MainActivity : Activity() {
    private val bg = Color.rgb(17, 22, 31)
    private val panel = Color.rgb(28, 36, 48)
    private val green = Color.rgb(43, 190, 126)
    private var ipInput: EditText? = null
    private var logView: TextView? = null
    private var runJob: Job? = null
    private var running = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun baseLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(24), dp(28), dp(24), dp(24))
        setBackgroundColor(bg)
    }

    private fun text(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

    private fun button(value: String, onClick: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        textSize = 17f
        setTextColor(Color.WHITE)
        setBackgroundColor(green)
        setOnClickListener { onClick() }
    }

    private fun showHome() {
        val root = baseLayout()
        root.addView(text("TV POINTER\nCONTROLLER", 27f, Color.WHITE, true), LinearLayout.LayoutParams(-1, dp(130)))
        root.addView(text("Автоматическая настройка Android TV", 15f, Color.LTGRAY), LinearLayout.LayoutParams(-1, dp(48)))
        val field = EditText(this).apply {
            setText("192.168.1.18")
            setSingleLine(true)
            hint = "IP-адрес телевизора"
            inputType = InputType.TYPE_CLASS_TEXT
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(dp(14), 0, dp(14), 0)
            setBackgroundColor(panel)
        }
        ipInput = field
        root.addView(field, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(28) })
        root.addView(button("ЗАПУСТИТЬ", ::startProcedure), LinearLayout.LayoutParams(-1, dp(60)).apply { topMargin = dp(24) })
        root.addView(text("Телевизор должен быть в той же Wi-Fi сети,\nа ADB-отладка — включена.", 13f, Color.LTGRAY), LinearLayout.LayoutParams(-1, dp(76)).apply { topMargin = dp(18) })
        setContentView(root)
    }

    private fun showProcedure(ip: String) {
        val root = baseLayout()
        root.addView(text("ВЫПОЛНЕНИЕ", 24f, Color.WHITE, true), LinearLayout.LayoutParams(-1, dp(64)))
        root.addView(text("Устройство: $ip:5555", 14f, Color.LTGRAY), LinearLayout.LayoutParams(-1, dp(34)))
        val scroll = ScrollView(this).apply { setBackgroundColor(panel) }
        val log = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(190, 245, 215))
            typeface = Typeface.MONOSPACE
            setPadding(dp(14), dp(14), dp(14), dp(14))
            text = "Подготовка...\n"
        }
        logView = log
        scroll.addView(log)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(12); bottomMargin = dp(16) })
        root.addView(button("НАЗАД", {
            if (!running) showHome()
        }), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun appendLog(line: String) {
        runOnUiThread {
            logView?.append("\n$line")
        }
    }

    private fun startProcedure() {
        if (running) return
        val ip = ipInput?.text?.toString()?.trim().orEmpty()
        if (!ip.matches(Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$"))) {
            ipInput?.error = "Введи корректный IP-адрес"
            return
        }
        running = true
        showProcedure(ip)
        runJob = GlobalScope.launch(Dispatchers.IO) {
            try {
                appendLog("Подключение к $ip:5555...")
                // Kadb is an embedded ADB client: no Termux or adb executable is needed.
                runBlocking {
                    Kadb.create(ip, 5555).use { adb ->
                        appendLog("ADB-подключение установлено.")
                        val commands = listOf(
                            "settings put system pointer_speed 2" to "Установка скорости указателя: 2",
                            "settings put global window_animation_scale 0" to "Отключение анимации окон",
                            "settings put global transition_animation_scale 0" to "Отключение анимации переходов",
                            "settings put global animator_duration_scale 0" to "Отключение длительности анимаций",
                            "cmd notification post -t 'Настройки телевизора' pointer_speed 'Скорость указателя установлена: 2'" to "Отправка уведомления на телевизор"
                        )
                        for ((command, label) in commands) {
                            appendLog("$label...")
                            val result = adb.shell(command)
                            if (result.exitCode != 0) {
                                throw IllegalStateException("Команда завершилась с кодом ${result.exitCode}: $command\n${result.output}")
                            }
                            appendLog("✓ $label")
                            if (result.output.isNotBlank()) appendLog(result.output.trim())
                        }
                    }
                }
                appendLog("\nГОТОВО! Настройки применены.")
            } catch (e: CancellationException) {
                appendLog("Выполнение остановлено.")
                throw e
            } catch (e: Exception) {
                appendLog("\nОШИБКА: ${e.message ?: e.javaClass.simpleName}")
                appendLog("Проверь IP, Wi-Fi и разрешение ADB-отладки на телевизоре.")
            } finally {
                running = false
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        runJob?.cancel()
        super.onDestroy()
    }
}
