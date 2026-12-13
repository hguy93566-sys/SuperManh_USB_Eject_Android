package com.supermanh.usbeject

/*
 * SUPER MẠNH - Tháo USB an toàn PS4  (Android)  v1.30  -  supermanh.com
 *
 * Gửi payload SuperManh_USB_Eject.bin (nhúng trong res/raw/payload.bin)
 * tới GoldHEN BinLoader (cổng 9090) trên PS4.
 * Payload: tháo an toàn ổ USB + tắt đèn ổ. Muốn dùng lại ổ: rút ra cắm lại.
 */

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : Activity() {

    companion object {
        const val PORT = 9090
        const val PREF = "sm_usb_eject"

        const val BG = 0xFF0B1430.toInt()
        const val PANEL = 0xFF121D42.toInt()
        const val FIELD = 0xFF1B2756.toInt()
        const val FG = 0xFFE8ECF8.toInt()
        const val DIM = 0xFF9AA6CC.toInt()
        const val GOLD = 0xFFFFC726.toInt()
        const val RED = 0xFFE5484D.toInt()
        const val RED_DOWN = 0xFFB83A3E.toInt()
        const val RED_BUSY = 0xFF7A2A2D.toInt()
        const val BLUE = 0xFF2A3A78.toInt()
        const val LOGBG = 0xFF070D22.toInt()
    }

    private lateinit var ipEdit: EditText
    private lateinit var findBtn: Button
    private lateinit var ejectBox: LinearLayout
    private lateinit var ejectTitle: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView

    @Volatile private var busy = false
    private val payload: ByteArray by lazy { resources.openRawResource(R.raw.payload).use { it.readBytes() } }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun round(color: Int, r: Int = 10) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat()
    }

    // ------------------------------------------------------------------ UI
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
            setPadding(dp(18), dp(22), dp(18), dp(16))
        }

        // tiêu đề
        root.addView(TextView(this).apply {
            text = "SUPER MẠNH"
            setTextColor(GOLD); textSize = 26f; typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Tháo USB an toàn PS4"
            setTextColor(FG); textSize = 16f
            setPadding(0, 0, 0, dp(14))
        })

        // ô IP + nút tìm
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(PANEL, 12)
            setPadding(dp(14), dp(12), dp(14), dp(14))
        }
        panel.addView(TextView(this).apply {
            text = "IP máy PS4  (GoldHEN BinLoader - cổng $PORT)"
            setTextColor(FG); textSize = 13f
            setPadding(0, 0, 0, dp(6))
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ipEdit = EditText(this).apply {
            setText(getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("ip", ""))
            hint = "192.168.1.x"
            setHintTextColor(DIM); setTextColor(FG); textSize = 18f
            inputType = InputType.TYPE_CLASS_PHONE      // bàn phím số có dấu chấm
            imeOptions = EditorInfo.IME_ACTION_DONE
            isSingleLine = true
            background = round(FIELD, 8)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnEditorActionListener { _, id, ev ->
                if (id == EditorInfo.IME_ACTION_DONE || ev?.keyCode == KeyEvent.KEYCODE_ENTER) { hideKb(); true } else false
            }
        }
        row.addView(ipEdit, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        findBtn = Button(this).apply {
            text = "🔍 Tìm PS4"
            isAllCaps = false
            setTextColor(FG); textSize = 14f
            background = round(BLUE, 8)
            setPadding(dp(14), 0, dp(14), 0)
            setOnClickListener { findPs4() }
        }
        row.addView(findBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(50)).apply {
            leftMargin = dp(8)
        })
        panel.addView(row)
        root.addView(panel)

        // nút lớn THÁO Ổ
        ejectBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = round(RED, 14)
            setPadding(0, dp(26), 0, dp(24))
            isClickable = true
            setOnTouchListener { v, e ->
                if (!busy) when (e.action) {
                    MotionEvent.ACTION_DOWN -> v.background = round(RED_DOWN, 14)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.background = round(RED, 14)
                }
                false
            }
            setOnClickListener { eject() }
        }
        ejectTitle = TextView(this).apply {
            text = "⏏  THÁO Ổ USB"
            setTextColor(Color.WHITE); textSize = 26f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        ejectBox.addView(ejectTitle)
        ejectBox.addView(TextView(this).apply {
            text = "tháo an toàn + tắt đèn ổ"
            setTextColor(Color.WHITE); textSize = 13f
            gravity = Gravity.CENTER
        })
        root.addView(ejectBox, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) })

        // log
        logView = TextView(this).apply {
            setTextColor(0xFFB9C3E6.toInt()); textSize = 12f
            typeface = Typeface.MONOSPACE
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        logScroll = ScrollView(this).apply {
            background = round(LOGBG, 10)
            addView(logView)
        }
        root.addView(logScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = dp(16) })

        root.addView(TextView(this).apply {
            text = "supermanh.com  ·  v1.30"
            setTextColor(DIM); textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })

        setContentView(root)
        say("Chạy GoldHEN trên PS4 trước. Điện thoại và PS4 cùng mạng Wi-Fi/LAN.")
        say("Muốn dùng lại ổ: rút ra cắm lại.")
    }

    private fun hideKb() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(ipEdit.windowToken, 0)
        ipEdit.clearFocus()
    }

    private fun say(msg: String) {
        val t = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        runOnUiThread {
            logView.append("[$t] $msg\n")
            logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private fun setBusy(b: Boolean, title: String = "⏏  THÁO Ổ USB") = runOnUiThread {
        busy = b
        ejectTitle.text = title
        ejectBox.background = round(if (b) RED_BUSY else RED, 14)
        findBtn.isEnabled = !b
    }

    // ------------------------------------------------------------------ gửi payload
    private fun eject() {
        if (busy) return
        hideKb()
        val host = ipEdit.text.toString().trim()
        if (host.isEmpty()) { say("Nhập IP máy PS4, hoặc bấm 🔍 Tìm PS4."); return }
        getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("ip", host).apply()
        setBusy(true, "ĐANG GỬI…")
        say("Gửi lệnh tháo ổ -> $host:$PORT")
        Thread {
            val msg = try {
                Socket().use { s ->
                    s.connect(InetSocketAddress(host, PORT), 6000)
                    s.soTimeout = 20000
                    s.getOutputStream().apply { write(payload); flush() }
                    try { s.shutdownOutput() } catch (_: Exception) {}
                    Thread.sleep(300)
                }
                "Xong. Đợi thông báo \"Đã tháo an toàn\" trên PS4 rồi rút ổ."
            } catch (e: java.net.ConnectException) {
                "Lỗi: cổng $PORT không mở. Đã chạy GoldHEN chưa?"
            } catch (e: java.net.SocketTimeoutException) {
                "Lỗi: hết thời gian chờ. Kiểm tra IP và mạng."
            } catch (e: Exception) {
                "Lỗi: ${e.message ?: e.javaClass.simpleName}"
            }
            say(msg)
            setBusy(false)
        }.start()
    }

    // ------------------------------------------------------------------ dò PS4
    private fun localIps(): List<String> {
        val out = mutableListOf<String>()
        try {
            for (ni in NetworkInterface.getNetworkInterfaces()) {
                if (!ni.isUp || ni.isLoopback) continue
                for (a in ni.inetAddresses) {
                    if (a is Inet4Address && a.isSiteLocalAddress) a.hostAddress?.let { out.add(it) }
                }
            }
        } catch (_: Exception) {}
        return out.distinct()
    }

    private fun findPs4() {
        if (busy) return
        hideKb()
        val mine = localIps()
        if (mine.isEmpty()) { say("Không thấy mạng Wi-Fi/LAN. Bật Wi-Fi chưa?"); return }
        val targets = mutableListOf<String>()
        for (ip in mine) {
            val base = ip.substringBeforeLast('.')
            for (i in 1..254) "$base.$i".let { if (it != ip) targets.add(it) }
        }
        setBusy(true)
        runOnUiThread { findBtn.text = "0%" }
        say("Đang dò PS4 trong mạng ${mine.joinToString()} (cổng $PORT)…")

        Thread {
            val pool = Executors.newFixedThreadPool(64)
            val found = java.util.Collections.synchronizedList(mutableListOf<String>())
            val done = AtomicInteger(0)
            for (h in targets) pool.execute {
                try {
                    Socket().use { it.connect(InetSocketAddress(h, PORT), 400); found.add(h) }
                } catch (_: Exception) {
                } finally {
                    val n = done.incrementAndGet()
                    if (n % 25 == 0 || n == targets.size)
                        runOnUiThread { findBtn.text = "${n * 100 / targets.size}%" }
                }
            }
            pool.shutdown()
            pool.awaitTermination(60, TimeUnit.SECONDS)

            runOnUiThread {
                findBtn.text = "🔍 Tìm PS4"
                if (found.isNotEmpty()) {
                    val ip = found.sorted().first()
                    ipEdit.setText(ip)
                    getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("ip", ip).apply()
                    say("Tìm thấy: ${found.sorted().joinToString()}")
                } else {
                    say("Không thấy máy nào mở cổng $PORT. GoldHEN đã chạy chưa? Cùng mạng chưa?")
                }
            }
            setBusy(false)
        }.start()
    }
}
