package com.anypay.remote

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.util.Base64
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.sql.DriverManager
import java.util.Collections
import java.util.concurrent.TimeUnit
import kotlin.math.hypot

data class RtspCameraSlot(
    var url: String = "",
    var position: String = "top_left",
    var scaleMode: String = "fit",
    var orientation: String = "landscape",
    var mirror: Boolean = false
)

data class DeviceItem(
    val id: String,
    var host: String,
    var nameTag: String,
    var isFinding: Boolean = false,
    var isOnline: Boolean = false,
    var lastSeenMs: Long = 0L,
    var version: String? = "",
    var orientation: String? = "portrait",
    var blurBg: Boolean = false,
    var blurDarkness: Int? = 30,
    var blurIntensity: Int? = 1,
    var blurQuality: Int? = 1,
    var blurApplyIg: Boolean? = false,
    var immersiveMode: Boolean? = true,
    var autoStartOnBoot: Boolean? = false
)

data class MediaItemModel(
    val id: String = "",
    var fileName: String = "",
    val type: String = "image",
    var durationSec: Int = 10,
    var waitAfterSec: Int = 0,
    var animation: String = "fade",
    var fileDurationSec: Int = 0,
    var autoScroll: Boolean = false,
    var scrollUntilEnd: Boolean = false,
    var webScrollSpeed: String? = "medium",
    var showQr: Boolean = false,
    var qrCorner: String? = "bottom_right",
    var qrSizeDp: Int = 150,
    var qrBorderDp: Int = 8,
    var webZoomPercent: Int = 100,
    var webFontFamily: String? = "default",
    var webFontSizePercent: Int = 0,
    var webBoldHeaders: Boolean = false,
    var webImageScalePercent: Int = 100,
    var webFixedHeader: Boolean = false,
    var webFixedSelector: String? = "",
    var webFixedHeaderTextEnabled: Boolean = false,
    var webFixedHeaderText: String? = "",
    var igMediaFilter: String? = "all",
    var igSlideSec: Int = 8,
    var igAudioEnabled: Boolean = false,
    var rtspCameraCount: Int = 1,
    var rtspCameras: List<RtspCameraSlot>? = null,
    var rtspDividerThicknessDp: Int = 2,
    var rtspDividerColor: String? = "#FFFFFF",
    var rtspAudioEnabled: Boolean = false,
    var isHidden: Boolean = false,
    var fileSizeBytes: Long = 0L
)

data class SefimProductItem(
    val id: String? = "",
    val productName: String? = "",
    val price: String? = "",
    val choice1Text: String? = "",
    val choice2Text: String? = "",
    val optionsText: String? = "",
    val subDetails: String? = "",
    var recipeContent: String? = "",
    var manualAllergen: String? = "",
    var isSelected: Boolean = true,
    var imageBase64: String? = null
)

data class ProductMetaCache(
    var imageBase64: String? = null,
    var recipeContent: String? = "",
    var manualAllergen: String? = ""
)

data class SefimBackupPayload(
    val dbServer: String? = "",
    val dbName: String? = "",
    val dbUser: String? = "",
    val dbPass: String? = "",
    val restaurantName: String? = "BALIKÇI ŞÜKRÜ",
    val headerNote: String? = "",
    val footerNote: String? = "Afiyet Olsun • KDV Dahildir",
    val websiteUrl: String? = "",
    val pageDurationSec: Int = 12,
    val showChoice1: Boolean = true,
    val showChoice2: Boolean = true,
    val showOptions: Boolean = true,
    val themeIndex: Int = 0,
    val fontSizeIndex: Int = 1,
    val isBold: Boolean = true,
    val bgObjectMode: String? = "none",
    val products: List<SefimProductItem>? = emptyList(),
    val metaCacheByName: Map<String, ProductMetaCache>? = emptyMap()
)

data class RemoteAppInfo(
    val appName: String,
    val packageName: String
)

class MainActivity : AppCompatActivity() {

    private val GITHUB_REPO = "KULLANICI_ADINIZ/menuboard-signage"

    private lateinit var tabDevices: Button
    private lateinit var tabMedia: Button
    private var tabSefim: Button? = null
    private lateinit var panelTabDevices: View
    private lateinit var panelTabMedia: View
    private var panelTabSefimWrapper: FrameLayout? = null
    private lateinit var sefimScrollView: NestedScrollView

    private var isDarkMode = false
    private var currentTabIndex = 0
    private var isSefimUnlocked = false
    private var sefimTapCount = 0
    private var lastSefimTapMs = 0L

    private lateinit var txtActiveDeviceName: TextView
    private lateinit var txtConnectionStatus: TextView

    private lateinit var btnScanNetwork: Button
    private lateinit var btnScanQr: Button
    private lateinit var rvDevices: RecyclerView
    private lateinit var deviceAdapter: DeviceAdapter
    private var deviceList = mutableListOf<DeviceItem>()
    private var displayedDeviceList = mutableListOf<DeviceItem>()
    private var activeDevice: DeviceItem? = null

    private var filterHideOffline = false
    private var filterOrientation = "all" // "all", "portrait", "landscape"
    private var sortDevicesByName = false
    private var btnDeviceFilter: Button? = null
    private var cbSortByName: CheckBox? = null
    private var txtOnlineCounter: TextView? = null

    private lateinit var btnToggleScreenShare: Button
    private var uploadProgressBar: ProgressBar? = null
    private lateinit var edtDuration: EditText
    private lateinit var edtWaitAfter: EditText
    private lateinit var spinnerAnim: Spinner
    private lateinit var btnPickMedia: Button
    private lateinit var recyclerViewPlaylist: RecyclerView
    private lateinit var mediaAdapter: MediaAdapter
    private var playlist = mutableListOf<MediaItemModel>()

    private var activeUrlInputField: EditText? = null
    private var pendingUploadMediaUri: Uri? = null
    private var activeUploadFileLabel: TextView? = null
    private var activeUploadDurEdit: EditText? = null
    private var activeUploadAnimSpinner: Spinner? = null

    private lateinit var edtRestaurantName: EditText
    private lateinit var edtMenuPageDuration: EditText
    private lateinit var edtHeaderNote: EditText
    private lateinit var edtFooterNote: EditText
    private lateinit var edtWebsiteLink: EditText
    private lateinit var edtProductSearch: EditText
    private lateinit var cbShowChoice1: CheckBox
    private lateinit var cbShowChoice2: CheckBox
    private lateinit var cbShowOptions: CheckBox
    private lateinit var spinnerSefimTheme: Spinner
    private lateinit var spinnerSefimFontSize: Spinner
    private lateinit var spinnerSefimBgObject: Spinner
    private lateinit var cbSefimBold: CheckBox
    private lateinit var rvSefimProducts: RecyclerView
    private lateinit var sefimAdapter: SefimProductAdapter

    private var sefimProducts = mutableListOf<SefimProductItem>()
    private var filteredSefimProducts = mutableListOf<SefimProductItem>()
    private var currentSearchQuery = ""

    private var productMetaCache = mutableMapOf<String, ProductMetaCache>()
    private var pendingPhotoProductName: String? = null
    private var targetApkDevice: DeviceItem? = null

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(600, TimeUnit.SECONDS)
        .readTimeout(600, TimeUnit.SECONDS)
        .build()

    private val pingClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val handler = Handler(Looper.getMainLooper())
    private var isConnected = false
    private var isSharingScreen = false
    private var isUdpListening = true

    private val animOptions = arrayOf("Solma (Fade)", "Soldan Kay", "Sağdan Kay", "Yukarıdan Kay", "Aşağıdan Kay", "Yakınlaş (Zoom In)", "Uzaklaş (Zoom Out)", "Animasyonsuz")
    private val animValues = arrayOf("fade", "slide_left", "slide_right", "slide_up", "slide_down", "zoom_in", "zoom_out", "none")

    private val scrollSpeedLabels = arrayOf("Yavaş", "Yavaş - Orta", "Orta", "Orta - Hızlı", "Hızlı")
    private val scrollSpeedValues = arrayOf("slow", "slow_medium", "medium", "medium_fast", "fast")

    private val qrCornerLabels = arrayOf("Sağ Alt Köşe", "Sol Alt Köşe", "Sağ Üst Köşe", "Sol Üst Köşe")
    private val qrCornerValues = arrayOf("bottom_right", "bottom_left", "top_right", "top_left")

    private val qrSizeLabels = arrayOf("Çok Küçük (75dp)", "Küçük (110dp)", "Orta (150dp)", "Büyük (190dp)", "Dev (240dp)")
    private val qrSizeValues = arrayOf(75, 110, 150, 190, 240)

    private val qrBorderLabels = arrayOf("Çerçevesiz (0dp)", "İnce (4dp)", "Orta (8dp)", "Kalın (14dp)", "Çok Kalın (22dp)")
    private val qrBorderValues = arrayOf(0, 4, 8, 14, 22)

    private val webZoomLabels = arrayOf("%30", "%40", "%50", "%60", "%70", "%75", "%80", "%90", "%100 (Normal)", "%110", "%125", "%140", "%150", "%175", "%200", "%225", "%250")
    private val webZoomValues = arrayOf(30, 40, 50, 60, 70, 75, 80, 90, 100, 110, 125, 140, 150, 175, 200, 225, 250)

    private val webFontFamilyLabels = arrayOf(
        "Site Varsayılanı", "Roboto (Modern)", "Open Sans (Ferah)", "Montserrat (Şık)",
        "Poppins (Yuvarlak)", "Lato (Kurumsal)", "Oswald (Dar Başlık)", "Playfair Display (Lüks)",
        "Merriweather (Klasik)", "Sistem Sans-Serif", "Sistem Serif", "Daktilo (Monospace)", "El Yazısı (Cursive)"
    )
    private val webFontFamilyValues = arrayOf(
        "default", "Roboto", "Open Sans", "Montserrat", "Poppins", "Lato", "Oswald",
        "Playfair Display", "Merriweather", "sans-serif", "serif", "monospace", "cursive"
    )

    private val webFontSizeLabels = arrayOf("Site Varsayılanı", "%85 (Küçük)", "%100 (Normal)", "%115 (Orta)", "%130 (Büyük)", "%150 (Çok Büyük)", "%175 (Dev)")
    private val webFontSizeValues = arrayOf(0, 85, 100, 115, 130, 150, 175)

    private val webImageScaleLabels = arrayOf("%50 (Çok Küçük)", "%75 (Küçük)", "%100 (Normal)", "%125 (Büyük)", "%150 (Çok Büyük)", "%175", "%200 (Dev)")
    private val webImageScaleValues = arrayOf(50, 75, 100, 125, 150, 175, 200)

    private val rtspDividerThicknessLabels = arrayOf("Çizgisiz (0dp)", "İnce (2dp)", "Orta (4dp)", "Kalın (6dp)", "Çok Kalın (10dp)")
    private val rtspDividerThicknessValues = arrayOf(0, 2, 4, 6, 10)
    private val rtspDividerColors = listOf(
        "Beyaz" to "#FFFFFF",
        "Siyah" to "#000000",
        "Gri" to "#64748B",
        "Mavi" to "#0284C7",
        "Kırmızı" to "#DC2626",
        "Yeşil" to "#16A34A",
        "Sarı" to "#FACC15"
    )

    private val themeNames = arrayOf(
        "🖤 Koyu Lüks (Gold & Siyah)", "🤍 Modern Beyaz (Ferah)", "🔥 Restoran Ateşi (Kırmızı & Kömür)",
        "🌌 Neon Cyberpunk (Gece & Cyan)", "🌊 Okyanus Derinliği (Balık & Deniz)", "🌿 Zümrüt Bahçesi (Doğal & Vegan)",
        "👑 Osmanlı Kehribar (Bordo & Altın)", "🧁 Paris Pastanesi (Tatlı & Cafe)", "🍕 İtalyan Trattoria (Sıcak Terracotta)", "💎 Minimalist Slate (Modern Gri)"
    )

    private val fontSizes = arrayOf("Küçük (14pt)", "Orta (18pt)", "Büyük (22pt)", "Dev (26pt)")
    private val fontSizeValues = arrayOf(14f, 18f, 22f, 26f)

    private val bgObjectNames = arrayOf(
        "Yok (Sade Arka Plan)", "🐟 Deniz Akvaryumu (Balık, Ahtapot, Yengeç)", "🥙 Gerçekçi Döner & Kor Ateş Buharı",
        "💨 Gerçekçi Nargile & Duman Halkaları", "☕ Sıcak Kahve Buharı & Çekirdekleri", "✨ Altın Işıltı (Luxury Bokeh)", "❄️ Kış Kar Yağışı"
    )
    private val bgObjectValues = arrayOf("none", "fish", "doner", "hookah", "coffee", "gold", "snow")

    private val heartbeatRunnable = object : Runnable {
        override fun run() {
            checkAllDevicesStatus()
            handler.postDelayed(this, 8000L)
        }
    }

    private val qrLauncher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            try {
                val json = JSONObject(result.contents)
                val id = json.optString("id", System.currentTimeMillis().toString())
                val ip = json.getString("ip")
                val port = json.getInt("port")
                val tag = json.optString("tag", "Menuboard ${deviceList.size + 1}")
                val host = "$ip:$port"
                val scannedDevice = updateOrAddDevice(id, host, tag, true)
                selectDevice(scannedDevice)
                switchTab(1)
                Toast.makeText(this, "${scannedDevice.nameTag} ($host) seçildi!", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "Geçersiz QR Kod!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val urlQrLauncher = registerForActivityResult(ScanContract()) { result ->
        val scanned = result.contents?.trim()
        if (!scanned.isNullOrEmpty()) {
            activeUrlInputField?.setText(scanned)
            activeUrlInputField?.setSelection(scanned.length)
            Toast.makeText(this, "URL QR koddan okundu!", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickMediaLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data?.data != null) {
            val uri = res.data!!.data!!
            pendingUploadMediaUri = uri
            val mime = contentResolver.getType(uri) ?: ""
            val isVideo = mime.startsWith("video")
            var displayName = "Seçilen Medya"
            contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) displayName = c.getString(idx)
            }
            activeUploadFileLabel?.text = "✅ Seçilen: $displayName (${if (isVideo) "Video" else "Resim"})"
            activeUploadFileLabel?.setTextColor(Color.parseColor("#2E7D32"))
            activeUploadDurEdit?.setText(if (isVideo) "0" else "10")
            val defaultAnimIdx = animValues.indexOf(if (isVideo) "none" else "fade")
            if (defaultAnimIdx >= 0) activeUploadAnimSpinner?.setSelection(defaultAnimIdx)
        }
    }

    private val pickProductPhotoLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val prodName = pendingPhotoProductName
        if (res.resultCode == Activity.RESULT_OK && res.data?.data != null && !prodName.isNullOrEmpty()) {
            try {
                contentResolver.openInputStream(res.data!!.data!!)?.use { input ->
                    val rawBmp = BitmapFactory.decodeStream(input)
                    if (rawBmp != null) {
                        val scaled = Bitmap.createScaledBitmap(rawBmp, 220, 220, true)
                        val baos = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                        productMetaCache.getOrPut(prodName) { ProductMetaCache() }.imageBase64 = b64
                        sefimProducts.filter { (it.productName ?: "").equals(prodName, ignoreCase = true) }.forEach { it.imageBase64 = b64 }
                        saveLocalSefimState(); pushSefimBackupToMenuboard(); filterSefimProductList(currentSearchQuery)
                        Toast.makeText(this, "'$prodName' görseli kaydedildi.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) { Toast.makeText(this, "Görsel işlenemedi!", Toast.LENGTH_SHORT).show() }
        }
    }

    private val pickRemoteApkLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val target = targetApkDevice
        if (res.resultCode == Activity.RESULT_OK && res.data?.data != null && target != null) uploadAndInstallApkOnMenuboard(target, res.data!!.data!!)
    }

    private val screenShareLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data != null) {
            val host = activeDevice?.host ?: return@registerForActivityResult
            httpClient.newCall(Request.Builder().url("http://$host/api/screen/start").post("".toRequestBody(null)).build()).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {}
                override fun onResponse(call: Call, response: Response) { response.close() }
            })
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra("result_code", res.resultCode); putExtra("result_data", res.data); putExtra("target_host", host)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
            isSharingScreen = true
            btnToggleScreenShare.text = "⏹ Paylaşımı Durdur"
            btnToggleScreenShare.background = roundedBg(0xFFDC2626.toInt(), 12f)
            moveTaskToBack(true)
        } else { Toast.makeText(this, "Ekran paylaşımına izin verilmedi", Toast.LENGTH_SHORT).show() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_main)

        tabDevices = findViewById(R.id.tabDevices); tabMedia = findViewById(R.id.tabMedia)
        panelTabDevices = findViewById(R.id.panelTabDevices); panelTabMedia = findViewById(R.id.panelTabMedia)
        txtActiveDeviceName = findViewById(R.id.txtActiveDeviceName); txtConnectionStatus = findViewById(R.id.txtConnectionStatus)
        btnScanNetwork = findViewById(R.id.btnScanNetwork); btnScanQr = findViewById(R.id.btnScanQr); rvDevices = findViewById(R.id.rvDevices)
        btnToggleScreenShare = findViewById(R.id.btnToggleScreenShare); edtDuration = findViewById(R.id.edtDuration)
        edtWaitAfter = findViewById(R.id.edtWaitAfter); spinnerAnim = findViewById(R.id.spinnerAnim)
        btnPickMedia = findViewById(R.id.btnPickMedia); recyclerViewPlaylist = findViewById(R.id.recyclerViewPlaylist)

        val resIdProg = resources.getIdentifier("uploadProgressBar", "id", packageName)
        if (resIdProg != 0) uploadProgressBar = findViewById(resIdProg)
        val vName = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (_: Exception) { "2.00" }
        val resIdVer = resources.getIdentifier("txtRemoteVersion", "id", packageName)
        if (resIdVer != 0) findViewById<TextView>(resIdVer)?.text = "v$vName"

        val prefs = getSharedPreferences("remote_prefs", Context.MODE_PRIVATE)
        filterHideOffline = prefs.getBoolean("filter_hide_offline", false)
        filterOrientation = prefs.getString("filter_orientation", "all") ?: "all"
        sortDevicesByName = prefs.getBoolean("sort_devices_by_name", false)

        hideLegacyMediaParamInputs()
        injectDeviceFilterAndSortBar()
        injectAddUrlButton()
        setupDynamicSefimTabAndControls()
        spinnerAnim.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, animOptions)

        loadSavedDevices(); loadLocalSefimState()
        deviceAdapter = DeviceAdapter(); rvDevices.layoutManager = LinearLayoutManager(this); rvDevices.adapter = deviceAdapter
        mediaAdapter = MediaAdapter(); recyclerViewPlaylist.layoutManager = LinearLayoutManager(this); recyclerViewPlaylist.adapter = mediaAdapter
        refreshDisplayedDevices()

        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                Collections.swap(playlist, vh.adapterPosition, target.adapterPosition); mediaAdapter.notifyItemMoved(vh.adapterPosition, target.adapterPosition); return true
            }
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) { super.clearView(recyclerView, viewHolder); syncPlaylistToMenuboard() }
        }).attachToRecyclerView(recyclerViewPlaylist)

        tabDevices.setOnClickListener { switchTab(0) }
        tabMedia.setOnClickListener { switchTab(1) }
        tabSefim?.setOnClickListener { handleLockedSefimTabClick() }

        btnScanQr.setOnClickListener { qrLauncher.launch(ScanOptions().apply { setPrompt("Menuboard üzerindeki QR kodu taratın"); setBeepEnabled(true); setOrientationLocked(false) }) }
        btnScanNetwork.setOnClickListener { Toast.makeText(this, "Ağdaki tüm cihazların durumu kontrol ediliyor...", Toast.LENGTH_SHORT).show(); checkAllDevicesStatus() }
        btnToggleScreenShare.setOnClickListener {
            if (activeDevice == null) { Toast.makeText(this, "Önce bir Menuboard seçin!", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (!isSharingScreen) screenShareLauncher.launch((getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).createScreenCaptureIntent())
            else stopScreenShare()
        }
        btnPickMedia.setOnClickListener {
            if (activeDevice == null) { Toast.makeText(this, "Lütfen önce bir Menuboard seçin!", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            showMediaSourceChoiceDialog()
        }

        findViewById<ImageView?>(R.id.imgFooterLogo)?.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.interfon.com.tr"))) }
        val resIdSupport = resources.getIdentifier("btnSupportCall", "id", packageName)
        if (resIdSupport != 0) findViewById<View>(resIdSupport)?.setOnClickListener { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:03243292001"))) }

        initThemeAndModernUi()
        if (deviceList.isNotEmpty() && activeDevice == null) selectDevice(deviceList.first())
        startUdpListener(); checkForUpdate()
    }

    private fun showMediaSourceChoiceDialog() {
        val options = arrayOf(
            "📁 Fotoğraf / Video Yükle",
            "📹 Kamera Yayını Ekle (RTSP)"
        )
        AlertDialog.Builder(this)
            .setTitle("Medya Türü Seçin")
            .setItems(options) { _, which ->
                if (which == 0) showUploadMediaDialog()
                else showRtspConfigDialog(existingItem = null)
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showRtspConfigDialog(existingItem: MediaItemModel?) {
        val isEdit = existingItem != null
        val d = resources.displayMetrics.density
        val scrollView = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((18 * d).toInt(), (14 * d).toInt(), (18 * d).toInt(), (10 * d).toInt())
        }
        scrollView.addView(root)

        val edtTitle = EditText(this).apply {
            hint = "Yayın Adı (Örn: Bahçe & Kasa Kameraları)"
            setSingleLine(true)
            setText(existingItem?.fileName ?: "")
        }
        root.addView(TextView(this).apply { text = "Yayın Başlığı (İsteğe Bağlı):"; textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD })
        root.addView(edtTitle)

        var selectedCount = (existingItem?.rtspCameraCount ?: 1).coerceIn(1, 4)
        val defaultPositions = mutableListOf("top_left", "top_right", "bottom_left", "bottom_right")
        val slotUrls = MutableList(4) { "" }
        val slotPositions = MutableList(4) { idx -> defaultPositions[idx] }
        val slotScaleModes = MutableList(4) { "fit" }
        val slotOrientations = MutableList(4) { "landscape" }
        val slotMirrors = MutableList(4) { false }
        existingItem?.rtspCameras?.forEachIndexed { idx, slot ->
            if (idx < 4) {
                slotUrls[idx] = slot.url
                if (slot.position.isNotBlank() && slot.position != "full") slotPositions[idx] = slot.position
                if (slot.scaleMode in setOf("fit", "crop", "stretch")) slotScaleModes[idx] = slot.scaleMode
                if (slot.orientation in setOf("landscape", "portrait")) slotOrientations[idx] = slot.orientation
                slotMirrors[idx] = slot.mirror
            }
        }
        var selectedColorHex = existingItem?.rtspDividerColor ?: "#FFFFFF"

        root.addView(TextView(this).apply {
            text = "Kaç Kamera Yayınlanacak?"
            textSize = 13f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, (12 * d).toInt(), 0, (6 * d).toInt())
        })

        val countRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val countBtns = mutableListOf<Button>()
        val camerasBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val dividerBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val activeUrlEdits = mutableListOf<EditText>()

        fun syncUrlsFromEdits() {
            for (i in activeUrlEdits.indices) {
                if (i < 4) slotUrls[i] = activeUrlEdits[i].text.toString().trim()
            }
        }

        fun updateCountButtonStyles() {
            for (i in 0 until 4) {
                val isSel = (i + 1) == selectedCount
                countBtns[i].background = roundedBg(if (isSel) Color.parseColor("#EA580C") else Color.parseColor("#CBD5E1"), 10f)
                countBtns[i].setTextColor(if (isSel) Color.WHITE else Color.parseColor("#1E293B"))
            }
            dividerBox.visibility = if (selectedCount > 1) View.VISIBLE else View.GONE
        }

        fun renderCameraInputs() {
            camerasBox.removeAllViews()
            activeUrlEdits.clear()

            if (selectedCount == 2) {
                if (slotPositions[0] !in setOf("top", "bottom")) slotPositions[0] = "top"
                if (slotPositions[1] !in setOf("top", "bottom") || slotPositions[1] == slotPositions[0]) {
                    slotPositions[1] = if (slotPositions[0] == "top") "bottom" else "top"
                }
            } else if (selectedCount >= 3) {
                val valid4 = listOf("top_left", "top_right", "bottom_left", "bottom_right")
                val used = mutableSetOf<String>()
                for (i in 0 until selectedCount) {
                    val mapped = when (slotPositions[i]) {
                        "top", "left" -> "top_left"
                        "bottom", "right" -> "bottom_right"
                        else -> slotPositions[i]
                    }
                    slotPositions[i] = if (mapped in valid4 && mapped !in used) mapped else valid4.first { it !in used }
                    used.add(slotPositions[i])
                }
            }

            val scaleOptions = listOf("Sığdır" to "fit", "Doldur" to "crop", "Yay" to "stretch")
            val oriOptions = listOf("↔️ Yatay" to "landscape", "↕️ Dikey" to "portrait")

            for (i in 0 until selectedCount) {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding((10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 12f * d
                        setColor(Color.parseColor("#F8FAFC"))
                        setStroke((1f * d).toInt().coerceAtLeast(1), Color.parseColor("#CBD5E1"))
                    }
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = (8 * d).toInt()
                    }
                }

                card.addView(TextView(this).apply {
                    text = "📹 Kamera ${i + 1} RTSP Linki:"
                    textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor("#0F172A"))
                })

                val urlRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                val edtUrl = EditText(this).apply {
                    hint = "rtsp://kullanici:sifre@ip:554/stream1"
                    inputType = InputType.TYPE_TEXT_VARIATION_URI
                    setSingleLine(true)
                    textSize = 13f
                    setText(slotUrls[i])
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
                activeUrlEdits.add(edtUrl)

                val qrSize = (36 * d).toInt()
                val btnQr = ImageButton(this).apply {
                    setImageResource(android.R.drawable.ic_menu_camera)
                    setColorFilter(Color.WHITE)
                    background = roundedBg(Color.parseColor("#0284C7"), 8f)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setPadding((6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt())
                    layoutParams = LinearLayout.LayoutParams(qrSize, qrSize).apply { leftMargin = (6 * d).toInt() }
                    setOnClickListener {
                        activeUrlInputField = edtUrl
                        urlQrLauncher.launch(ScanOptions().apply {
                            setPrompt("Kamera ${i + 1} RTSP QR kodunu okutun")
                            setBeepEnabled(true)
                            setOrientationLocked(false)
                        })
                    }
                }
                urlRow.addView(edtUrl); urlRow.addView(btnQr)
                card.addView(urlRow)

                if (selectedCount > 1) {
                    card.addView(TextView(this).apply {
                        text = "Ekrandaki Konumu:"
                        textSize = 11.5f; setTextColor(Color.parseColor("#475569"))
                        setPadding(0, (6 * d).toInt(), 0, (4 * d).toInt())
                    })

                    val posOptions: List<Pair<String, String>> = if (selectedCount == 2) {
                        listOf("Üst / Sol" to "top", "Alt / Sağ" to "bottom")
                    } else {
                        listOf(
                            "↖ Sol Üst" to "top_left",
                            "↗ Sağ Üst" to "top_right",
                            "↙ Sol Alt" to "bottom_left",
                            "↘ Sağ Alt" to "bottom_right"
                        )
                    }

                    fun buildPosRow(pairs: List<Pair<String, String>>): LinearLayout {
                        return LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                bottomMargin = (4 * d).toInt()
                            }
                            pairs.forEachIndexed { pIdx, (label, value) ->
                                val isSelected = slotPositions[i] == value
                                addView(Button(this@MainActivity).apply {
                                    text = label
                                    textSize = 11f
                                    isAllCaps = false
                                    typeface = Typeface.DEFAULT_BOLD
                                    setPadding(4, 0, 4, 0)
                                    background = roundedBg(if (isSelected) Color.parseColor("#0284C7") else Color.parseColor("#E2E8F0"), 8f)
                                    setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#334155"))
                                    layoutParams = LinearLayout.LayoutParams(0, (34 * d).toInt(), 1f).apply {
                                        if (pIdx < pairs.lastIndex) marginEnd = (6 * d).toInt()
                                    }
                                    setOnClickListener {
                                        syncUrlsFromEdits()
                                        val prev = slotPositions[i]
                                        for (other in 0 until selectedCount) {
                                            if (other != i && slotPositions[other] == value) {
                                                slotPositions[other] = prev
                                                break
                                            }
                                        }
                                        slotPositions[i] = value
                                        renderCameraInputs()
                                    }
                                })
                            }
                        }
                    }

                    if (selectedCount == 2) {
                        card.addView(buildPosRow(posOptions))
                    } else {
                        card.addView(buildPosRow(posOptions.subList(0, 2)))
                        card.addView(buildPosRow(posOptions.subList(2, 4)))
                    }
                }

                // Görünüm Biçimi (Sığdır / Doldur / Yay)
                card.addView(TextView(this).apply {
                    text = "Görünüm Biçimi:"
                    textSize = 11.5f; setTextColor(Color.parseColor("#475569"))
                    setPadding(0, (6 * d).toInt(), 0, (4 * d).toInt())
                })
                val scaleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                scaleOptions.forEachIndexed { sIdx, (label, value) ->
                    val isSel = slotScaleModes[i] == value
                    scaleRow.addView(Button(this).apply {
                        text = label
                        textSize = 11f
                        isAllCaps = false
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(4, 0, 4, 0)
                        background = roundedBg(if (isSel) Color.parseColor("#0D9488") else Color.parseColor("#E2E8F0"), 8f)
                        setTextColor(if (isSel) Color.WHITE else Color.parseColor("#334155"))
                        layoutParams = LinearLayout.LayoutParams(0, (32 * d).toInt(), 1f).apply {
                            if (sIdx < scaleOptions.lastIndex) marginEnd = (6 * d).toInt()
                        }
                        setOnClickListener {
                            syncUrlsFromEdits()
                            slotScaleModes[i] = value
                            renderCameraInputs()
                        }
                    })
                }
                card.addView(scaleRow)

                // Kamera Yönü (Yatay / Dikey)
                card.addView(TextView(this).apply {
                    text = "Kamera Yönü:"
                    textSize = 11.5f; setTextColor(Color.parseColor("#475569"))
                    setPadding(0, (6 * d).toInt(), 0, (4 * d).toInt())
                })
                val oriRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                oriOptions.forEachIndexed { oIdx, (label, value) ->
                    val isSel = slotOrientations[i] == value
                    oriRow.addView(Button(this).apply {
                        text = label
                        textSize = 11f
                        isAllCaps = false
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(4, 0, 4, 0)
                        background = roundedBg(if (isSel) Color.parseColor("#7C3AED") else Color.parseColor("#E2E8F0"), 8f)
                        setTextColor(if (isSel) Color.WHITE else Color.parseColor("#334155"))
                        layoutParams = LinearLayout.LayoutParams(0, (32 * d).toInt(), 1f).apply {
                            if (oIdx < oriOptions.lastIndex) marginEnd = (6 * d).toInt()
                        }
                        setOnClickListener {
                            syncUrlsFromEdits()
                            slotOrientations[i] = value
                            renderCameraInputs()
                        }
                    })
                }
                card.addView(oriRow)

                // Görüntü Aynalama
                card.addView(CheckBox(this).apply {
                    text = "🪞 Görüntüyü Aynala"
                    textSize = 12f
                    setTextColor(Color.parseColor("#0F172A"))
                    isChecked = slotMirrors[i]
                    setPadding(0, (4 * d).toInt(), 0, 0)
                    setOnCheckedChangeListener { _, checked ->
                        slotMirrors[i] = checked
                    }
                })

                camerasBox.addView(card)
            }
        }

        for (n in 1..4) {
            val b = Button(this).apply {
                text = "$n Kamera"
                textSize = 11.5f
                isAllCaps = false
                typeface = Typeface.DEFAULT_BOLD
                setPadding(4, 0, 4, 0)
                layoutParams = LinearLayout.LayoutParams(0, (38 * d).toInt(), 1f).apply {
                    if (n < 4) marginEnd = (6 * d).toInt()
                }
                setOnClickListener {
                    syncUrlsFromEdits()
                    selectedCount = n
                    updateCountButtonStyles()
                    renderCameraInputs()
                }
            }
            countBtns.add(b)
            countRow.addView(b)
        }
        root.addView(countRow)
        root.addView(camerasBox)

        val spThickness = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, rtspDividerThicknessLabels)
            val idx = rtspDividerThicknessValues.indexOf(existingItem?.rtspDividerThicknessDp ?: 2)
            setSelection(if (idx >= 0) idx else 1)
        }
        val colorRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val colorViews = mutableListOf<View>()
        fun refreshColorSwatches() {
            for (idx in rtspDividerColors.indices) {
                val hex = rtspDividerColors[idx].second
                val selected = hex.equals(selectedColorHex, ignoreCase = true)
                colorViews[idx].background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    setStroke(((if (selected) 3.5f else 1.2f) * d).toInt(), if (selected) Color.parseColor("#0284C7") else Color.parseColor("#94A3B8"))
                }
            }
        }
        rtspDividerColors.forEach { (name, hex) ->
            val swatch = View(this).apply {
                contentDescription = name
                layoutParams = LinearLayout.LayoutParams((32 * d).toInt(), (32 * d).toInt()).apply { marginEnd = (8 * d).toInt() }
                setOnClickListener {
                    selectedColorHex = hex
                    refreshColorSwatches()
                }
            }
            colorViews.add(swatch)
            colorRow.addView(swatch)
        }
        refreshColorSwatches()

        dividerBox.addView(TextView(this).apply {
            text = "Bölme Çizgisi Kalınlığı:"
            textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, (12 * d).toInt(), 0, (4 * d).toInt())
        })
        dividerBox.addView(spThickness)
        dividerBox.addView(TextView(this).apply {
            text = "Bölme Çizgisi Rengi:"
            textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, (8 * d).toInt(), 0, (6 * d).toInt())
        })
        dividerBox.addView(colorRow)
        root.addView(dividerBox)

        val edtDur = EditText(this).apply {
            hint = "0 = Sürekli Açık Kalır"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText((existingItem?.durationSec ?: 0).toString())
        }
        val edtWait = EditText(this).apply {
            hint = "Ara Bekleme (sn)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText((existingItem?.waitAfterSec ?: 0).toString())
        }
        val cbAudio = CheckBox(this).apply {
            text = "🔊 Kamera Sesini Aç"
            isChecked = existingItem?.rtspAudioEnabled ?: false
        }
        val spAnim = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, animOptions)
            val idx = animValues.indexOf(existingItem?.animation ?: "none")
            setSelection(if (idx >= 0) idx else animValues.lastIndex)
        }

        root.addView(TextView(this).apply { text = "Gösterim Süresi (sn) — 0 = Sürekli Açık Kalır:"; setPadding(0, (12 * d).toInt(), 0, 0); textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD })
        root.addView(edtDur)
        root.addView(TextView(this).apply { text = "Sonraki Medyaya Geçmeden Bekleme (sn):"; setPadding(0, (8 * d).toInt(), 0, 0); textSize = 12.5f })
        root.addView(edtWait)
        root.addView(cbAudio)
        root.addView(TextView(this).apply { text = "Giriş Animasyonu:"; setPadding(0, (8 * d).toInt(), 0, 0); textSize = 12.5f })
        root.addView(spAnim)

        updateCountButtonStyles()
        renderCameraInputs()

        val dlg = AlertDialog.Builder(this)
            .setTitle(if (isEdit) "📹 Kamera Yayınını Düzenle (RTSP)" else "📹 Kamera Yayını Ekle (RTSP)")
            .setView(scrollView)
            .setPositiveButton(if (isEdit) "Kaydet" else "Ekle ve Yayınla", null)
            .setNegativeButton("İptal", null)
            .create()

        dlg.setOnDismissListener { activeUrlInputField = null }
        dlg.setOnShowListener {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                syncUrlsFromEdits()
                val cameras = mutableListOf<RtspCameraSlot>()
                for (i in 0 until selectedCount) {
                    val u = slotUrls[i].trim()
                    if (u.isEmpty()) {
                        Toast.makeText(this, "Lütfen Kamera ${i + 1} için RTSP URL girin!", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    val normalizedUrl = if (u.contains("://")) u else "rtsp://$u"
                    val pos = if (selectedCount == 1) "full" else slotPositions[i]
                    cameras.add(RtspCameraSlot(normalizedUrl, pos, slotScaleModes[i], slotOrientations[i], slotMirrors[i]))
                }

                val title = edtTitle.text.toString().trim().ifEmpty {
                    if (selectedCount == 1) "Kamera Yayını (RTSP)" else "Kamera Yayını ($selectedCount Kamera)"
                }
                val dur = edtDur.text.toString().toIntOrNull() ?: 0
                val wait = edtWait.text.toString().toIntOrNull() ?: 0
                val anim = animValues[spAnim.selectedItemPosition]
                val thickDp = rtspDividerThicknessValues[spThickness.selectedItemPosition]
                val audioOn = cbAudio.isChecked

                if (isEdit && existingItem != null) {
                    existingItem.fileName = title
                    existingItem.durationSec = dur
                    existingItem.waitAfterSec = wait
                    existingItem.animation = anim
                    existingItem.rtspCameraCount = selectedCount
                    existingItem.rtspCameras = cameras
                    existingItem.rtspDividerThicknessDp = thickDp
                    existingItem.rtspDividerColor = selectedColorHex
                    existingItem.rtspAudioEnabled = audioOn
                } else {
                    playlist.add(
                        MediaItemModel(
                            id = System.currentTimeMillis().toString(),
                            fileName = title,
                            type = "rtsp",
                            durationSec = dur,
                            waitAfterSec = wait,
                            animation = anim,
                            rtspCameraCount = selectedCount,
                            rtspCameras = cameras,
                            rtspDividerThicknessDp = thickDp,
                            rtspDividerColor = selectedColorHex,
                            rtspAudioEnabled = audioOn
                        )
                    )
                }
                dlg.dismiss()
                syncPlaylistToMenuboard()
            }
        }
        dlg.show()
    }

    private fun roundedBg(colorInt: Int, radiusDp: Float = 12f): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * resources.displayMetrics.density
            setColor(colorInt)
        }
    }

    private fun circleBg(colorInt: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(colorInt)
        }
    }

    private fun cardBg(): GradientDrawable {
        val d = resources.displayMetrics.density
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 16f * d
            setColor(if (isDarkMode) Color.parseColor("#1E293B") else Color.parseColor("#FFFFFF"))
            setStroke((1f * d).toInt().coerceAtLeast(1), if (isDarkMode) Color.parseColor("#334155") else Color.parseColor("#E2E8F0"))
        }
    }

    private fun initThemeAndModernUi() {
        isDarkMode = getSharedPreferences("remote_prefs", Context.MODE_PRIVATE).getBoolean("dark_mode", false)
        val themeBtnId = resources.getIdentifier("btnThemeToggle", "id", packageName)
        if (themeBtnId != 0) {
            findViewById<TextView?>(themeBtnId)?.setOnClickListener {
                isDarkMode = !isDarkMode
                getSharedPreferences("remote_prefs", Context.MODE_PRIVATE).edit().putBoolean("dark_mode", isDarkMode).apply()
                applyAppTheme()
            }
        }
        applyAppTheme()
    }

    private fun applyAppTheme() {
        val bgMain = if (isDarkMode) Color.parseColor("#0F172A") else Color.parseColor("#F4F6F9")
        val bgSurface = if (isDarkMode) Color.parseColor("#1E293B") else Color.parseColor("#FFFFFF")
        val txtPrimary = if (isDarkMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        val txtMuted = if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
        val divColor = if (isDarkMode) Color.parseColor("#334155") else Color.parseColor("#E2E8F0")

        fun vById(name: String): View? {
            val id = resources.getIdentifier(name, "id", packageName)
            return if (id != 0) findViewById(id) else null
        }

        vById("rootLayout")?.setBackgroundColor(bgMain)
        vById("topHeaderBar")?.setBackgroundColor(bgSurface)
        vById("footerBar")?.setBackgroundColor(bgSurface)
        vById("bottomNavBar")?.setBackgroundColor(bgSurface)
        vById("bottomNavDivider")?.setBackgroundColor(divColor)
        txtActiveDeviceName.setTextColor(txtPrimary)
        (vById("btnSupportCall") as? TextView)?.setTextColor(txtMuted)
        cbSortByName?.setTextColor(txtPrimary)

        (vById("btnThemeToggle") as? TextView)?.apply {
            text = if (isDarkMode) "☀️" else "🌙"
            background = roundedBg(if (isDarkMode) Color.parseColor("#334155") else Color.parseColor("#F1F5F9"), 10f)
        }

        try {
            window.statusBarColor = bgSurface
            window.navigationBarColor = bgSurface
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.isAppearanceLightStatusBars = !isDarkMode
            insetsController.isAppearanceLightNavigationBars = !isDarkMode
        } catch (_: Exception) {}

        switchTab(currentTabIndex)
        refreshDisplayedDevices()
        if (::mediaAdapter.isInitialized) mediaAdapter.notifyDataSetChanged()
    }

    private fun injectDeviceFilterAndSortBar() {
        val parentLayout = rvDevices.parent as? LinearLayout ?: return
        val rvIdx = parentLayout.indexOfChild(rvDevices)
        if (rvIdx < 0) return

        val density = resources.displayMetrics.density
        val gapPx = (6 * density).toInt()
        val barHeightPx = (38 * density).toInt()

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = (2 * density).toInt()
                bottomMargin = (10 * density).toInt()
            }
        }

        val btnFilter = Button(this).apply {
            text = "🔽 Filtre"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedBg(Color.parseColor("#475569"), 10f)
            setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, barHeightPx).apply { marginEnd = gapPx }
            setOnClickListener { showDeviceFilterDialog() }
        }
        btnDeviceFilter = btnFilter

        val cbSort = CheckBox(this).apply {
            text = "Ada göre sırala"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            isChecked = sortDevicesByName
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = gapPx }
            setOnCheckedChangeListener { _, isChecked ->
                sortDevicesByName = isChecked
                getSharedPreferences("remote_prefs", Context.MODE_PRIVATE).edit().putBoolean("sort_devices_by_name", isChecked).apply()
                refreshDisplayedDevices()
            }
        }
        cbSortByName = cbSort

        val counter = TextView(this).apply {
            text = "0/0 Online"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#166534"))
            background = roundedBg(Color.parseColor("#DCFCE7"), 8f)
            setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        txtOnlineCounter = counter

        bar.addView(btnFilter)
        bar.addView(cbSort)
        bar.addView(counter)
        parentLayout.addView(bar, rvIdx)
    }

    private fun showDeviceFilterDialog() {
        val d = resources.displayMetrics.density
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((20 * d).toInt(), (14 * d).toInt(), (20 * d).toInt(), (8 * d).toInt())
        }

        val cbHideOffline = CheckBox(this).apply {
            text = "Çevrimdışı cihazları gizle"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            isChecked = filterHideOffline
        }

        val oriLabels = arrayOf("Tüm Ekranlar", "📱 Sadece Dikey (9:16)", "📺 Sadece Yatay TV (16:9)")
        val oriValues = arrayOf("all", "portrait", "landscape")
        val spOrientation = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, oriLabels)
            val idx = oriValues.indexOf(filterOrientation)
            setSelection(if (idx >= 0) idx else 0)
        }

        val offlineCount = deviceList.count { !it.isOnline }
        val btnClearOffline = Button(this).apply {
            text = "🧹 Çevrimdışı Kayıtları Temizle ($offlineCount)"
            textSize = 12.5f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = roundedBg(if (offlineCount > 0) Color.parseColor("#DC2626") else Color.parseColor("#94A3B8"), 10f)
            isEnabled = offlineCount > 0
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (42 * d).toInt()).apply {
                topMargin = (14 * d).toInt()
            }
        }

        layout.addView(cbHideOffline)
        layout.addView(TextView(this).apply {
            text = "Ekran Yönüne Göre Filtrele:"
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, (12 * d).toInt(), 0, (4 * d).toInt())
        })
        layout.addView(spOrientation)
        layout.addView(btnClearOffline)

        val dlg = AlertDialog.Builder(this)
            .setTitle("🔽 Cihaz Filtreleri")
            .setView(layout)
            .setPositiveButton("Uygula") { _, _ ->
                filterHideOffline = cbHideOffline.isChecked
                filterOrientation = oriValues[spOrientation.selectedItemPosition]
                getSharedPreferences("remote_prefs", Context.MODE_PRIVATE).edit()
                    .putBoolean("filter_hide_offline", filterHideOffline)
                    .putString("filter_orientation", filterOrientation)
                    .apply()
                refreshDisplayedDevices()
            }
            .setNeutralButton("Sıfırla") { _, _ ->
                filterHideOffline = false
                filterOrientation = "all"
                getSharedPreferences("remote_prefs", Context.MODE_PRIVATE).edit()
                    .putBoolean("filter_hide_offline", false)
                    .putString("filter_orientation", "all")
                    .apply()
                refreshDisplayedDevices()
            }
            .setNegativeButton("İptal", null)
            .create()

        btnClearOffline.setOnClickListener {
            dlg.dismiss()
            clearOfflineDevices()
        }
        dlg.show()
    }

    private fun refreshDisplayedDevices() {
        val onlineCount = deviceList.count { it.isOnline }
        val totalCount = deviceList.size

        txtOnlineCounter?.apply {
            text = "$onlineCount/$totalCount Online"
            if (onlineCount > 0) {
                setTextColor(if (isDarkMode) Color.parseColor("#86EFAC") else Color.parseColor("#166534"))
                background = roundedBg(if (isDarkMode) Color.parseColor("#14532D") else Color.parseColor("#DCFCE7"), 8f)
            } else {
                setTextColor(if (isDarkMode) Color.parseColor("#FCA5A5") else Color.parseColor("#991B1B"))
                background = roundedBg(if (isDarkMode) Color.parseColor("#7F1D1D") else Color.parseColor("#FEE2E2"), 8f)
            }
        }

        var activeFilters = 0
        if (filterHideOffline) activeFilters++
        if (filterOrientation != "all") activeFilters++

        btnDeviceFilter?.apply {
            text = if (activeFilters > 0) "🔽 Filtre ($activeFilters)" else "🔽 Filtre"
            background = roundedBg(
                if (activeFilters > 0) Color.parseColor("#0284C7")
                else if (isDarkMode) Color.parseColor("#334155")
                else Color.parseColor("#475569"),
                10f
            )
        }

        val filtered = deviceList.filter { dev ->
            val okOnline = !filterHideOffline || dev.isOnline
            val devOri = if (dev.orientation == "landscape") "landscape" else "portrait"
            val okOri = filterOrientation == "all" || devOri == filterOrientation
            okOnline && okOri
        }

        displayedDeviceList.clear()
        if (sortDevicesByName) {
            displayedDeviceList.addAll(filtered.sortedBy { it.nameTag.lowercase(java.util.Locale("tr", "TR")) })
        } else {
            displayedDeviceList.addAll(filtered.sortedByDescending { it.isOnline })
        }

        if (::deviceAdapter.isInitialized) deviceAdapter.notifyDataSetChanged()
    }

    private fun clearOfflineDevices() {
        val offlineCount = deviceList.count { !it.isOnline }
        if (offlineCount == 0) {
            Toast.makeText(this, "Temizlenecek çevrimdışı cihaz yok.", Toast.LENGTH_SHORT).show()
            return
        }
        deviceList.removeAll { !it.isOnline }
        if (activeDevice != null && deviceList.none { it.id == activeDevice?.id }) {
            activeDevice = deviceList.firstOrNull()
            if (activeDevice != null) {
                selectDevice(activeDevice!!)
            } else {
                txtActiveDeviceName.text = "Seçili Cihaz Yok"
                updateConnectionUi(false)
                playlist.clear()
                mediaAdapter.notifyDataSetChanged()
            }
        }
        saveDevices()
        refreshDisplayedDevices()
        Toast.makeText(this, "🧹 $offlineCount çevrimdışı cihaz temizlendi.", Toast.LENGTH_SHORT).show()
    }

    private fun showShareMediaDialog(item: MediaItemModel) {
        val sourceDevice = activeDevice ?: return
        val otherOnlineDevices = deviceList.filter { it.isOnline && it.id != sourceDevice.id }
        if (otherOnlineDevices.isEmpty()) {
            Toast.makeText(this, "Paylaşılacak başka online Menuboard bulunamadı!", Toast.LENGTH_SHORT).show()
            return
        }

        val labels = otherOnlineDevices.map { "${it.nameTag} (${it.host})" }.toTypedArray()
        val checked = BooleanArray(otherOnlineDevices.size) { true }

        AlertDialog.Builder(this)
            .setTitle("📤 Menuboardlar Arası Paylaş")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("Gönder") { _, _ ->
                val selectedHosts = mutableListOf<String>()
                for (i in otherOnlineDevices.indices) {
                    if (checked[i]) selectedHosts.add(otherOnlineDevices[i].host)
                }
                if (selectedHosts.isEmpty()) {
                    Toast.makeText(this, "En az bir hedef cihaz seçin!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                Toast.makeText(this, "📤 '${item.fileName}' ${selectedHosts.size} cihaza gönderiliyor...", Toast.LENGTH_SHORT).show()
                val payload = mapOf("item" to item, "targets" to selectedHosts)
                httpClient.newCall(
                    Request.Builder()
                        .url("http://${sourceDevice.host}/api/share")
                        .post(gson.toJson(payload).toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull()))
                        .build()
                ).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread { Toast.makeText(this@MainActivity, "Paylaşım sırasında bağlantı hatası!", Toast.LENGTH_LONG).show() }
                    }
                    override fun onResponse(call: Call, response: Response) {
                        val body = response.body?.string() ?: "{}"
                        val ok = response.isSuccessful
                        response.close()
                        val sent = try { JSONObject(body).optInt("sent", 0) } catch (_: Exception) { 0 }
                        runOnUiThread {
                            if (ok) Toast.makeText(this@MainActivity, "✅ $sent / ${selectedHosts.size} Menuboard'a paylaşıldı!", Toast.LENGTH_LONG).show()
                            else Toast.makeText(this@MainActivity, "Paylaşım başarısız (Kaynak cihaz güncel olmalı).", Toast.LENGTH_LONG).show()
                        }
                    }
                })
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1048576L -> "${bytes / 1024L} KB"
            bytes < 1073741824L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0)
            else -> String.format(java.util.Locale.US, "%.2f GB", bytes / 1073741824.0)
        }
    }

    private fun formatDurationSec(sec: Int): String {
        if (sec <= 0) return ""
        val m = sec / 60
        val r = sec % 60
        return if (m > 0) "${m}dk ${String.format(java.util.Locale.US, "%02d", r)}sn" else "${r}sn"
    }

    private fun hideLegacyMediaParamInputs() {
        val protectedViews = setOf<View>(btnToggleScreenShare, btnPickMedia, recyclerViewPlaylist)
        fun containsProtected(vg: ViewGroup): Boolean {
            for (i in 0 until vg.childCount) {
                val c = vg.getChildAt(i)
                if (c in protectedViews) return true
                if (c is ViewGroup && containsProtected(c)) return true
            }
            return false
        }
        listOf<View>(edtDuration, edtWaitAfter, spinnerAnim).forEach { v ->
            v.visibility = View.GONE
            val p = v.parent as? ViewGroup
            if (p != null && p != panelTabMedia && !containsProtected(p)) p.visibility = View.GONE
            else if (p != null) {
                val idx = p.indexOfChild(v)
                if (idx > 0) {
                    val prev = p.getChildAt(idx - 1)
                    if (prev is TextView && prev !is Button) prev.visibility = View.GONE
                }
            }
        }
    }

    private fun showUploadMediaDialog() {
        pendingUploadMediaUri = null
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(50, 30, 50, 15) }
        val btnChooseFile = Button(this).apply {
            text = "📂 Telefonundan Medya Seç"; isAllCaps = false; textSize = 13.5f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#0284C7"), 12f)
            setOnClickListener { pickMediaLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"; putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*")) }) }
        }
        val txtSelected = TextView(this).apply { text = "Henüz fotoğraf veya video seçilmedi"; textSize = 12.5f; setTextColor(Color.parseColor("#666666")); setPadding(0, 12, 0, 16) }
        activeUploadFileLabel = txtSelected
        val edtDur = EditText(this).apply { hint = "Süre (0 = video tamamı, resim için 10)"; inputType = InputType.TYPE_CLASS_NUMBER; setText("10") }
        activeUploadDurEdit = edtDur
        val edtWait = EditText(this).apply { hint = "Ara Bekleme (sn)"; inputType = InputType.TYPE_CLASS_NUMBER; setText("0") }
        val spAnim = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, animOptions) }
        activeUploadAnimSpinner = spAnim

        layout.addView(btnChooseFile); layout.addView(txtSelected)
        layout.addView(TextView(this).apply { text = "Oynatma Süresi (sn):" }); layout.addView(edtDur)
        layout.addView(TextView(this).apply { text = "Ara Bekleme (sn):"; setPadding(0, 10, 0, 0) }); layout.addView(edtWait)
        layout.addView(TextView(this).apply { text = "Giriş Animasyonu:"; setPadding(0, 10, 0, 0) }); layout.addView(spAnim)

        val dlg = AlertDialog.Builder(this).setTitle("📁 Medya Yükle").setView(layout).setPositiveButton("Yükle", null).setNegativeButton("İptal", null).create()
        dlg.setOnDismissListener { activeUploadFileLabel = null; activeUploadDurEdit = null; activeUploadAnimSpinner = null }
        dlg.setOnShowListener {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val selectedUri = pendingUploadMediaUri
                if (selectedUri == null) { Toast.makeText(this, "Lütfen önce telefonunuzdan bir fotoğraf veya video seçin!", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                val dur = edtDur.text.toString().toIntOrNull() ?: 0
                val wait = edtWait.text.toString().toIntOrNull() ?: 0
                val anim = animValues[spAnim.selectedItemPosition]
                dlg.dismiss(); uploadMediaFile(selectedUri, dur, wait, anim)
            }
        }
        dlg.show()
    }

    private fun handleLockedSefimTabClick() {
        if (isSefimUnlocked) { switchTab(2); return }
        val now = System.currentTimeMillis()
        if (now - lastSefimTapMs > 3000L) sefimTapCount = 0
        sefimTapCount++; lastSefimTapMs = now
        if (sefimTapCount >= 5) { sefimTapCount = 0; showSefimPinDialog() }
        else Toast.makeText(this, "Geliştirme aşamasında", Toast.LENGTH_SHORT).show()
    }

    private fun showSefimPinDialog() {
        val edtPin = EditText(this).apply { hint = "PIN Kodu"; inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD; gravity = Gravity.CENTER; textSize = 18f }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(60, 30, 60, 10); addView(edtPin) }
        AlertDialog.Builder(this).setTitle("🔒 Geliştirici Erişimi").setMessage("Devam etmek için PIN kodunu giriniz:").setView(container)
            .setPositiveButton("Giriş") { _, _ ->
                if (edtPin.text.toString().trim() == "2228") { isSefimUnlocked = true; tabSefim?.text = "🍽️ 🔓"; switchTab(2); Toast.makeText(this, "Erişim açıldı!", Toast.LENGTH_SHORT).show() }
                else Toast.makeText(this, "Hatalı PIN!", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("İptal", null).show()
    }

    private fun injectAddUrlButton() {
        val parentLayout = btnPickMedia.parent as? LinearLayout ?: return
        val pickIdx = parentLayout.indexOfChild(btnPickMedia)
        if (pickIdx < 0) return

        val density = resources.displayMetrics.density
        val gapPx = (6 * density).toInt()
        val btnHeightPx = (44 * density).toInt()
        parentLayout.removeView(btnPickMedia)

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = (6 * density).toInt(); bottomMargin = (4 * density).toInt() }
        }
        btnPickMedia.apply {
            text = "📁 Medya"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; isAllCaps = false; setPadding(4, 0, 4, 0)
            background = roundedBg(Color.parseColor("#0284C7"), 12f)
            layoutParams = LinearLayout.LayoutParams(0, btnHeightPx, 1f).apply { marginEnd = gapPx }
        }
        val btnAddUrl = Button(this).apply {
            text = "🌐 URL"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; isAllCaps = false; setTextColor(Color.WHITE)
            background = roundedBg(Color.parseColor("#0D9488"), 12f); setPadding(4, 0, 4, 0)
            layoutParams = LinearLayout.LayoutParams(0, btnHeightPx, 1f).apply { marginEnd = gapPx }
            setOnClickListener {
                if (activeDevice == null) { Toast.makeText(this@MainActivity, "Lütfen önce bir Menuboard seçin!", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                showUrlConfigDialog(existingItem = null)
            }
        }
        val btnAddInstagram = Button(this).apply {
            text = "📸 Instagram"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; isAllCaps = false; setTextColor(Color.WHITE)
            background = roundedBg(Color.parseColor("#DB2777"), 12f); setPadding(4, 0, 4, 0)
            layoutParams = LinearLayout.LayoutParams(0, btnHeightPx, 1.15f)
            setOnClickListener {
                if (activeDevice == null) { Toast.makeText(this@MainActivity, "Lütfen önce bir Menuboard seçin!", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                checkInstagramStatusAndOpenDialog(existingItem = null)
            }
        }
        actionRow.addView(btnPickMedia); actionRow.addView(btnAddUrl); actionRow.addView(btnAddInstagram)
        parentLayout.addView(actionRow, pickIdx.coerceAtMost(parentLayout.childCount))
    }

    private fun checkInstagramStatusAndOpenDialog(existingItem: MediaItemModel?) {
        val host = activeDevice?.host ?: return
        httpClient.newCall(Request.Builder().url("http://$host/api/instagram/status").build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { showInstagramConfigDialog(existingItem, false) } }
            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: "{}"; response.close()
                val active = try { JSONObject(body).optBoolean("active", false) } catch (_: Exception) { false }
                runOnUiThread { showInstagramConfigDialog(existingItem, active) }
            }
        })
    }

    private fun showInstagramConfigDialog(existingItem: MediaItemModel?, initialSessionActive: Boolean) {
        val isEdit = existingItem != null
        val igFilterLabels = arrayOf("Tümü (Fotoğraf + Video)", "Sadece Fotoğraflar", "Sadece Videolar")
        val igFilterValues = arrayOf("all", "photo", "video")
        val scrollView = ScrollView(this)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(45, 30, 45, 15) }
        scrollView.addView(layout)

        val txtSessionStatus = TextView(this).apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setPadding(0, 0, 0, 12) }
        val edtUsername = EditText(this).apply { hint = "Instagram Kullanıcı Adı (Örn: ornekrestoran)"; setSingleLine(true); setText(existingItem?.fileName ?: "") }
        val spFilter = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, igFilterLabels); val idx = igFilterValues.indexOf(existingItem?.igMediaFilter ?: "all"); if (idx >= 0) setSelection(idx) }
        val cbUntilEnd = CheckBox(this).apply { text = "Tüm medyalar bitene kadar oynatmaya devam et"; isChecked = existingItem?.scrollUntilEnd ?: true }
        val cbAudio = CheckBox(this).apply { text = "🔊 Videoları Sesli Oynat"; isChecked = existingItem?.igAudioEnabled ?: false }
        val edtDur = EditText(this).apply { hint = "Oynatma Süresi (sn)"; inputType = InputType.TYPE_CLASS_NUMBER; setText((existingItem?.durationSec ?: 60).toString()) }
        val edtSlideSec = EditText(this).apply { hint = "Fotoğraf Başına Süre (sn)"; inputType = InputType.TYPE_CLASS_NUMBER; setText((existingItem?.igSlideSec ?: 8).toString()) }
        val spAnim = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, animOptions); val idx = animValues.indexOf(existingItem?.animation ?: "fade"); if (idx >= 0) setSelection(idx) }

        val formContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@MainActivity).apply { text = "Instagram Kullanıcı Adı:"; typeface = Typeface.DEFAULT_BOLD; setPadding(0, 12, 0, 0) }); addView(edtUsername)
            addView(TextView(this@MainActivity).apply { text = "Medya Filtresi:"; setPadding(0, 10, 0, 0) }); addView(spFilter)
            addView(cbUntilEnd); addView(cbAudio)
            addView(TextView(this@MainActivity).apply { text = "Şu Kadar Saniye Oynat:"; setPadding(0, 8, 0, 0) }); addView(edtDur)
            addView(TextView(this@MainActivity).apply { text = "Fotoğraf Başına Bekleme Süresi (sn):"; setPadding(0, 8, 0, 0) }); addView(edtSlideSec)
            addView(TextView(this@MainActivity).apply { text = "Giriş Animasyonu:"; setPadding(0, 8, 0, 0) }); addView(spAnim)
        }

        fun updateSessionUi(active: Boolean) {
            if (active) { txtSessionStatus.text = "🟢 Menuboard Instagram Oturumu: AKTİF"; txtSessionStatus.setTextColor(Color.parseColor("#2E7D32")); formContainer.visibility = View.VISIBLE }
            else { txtSessionStatus.text = "🔴 Menuboard Instagram Oturumu: YOK (Önce oturum açın)"; txtSessionStatus.setTextColor(Color.parseColor("#D32F2F")); formContainer.visibility = View.GONE }
        }
        updateSessionUi(initialSessionActive)

        val btnLoginIg = Button(this).apply {
            text = if (initialSessionActive) "🔄 Instagram Oturumunu Yenile" else "🔑 Instagram Oturumu Aç"
            isAllCaps = false; setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#DB2777"), 12f)
            setOnClickListener { openInstagramLoginAndSyncCookie { ok -> if (ok) { text = "🔄 Instagram Oturumunu Yenile"; updateSessionUi(true) } } }
        }
        layout.addView(txtSessionStatus); layout.addView(btnLoginIg); layout.addView(formContainer)

        AlertDialog.Builder(this).setTitle(if (isEdit) "📸 Instagram Ayarlarını Düzenle" else "📸 Instagram Ekle").setView(scrollView)
            .setPositiveButton(if (isEdit) "Kaydet" else "Ekle ve Yayınla") { _, _ ->
                val user = edtUsername.text.toString().trim()
                if (user.isEmpty()) { Toast.makeText(this, "Lütfen kullanıcı adı girin!", Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                val dur = edtDur.text.toString().toIntOrNull() ?: 60; val slideSec = edtSlideSec.text.toString().toIntOrNull() ?: 8
                val filter = igFilterValues[spFilter.selectedItemPosition]; val untilEnd = cbUntilEnd.isChecked; val audioOn = cbAudio.isChecked; val anim = animValues[spAnim.selectedItemPosition]
                if (isEdit && existingItem != null) {
                    existingItem.fileName = user; existingItem.durationSec = dur; existingItem.scrollUntilEnd = untilEnd
                    existingItem.igMediaFilter = filter; existingItem.igSlideSec = slideSec; existingItem.animation = anim; existingItem.igAudioEnabled = audioOn
                } else {
                    playlist.add(MediaItemModel(id = System.currentTimeMillis().toString(), fileName = user, type = "instagram", durationSec = dur, waitAfterSec = 0, animation = anim, scrollUntilEnd = untilEnd, igMediaFilter = filter, igSlideSec = slideSec, igAudioEnabled = audioOn))
                }
                syncPlaylistToMenuboard()
            }.setNegativeButton("İptal", null).show()
    }

    private fun openInstagramLoginAndSyncCookie(onResult: (Boolean) -> Unit) {
        val host = activeDevice?.host ?: return
        var loginDialog: AlertDialog? = null; var synced = false
        val webView = WebView(this).apply {
            isFocusable = true; isFocusableInTouchMode = true; settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            val cm = CookieManager.getInstance(); cm.setAcceptCookie(true); cm.setAcceptThirdPartyCookies(this, true)
            setOnTouchListener { v, event -> if ((event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_UP) && !v.hasFocus()) v.requestFocus(); false }
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (synced) return
                    val cookies = CookieManager.getInstance().getCookie("https://www.instagram.com") ?: ""
                    if (cookies.contains("sessionid=")) {
                        synced = true
                        val payload = JSONObject().apply { put("cookie", cookies); put("userAgent", settings.userAgentString ?: "") }.toString()
                        httpClient.newCall(Request.Builder().url("http://$host/api/instagram/cookie").post(payload.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())).build()).enqueue(object : Callback {
                            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Oturum Menuboard'a aktarılamadı!", Toast.LENGTH_LONG).show(); onResult(false) } }
                            override fun onResponse(call: Call, response: Response) {
                                val ok = response.isSuccessful; response.close()
                                runOnUiThread { loginDialog?.dismiss(); Toast.makeText(this@MainActivity, "Instagram oturumu aktarıldı!", Toast.LENGTH_LONG).show(); onResult(ok) }
                            }
                        })
                    }
                }
            }
            loadUrl("https://www.instagram.com/accounts/login/")
        }
        val container = FrameLayout(this).apply { layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1200); addView(webView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1200)) }
        loginDialog = AlertDialog.Builder(this).setTitle("🔑 Instagram Giriş").setView(container).setNegativeButton("Kapat", null).create()
        loginDialog.setOnShowListener {
            loginDialog?.window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
            loginDialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            webView.requestFocus()
        }
        loginDialog.show()
    }

    private fun showUrlConfigDialog(existingItem: MediaItemModel?) {
        val isEdit = existingItem != null
        val density = resources.displayMetrics.density
        val scrollView = ScrollView(this)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(45, 30, 45, 15) }
        scrollView.addView(layout)

        val urlRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val edtUrl = EditText(this).apply { hint = "Örn: https://www.ornekmenu.com"; inputType = InputType.TYPE_TEXT_VARIATION_URI; setSingleLine(true); setText(existingItem?.fileName ?: ""); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        activeUrlInputField = edtUrl
        val qrBtnSize = (38 * density).toInt()
        val btnScanUrlQr = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_camera); setColorFilter(Color.WHITE); background = roundedBg(Color.parseColor("#0284C7"), 10f)
            scaleType = ImageView.ScaleType.CENTER_INSIDE; setPadding((6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(qrBtnSize, qrBtnSize).apply { leftMargin = (8 * density).toInt() }
            setOnClickListener { urlQrLauncher.launch(ScanOptions().apply { setPrompt("URL içeren QR kodu kameraya gösterin"); setBeepEnabled(true); setOrientationLocked(false) }) }
        }
        urlRow.addView(edtUrl); urlRow.addView(btnScanUrlQr)

        val edtDur = EditText(this).apply { hint = "Ekranda Kalma Süresi (sn)"; inputType = InputType.TYPE_CLASS_NUMBER; setText((existingItem?.durationSec ?: 20).toString()) }
        val edtWait = EditText(this).apply { hint = "Sonraki Medyaya Geçmeden Bekleme (sn)"; inputType = InputType.TYPE_CLASS_NUMBER; setText((existingItem?.waitAfterSec ?: 0).toString()) }
        val spAnim = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, animOptions); val idx = animValues.indexOf(existingItem?.animation ?: "fade"); if (idx >= 0) setSelection(idx) }
        val cbAutoScroll = CheckBox(this).apply { text = "Otomatik Aşağı Kaydır"; isChecked = existingItem?.autoScroll ?: true }
        val cbScrollEnd = CheckBox(this).apply { text = "Sayfa Bitimine Kadar Aşağı Kaydır"; isChecked = existingItem?.scrollUntilEnd ?: false; setOnCheckedChangeListener { _, checked -> if (checked) cbAutoScroll.isChecked = true } }
        val cbFixedHeader = CheckBox(this).apply { text = "Üst başlık / menü çubuğu sabit kalsın"; isChecked = existingItem?.webFixedHeader ?: false }
        val edtFixedSelector = EditText(this).apply { hint = "Özel CSS Seçici (Boş = Otomatik)"; textSize = 12.5f; setSingleLine(true); setText(existingItem?.webFixedSelector ?: "") }
        val cbFixedHeaderText = CheckBox(this).apply { text = "Sabit üst metin ayarla"; isChecked = existingItem?.webFixedHeaderTextEnabled ?: false; textSize = 13f }
        val edtFixedHeaderText = EditText(this).apply {
            hint = "Örn: FİYATLARIMIZA KDV DAHİLDİR (Maks. 50 krk)"; textSize = 12.5f; setSingleLine(true)
            filters = arrayOf(InputFilter.LengthFilter(50)); setText(existingItem?.webFixedHeaderText ?: "")
            visibility = if (cbFixedHeaderText.isChecked) View.VISIBLE else View.GONE
        }
        cbFixedHeaderText.setOnCheckedChangeListener { _, checked -> edtFixedHeaderText.visibility = if (checked) View.VISIBLE else View.GONE }
        val fixedSelectorContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = if (cbFixedHeader.isChecked) View.VISIBLE else View.GONE; setPadding(24, 2, 0, 8)
            addView(cbFixedHeaderText); addView(edtFixedHeaderText)
            addView(TextView(this@MainActivity).apply { text = "Özel Sabitlenecek Alan (İsteğe Bağlı CSS Seçici):"; textSize = 11.5f; setPadding(0, 6, 0, 0) }); addView(edtFixedSelector)
        }
        cbFixedHeader.setOnCheckedChangeListener { _, checked -> fixedSelectorContainer.visibility = if (checked) View.VISIBLE else View.GONE }

        val spScrollSpeed = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, scrollSpeedLabels); val idx = scrollSpeedValues.indexOf(existingItem?.webScrollSpeed ?: "medium"); setSelection(if (idx >= 0) idx else 2) }
        val spZoom = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, webZoomLabels); val idx = webZoomValues.indexOf(existingItem?.webZoomPercent ?: 100); setSelection(if (idx >= 0) idx else 8) }
        val spFontFamily = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, webFontFamilyLabels); val idx = webFontFamilyValues.indexOf(existingItem?.webFontFamily ?: "default"); setSelection(if (idx >= 0) idx else 0) }
        val spFontSize = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, webFontSizeLabels); val idx = webFontSizeValues.indexOf(existingItem?.webFontSizePercent ?: 0); setSelection(if (idx >= 0) idx else 0) }
        val spImageScale = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, webImageScaleLabels); val idx = webImageScaleValues.indexOf(existingItem?.webImageScalePercent ?: 100); setSelection(if (idx >= 0) idx else 2) }
        val cbBoldHeaders = CheckBox(this).apply { text = "Sayfadaki Başlıkları Kalın (Bold) Yap"; isChecked = existingItem?.webBoldHeaders ?: false }
        val cbShowQr = CheckBox(this).apply { text = "Sayfa Linkini QR Kod Olarak Göster"; isChecked = existingItem?.showQr ?: false }
        val spQrCorner = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, qrCornerLabels); val idx = qrCornerValues.indexOf(existingItem?.qrCorner ?: "bottom_right"); if (idx >= 0) setSelection(idx) }
        val spQrSize = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, qrSizeLabels); val idx = qrSizeValues.indexOf(existingItem?.qrSizeDp ?: 150); setSelection(if (idx >= 0) idx else 2) }
        val spQrBorder = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, qrBorderLabels); val idx = qrBorderValues.indexOf(existingItem?.qrBorderDp ?: 8); setSelection(if (idx >= 0) idx else 2) }
        val qrOptionsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = if (cbShowQr.isChecked) View.VISIBLE else View.GONE; setPadding(24, 6, 0, 6)
            addView(TextView(this@MainActivity).apply { text = "QR Kod Köşesi:"; textSize = 12f }); addView(spQrCorner)
            addView(TextView(this@MainActivity).apply { text = "QR Kod Boyutu:"; textSize = 12f; setPadding(0, 8, 0, 0) }); addView(spQrSize)
            addView(TextView(this@MainActivity).apply { text = "QR Beyaz Çerçeve Genişliği:"; textSize = 12f; setPadding(0, 8, 0, 0) }); addView(spQrBorder)
        }
        cbShowQr.setOnCheckedChangeListener { _, isChecked -> qrOptionsContainer.visibility = if (isChecked) View.VISIBLE else View.GONE }

        layout.addView(TextView(this).apply { text = "Web Sayfası URL Adresi:"; typeface = Typeface.DEFAULT_BOLD }); layout.addView(urlRow)
        layout.addView(TextView(this).apply { text = "Gösterim Süresi (saniye):"; setPadding(0, 12, 0, 0) }); layout.addView(edtDur)
        layout.addView(TextView(this).apply { text = "İki Medya Arası Bekleme (saniye):"; setPadding(0, 10, 0, 0) }); layout.addView(edtWait)
        layout.addView(TextView(this).apply { text = "Giriş Animasyonu:"; setPadding(0, 10, 0, 0) }); layout.addView(spAnim)
        layout.addView(cbAutoScroll); layout.addView(cbScrollEnd); layout.addView(cbFixedHeader); layout.addView(fixedSelectorContainer)
        layout.addView(TextView(this).apply { text = "Aşağı Kaydırma Hızı:"; setPadding(0, 8, 0, 0); typeface = Typeface.DEFAULT_BOLD }); layout.addView(spScrollSpeed)
        layout.addView(TextView(this).apply { text = "Sayfa Ölçeklendirme (Zoom):"; setPadding(0, 12, 0, 0); typeface = Typeface.DEFAULT_BOLD }); layout.addView(spZoom)
        layout.addView(TextView(this).apply { text = "Web Yazı Tipi (Türkçe Uyumlu Fontlar):"; setPadding(0, 12, 0, 0); typeface = Typeface.DEFAULT_BOLD }); layout.addView(spFontFamily)
        layout.addView(TextView(this).apply { text = "Web Yazı Boyutu:"; setPadding(0, 10, 0, 0); typeface = Typeface.DEFAULT_BOLD }); layout.addView(spFontSize)
        layout.addView(TextView(this).apply { text = "Web Görsel Boyutu:"; setPadding(0, 10, 0, 0); typeface = Typeface.DEFAULT_BOLD }); layout.addView(spImageScale)
        layout.addView(cbBoldHeaders); layout.addView(cbShowQr); layout.addView(qrOptionsContainer)

        AlertDialog.Builder(this).setTitle(if (isEdit) "🌐 URL Ayarlarını Düzenle" else "🌐 Yeni URL Ekle").setView(scrollView)
            .setPositiveButton(if (isEdit) "Kaydet" else "Ekle ve Yayınla") { _, _ ->
                var rawUrl = edtUrl.text.toString().trim()
                if (rawUrl.isEmpty()) { Toast.makeText(this, "Lütfen geçerli bir URL girin!", Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) rawUrl = "https://$rawUrl"
                val dur = edtDur.text.toString().toIntOrNull() ?: 20; val wait = edtWait.text.toString().toIntOrNull() ?: 0
                val anim = animValues[spAnim.selectedItemPosition]; val autoScroll = cbAutoScroll.isChecked || cbScrollEnd.isChecked; val scrollEnd = cbScrollEnd.isChecked
                val fixedHeader = cbFixedHeader.isChecked; val fixedSelector = edtFixedSelector.text.toString().trim()
                val fixedHeaderTextEnabled = fixedHeader && cbFixedHeaderText.isChecked; val fixedHeaderText = edtFixedHeaderText.text.toString().trim().take(50)
                val scrollSpeed = scrollSpeedValues[spScrollSpeed.selectedItemPosition]; val zoomPct = webZoomValues[spZoom.selectedItemPosition]
                val fontFam = webFontFamilyValues[spFontFamily.selectedItemPosition]; val fontSz = webFontSizeValues[spFontSize.selectedItemPosition]
                val imgScale = webImageScaleValues[spImageScale.selectedItemPosition]; val boldHdr = cbBoldHeaders.isChecked
                val showQr = cbShowQr.isChecked; val qrCorner = qrCornerValues[spQrCorner.selectedItemPosition]; val qrSize = qrSizeValues[spQrSize.selectedItemPosition]; val qrBorder = qrBorderValues[spQrBorder.selectedItemPosition]

                if (isEdit && existingItem != null) {
                    existingItem.fileName = rawUrl; existingItem.durationSec = dur; existingItem.waitAfterSec = wait; existingItem.animation = anim
                    existingItem.autoScroll = autoScroll; existingItem.scrollUntilEnd = scrollEnd; existingItem.webFixedHeader = fixedHeader; existingItem.webFixedSelector = fixedSelector
                    existingItem.webFixedHeaderTextEnabled = fixedHeaderTextEnabled; existingItem.webFixedHeaderText = fixedHeaderText; existingItem.webScrollSpeed = scrollSpeed
                    existingItem.webZoomPercent = zoomPct; existingItem.webFontFamily = fontFam; existingItem.webFontSizePercent = fontSz; existingItem.webImageScalePercent = imgScale
                    existingItem.webBoldHeaders = boldHdr; existingItem.showQr = showQr; existingItem.qrCorner = qrCorner; existingItem.qrSizeDp = qrSize; existingItem.qrBorderDp = qrBorder
                } else {
                    playlist.add(MediaItemModel(id = System.currentTimeMillis().toString(), fileName = rawUrl, type = "web", durationSec = dur, waitAfterSec = wait, animation = anim, autoScroll = autoScroll, scrollUntilEnd = scrollEnd, webScrollSpeed = scrollSpeed, showQr = showQr, qrCorner = qrCorner, qrSizeDp = qrSize, qrBorderDp = qrBorder, webZoomPercent = zoomPct, webFontFamily = fontFam, webFontSizePercent = fontSz, webBoldHeaders = boldHdr, webImageScalePercent = imgScale, webFixedHeader = fixedHeader, webFixedSelector = fixedSelector, webFixedHeaderTextEnabled = fixedHeaderTextEnabled, webFixedHeaderText = fixedHeaderText))
                }
                activeUrlInputField = null; syncPlaylistToMenuboard()
            }.setNegativeButton("İptal") { _, _ -> activeUrlInputField = null }.setOnDismissListener { activeUrlInputField = null }.show()
    }

    private fun setupDynamicSefimTabAndControls() {
        val topTabsBar = tabDevices.parent as? LinearLayout
        val existingTabSefimId = resources.getIdentifier("tabSefim", "id", packageName)
        tabSefim = if (existingTabSefimId != 0) findViewById<Button>(existingTabSefimId)?.apply { text = "🍽️ 🔒" }
        else Button(this).apply {
            text = "🍽️ 🔒"; setTextColor(0xFF64748B.toInt()); textSize = 13f; typeface = Typeface.DEFAULT_BOLD; isAllCaps = false
            background = null
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.7f); topTabsBar?.addView(this)
        }
        val mainRoot = panelTabDevices.parent as? LinearLayout
        val existingPanelSefimId = resources.getIdentifier("panelTabSefim", "id", packageName)
        if (existingPanelSefimId != 0) findViewById<View>(existingPanelSefimId)?.let { mainRoot?.removeView(it) }
        val wrapper = FrameLayout(this).apply { visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        val insertIdx = mainRoot?.indexOfChild(panelTabMedia)?.let { it + 1 } ?: 2
        mainRoot?.addView(wrapper, insertIdx.coerceAtMost(mainRoot.childCount)); panelTabSefimWrapper = wrapper

        sefimScrollView = NestedScrollView(this).apply { isFillViewport = true; layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 30); layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        sefimScrollView.addView(container); wrapper.addView(sefimScrollView)

        val topBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        topBtnRow.addView(Button(this).apply { text = "⚙️ DB Ayarları"; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#455A64"), 10f); layoutParams = LinearLayout.LayoutParams(0, 115, 1f).apply { rightMargin = 10 }; setOnClickListener { showDbConfigDialog() } })
        topBtnRow.addView(Button(this).apply { text = "🔄 DB'den Çek"; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#0284C7"), 10f); layoutParams = LinearLayout.LayoutParams(0, 115, 1f).apply { rightMargin = 10 }; setOnClickListener { fetchSefimProductsFromDb() } })
        topBtnRow.addView(Button(this).apply { text = "🧪 Test Menüleri"; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#7B1FA2"), 10f); layoutParams = LinearLayout.LayoutParams(0, 115, 1.1f); setOnClickListener { showDemoMenuSelectorDialog() } })
        container.addView(topBtnRow)

        val headerBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#ECEFF1")); setPadding(16, 12, 16, 12); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 12 } }
        val rowRest = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        edtRestaurantName = EditText(this).apply { hint = "Restoran Adı"; setText("BALIKÇI ŞÜKRÜ"); textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setSingleLine(true); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        edtMenuPageDuration = EditText(this).apply { hint = "Süre(sn)"; setText("12"); textSize = 13f; inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER; setSingleLine(true); layoutParams = LinearLayout.LayoutParams(170, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = 10 } }
        rowRest.addView(edtRestaurantName); rowRest.addView(edtMenuPageDuration); headerBox.addView(rowRest)
        edtHeaderNote = EditText(this).apply { hint = "Üst Bilgi / Slogan"; textSize = 13f; setSingleLine(true); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 4 } }
        edtFooterNote = EditText(this).apply { hint = "Alt Bilgi"; setText("Afiyet Olsun • KDV Dahildir"); textSize = 13f; setSingleLine(true); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 4 } }
        edtWebsiteLink = EditText(this).apply { hint = "🔗 QR Kod Linki"; textSize = 13f; setSingleLine(true); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 4 } }
        headerBox.addView(edtHeaderNote); headerBox.addView(edtFooterNote); headerBox.addView(edtWebsiteLink); container.addView(headerBox)

        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(Color.parseColor("#E0F2F1")); setPadding(12, 8, 12, 8); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 10 } }
        cbShowChoice1 = CheckBox(this).apply { text = "Seçenek 1"; isChecked = true; textSize = 12f }
        cbShowChoice2 = CheckBox(this).apply { text = "Seçenek 2"; isChecked = true; textSize = 12f }
        cbShowOptions = CheckBox(this).apply { text = "Opsiyon"; isChecked = true; textSize = 12f }
        val filterWatcher = CompoundButton.OnCheckedChangeListener { _, _ -> sefimAdapter.notifyDataSetChanged(); saveLocalSefimState() }
        cbShowChoice1.setOnCheckedChangeListener(filterWatcher); cbShowChoice2.setOnCheckedChangeListener(filterWatcher); cbShowOptions.setOnCheckedChangeListener(filterWatcher)
        filterRow.addView(cbShowChoice1); filterRow.addView(cbShowChoice2); filterRow.addView(cbShowOptions); container.addView(filterRow)

        val themeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(Color.parseColor("#F5F5F5")); setPadding(8, 6, 8, 6); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 10 } }
        spinnerSefimTheme = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, themeNames); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f) }
        spinnerSefimFontSize = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, fontSizes); setSelection(1); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        cbSefimBold = CheckBox(this).apply { text = "Kalın"; isChecked = true; textSize = 12f }
        themeRow.addView(spinnerSefimTheme); themeRow.addView(spinnerSefimFontSize); themeRow.addView(cbSefimBold); container.addView(themeRow)

        val animRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(Color.parseColor("#FFF3E0")); setPadding(14, 8, 14, 8); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 10 } }
        animRow.addView(TextView(this).apply { text = "✨ Animasyon:"; setTextColor(Color.parseColor("#E65100")); typeface = Typeface.DEFAULT_BOLD; textSize = 13f })
        spinnerSefimBgObject = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, bgObjectNames); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = 10 } }
        animRow.addView(spinnerSefimBgObject); container.addView(animRow)

        val searchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(Color.parseColor("#E8EAF6")); setPadding(14, 6, 14, 6); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 10 } }
        edtProductSearch = EditText(this).apply {
            hint = "🔍 Ürün Ara..."; textSize = 14f; setSingleLine(true); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { currentSearchQuery = s?.toString()?.trim() ?: ""; filterSefimProductList(currentSearchQuery) }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        searchRow.addView(edtProductSearch); searchRow.addView(Button(this).apply { text = "✖"; textSize = 12f; layoutParams = LinearLayout.LayoutParams(100, 90); setOnClickListener { edtProductSearch.setText("") } })
        container.addView(searchRow)

        container.addView(Button(this).apply {
            text = "📺 Menüyü & Animasyonu Menuboard'da Yayınla"; isAllCaps = false; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; textSize = 14f
            background = roundedBg(Color.parseColor("#E65100"), 12f); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 120).apply { topMargin = 10 }
            setOnClickListener { publishSefimMenuToMenuboard() }
        })

        rvSefimProducts = RecyclerView(this).apply {
            setBackgroundColor(Color.parseColor("#141414")); setPadding(10, 10, 10, 10); isNestedScrollingEnabled = false
            layoutManager = LinearLayoutManager(this@MainActivity); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 10 }
        }
        sefimAdapter = SefimProductAdapter(); rvSefimProducts.adapter = sefimAdapter; container.addView(rvSefimProducts)

        wrapper.addView(Button(this).apply { text = "▲"; textSize = 16f; setTextColor(Color.WHITE); background = roundedBg(Color.argb(210, 25, 118, 210), 14f); layoutParams = FrameLayout.LayoutParams(110, 110).apply { gravity = Gravity.TOP or Gravity.END; topMargin = 18; rightMargin = 18 }; setOnClickListener { sefimScrollView.smoothScrollBy(0, -650) }; setOnLongClickListener { sefimScrollView.fullScroll(View.FOCUS_UP); true } })
        wrapper.addView(Button(this).apply { text = "▼"; textSize = 16f; setTextColor(Color.WHITE); background = roundedBg(Color.argb(210, 25, 118, 210), 14f); layoutParams = FrameLayout.LayoutParams(110, 110).apply { gravity = Gravity.BOTTOM or Gravity.END; bottomMargin = 18; rightMargin = 18 }; setOnClickListener { sefimScrollView.smoothScrollBy(0, 650) }; setOnLongClickListener { sefimScrollView.fullScroll(View.FOCUS_DOWN); true } })

        val styleListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { applySefimPreviewBackground(); sefimAdapter.notifyDataSetChanged(); saveLocalSefimState() }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spinnerSefimTheme.onItemSelectedListener = styleListener; spinnerSefimFontSize.onItemSelectedListener = styleListener
        cbSefimBold.setOnCheckedChangeListener { _, _ -> sefimAdapter.notifyDataSetChanged(); saveLocalSefimState() }
        spinnerSefimBgObject.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                saveLocalSefimState(); val host = activeDevice?.host ?: return
                httpClient.newCall(Request.Builder().url("http://$host/api/sefim/bgobject?mode=${bgObjectValues[position]}").post("".toRequestBody(null)).build()).enqueue(object : Callback { override fun onFailure(call: Call, e: IOException) {}; override fun onResponse(call: Call, response: Response) { response.close() } })
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun filterSefimProductList(query: String) {
        filteredSefimProducts.clear()
        if (query.isEmpty()) filteredSefimProducts.addAll(sefimProducts)
        else {
            val q = query.lowercase()
            for (item in sefimProducts) if ((item.productName ?: "").lowercase().contains(q) || (item.recipeContent ?: "").lowercase().contains(q) || buildFilteredChoicesString(item).lowercase().contains(q)) filteredSefimProducts.add(item)
        }
        if (::sefimAdapter.isInitialized) sefimAdapter.notifyDataSetChanged()
    }

    private fun computeAllergenWarning(item: SefimProductItem?): String {
        if (item == null) return ""
        val detected = mutableListOf<String>()
        val text = (item.recipeContent ?: "").lowercase()
        val rules = listOf(
            "Gluten" to listOf("un", "buğday", "ekmek", "lavaş", "pide", "makarna", "bulgur", "irmik", "galeta", "hamur", "kadayıf", "baklava", "yufka", "bisküvi", "gluten"),
            "Süt Ürünü" to listOf("süt", "peynir", "kaşar", "tereyağ", "krema", "yoğurt", "kaymak", "dondurma", "mozzarella", "labne", "laktoz"),
            "Yumurta" to listOf("yumurta", "mayonez", "mereng"), "Kuruyemiş" to listOf("fıstık", "fındık", "ceviz", "badem", "kaju", "antep"),
            "Susam" to listOf("susam", "tahin", "helva"), "Deniz Ürünü" to listOf("balık", "levrek", "çupra", "somon", "hamsi", "karides", "kalamar", "midye", "ahtapot", "yengeç"),
            "Soya" to listOf("soya"), "Hardal" to listOf("hardal")
        )
        for ((allergenName, keywords) in rules) if (keywords.any { text.contains(it) }) detected.add(allergenName)
        val manual = (item.manualAllergen ?: "").trim(); if (manual.isNotEmpty()) detected.add(manual)
        return detected.distinct().joinToString(", ")
    }

    private fun buildFilteredChoicesString(item: SefimProductItem?): String {
        if (item == null) return ""
        return try {
            val c1 = (item.choice1Text ?: "").trim(); val c2 = (item.choice2Text ?: "").trim(); val opt = (item.optionsText ?: "").trim(); val legacySub = (item.subDetails ?: "").trim()
            val s1 = if (::cbShowChoice1.isInitialized) cbShowChoice1.isChecked else true
            val s2 = if (::cbShowChoice2.isInitialized) cbShowChoice2.isChecked else true
            val sO = if (::cbShowOptions.isInitialized) cbShowOptions.isChecked else true
            val parts = mutableListOf<String>()
            if (s1 && c1.isNotEmpty()) parts.add("Seçenek 1: $c1")
            if (s2 && c2.isNotEmpty()) parts.add("Seçenek 2: $c2")
            if (sO && opt.isNotEmpty()) parts.add("Opsiyon: $opt")
            if (parts.isEmpty() && legacySub.isNotEmpty() && (s1 || s2 || sO)) legacySub else parts.joinToString(" | ")
        } catch (_: Exception) { "" }
    }

    private fun showDemoMenuSelectorDialog() {
        val categories = arrayOf("🐟 Örnek Balık Restoranı Menüsü", "🥙 Örnek Döner & Kebap Menüsü", "☕ Örnek Cafe & Bistro Menüsü", "🍰 Örnek Tatlıcı & Pastane Menüsü")
        AlertDialog.Builder(this).setTitle("🧪 Test Menüsü Seçin").setItems(categories) { _, which -> loadDemoCategory(which) }.setNegativeButton("İptal", null).show()
    }

    private fun loadDemoCategory(catIndex: Int) {
        val items: List<SefimProductItem> = when (catIndex) {
            0 -> {
                edtRestaurantName.setText("BALIKÇI ŞÜKRÜ"); edtHeaderNote.setText("Günlük Taze Deniz Ürünleri & Izgara"); spinnerSefimTheme.setSelection(4); spinnerSefimBgObject.setSelection(1)
                listOf(SefimProductItem("1", "Izgara Levrek Porsiyon", "380 ₺", "Roka Salatası", "Köz Soğan", "Mısır Ekmeği", "", "Taze deniz levreği, zeytinyağı, limon"), SefimProductItem("2", "Deniz Çuprası (450gr)", "410 ₺", "Mevsim Salata", "Limon Sos", "Fırın Patates", "", "Çupra balığı, defne yaprağı"))
            }
            1 -> {
                edtRestaurantName.setText("USTA DÖNER & KEBAP"); edtHeaderNote.setText("%100 Yaprak Et Döner"); spinnerSefimTheme.setSelection(2); spinnerSefimBgObject.setSelection(2)
                listOf(SefimProductItem("1", "İskender Kebap", "390 ₺", "Ekstra Tereyağ", "Tava Yoğurdu", "Köz Biber", "", "Yaprak döner, tırnak pide, tereyağ, yoğurt"), SefimProductItem("2", "Et Döner Dürüm", "270 ₺", "Çift Lavaş", "Patates", "Soğanlı", "", "Yaprak et döner, lavaş ekmeği"))
            }
            2 -> {
                edtRestaurantName.setText("ROAST & BREW CAFE"); edtHeaderNote.setText("3. Nesil Kahve"); spinnerSefimTheme.setSelection(5); spinnerSefimBgObject.setSelection(4)
                listOf(SefimProductItem("1", "Caramel Macchiato", "135 ₺", "Yulaf Sütü", "Ekstra Espresso", "Sıcak / Buzlu", "", "Espresso, taze süt, karamel sos"))
            }
            else -> {
                edtRestaurantName.setText("SARAY PASTANESİ"); edtHeaderNote.setText("Günlük Taze Pasta & Tatlılar"); spinnerSefimTheme.setSelection(7); spinnerSefimBgObject.setSelection(5)
                listOf(SefimProductItem("1", "San Sebastian Cheesecake", "210 ₺", "Belçika Çikolatalı", "Taze Çilekli", "Ekstra Sos", "", "Krema, labne peynir, yumurta, un"))
            }
        }
        sefimProducts.clear()
        for (prod in items) {
            productMetaCache[prod.productName ?: ""]?.let { cached ->
                if (!cached.imageBase64.isNullOrEmpty()) prod.imageBase64 = cached.imageBase64
                if (!cached.recipeContent.isNullOrEmpty()) prod.recipeContent = cached.recipeContent
                if (!cached.manualAllergen.isNullOrEmpty()) prod.manualAllergen = cached.manualAllergen
            }
            sefimProducts.add(prod)
        }
        saveLocalSefimState(); pushSefimBackupToMenuboard(); filterSefimProductList(currentSearchQuery)
    }

    private fun showEditRecipeAndAllergenDialog(item: SefimProductItem) {
        val pName = item.productName ?: ""
        val edtRecipe = EditText(this).apply { hint = "Reçete / İçerik"; setText(item.recipeContent ?: ""); minLines = 2 }
        val edtManualAllergen = EditText(this).apply { hint = "Manuel Alerjen Ekle"; setText(item.manualAllergen ?: "") }
        val txtPreview = TextView(this).apply { setPadding(0, 16, 0, 8); setTextColor(Color.parseColor("#D32F2F")); typeface = Typeface.DEFAULT_BOLD; val w = computeAllergenWarning(item); text = if (w.isNotEmpty()) "⚠️ Alerjen: $w" else "✓ Alerjen tespit edilmedi" }
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { val w = computeAllergenWarning(item.copy(recipeContent = edtRecipe.text.toString(), manualAllergen = edtManualAllergen.text.toString())); txtPreview.text = if (w.isNotEmpty()) "⚠️ Alerjen: $w" else "✓ Alerjen tespit edilmedi" }
            override fun afterTextChanged(s: Editable?) {}
        }
        edtRecipe.addTextChangedListener(watcher); edtManualAllergen.addTextChangedListener(watcher)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(50, 30, 50, 10); addView(TextView(this@MainActivity).apply { text = "Ürün İçeriği:" }); addView(edtRecipe); addView(TextView(this@MainActivity).apply { text = "Ek Manuel Alerjen:"; setPadding(0, 14, 0, 0) }); addView(edtManualAllergen); addView(txtPreview) }
        AlertDialog.Builder(this).setTitle("$pName - İçerik & Alerjen").setView(layout).setPositiveButton("Kaydet") { _, _ ->
            item.recipeContent = edtRecipe.text.toString().trim(); item.manualAllergen = edtManualAllergen.text.toString().trim()
            val meta = productMetaCache.getOrPut(pName) { ProductMetaCache() }; meta.recipeContent = item.recipeContent; meta.manualAllergen = item.manualAllergen
            saveLocalSefimState(); pushSefimBackupToMenuboard(); filterSefimProductList(currentSearchQuery)
        }.setNegativeButton("İptal", null).show()
    }

    private fun showDeviceAdvancedMenu(device: DeviceItem) {
        val isLandscape = device.orientation == "landscape"
        val tvModeOption = if (isLandscape) "📱 Dikey Moda Çevir (9:16)" else "📺 TV Moduna Çevir (16:9 Yatay)"
        val qualStr = when (device.blurQuality ?: 1) { 0 -> "Düşük"; 2 -> "Yüksek"; else -> "Orta" }
        val blurOption = if (device.blurBg) "🌫️ Bulanık Arka Plan: AÇIK (%${device.blurDarkness ?: 30} / $qualStr)" else "🌫️ Bulanık Arka Plan: KAPALI (Ayarla)"
        val isImmersive = device.immersiveMode != false
        val immersiveOption = if (isImmersive) "🖥️ Tam Ekran (Çubuklar Gizli) → Göster" else "📱 Sistem Çubukları Görünür → Gizle"
        val autoStartEnabled = device.autoStartOnBoot == true
        val autoStartOption = if (autoStartEnabled) "🚀 Açılışta Otomatik Başlat: AÇIK (Kapat)" else "🚀 Açılışta Otomatik Başlat: KAPALI (Aç)"
        val options = arrayOf(
            "🖱️ Mouse & Klavye Kontrolü (Sanal Touchpad)",
            tvModeOption,
            blurOption,
            immersiveOption,
            autoStartOption,
            "🏠 Varsayılan Ana Ekran (Launcher) Ayarını Aç",
            "⬇️ Güncelleme İndir / Kontrol Et",
            "📦 Uzaktan APK Gönder & Kur",
            "🚀 Menuboard'da Kurulu Uygulamaları Gör / Başlat",
            "📺 Menuboard Uygulamasını Tekrar Öne Getir",
            "🔄 Menuboard Uygulamasını Restart Et"
        )
        val verTitle = if (!device.version.isNullOrEmpty()) " (v${device.version})" else ""
        AlertDialog.Builder(this).setTitle("${device.nameTag}$verTitle Yönetimi").setItems(options) { _, which ->
            when (which) {
                0 -> verifyPermissionsAndOpenTouchpad(device)
                1 -> toggleDeviceOrientation(device)
                2 -> showBlurBackgroundDialog(device)
                3 -> toggleDeviceImmersiveMode(device)
                4 -> toggleDeviceAutoStart(device)
                5 -> { sendRemoteInput(device, "type=nav&act=HOME_SETTINGS"); Toast.makeText(this, "Menuboard'da Varsayılan Ana Ekran ayarları açılıyor...", Toast.LENGTH_SHORT).show() }
                6 -> triggerRemoteUpdateCheck(device)
                7 -> { targetApkDevice = device; pickRemoteApkLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }) }
                8 -> fetchAndShowInstalledApps(device)
                9 -> { sendRemoteInput(device, "type=nav&act=MENUBOARD"); Toast.makeText(this, "Menuboard öne getirme komutu gönderildi.", Toast.LENGTH_SHORT).show() }
                10 -> triggerRemoteRestart(device)
            }
        }.setNegativeButton("Kapat", null).show()
    }

    private fun toggleDeviceAutoStart(device: DeviceItem) {
        val newState = !(device.autoStartOnBoot == true)
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/autostart?enabled=$newState").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Otomatik başlatma komutu gönderilemedi!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) {
                val ok = response.isSuccessful; response.close()
                if (ok) {
                    device.autoStartOnBoot = newState; saveDevices()
                    runOnUiThread { Toast.makeText(this@MainActivity, if (newState) "🚀 Cihaz açıldığında Menuboard otomatik başlayacak!" else "⏹️ Açılışta otomatik başlatma kapatıldı.", Toast.LENGTH_SHORT).show() }
                } else runOnUiThread { Toast.makeText(this@MainActivity, "Bu cihaz eski sürümde; önce güncelleyin.", Toast.LENGTH_LONG).show() }
            }
        })
    }

    private fun triggerRemoteRestart(device: DeviceItem) {
        Toast.makeText(this, "${device.nameTag} yeniden başlatılıyor...", Toast.LENGTH_SHORT).show()
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/restart").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Yeniden başlatma komutu gönderilemedi!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) {
                val ok = response.isSuccessful; response.close()
                runOnUiThread { Toast.makeText(this@MainActivity, if (ok) "🔄 Menuboard kapanıp otomatik tekrar açılıyor..." else "Bu cihaz eski sürümde; önce güncelleyin.", Toast.LENGTH_LONG).show() }
            }
        })
    }

    private fun showBlurBackgroundDialog(device: DeviceItem) {
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(50, 35, 50, 15) }
        scroll.addView(layout)
        val cbEnable = CheckBox(this).apply { text = "Bulanık Arka Planı (Blur Dolgu) Etkinleştir"; isChecked = device.blurBg; textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        val curDarkness = (device.blurDarkness ?: 30).coerceIn(0, 85)
        val txtDarkness = TextView(this).apply { text = "Koyuluk / Karartma: %$curDarkness (0: Açık — 85: Çok Koyu)"; setPadding(0, 22, 0, 6); textSize = 13f }
        val seekDarkness = SeekBar(this).apply { max = 85; progress = curDarkness; setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener { override fun onProgressChanged(sb: SeekBar?, p: Int, f: Boolean) { txtDarkness.text = "Koyuluk / Karartma: %$p (0: Açık — 85: Çok Koyu)" }; override fun onStartTrackingTouch(sb: SeekBar?) {}; override fun onStopTrackingTouch(sb: SeekBar?) {} }) }
        val intensityLabels = arrayOf("Az", "Orta", "Çok")
        val curIntensity = (device.blurIntensity ?: 1).coerceIn(0, 2)
        val txtIntensity = TextView(this).apply { text = "Bulanıklık Şiddeti: ${intensityLabels[curIntensity]}"; setPadding(0, 22, 0, 6); textSize = 13f }
        val seekIntensity = SeekBar(this).apply { max = 2; progress = curIntensity; setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener { override fun onProgressChanged(sb: SeekBar?, p: Int, f: Boolean) { txtIntensity.text = "Bulanıklık Şiddeti: ${intensityLabels[p.coerceIn(0, 2)]}" }; override fun onStartTrackingTouch(sb: SeekBar?) {}; override fun onStopTrackingTouch(sb: SeekBar?) {} }) }
        val qualityLabels = arrayOf("Düşük (En Hafif)", "Orta (Dengeli)", "Yüksek (En Net & Akıcı)")
        val curQuality = (device.blurQuality ?: 1).coerceIn(0, 2)
        val txtQuality = TextView(this).apply { text = "Arka Plan Kalitesi: ${qualityLabels[curQuality]}"; setPadding(0, 22, 0, 6); textSize = 13f }
        val seekQuality = SeekBar(this).apply { max = 2; progress = curQuality; setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener { override fun onProgressChanged(sb: SeekBar?, p: Int, f: Boolean) { txtQuality.text = "Arka Plan Kalitesi: ${qualityLabels[p.coerceIn(0, 2)]}" }; override fun onStartTrackingTouch(sb: SeekBar?) {}; override fun onStopTrackingTouch(sb: SeekBar?) {} }) }
        val cbApplyIg = CheckBox(this).apply { text = "📸 Instagram medyalarını da etkilesin"; isChecked = device.blurApplyIg == true; textSize = 13f; setPadding(0, 18, 0, 4) }
        val slidersBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(txtDarkness); addView(seekDarkness); addView(txtIntensity); addView(seekIntensity); addView(txtQuality); addView(seekQuality); addView(cbApplyIg) }
        fun setControlsEnabled(en: Boolean) { slidersBox.alpha = if (en) 1.0f else 0.45f; seekDarkness.isEnabled = en; seekIntensity.isEnabled = en; seekQuality.isEnabled = en; cbApplyIg.isEnabled = en }
        setControlsEnabled(cbEnable.isChecked); cbEnable.setOnCheckedChangeListener { _, checked -> setControlsEnabled(checked) }
        layout.addView(cbEnable); layout.addView(slidersBox)

        AlertDialog.Builder(this).setTitle("🌫️ Bulanık Arka Plan Ayarları").setView(scroll)
            .setPositiveButton("Uygula") { _, _ -> applyDeviceBlurBackground(device, cbEnable.isChecked, seekDarkness.progress, seekIntensity.progress, seekQuality.progress, cbApplyIg.isChecked) }
            .setNegativeButton("İptal", null).show()
    }

    private fun applyDeviceBlurBackground(device: DeviceItem, enabled: Boolean, darkness: Int, intensity: Int, quality: Int, applyIg: Boolean) {
        val url = "http://${device.host}/api/blur_bg?enabled=$enabled&darkness=$darkness&intensity=$intensity&quality=$quality&ig=$applyIg"
        httpClient.newCall(Request.Builder().url(url).post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Bulanık arka plan ayarları gönderilemedi!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) {
                val ok = response.isSuccessful; response.close()
                if (ok) {
                    device.blurBg = enabled; device.blurDarkness = darkness; device.blurIntensity = intensity; device.blurQuality = quality; device.blurApplyIg = applyIg; saveDevices()
                    runOnUiThread { Toast.makeText(this@MainActivity, if (enabled) "🌫️ Bulanık arka plan güncellendi!" else "⬛ Bulanık arka plan kapatıldı!", Toast.LENGTH_SHORT).show() }
                }
            }
        })
    }

    private fun toggleDeviceImmersiveMode(device: DeviceItem) {
        val newState = !(device.immersiveMode != false)
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/immersive?enabled=$newState").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Tam ekran komutu gönderilemedi!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) {
                val ok = response.isSuccessful; response.close()
                if (ok) { device.immersiveMode = newState; saveDevices(); runOnUiThread { Toast.makeText(this@MainActivity, if (newState) "🖥️ Tam ekran modu açıldı" else "📱 Sistem çubukları görünür yapıldı", Toast.LENGTH_SHORT).show() } }
            }
        })
    }

    private fun toggleDeviceOrientation(device: DeviceItem) {
        val newMode = if (device.orientation == "landscape") "portrait" else "landscape"
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/orientation?mode=$newMode").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Yön değiştirme komutu gönderilemedi!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) {
                val ok = response.isSuccessful; response.close()
                if (ok) {
                    device.orientation = newMode; saveDevices()
                    runOnUiThread {
                        refreshDisplayedDevices()
                        Toast.makeText(this@MainActivity, if (newMode == "landscape") "📺 TV Modu (16:9 Yatay) aktif!" else "📱 Dikey Mod (9:16) aktif!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }

    private fun triggerRemoteUpdateCheck(device: DeviceItem) {
        Toast.makeText(this, "${device.nameTag} için güncelleme kontrolü başlatılıyor...", Toast.LENGTH_SHORT).show()
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/update/check").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Cihaza ulaşılamadı!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) {
                val ok = response.isSuccessful; response.close()
                runOnUiThread { Toast.makeText(this@MainActivity, if (ok) "Güncelleme komutu gönderildi!" else "Bu cihaz eski sürümde; önce APK göndererek güncelleyin.", Toast.LENGTH_LONG).show() }
            }
        })
    }

    private fun verifyPermissionsAndOpenTouchpad(device: DeviceItem) {
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/permissions/check").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Menuboard cihazına bağlanılamadı!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: "{}"; response.close()
                try {
                    val allGranted = JSONObject(body).optBoolean("allGranted", false)
                    runOnUiThread {
                        if (!allGranted) AlertDialog.Builder(this@MainActivity).setTitle("⚠️ İzin Gerekli").setMessage("Gösterim izni yok, menuboardda ekrana gelen izinleri sağlayınız.").setPositiveButton("Yine de Touchpad'i Aç") { _, _ -> showVirtualTouchpadAndKeyboardDialog(device) }.setNegativeButton("Tamam", null).show()
                        else showVirtualTouchpadAndKeyboardDialog(device)
                    }
                } catch (_: Exception) { runOnUiThread { showVirtualTouchpadAndKeyboardDialog(device) } }
            }
        })
    }

    private fun showVirtualTouchpadAndKeyboardDialog(device: DeviceItem) {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 20, 28, 14) }
        val touchpad = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 400); setBackgroundColor(Color.parseColor("#263238")) }
        touchpad.addView(TextView(this).apply { text = "🖱️ SANAL TOUCHPAD\n(Parmağınızı Gezdirin: İmleç | Dokunun: Sol Tık)"; setTextColor(Color.parseColor("#80CBC4")); gravity = Gravity.CENTER; textSize = 13f }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        var lastX = 0f; var lastY = 0f; var downX = 0f; var downY = 0f; var downTime = 0L; var lastSendTime = 0L
        touchpad.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> { lastX = ev.x; lastY = ev.y; downX = ev.x; downY = ev.y; downTime = System.currentTimeMillis() }
                MotionEvent.ACTION_MOVE -> {
                    val now = System.currentTimeMillis(); val dx = (ev.x - lastX) * 1.9f; val dy = (ev.y - lastY) * 1.9f
                    if (now - lastSendTime > 28L && (kotlin.math.abs(dx) > 1.5f || kotlin.math.abs(dy) > 1.5f)) { lastX = ev.x; lastY = ev.y; lastSendTime = now; sendRemoteInput(device, "type=move&dx=${dx.toInt()}&dy=${dy.toInt()}") }
                }
                MotionEvent.ACTION_UP -> { if (System.currentTimeMillis() - downTime < 260L && hypot((ev.x - downX).toDouble(), (ev.y - downY).toDouble()) < 18.0) sendRemoteInput(device, "type=click") }
            }
            true
        }
        root.addView(touchpad)

        val navRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 10, 0, 4) }
        navRow1.addView(Button(this).apply { text = "◀ Geri"; textSize = 12f; isAllCaps = false; setPadding(4, 16, 4, 16); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 6 }; setOnClickListener { sendRemoteInput(device, "type=nav&act=BACK") } })
        navRow1.addView(Button(this).apply { text = "⏺ Ana Ekran"; textSize = 12f; isAllCaps = false; setPadding(4, 16, 4, 16); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f).apply { rightMargin = 6 }; setOnClickListener { sendRemoteInput(device, "type=nav&act=HOME") } })
        navRow1.addView(Button(this).apply { text = "📺 Öne Getir"; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#E65100"), 10f); setPadding(4, 16, 4, 16); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f); setOnClickListener { sendRemoteInput(device, "type=nav&act=MENUBOARD") } })
        root.addView(navRow1)

        val navRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 8) }
        navRow2.addView(Button(this).apply { text = "▲ Yukarı Kaydır"; textSize = 12f; isAllCaps = false; setPadding(4, 14, 4, 14); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 6 }; setOnClickListener { sendRemoteInput(device, "type=scroll&dy=-350") } })
        navRow2.addView(Button(this).apply { text = "▼ Aşağı Kaydır"; textSize = 12f; isAllCaps = false; setPadding(4, 14, 4, 14); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); setOnClickListener { sendRemoteInput(device, "type=scroll&dy=350") } })
        root.addView(navRow2)

        val kbRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val edtRemoteKb = EditText(this).apply { hint = "Menuboard'a yazılacak metin..."; textSize = 13f; setSingleLine(true); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        kbRow.addView(edtRemoteKb)
        kbRow.addView(Button(this).apply {
            text = "⌨️ Gönder"; textSize = 12f; isAllCaps = false; setPadding(16, 14, 16, 14); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = 6 }
            setOnClickListener {
                val txt = edtRemoteKb.text.toString()
                if (txt.isNotEmpty()) { sendRemoteInput(device, "type=text&val=${Uri.encode(txt)}"); edtRemoteKb.setText("") }
                else { edtRemoteKb.requestFocus(); (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(edtRemoteKb, InputMethodManager.SHOW_IMPLICIT) }
            }
        })
        kbRow.addView(Button(this).apply { text = "⌫"; textSize = 14f; setPadding(12, 14, 12, 14); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = 6 }; setOnClickListener { sendRemoteInput(device, "type=key&code=BACKSPACE") } })
        root.addView(kbRow)

        AlertDialog.Builder(this).setTitle("🖱️ ${device.nameTag} - Mouse & Klavye").setView(root).setPositiveButton("Kapat", null).show()
    }

    private fun sendRemoteInput(device: DeviceItem, queryParams: String) {
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/input?$queryParams").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) { response.close() }
        })
    }

    private fun uploadAndInstallApkOnMenuboard(device: DeviceItem, uri: Uri) {
        val contentResolver = applicationContext.contentResolver
        val totalLength = try { contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L } catch (_: Exception) { -1L }
        Toast.makeText(this, "APK ${device.nameTag} cihazına gönderiliyor...", Toast.LENGTH_LONG).show()
        uploadProgressBar?.visibility = View.VISIBLE; uploadProgressBar?.progress = 0

        val customBody = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaTypeOrNull()
            override fun contentLength(): Long = totalLength
            override fun writeTo(sink: okio.BufferedSink) {
                contentResolver.openInputStream(uri)?.use { inp ->
                    val buf = ByteArray(65536); var r: Int; var up = 0L; var lastP = -1
                    while (inp.read(buf).also { r = it } != -1) {
                        sink.write(buf, 0, r)
                        if (totalLength > 0) { up += r; val p = ((up * 100) / totalLength).toInt(); if (p != lastP) { lastP = p; runOnUiThread { uploadProgressBar?.progress = p } } }
                    }
                }
            }
        }
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/upload_raw?filename=remote.apk&apk=true").post(customBody).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { uploadProgressBar?.visibility = View.GONE; Toast.makeText(this@MainActivity, "APK gönderimi başarısız!", Toast.LENGTH_LONG).show() } }
            override fun onResponse(call: Call, response: Response) { response.close(); runOnUiThread { uploadProgressBar?.visibility = View.GONE; Toast.makeText(this@MainActivity, "APK gönderildi ve Menuboard'da kurulum başlatıldı!", Toast.LENGTH_LONG).show() } }
        })
    }

    private fun fetchAndShowInstalledApps(device: DeviceItem) {
        Toast.makeText(this, "${device.nameTag} üzerindeki uygulamalar getiriliyor...", Toast.LENGTH_SHORT).show()
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/apps").build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Cihaza ulaşılamadı!", Toast.LENGTH_LONG).show() } }
            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: "[]"; response.close()
                try {
                    val apps: List<RemoteAppInfo> = gson.fromJson(body, object : TypeToken<List<RemoteAppInfo>>() {}.type) ?: emptyList()
                    if (apps.isEmpty()) { runOnUiThread { Toast.makeText(this@MainActivity, "Uygulama listesi alınamadı.", Toast.LENGTH_LONG).show() }; return }
                    val labels = apps.map { "${it.appName}\n(${it.packageName})" }.toTypedArray()
                    runOnUiThread { AlertDialog.Builder(this@MainActivity).setTitle("${device.nameTag} - Uygulama Başlat").setItems(labels) { _, idx -> launchRemoteApp(device, apps[idx]) }.setNegativeButton("İptal", null).show() }
                } catch (_: Exception) {}
            }
        })
    }

    private fun launchRemoteApp(device: DeviceItem, app: RemoteAppInfo) {
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/apps/launch?pkg=${Uri.encode(app.packageName)}").post("".toRequestBody(null)).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Başlatma komutu gönderilemedi!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) { response.close(); runOnUiThread { Toast.makeText(this@MainActivity, "${app.appName} Menuboard'da başlatıldı!", Toast.LENGTH_SHORT).show() } }
        })
    }

    private fun saveLocalSefimState() {
        val dbPrefs = getSharedPreferences("sefim_v118_prefs", Context.MODE_PRIVATE)
        val payload = SefimBackupPayload(
            dbServer = dbPrefs.getString("db_server", "192.168.2.167\\YIRMIBES") ?: "", dbName = dbPrefs.getString("db_name", "BALIKCISUKRU") ?: "",
            dbUser = dbPrefs.getString("db_user", "sa") ?: "", dbPass = dbPrefs.getString("db_pass", "") ?: "",
            restaurantName = edtRestaurantName.text.toString().trim(), headerNote = edtHeaderNote.text.toString().trim(),
            footerNote = edtFooterNote.text.toString().trim(), websiteUrl = edtWebsiteLink.text.toString().trim(),
            pageDurationSec = edtMenuPageDuration.text.toString().toIntOrNull() ?: 12,
            showChoice1 = cbShowChoice1.isChecked, showChoice2 = cbShowChoice2.isChecked, showOptions = cbShowOptions.isChecked,
            themeIndex = spinnerSefimTheme.selectedItemPosition, fontSizeIndex = spinnerSefimFontSize.selectedItemPosition,
            isBold = cbSefimBold.isChecked, bgObjectMode = bgObjectValues.getOrElse(spinnerSefimBgObject.selectedItemPosition) { "none" },
            products = sefimProducts, metaCacheByName = productMetaCache
        )
        dbPrefs.edit().putString("sefim_v118_json", gson.toJson(payload)).apply()
    }

    private fun loadLocalSefimState() {
        val json = getSharedPreferences("sefim_v118_prefs", Context.MODE_PRIVATE).getString("sefim_v118_json", null) ?: return
        try {
            val payload = gson.fromJson(json, SefimBackupPayload::class.java) ?: return
            edtRestaurantName.setText((payload.restaurantName ?: "").ifEmpty { "BALIKÇI ŞÜKRÜ" })
            edtHeaderNote.setText(payload.headerNote ?: ""); edtFooterNote.setText(payload.footerNote ?: ""); edtWebsiteLink.setText(payload.websiteUrl ?: "")
            edtMenuPageDuration.setText((if (payload.pageDurationSec > 0) payload.pageDurationSec else 12).toString())
            cbShowChoice1.isChecked = payload.showChoice1; cbShowChoice2.isChecked = payload.showChoice2; cbShowOptions.isChecked = payload.showOptions
            productMetaCache.clear(); payload.metaCacheByName?.let { productMetaCache.putAll(it) }
            sefimProducts.clear(); payload.products?.let { sefimProducts.addAll(it) }
            sefimProducts.forEach { prod ->
                productMetaCache[prod.productName ?: ""]?.let { meta ->
                    if (prod.imageBase64.isNullOrEmpty()) prod.imageBase64 = meta.imageBase64
                    if (prod.recipeContent.isNullOrEmpty()) prod.recipeContent = meta.recipeContent
                    if (prod.manualAllergen.isNullOrEmpty()) prod.manualAllergen = meta.manualAllergen
                }
            }
            filterSefimProductList(currentSearchQuery)
        } catch (_: Exception) {}
    }

    private fun pushSefimBackupToMenuboard() {
        val host = activeDevice?.host ?: return
        val json = getSharedPreferences("sefim_v118_prefs", Context.MODE_PRIVATE).getString("sefim_v118_json", null) ?: return
        httpClient.newCall(Request.Builder().url("http://$host/api/sefim/backup").post(json.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())).build()).enqueue(object : Callback { override fun onFailure(call: Call, e: IOException) {}; override fun onResponse(call: Call, response: Response) { response.close() } })
    }

    private fun syncSefimBackupWithMenuboard() {
        val host = activeDevice?.host ?: return
        httpClient.newCall(Request.Builder().url("http://$host/api/sefim/backup").build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                val remoteJson = response.body?.string()?.trim() ?: ""; response.close()
                if (remoteJson.isNotEmpty() && sefimProducts.isEmpty()) {
                    try {
                        val payload = gson.fromJson(remoteJson, SefimBackupPayload::class.java) ?: return
                        getSharedPreferences("sefim_v118_prefs", Context.MODE_PRIVATE).edit().putString("db_server", payload.dbServer ?: "").putString("db_name", payload.dbName ?: "").putString("db_user", payload.dbUser ?: "").putString("db_pass", payload.dbPass ?: "").putString("sefim_v118_json", remoteJson).apply()
                        payload.metaCacheByName?.let { productMetaCache.putAll(it) }; sefimProducts.clear(); payload.products?.let { sefimProducts.addAll(it) }
                        runOnUiThread {
                            edtRestaurantName.setText(payload.restaurantName ?: ""); edtHeaderNote.setText(payload.headerNote ?: ""); edtFooterNote.setText(payload.footerNote ?: ""); edtWebsiteLink.setText(payload.websiteUrl ?: "")
                            edtMenuPageDuration.setText((if (payload.pageDurationSec > 0) payload.pageDurationSec else 12).toString()); filterSefimProductList(currentSearchQuery)
                        }
                    } catch (_: Exception) {}
                } else if (remoteJson.isEmpty() && sefimProducts.isNotEmpty()) pushSefimBackupToMenuboard()
            }
        })
    }

    private fun showDbConfigDialog() {
        val prefs = getSharedPreferences("sefim_v118_prefs", Context.MODE_PRIVATE)
        val edtServer = EditText(this).apply { hint = "192.168.2.167\\YIRMIBES"; setText(prefs.getString("db_server", "192.168.2.167\\YIRMIBES")) }
        val edtDbName = EditText(this).apply { hint = "BALIKCISUKRU"; setText(prefs.getString("db_name", "BALIKCISUKRU")) }
        val edtUser = EditText(this).apply { hint = "sa"; setText(prefs.getString("db_user", "sa")) }
        val edtPass = EditText(this).apply { hint = "Şifre"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; setText(prefs.getString("db_pass", "")) }
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(50, 30, 50, 10); addView(TextView(this@MainActivity).apply { text = "SQL Server IP:" }); addView(edtServer); addView(TextView(this@MainActivity).apply { text = "Database Adı:" }); addView(edtDbName); addView(TextView(this@MainActivity).apply { text = "Kullanıcı Adı:" }); addView(edtUser); addView(TextView(this@MainActivity).apply { text = "Şifre:" }); addView(edtPass) }
        AlertDialog.Builder(this).setTitle("Şefim MS SQL Bağlantı Ayarları").setView(layout).setPositiveButton("Kaydet") { _, _ ->
            prefs.edit().putString("db_server", edtServer.text.toString().trim()).putString("db_name", edtDbName.text.toString().trim()).putString("db_user", edtUser.text.toString().trim()).putString("db_pass", edtPass.text.toString()).apply()
            saveLocalSefimState(); pushSefimBackupToMenuboard(); Toast.makeText(this, "Kaydedildi.", Toast.LENGTH_SHORT).show()
        }.setNegativeButton("İptal", null).show()
    }

    private fun buildJdbcConnectionUrl(rawServerInput: String, dbName: String): String {
        val normalized = rawServerInput.trim().replace("/", "\\")
        var hostPart = normalized; var instancePart = ""
        if (normalized.contains("\\")) { val split = normalized.split("\\", limit = 2); hostPart = split[0].trim(); instancePart = split[1].trim() }
        return if (instancePart.isNotEmpty()) "jdbc:jtds:sqlserver://$hostPart/$dbName;instance=$instancePart"
        else "jdbc:jtds:sqlserver://${if (hostPart.contains(":")) hostPart else "$hostPart:1433"}/$dbName"
    }

    private fun fetchSefimProductsFromDb() {
        val prefs = getSharedPreferences("sefim_v118_prefs", Context.MODE_PRIVATE)
        val server = prefs.getString("db_server", "") ?: ""; val dbName = prefs.getString("db_name", "") ?: ""
        val user = prefs.getString("db_user", "") ?: ""; val pass = prefs.getString("db_pass", "") ?: ""
        if (server.isEmpty() || dbName.isEmpty()) { showDbConfigDialog(); return }
        Toast.makeText(this, "Şefim veritabanına bağlanılıyor...", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                Class.forName("net.sourceforge.jtds.jdbc.Driver"); DriverManager.setLoginTimeout(8)
                val conn = try { DriverManager.getConnection(buildJdbcConnectionUrl(server, dbName), user, pass) }
                catch (firstEx: Exception) { if (server.contains("\\") && !server.contains(":")) DriverManager.getConnection("jdbc:jtds:sqlserver://${server.split("\\")[0].trim()}:1433/$dbName", user, pass) else throw firstEx }
                val rs = conn.createStatement().executeQuery("SELECT * FROM Product"); val meta = rs.metaData
                val fetchedList = mutableListOf<SefimProductItem>()
                val prevSel = sefimProducts.associate { (it.productName ?: "") to it.isSelected }
                while (rs.next()) {
                    val id = getColString(rs, meta, listOf("Id", "ProductId", "RECNO", "Kod"))
                    val name = getColString(rs, meta, listOf("ProductName", "Name", "UrunAdi", "Header", "Description"))
                    val rawPrice = getColString(rs, meta, listOf("Price", "Price1", "Fiyat", "SatisFiyati", "Amount"))
                    if (name.isNotEmpty()) {
                        val cachedMeta = productMetaCache[name]
                        fetchedList.add(SefimProductItem(id, name, if (rawPrice.isNotEmpty()) "$rawPrice ₺" else "", "", "", "", "", cachedMeta?.recipeContent ?: "", cachedMeta?.manualAllergen ?: "", prevSel[name] ?: true, cachedMeta?.imageBase64))
                    }
                }
                rs.close(); conn.close()
                runOnUiThread { sefimProducts.clear(); sefimProducts.addAll(fetchedList); saveLocalSefimState(); pushSefimBackupToMenuboard(); filterSefimProductList(currentSearchQuery); Toast.makeText(this, "${fetchedList.size} ürün getirildi!", Toast.LENGTH_LONG).show() }
            } catch (e: Exception) { runOnUiThread { AlertDialog.Builder(this).setTitle("Bağlantı Hatası").setMessage("Hata: ${e.localizedMessage}").setPositiveButton("Tamam", null).show() } }
        }.start()
    }

    private fun getColString(rs: java.sql.ResultSet, meta: java.sql.ResultSetMetaData, candidates: List<String>): String {
        for (colName in candidates) for (i in 1..meta.columnCount) if (meta.getColumnName(i).equals(colName, ignoreCase = true)) {
            val v = rs.getString(i)?.trim() ?: ""; if (v.isNotEmpty() && v != "null" && v != "0" && v != "0.00") return v
        }
        return ""
    }

    private fun getSelectedThemeColors(): Triple<Int, Int, Int> = when (spinnerSefimTheme.selectedItemPosition) {
        1 -> Triple(Color.parseColor("#FAFAFA"), Color.parseColor("#212121"), Color.parseColor("#D32F2F"))
        2 -> Triple(Color.parseColor("#1B0505"), Color.parseColor("#FFF8E1"), Color.parseColor("#FF5252"))
        3 -> Triple(Color.parseColor("#0A0E27"), Color.parseColor("#E0F7FA"), Color.parseColor("#00E5FF"))
        4 -> Triple(Color.parseColor("#041E3A"), Color.parseColor("#E1F5FE"), Color.parseColor("#29B6F6"))
        5 -> Triple(Color.parseColor("#0D2618"), Color.parseColor("#E8F5E9"), Color.parseColor("#69F0AE"))
        6 -> Triple(Color.parseColor("#2B0912"), Color.parseColor("#FFF3E0"), Color.parseColor("#FFC107"))
        7 -> Triple(Color.parseColor("#FFF0F5"), Color.parseColor("#4A1525"), Color.parseColor("#D81B60"))
        8 -> Triple(Color.parseColor("#26140C"), Color.parseColor("#FFF8F0"), Color.parseColor("#FF8A65"))
        9 -> Triple(Color.parseColor("#1E272C"), Color.parseColor("#ECEFF1"), Color.parseColor("#80CBC4"))
        else -> Triple(Color.parseColor("#121212"), Color.parseColor("#FFFFFF"), Color.parseColor("#FFD700"))
    }

    private fun applySefimPreviewBackground() { rvSefimProducts.setBackgroundColor(getSelectedThemeColors().first) }

    private fun publishSefimMenuToMenuboard() {
        val host = activeDevice?.host ?: return
        val selectedItems = sefimProducts.filter { it.isSelected }
        if (selectedItems.isEmpty()) { Toast.makeText(this, "Liste boş!", Toast.LENGTH_LONG).show(); return }
        val restName = edtRestaurantName.text.toString().trim().ifEmpty { "MENÜ" }
        val topInfo = edtHeaderNote.text.toString().trim(); val bottomInfo = edtFooterNote.text.toString().trim()
        val rawWebLink = edtWebsiteLink.text.toString().trim(); val pageDurSec = (edtMenuPageDuration.text.toString().toIntOrNull() ?: 12).coerceAtLeast(3)
        saveLocalSefimState(); pushSefimBackupToMenuboard()
        Toast.makeText(this, "Menü sayfaları hazırlanıyor...", Toast.LENGTH_SHORT).show()

        Thread {
            val width = 1080; val height = 1920
            val (bgColor, textColor, accentColor) = getSelectedThemeColors()
            val isBold = cbSefimBold.isChecked; val baseFontPt = fontSizeValues[spinnerSefimFontSize.selectedItemPosition]
            val titleSizePx = baseFontPt * 2.0f; val subSizePx = baseFontPt * 1.25f
            var linkQrBitmap: Bitmap? = null
            if (rawWebLink.isNotEmpty()) {
                val url = if (rawWebLink.startsWith("http://") || rawWebLink.startsWith("https://")) rawWebLink else "https://$rawWebLink"
                try { linkQrBitmap = BarcodeEncoder().encodeBitmap(url, BarcodeFormat.QR_CODE, 165, 165) } catch (_: Exception) {}
            }
            val startTopY = if (topInfo.isNotEmpty()) 245f else 200f
            val maxBottomY = if (linkQrBitmap != null) height - 220f else if (bottomInfo.isNotEmpty()) height - 150f else height - 90f
            val pages = mutableListOf<List<SefimProductItem>>(); var currentPageItems = mutableListOf<SefimProductItem>(); var testY = startTopY
            for (item in selectedItems) {
                val hasImg = !(item.imageBase64 ?: productMetaCache[item.productName ?: ""]?.imageBase64).isNullOrEmpty()
                val rowH = maxOf(if (hasImg) 145f else 0f, titleSizePx + subSizePx + 60f)
                if (testY + rowH > maxBottomY && currentPageItems.isNotEmpty()) { pages.add(currentPageItems); currentPageItems = mutableListOf(); testY = startTopY }
                currentPageItems.add(item); testY += rowH
            }
            if (currentPageItems.isNotEmpty()) pages.add(currentPageItems)
            playlist.removeAll { it.fileName.startsWith("sefim_menu_") }
            val batchTime = System.currentTimeMillis(); val totalPages = pages.size

            for ((pageIdx, pageItems) in pages.withIndex()) {
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap); canvas.drawColor(bgColor)
                val paintRest = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor; textSize = 58f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER }
                val paintTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textColor; textSize = titleSizePx; typeface = Typeface.create(Typeface.DEFAULT, if (isBold) Typeface.BOLD else Typeface.NORMAL) }
                val paintPrice = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor; textSize = titleSizePx; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT }
                val paintLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor; alpha = 75; strokeWidth = 2f }
                canvas.drawText(restName, width / 2f, 92f, paintRest)
                var currentY = startTopY
                for (item in pageItems) {
                    canvas.drawText(item.productName ?: "", 65f, currentY + 12f, paintTitle)
                    canvas.drawText(item.price ?: "", width - 65f, currentY + 12f, paintPrice)
                    currentY += titleSizePx + 40f; canvas.drawLine(65f, currentY, width - 65f, currentY, paintLine); currentY += 32f
                }
                val stream = ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream)
                val fileName = "sefim_menu_${batchTime}_p${pageIdx + 1}.jpg"
                try {
                    httpClient.newCall(Request.Builder().url("http://$host/api/upload_raw?filename=$fileName").post(stream.toByteArray().toRequestBody("application/octet-stream".toMediaTypeOrNull())).build()).execute().use { resp ->
                        if (resp.isSuccessful) playlist.add(MediaItemModel(id = "${batchTime}_${pageIdx + 1}", fileName = fileName, type = "image", durationSec = pageDurSec, waitAfterSec = 0, animation = "fade"))
                    }
                } catch (_: Exception) {}
            }
            runOnUiThread { Toast.makeText(this, "Toplam $totalPages sayfa menü yayınlandı!", Toast.LENGTH_LONG).show(); syncPlaylistToMenuboard() }
        }.start()
    }

    private fun checkAllDevicesStatus() {
        val now = System.currentTimeMillis()
        if (deviceList.isEmpty()) return
        for (dev in deviceList.toList()) {
            pingClient.newCall(Request.Builder().url("http://${dev.host}/api/ping").build()).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (now - dev.lastSeenMs > 10000L) dev.isOnline = false
                    if (activeDevice?.id == dev.id) updateConnectionUi(dev.isOnline)
                    runOnUiThread { refreshDisplayedDevices() }
                }
                override fun onResponse(call: Call, response: Response) {
                    val ok = response.isSuccessful
                    val bodyStr = response.body?.string() ?: ""
                    response.close()
                    if (ok) {
                        try {
                            val json = JSONObject(bodyStr)
                            val remoteId = json.optString("id", "")
                            if (remoteId.isNotEmpty() && remoteId != dev.id) {
                                dev.isOnline = false
                                if (activeDevice?.id == dev.id) updateConnectionUi(false)
                                runOnUiThread { refreshDisplayedDevices() }
                                return
                            }
                            dev.isOnline = true
                            dev.lastSeenMs = System.currentTimeMillis()
                            val ver = json.optString("version", ""); if (ver.isNotEmpty()) dev.version = ver
                            val ori = json.optString("orientation", ""); if (ori.isNotEmpty()) dev.orientation = ori
                            val blurStr = json.optString("blurBg", ""); if (blurStr.isNotEmpty()) dev.blurBg = (blurStr == "true")
                            val darkStr = json.optString("blurDarkness", ""); if (darkStr.isNotEmpty()) dev.blurDarkness = darkStr.toIntOrNull() ?: 30
                            val intenStr = json.optString("blurIntensity", ""); if (intenStr.isNotEmpty()) dev.blurIntensity = intenStr.toIntOrNull() ?: 1
                            val qualStr = json.optString("blurQuality", ""); if (qualStr.isNotEmpty()) dev.blurQuality = qualStr.toIntOrNull() ?: 1
                            val igStr = json.optString("blurIg", ""); if (igStr.isNotEmpty()) dev.blurApplyIg = (igStr == "true")
                            val immStr = json.optString("immersive", ""); if (immStr.isNotEmpty()) dev.immersiveMode = (immStr == "true")
                            val autoStartStr = json.optString("autoStart", ""); if (autoStartStr.isNotEmpty()) dev.autoStartOnBoot = (autoStartStr == "true")
                        } catch (_: Exception) {
                            dev.isOnline = false
                        }
                    } else {
                        dev.isOnline = false
                    }
                    if (activeDevice?.id == dev.id) {
                        val wasDisc = !isConnected; updateConnectionUi(dev.isOnline)
                        if (dev.isOnline && (wasDisc || playlist.isEmpty())) { fetchPlaylist(); syncSefimBackupWithMenuboard() }
                    }
                    runOnUiThread { refreshDisplayedDevices() }
                }
            })
        }
    }

    private fun checkForUpdate() {
        if (GITHUB_REPO.startsWith("KULLANICI_ADINIZ")) return
        httpClient.newCall(Request.Builder().url("https://api.github.com/repos/$GITHUB_REPO/releases/latest").header("User-Agent", "Anypay-Remote-App").header("Accept", "application/vnd.github+json").build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) return
                try {
                    val json = JSONObject(response.body?.string() ?: "{}")
                    val rawTag = json.optString("tag_name", "v1.00")
                    val remoteCode = rawTag.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 100
                    val curCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) packageManager.getPackageInfo(packageName, 0).longVersionCode.toInt() else @Suppress("DEPRECATION") packageManager.getPackageInfo(packageName, 0).versionCode
                    if (remoteCode > curCode) {
                        val assets = json.optJSONArray("assets") ?: return
                        var dlUrl = ""
                        for (i in 0 until assets.length()) { val a = assets.getJSONObject(i); val n = a.getString("name").lowercase(); if (n.contains("remote") && n.endsWith(".apk")) { dlUrl = a.getString("browser_download_url"); break } }
                        if (dlUrl.isNotEmpty()) runOnUiThread { showUpdateDialog(rawTag, dlUrl) }
                    }
                } catch (_: Exception) {}
            }
        })
    }

    private fun showUpdateDialog(versionTitle: String, downloadUrl: String) {
        AlertDialog.Builder(this).setTitle("Yeni Güncelleme Bulundu").setMessage("Kumanda için yeni sürüm mevcut ($versionTitle).\nŞimdi yüklemek ister misiniz?")
            .setPositiveButton("Güncelle") { _, _ -> downloadAndInstallApk(downloadUrl) }.setNegativeButton("Daha Sonra", null).show()
    }

    private fun downloadAndInstallApk(url: String) {
        Toast.makeText(this, "Güncelleme indiriliyor...", Toast.LENGTH_SHORT).show()
        val destination = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "remote_update_${System.currentTimeMillis()}.apk")
        if (destination.exists()) destination.delete()
        val req = DownloadManager.Request(Uri.parse(url)).setTitle("Kumanda Güncellemesi").setDescription("İndiriliyor...").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setDestinationUri(Uri.fromFile(destination))
        val downloadId = (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
        val onComplete = object : BroadcastReceiver() {
            override fun onReceive(ctxt: Context, intent: Intent) {
                if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) == downloadId) {
                    unregisterReceiver(this)
                    val apkUri = FileProvider.getUriForFile(this@MainActivity, "$packageName.provider", destination)
                    startActivity(Intent(Intent.ACTION_VIEW).apply { setDataAndType(apkUri, "application/vnd.android.package-archive"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK) })
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) registerReceiver(onComplete, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_EXPORTED)
        else registerReceiver(onComplete, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
    }

    private fun stopScreenShare() {
        startService(Intent(this, ScreenCaptureService::class.java).apply { action = "STOP" })
        isSharingScreen = false
        btnToggleScreenShare.text = "📱 Ekranı Paylaş"
        btnToggleScreenShare.background = roundedBg(0xFF7B1FA2.toInt(), 12f)
    }

    private fun startUdpListener() {
        Thread {
            try {
                val socket = DatagramSocket(8888); val buffer = ByteArray(1024)
                while (isUdpListening) {
                    val packet = DatagramPacket(buffer, buffer.size); socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length)
                    if (msg.startsWith("ANYPAY_DISCOVERY:")) {
                        val p = msg.split(":"); if (p.size >= 5) runOnUiThread { updateOrAddDevice(p[1], "${p[3]}:${p[4]}", p[2], true) }
                    }
                }
            } catch (_: Exception) {}
        }.start()
    }

    private fun updateOrAddDevice(id: String, host: String, tag: String, online: Boolean): DeviceItem {
        val now = System.currentTimeMillis()
        if (online) {
            deviceList.filter { it.host == host && it.id != id }.forEach { oldDev ->
                oldDev.isOnline = false
            }
        }
        var existing = deviceList.find { it.id == id }
        if (existing != null) {
            existing.host = host
            existing.isOnline = online
            if (online) existing.lastSeenMs = now
        } else {
            existing = DeviceItem(id, host, tag, isOnline = online, lastSeenMs = if (online) now else 0L)
            deviceList.add(existing)
        }
        saveDevices(); refreshDisplayedDevices()
        if (activeDevice?.id == id) {
            activeDevice?.host = host; activeDevice?.isOnline = online
            txtActiveDeviceName.text = "Aktif: ${activeDevice?.nameTag} ($host)"; updateConnectionUi(online)
        }
        return existing
    }

    private fun switchTab(tabIndex: Int) {
        currentTabIndex = tabIndex
        panelTabDevices.visibility = if (tabIndex == 0) View.VISIBLE else View.GONE
        panelTabMedia.visibility = if (tabIndex == 1) View.VISIBLE else View.GONE
        panelTabSefimWrapper?.visibility = if (tabIndex == 2) View.VISIBLE else View.GONE

        val activeBg = if (isDarkMode) Color.parseColor("#0369A1") else Color.parseColor("#E0F2FE")
        val activeTxt = if (isDarkMode) Color.WHITE else Color.parseColor("#0369A1")
        val inactiveTxt = if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")

        fun styleTab(btn: Button?, selected: Boolean) {
            if (btn == null) return
            btn.background = if (selected) roundedBg(activeBg, 14f) else null
            btn.setTextColor(if (selected) activeTxt else inactiveTxt)
        }
        styleTab(tabDevices, tabIndex == 0)
        styleTab(tabMedia, tabIndex == 1)
        styleTab(tabSefim, tabIndex == 2)
    }

    private fun selectDevice(device: DeviceItem) {
        try {
            if (isSharingScreen) stopScreenShare()
            activeDevice = device
            txtActiveDeviceName.text = "Aktif: ${device.nameTag} (${device.host})"
            updateConnectionUi(device.isOnline)
            playlist.clear(); mediaAdapter.notifyDataSetChanged()
            saveDevices(); refreshDisplayedDevices()
            checkAllDevicesStatus()
            if (device.isOnline) syncSefimBackupWithMenuboard()
        } catch (_: Exception) {}
    }

    private fun loadSavedDevices() {
        val json = getSharedPreferences("remote_prefs", Context.MODE_PRIVATE).getString("device_list_json", null)
        if (!json.isNullOrEmpty()) {
            try {
                val loaded: MutableList<DeviceItem>? = gson.fromJson(json, object : TypeToken<MutableList<DeviceItem>>() {}.type)
                if (loaded != null) {
                    deviceList = loaded.distinctBy { it.id }.toMutableList()
                    deviceList.forEach { it.isOnline = false }
                }
            } catch (_: Exception) { deviceList = mutableListOf() }
        }
    }

    private fun saveDevices() { getSharedPreferences("remote_prefs", Context.MODE_PRIVATE).edit().putString("device_list_json", gson.toJson(deviceList)).apply() }
    override fun onResume() { super.onResume(); handler.post(heartbeatRunnable) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(heartbeatRunnable) }

    private fun updateConnectionUi(connected: Boolean) {
        isConnected = connected
        runOnUiThread { txtConnectionStatus.text = if (connected) "Bağlı" else "Bağlı Değil"; txtConnectionStatus.setTextColor(if (connected) 0xFF16A34A.toInt() else 0xFFDC2626.toInt()) }
    }

    private fun fetchPlaylist() {
        val host = activeDevice?.host ?: return
        httpClient.newCall(Request.Builder().url("http://$host/api/playlist").build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: "[]"
                val ok = response.isSuccessful
                response.close()
                if (ok) {
                    try {
                        val parsed: MutableList<MediaItemModel>? = gson.fromJson(body, object : TypeToken<MutableList<MediaItemModel>>() {}.type)
                        runOnUiThread {
                            playlist = parsed ?: mutableListOf()
                            mediaAdapter.notifyDataSetChanged()
                        }
                    } catch (_: Exception) {}
                }
            }
        })
    }

    private fun uploadMediaFile(uri: Uri, durationSec: Int, waitAfterSec: Int, animation: String) {
        val host = activeDevice?.host ?: return
        val contentResolver = applicationContext.contentResolver
        val isVideo = (contentResolver.getType(uri) ?: "").startsWith("video")
        var fileName = "media_${System.currentTimeMillis()}"
        contentResolver.query(uri, null, null, null, null)?.use { c -> val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (c.moveToFirst() && idx >= 0) fileName = c.getString(idx).replace(Regex("[^a-zA-Z0-9._-]"), "_") }
        var fileDurSec = 0
        if (isVideo) {
            val ret = MediaMetadataRetriever()
            try { ret.setDataSource(this, uri); fileDurSec = ((ret.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L) / 1000).toInt() } catch (_: Exception) {} finally { try { ret.release() } catch (_: Exception) {} }
        }
        val totalLen = try { contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L } catch (_: Exception) { -1L }
        Toast.makeText(this, "Yükleniyor ($fileName)...", Toast.LENGTH_SHORT).show()
        uploadProgressBar?.visibility = View.VISIBLE; uploadProgressBar?.progress = 0

        val body = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaTypeOrNull()
            override fun contentLength(): Long = totalLen
            override fun writeTo(sink: okio.BufferedSink) {
                contentResolver.openInputStream(uri)?.use { inp ->
                    val buf = ByteArray(65536); var r: Int; var up = 0L; var lastP = -1
                    while (inp.read(buf).also { r = it } != -1) {
                        sink.write(buf, 0, r)
                        if (totalLen > 0) { up += r; val p = ((up * 100) / totalLen).toInt(); if (p != lastP) { lastP = p; runOnUiThread { uploadProgressBar?.progress = p } } }
                    }
                }
            }
        }
        httpClient.newCall(Request.Builder().url("http://$host/api/upload_raw?filename=${Uri.encode(fileName)}").post(body).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { uploadProgressBar?.visibility = View.GONE; Toast.makeText(this@MainActivity, "Yükleme Başarısız!", Toast.LENGTH_LONG).show() } }
            override fun onResponse(call: Call, response: Response) {
                val ok = response.isSuccessful; response.close()
                runOnUiThread { uploadProgressBar?.visibility = View.GONE }
                if (ok) {
                    playlist.add(MediaItemModel(id = System.currentTimeMillis().toString(), fileName = fileName, type = if (isVideo) "video" else "image", durationSec = durationSec, waitAfterSec = waitAfterSec, animation = animation, fileDurationSec = fileDurSec, fileSizeBytes = if (totalLen > 0) totalLen else 0L))
                    syncPlaylistToMenuboard()
                } else runOnUiThread { Toast.makeText(this@MainActivity, "Sunucu dosyayı kaydedemedi!", Toast.LENGTH_SHORT).show() }
            }
        })
    }

    private fun syncPlaylistToMenuboard() {
        val host = activeDevice?.host ?: return
        httpClient.newCall(Request.Builder().url("http://$host/api/playlist").post(gson.toJson(playlist).toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { runOnUiThread { Toast.makeText(this@MainActivity, "Senkronizasyon Başarısız!", Toast.LENGTH_SHORT).show() } }
            override fun onResponse(call: Call, response: Response) { response.close(); runOnUiThread { Toast.makeText(this@MainActivity, "Menuboard Güncellendi!", Toast.LENGTH_SHORT).show(); fetchPlaylist() } }
        })
    }

    private fun showEditTagDialog(device: DeviceItem) {
        val input = EditText(this).apply { hint = "Örn: 1, 2 veya Kasa"; setText(device.nameTag) }
        AlertDialog.Builder(this).setTitle("Nametag Belirle").setView(input).setPositiveButton("Kaydet") { _, _ ->
            val newTag = input.text.toString().trim()
            if (newTag.isNotEmpty()) {
                device.nameTag = newTag; saveDevices(); refreshDisplayedDevices()
                if (activeDevice?.id == device.id) txtActiveDeviceName.text = "Aktif: ${device.nameTag} (${device.host})"
                httpClient.newCall(Request.Builder().url("http://${device.host}/api/tag?tag=${Uri.encode(newTag)}").post("".toRequestBody(null)).build()).enqueue(object : Callback { override fun onFailure(call: Call, e: IOException) {}; override fun onResponse(call: Call, response: Response) { response.close() } })
            }
        }.setNegativeButton("İptal", null).show()
    }

    private fun toggleFindDevice(device: DeviceItem) {
        device.isFinding = !device.isFinding; deviceAdapter.notifyDataSetChanged()
        httpClient.newCall(Request.Builder().url("http://${device.host}/api/identify?show=${device.isFinding}&tag=${Uri.encode(device.nameTag)}").post("".toRequestBody(null)).build()).enqueue(object : Callback { override fun onFailure(call: Call, e: IOException) {}; override fun onResponse(call: Call, response: Response) { response.close() } })
    }

    override fun onDestroy() { super.onDestroy(); isUdpListening = false }

    inner class SefimProductAdapter : RecyclerView.Adapter<SefimProductAdapter.SefimViewHolder>() {
        inner class SefimViewHolder(v: View, val cbInclude: CheckBox, val imgPhoto: ImageView, val btnPickPhoto: ImageButton, val txtName: TextView, val txtChoices: TextView, val txtAllergen: TextView, val txtPrice: TextView, val btnEditRecipe: Button) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SefimViewHolder {
            val row = LinearLayout(parent.context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(12, 12, 12, 12); layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 8 } }
            val cb = CheckBox(parent.context)
            val pf = FrameLayout(parent.context).apply { layoutParams = LinearLayout.LayoutParams(125, 125).apply { leftMargin = 6 }; setBackgroundColor(Color.parseColor("#33888888")) }
            val img = ImageView(parent.context).apply { scaleType = ImageView.ScaleType.CENTER_CROP; layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) }
            val cam = ImageButton(parent.context).apply { setImageResource(android.R.drawable.ic_menu_camera); setBackgroundResource(android.R.drawable.list_selector_background); layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) }
            pf.addView(img); pf.addView(cam)
            val mid = LinearLayout(parent.context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = 16; rightMargin = 10 } }
            val tN = TextView(parent.context).apply { textSize = 15f; typeface = Typeface.DEFAULT_BOLD }
            val tC = TextView(parent.context).apply { textSize = 11f }
            val tA = TextView(parent.context).apply { textSize = 11f; setTextColor(Color.parseColor("#FF5252")); typeface = Typeface.DEFAULT_BOLD; visibility = View.GONE }
            mid.addView(tN); mid.addView(tC); mid.addView(tA)
            val rCol = LinearLayout(parent.context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END or Gravity.CENTER_VERTICAL }
            val tP = TextView(parent.context).apply { textSize = 15f; typeface = Typeface.DEFAULT_BOLD }
            val bR = Button(parent.context).apply { text = "📝 İçerik"; textSize = 10f; isAllCaps = false; setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#37474F"), 8f); layoutParams = LinearLayout.LayoutParams(170, 82).apply { topMargin = 6 } }
            rCol.addView(tP); rCol.addView(bR); row.addView(cb); row.addView(pf); row.addView(mid); row.addView(rCol)
            return SefimViewHolder(row, cb, img, cam, tN, tC, tA, tP, bR)
        }
        override fun onBindViewHolder(holder: SefimViewHolder, position: Int) {
            val item = filteredSefimProducts.getOrNull(position) ?: return
            val pName = item.productName ?: ""
            val (_, textColor, accentColor) = getSelectedThemeColors()
            val fontSize = fontSizeValues.getOrElse(spinnerSefimFontSize.selectedItemPosition) { 18f }
            holder.cbInclude.setOnCheckedChangeListener(null); holder.cbInclude.isChecked = item.isSelected
            holder.cbInclude.setOnCheckedChangeListener { _, isChecked -> item.isSelected = isChecked; saveLocalSefimState() }
            val cachedB64 = item.imageBase64 ?: productMetaCache[pName]?.imageBase64
            if (!cachedB64.isNullOrEmpty()) {
                try { val b = Base64.decode(cachedB64, Base64.DEFAULT); holder.imgPhoto.setImageBitmap(BitmapFactory.decodeByteArray(b, 0, b.size)); holder.btnPickPhoto.alpha = 0.15f }
                catch (_: Exception) { holder.imgPhoto.setImageDrawable(null); holder.btnPickPhoto.alpha = 0.85f }
            } else { holder.imgPhoto.setImageDrawable(null); holder.btnPickPhoto.alpha = 0.85f }
            holder.btnPickPhoto.setOnClickListener {
                if (!cachedB64.isNullOrEmpty()) {
                    AlertDialog.Builder(this@MainActivity).setTitle(pName).setItems(arrayOf("📷 Yeni Görsel Seç", "🗑️ Mevcut Görseli Kaldır")) { _, w ->
                        if (w == 0) { pendingPhotoProductName = pName; pickProductPhotoLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*" }) }
                        else { productMetaCache[pName]?.imageBase64 = null; item.imageBase64 = null; saveLocalSefimState(); pushSefimBackupToMenuboard(); notifyDataSetChanged() }
                    }.show()
                } else { pendingPhotoProductName = pName; pickProductPhotoLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*" }) }
            }
            holder.txtName.text = pName; holder.txtName.setTextColor(textColor); holder.txtName.textSize = fontSize; holder.txtName.setTypeface(null, if (cbSefimBold.isChecked) Typeface.BOLD else Typeface.NORMAL)
            holder.txtPrice.text = item.price ?: ""; holder.txtPrice.setTextColor(accentColor); holder.txtPrice.textSize = fontSize; holder.txtPrice.setTypeface(null, Typeface.BOLD)
            val sub = buildString { val f = buildFilteredChoicesString(item); if (f.isNotEmpty()) append("↳ $f"); val r = item.recipeContent ?: ""; if (r.isNotEmpty()) { if (isNotEmpty()) append("\n"); append("🍽️ İçerik: $r") } }
            if (sub.isNotEmpty()) { holder.txtChoices.visibility = View.VISIBLE; holder.txtChoices.text = sub; holder.txtChoices.setTextColor(accentColor); holder.txtChoices.textSize = (fontSize - 4f).coerceAtLeast(10f) } else holder.txtChoices.visibility = View.GONE
            val alg = computeAllergenWarning(item)
            if (alg.isNotEmpty()) { holder.txtAllergen.visibility = View.VISIBLE; holder.txtAllergen.text = "⚠️ Alerjen: $alg" } else holder.txtAllergen.visibility = View.GONE
            holder.btnEditRecipe.setOnClickListener { showEditRecipeAndAllergenDialog(item) }
        }
        override fun getItemCount(): Int = filteredSefimProducts.size
    }

    inner class DeviceAdapter : RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder>() {
        inner class DeviceViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val viewStatusDot: View = v.findViewById(R.id.viewStatusDot)
            val txtDeviceTag: TextView = v.findViewById(R.id.txtDeviceTag)
            val txtDeviceIp: TextView = v.findViewById(R.id.txtDeviceIp)
            val btnEditTag: ImageButton = v.findViewById(R.id.btnEditTag)
            val btnFindDevice: Button = v.findViewById(R.id.btnFindDevice)
            val btnDeleteDevice: ImageButton = v.findViewById(R.id.btnDeleteDevice)
            var btnDynamicSettings: Button? = null
            init {
                val rowLayout = btnFindDevice.parent as? LinearLayout
                val existingId = resources.getIdentifier("btnDeviceSettings", "id", packageName)
                val existingBtn = if (existingId != 0) v.findViewById<View>(existingId) else null
                if (existingBtn is Button) btnDynamicSettings = existingBtn
                else if (existingBtn != null) existingBtn.setOnClickListener { val p = adapterPosition; if (p != RecyclerView.NO_POSITION && p < displayedDeviceList.size) showDeviceAdvancedMenu(displayedDeviceList[p]) }
                else if (rowLayout != null) {
                    val b = Button(v.context).apply { text = "⚙️ Ayarlar"; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE); background = roundedBg(Color.parseColor("#0284C7"), 12f); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 92).apply { leftMargin = 8; rightMargin = 4 } }
                    rowLayout.addView(b, (rowLayout.indexOfChild(btnFindDevice) + 1).coerceAtMost(rowLayout.childCount)); btnDynamicSettings = b
                }
            }
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = DeviceViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_device, parent, false))
        override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
            val dev = displayedDeviceList.getOrNull(position) ?: return
            holder.itemView.background = cardBg()
            holder.txtDeviceTag.setTextColor(if (isDarkMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A"))
            holder.txtDeviceIp.setTextColor(if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B"))

            val verSuffix = if (dev.isOnline && !dev.version.isNullOrEmpty()) " (v${dev.version})" else ""
            holder.txtDeviceTag.text = "${if (activeDevice?.id == dev.id) "✓ " else ""}${dev.nameTag}$verSuffix"
            holder.txtDeviceIp.text = dev.host
            holder.viewStatusDot.background = circleBg(if (dev.isOnline) 0xFF16A34A.toInt() else 0xFFDC2626.toInt())
            holder.btnFindDevice.text = if (dev.isFinding) "Gizle" else "Bul"
            holder.btnFindDevice.background = roundedBg(if (dev.isFinding) 0xFFDC2626.toInt() else 0xFFF59E0B.toInt(), 12f)
            holder.btnDynamicSettings?.background = roundedBg(0xFF0284C7.toInt(), 12f)

            holder.itemView.setOnClickListener {
                selectDevice(dev)
                if (dev.isOnline) switchTab(1)
                else Toast.makeText(this@MainActivity, "${dev.nameTag} şu an çevrimdışı (eski kayıt olabilir).", Toast.LENGTH_SHORT).show()
            }
            holder.btnEditTag.setOnClickListener { showEditTagDialog(dev) }
            holder.btnFindDevice.setOnClickListener { toggleFindDevice(dev) }
            holder.btnDynamicSettings?.setOnClickListener { showDeviceAdvancedMenu(dev) }
            holder.btnDeleteDevice.setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("Cihazı Kaldır").setMessage("${dev.nameTag} silinsin mi?").setPositiveButton("Kaldır") { _, _ ->
                    deviceList.removeAll { it.id == dev.id }
                    if (activeDevice?.id == dev.id) {
                        activeDevice = deviceList.firstOrNull()
                        if (activeDevice != null) selectDevice(activeDevice!!) else { txtActiveDeviceName.text = "Seçili Cihaz Yok"; playlist.clear(); mediaAdapter.notifyDataSetChanged() }
                    }
                    saveDevices(); refreshDisplayedDevices()
                }.setNegativeButton("İptal", null).show()
            }
        }
        override fun getItemCount(): Int = displayedDeviceList.size
    }

    inner class MediaAdapter : RecyclerView.Adapter<MediaAdapter.MediaViewHolder>() {
        inner class MediaViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val imgThumb: ImageView = v.findViewById(R.id.imgThumb)
            val txtTypeBadge: TextView = v.findViewById(R.id.txtTypeBadge)
            val txtFileName: TextView = v.findViewById(R.id.txtFileName)
            val txtDetails: TextView = v.findViewById(R.id.txtDetails)
            val txtAnimBadge: TextView = v.findViewById(R.id.txtAnimBadge)
            val btnEdit: ImageButton = v.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = v.findViewById(R.id.btnDelete)
            var btnToggleVisibility: ImageButton? = null

            init {
                val actionParent = btnEdit.parent as? LinearLayout
                if (actionParent != null) {
                    val density = v.resources.displayMetrics.density
                    val sizePx = (38 * density).toInt()
                    val eyeBtn = ImageButton(v.context).apply {
                        setImageResource(android.R.drawable.ic_menu_view)
                        setBackgroundResource(android.R.drawable.list_selector_background)
                        scaleType = ImageView.ScaleType.CENTER_INSIDE
                        contentDescription = "Göster / Gizle"
                        layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply { marginEnd = (4 * density).toInt() }
                    }
                    actionParent.addView(eyeBtn, actionParent.indexOfChild(btnEdit).coerceAtLeast(0))
                    btnToggleVisibility = eyeBtn
                }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = MediaViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_media, parent, false))

        override fun onBindViewHolder(holder: MediaViewHolder, position: Int) {
            val item = playlist.getOrNull(position) ?: return
            val host = activeDevice?.host ?: ""

            holder.itemView.background = cardBg()
            holder.txtFileName.setTextColor(if (isDarkMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A"))
            holder.txtDetails.setTextColor(if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#475569"))
            holder.txtAnimBadge.setTextColor(if (isDarkMode) Color.parseColor("#38BDF8") else Color.parseColor("#0284C7"))

            holder.txtFileName.text = if (item.isHidden) "${item.fileName} (Gizli)" else item.fileName
            holder.txtAnimBadge.text = "Animasyon: ${animOptions.getOrNull(animValues.indexOf(item.animation)) ?: "Solma"}"

            val contentAlpha = if (item.isHidden) 0.40f else 1.0f
            holder.imgThumb.alpha = contentAlpha; holder.txtFileName.alpha = contentAlpha; holder.txtDetails.alpha = contentAlpha
            holder.btnToggleVisibility?.alpha = if (item.isHidden) 0.25f else 1.0f
            holder.btnToggleVisibility?.setOnClickListener {
                item.isHidden = !item.isHidden
                val pos = holder.adapterPosition
                if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos)
                syncPlaylistToMenuboard()
            }

            holder.itemView.setOnClickListener { showShareMediaDialog(item) }

            if (item.type == "rtsp") {
                holder.txtTypeBadge.text = "RTSP"
                holder.txtTypeBadge.background = roundedBg(0xFFEA580C.toInt(), 6f)
                val camCnt = item.rtspCameraCount.coerceIn(1, 4)
                val durStr = if (item.durationSec > 0) "${item.durationSec}sn" else "Sürekli"
                val divStr = if (camCnt > 1) " | Çizgi:${item.rtspDividerThicknessDp}dp" else ""
                val audStr = if (item.rtspAudioEnabled) " | Sesli" else ""
                holder.txtDetails.text = "$camCnt Kamera | $durStr$divStr$audStr"
                holder.imgThumb.setImageResource(android.R.drawable.presence_video_online)
                holder.imgThumb.setBackgroundColor(Color.parseColor(if (isDarkMode) "#431407" else "#FFF7ED"))
                holder.btnEdit.setOnClickListener { showRtspConfigDialog(existingItem = item) }
            } else if (item.type == "web") {
                holder.txtTypeBadge.text = "URL"; holder.txtTypeBadge.background = roundedBg(0xFF0D9488.toInt(), 6f)
                val spd = scrollSpeedLabels.getOrElse(scrollSpeedValues.indexOf(item.webScrollSpeed ?: "medium")) { "Orta" }
                val scr = when { item.scrollUntilEnd -> "Sonuna Kadar ($spd)"; item.autoScroll -> "${item.durationSec}sn ($spd)"; else -> "${item.durationSec}sn Sabit" }
                holder.txtDetails.text = "$scr | Zoom:%${item.webZoomPercent}${if (item.showQr) " | QR" else ""}"
                holder.imgThumb.setImageResource(android.R.drawable.ic_menu_compass); holder.imgThumb.setBackgroundColor(Color.parseColor(if (isDarkMode) "#134E4A" else "#E0F2F1"))
                holder.btnEdit.setOnClickListener { showUrlConfigDialog(existingItem = item) }
            } else if (item.type == "instagram") {
                holder.txtTypeBadge.text = "IG"; holder.txtTypeBadge.background = roundedBg(0xFFDB2777.toInt(), 6f)
                val modeStr = if (item.scrollUntilEnd) "Medyalar Bitene Kadar" else "${item.durationSec}sn"
                val fltStr = when (item.igMediaFilter) { "photo" -> "Fotoğraf"; "video" -> "Video"; else -> "Tümü" }
                val audioStr = if (item.igAudioEnabled) " | Sesli" else ""
                holder.txtDetails.text = "IG: $modeStr | $fltStr$audioStr"
                holder.imgThumb.setImageResource(android.R.drawable.ic_menu_camera); holder.imgThumb.setBackgroundColor(Color.parseColor(if (isDarkMode) "#831843" else "#FCE4EC"))
                holder.btnEdit.setOnClickListener { checkInstagramStatusAndOpenDialog(existingItem = item) }
            } else {
                val sizeStr = formatFileSize(item.fileSizeBytes)
                val sizeSuffix = if (sizeStr.isNotEmpty()) " | $sizeStr" else ""
                val totDur = formatDurationSec(item.fileDurationSec)
                val durSuffix = if (totDur.isNotEmpty()) " ($totDur)" else ""
                holder.txtTypeBadge.text = if (item.type == "video") "VIDEO" else "RESIM"
                holder.txtTypeBadge.background = roundedBg(if (item.type == "video") 0xFF2563EB.toInt() else 0xFF16A34A.toInt(), 6f)
                holder.txtDetails.text = if (item.type == "video") "Video: ${if (item.durationSec > 0) "${item.durationSec}sn kesit" else "Tamamı"}$durSuffix | +${item.waitAfterSec}s ara$sizeSuffix"
                else "Resim: ${if (item.durationSec > 0) item.durationSec else 10}s süre | +${item.waitAfterSec}s ara$sizeSuffix"
                holder.imgThumb.setBackgroundColor(Color.TRANSPARENT)
                Glide.with(holder.itemView.context).load("http://$host/api/thumbnail?filename=${item.fileName}").diskCacheStrategy(DiskCacheStrategy.ALL).centerCrop().into(holder.imgThumb)
                holder.btnEdit.setOnClickListener {
                    val edtDur = EditText(this@MainActivity).apply { hint = "Süre (0=tamamı)"; inputType = InputType.TYPE_CLASS_NUMBER; setText(item.durationSec.toString()) }
                    val edtWait = EditText(this@MainActivity).apply { hint = "Ara Bekleme (sn)"; inputType = InputType.TYPE_CLASS_NUMBER; setText(item.waitAfterSec.toString()) }
                    val spAnim = Spinner(this@MainActivity).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, animOptions); val idx = animValues.indexOf(item.animation); if (idx >= 0) setSelection(idx) }
                    val layout = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(50, 40, 50, 10); addView(TextView(this@MainActivity).apply { text = "Oynatma Süresi (sn):" }); addView(edtDur); addView(TextView(this@MainActivity).apply { text = "Ara Bekleme (sn):" }); addView(edtWait); addView(TextView(this@MainActivity).apply { text = "Giriş Animasyonu:" }); addView(spAnim) }
                    AlertDialog.Builder(this@MainActivity).setTitle("Medya Ayarları").setView(layout).setPositiveButton("Kaydet") { _, _ ->
                        item.durationSec = edtDur.text.toString().toIntOrNull() ?: item.durationSec
                        item.waitAfterSec = edtWait.text.toString().toIntOrNull() ?: item.waitAfterSec
                        item.animation = animValues[spAnim.selectedItemPosition]
                        syncPlaylistToMenuboard()
                    }.setNegativeButton("İptal", null).show()
                }
            }

            holder.btnDelete.setOnClickListener {
                val pos = holder.adapterPosition
                if (pos == RecyclerView.NO_POSITION || pos >= playlist.size) return@setOnClickListener
                AlertDialog.Builder(this@MainActivity).setTitle("Öğeyi Sil").setMessage("${item.fileName} silinsin mi?").setPositiveButton("Sil") { _, _ ->
                    if (pos < playlist.size) playlist.removeAt(pos)
                    syncPlaylistToMenuboard()
                }.setNegativeButton("İptal", null).show()
            }
        }
        override fun getItemCount(): Int = playlist.size
    }
}
