package com.khader.wifipass

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import kotlin.concurrent.thread
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

class MainActivity : Activity() {

    data class Net(val ssid: String, val pass: String, val sec: String)

    private val all = mutableListOf<Net>()
    private val shown = mutableListOf<Net>()
    private lateinit var adapter: BaseAdapter
    private lateinit var status: TextView
    private val Y = Color.parseColor("#FFC107")
    private val BG = Color.parseColor("#111111")
    private val CARD = Color.parseColor("#1E1E1E")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        try { org.lsposed.hiddenapibypass.HiddenApiBypass.addHiddenApiExemptions("L") } catch (e: Throwable) {}
        window.statusBarColor = BG
        window.navigationBarColor = BG
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(36), dp(16), dp(10))
        }
        root.addView(TextView(this).apply {
            text = "🔑 كلمات سر الواي فاي"
            setTextColor(Y); textSize = 22f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            setTextColor(Color.LTGRAY); textSize = 13f; gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
            text = "شغّل Shizuku (بوضع Root) ثم اضغط «عرض الكلمات»"
        }
        root.addView(status)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(btn("عرض الكلمات") { load() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(btn("بدون Root؟") { noRootHelp() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(row)

        val search = EditText(this).apply {
            hint = "بحث باسم الشبكة"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            background = round(CARD, 12); setPadding(dp(14), dp(10), dp(14), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8); bottomMargin = dp(8) })

        adapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(p: Int) = shown[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, v: View?, g: ViewGroup?): View {
                val n = shown[p]
                return LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    background = round(CARD, 14)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = AbsListView.LayoutParams(-1, -2)
                    addView(TextView(context).apply { text = "📶 " + n.ssid; setTextColor(Color.WHITE); textSize = 17f; typeface = Typeface.DEFAULT_BOLD })
                    addView(TextView(context).apply {
                        text = if (n.pass.isEmpty()) "شبكة مفتوحة (بدون كلمة سر)" else n.pass
                        setTextColor(Y); textSize = 16f; setTextIsSelectable(false)
                    })
                    addView(TextView(context).apply { text = n.sec + "  •  اضغط للنسخ"; setTextColor(Color.GRAY); textSize = 11f })
                }
            }
        }
        val list = ListView(this).apply {
            divider = null; dividerHeight = dp(8); adapter = this@MainActivity.adapter
            setOnItemClickListener { _, _, p, _ ->
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("wifi", shown[p].pass))
                Toast.makeText(this@MainActivity, "تم نسخ كلمة السر", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "المطور: Khader Abo Salha"; setTextColor(Color.GRAY); textSize = 11f; gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })
        setContentView(root)
    }

    private fun round(c: Int, r: Int) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }

    private fun btn(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; setTextColor(Color.BLACK); background = round(Y, 12); setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
    }

    private fun filter(q: String) {
        shown.clear()
        shown.addAll(all.filter { it.ssid.contains(q.trim(), true) })
        adapter.notifyDataSetChanged()
    }

    private fun noRootHelp() {
        android.app.AlertDialog.Builder(this)
            .setTitle("بدون Root")
            .setMessage("أندرويد لا يسمح للتطبيقات العادية بقراءة كلمات السر. الطريقة الرسمية:\n\nالإعدادات > الواي فاي > اضغط على الشبكة المحفوظة > مشاركة، ثم أكّد بصمتك أو رمزك، وسيظهر رمز QR وتحته كلمة السر.")
            .setPositiveButton("فتح إعدادات الواي فاي") { _, _ -> startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
            .setNegativeButton("إغلاق", null).show()
    }

    private val paths = listOf(
        "/data/misc/apexdata/com.android.wifi/WifiConfigStore.xml",
        "/data/misc/wifi/WifiConfigStore.xml",
        "/data/misc/wifi/wpa_supplicant.conf",
        "/data/wifi/bcm_supp.conf",
        "/data/misc/wifi/wpa.conf"
    )

    private val permCode = 4242

    private fun shizukuReady() = try { Shizuku.pingBinder() } catch (e: Throwable) { false }

    private fun load() {
        if (shizukuReady()) {
            if (Shizuku.isPreV11()) { status.text = "حدّث تطبيق Shizuku"; return }
            if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Shizuku.addRequestPermissionResultListener(object : Shizuku.OnRequestPermissionResultListener {
                    override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                        Shizuku.removeRequestPermissionResultListener(this)
                        if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) read(true)
                        else runOnUiThread { status.text = "تم رفض صلاحية Shizuku" }
                    }
                })
                Shizuku.requestPermission(permCode)
                return
            }
            read(true)
        } else {
            status.text = "Shizuku غير شغّال. جرّب Root مباشر..."
            read(false)
        }
    }

    private fun exec(cmd: String, viaShizuku: Boolean): String {
        val pr: Process = if (viaShizuku) {
            val m = Shizuku::class.java.getDeclaredMethod("newProcess",
                Array<String>::class.java, Array<String>::class.java, String::class.java)
            m.isAccessible = true
            m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
        } else Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
        val txt = pr.inputStream.bufferedReader().readText()
        pr.waitFor()
        return txt
    }

    private var lastErr = ""

    // قراءة الشبكات عبر واجهة النظام بصلاحية shell (بدون Root)
    private fun readViaHiddenApi(): List<Net> {
        try {
            val binder = SystemServiceHelper.getSystemService("wifi")
            val wrapped = ShizukuBinderWrapper(binder)
            val stub = Class.forName("android.net.wifi.IWifiManager\$Stub")
            val svc = stub.getMethod("asInterface", android.os.IBinder::class.java).invoke(null, wrapped)!!
            val m = svc.javaClass.methods.filter { it.name == "getPrivilegedConfiguredNetworks" }
                .maxByOrNull { it.parameterTypes.size } ?: throw Exception("الدالة غير موجودة في هذا الإصدار")
            val args = m.parameterTypes.map { t ->
                when {
                    t == String::class.java -> null
                    t == android.os.Bundle::class.java -> android.os.Bundle()
                    else -> null
                }
            }.toTypedArray()
            if (args.isNotEmpty()) args[0] = "com.android.shell"
            val res = m.invoke(svc, *args) ?: return emptyList()
            val list = res.javaClass.getMethod("getList").invoke(res) as List<*>
            return list.filterIsInstance<android.net.wifi.WifiConfiguration>().map { c ->
                val psk = c.preSharedKey
                val wep = c.wepKeys?.firstOrNull { !it.isNullOrEmpty() }
                Net(unesc(c.SSID ?: "?"), unesc(psk ?: wep ?: ""),
                    if (psk != null) "WPA/WPA2/WPA3" else if (wep != null) "WEP" else "مفتوحة")
            }.distinctBy { it.ssid + it.pass }
        } catch (e: Throwable) {
            val c = (e as? java.lang.reflect.InvocationTargetException)?.targetException ?: e
            lastErr = c.javaClass.simpleName + ": " + (c.message ?: "")
            return emptyList()
        }
    }

    private fun read(viaShizuku: Boolean) {
        runOnUiThread { status.text = "جاري القراءة..." }
        thread {
            var out: String? = null
            var found = ""
            var err = false
            val uid0 = if (viaShizuku) try { Shizuku.getUid() } catch (e: Throwable) { -1 } else 0
            if (viaShizuku && uid0 != 0) {
                val api = readViaHiddenApi()
                if (api.isNotEmpty()) {
                    runOnUiThread {
                        all.clear(); all.addAll(api.sortedBy { it.ssid.lowercase() }); filter("")
                        status.text = "عدد الشبكات المحفوظة: ${all.size}"
                    }
                    return@thread
                }
            }
            for (p in paths) {
                try {
                    val txt = exec("cat $p", viaShizuku)
                    if (txt.isNotBlank()) { out = txt; found = p; break }
                } catch (e: Throwable) { err = true; break }
            }
            val uid = if (viaShizuku) try { Shizuku.getUid() } catch (e: Throwable) { -1 } else 0
            val res = if (out == null) emptyList() else if (found.endsWith(".xml")) parseXml(out) else parseConf(out)
            runOnUiThread {
                all.clear(); all.addAll(res.sortedBy { it.ssid.lowercase() }); filter("")
                status.text = when {
                    out != null -> "عدد الشبكات المحفوظة: ${all.size}"
                    viaShizuku && uid != 0 -> "تعذرت القراءة بوضع ADB.\n" + lastErr + "\nأرسل لي هذه الرسالة لأعدّل الكود"
                    err -> "تعذر التنفيذ: لا يوجد Root ولا Shizuku بوضع Root. اضغط «بدون Root؟»"
                    else -> "لم يتم العثور على ملف الشبكات"
                }
            }
        }
    }

    private fun unesc(s: String) = s.replace("&quot;", "\"").replace("&amp;", "&")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&apos;", "'").trim().removeSurrounding("\"")

    private fun parseXml(x: String): List<Net> {
        val r = mutableListOf<Net>()
        x.split("<WifiConfiguration>").drop(1).forEach { blk ->
            val ssid = Regex("name=\"SSID\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL).find(blk)?.groupValues?.get(1) ?: return@forEach
            val psk = Regex("name=\"PreSharedKey\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL).find(blk)?.groupValues?.get(1)
            val wep = Regex("<string-array name=\"WEPKeys\"[^>]*>\\s*<item value=\"(.*?)\"", RegexOption.DOT_MATCHES_ALL).find(blk)?.groupValues?.get(1)
            val pass = unesc(psk ?: wep ?: "")
            r.add(Net(unesc(ssid), pass, if (psk != null) "WPA/WPA2/WPA3" else if (wep != null) "WEP" else "مفتوحة"))
        }
        return r.distinctBy { it.ssid + it.pass }
    }

    private fun parseConf(t: String): List<Net> {
        val r = mutableListOf<Net>()
        Regex("network=\\{(.*?)\\}", RegexOption.DOT_MATCHES_ALL).findAll(t).forEach { m ->
            val b = m.groupValues[1]
            val ssid = Regex("ssid=\"(.*?)\"").find(b)?.groupValues?.get(1) ?: return@forEach
            val psk = Regex("psk=\"(.*?)\"").find(b)?.groupValues?.get(1)
            r.add(Net(ssid, psk ?: "", if (psk != null) "WPA/WPA2" else "مفتوحة"))
        }
        return r
    }
}
