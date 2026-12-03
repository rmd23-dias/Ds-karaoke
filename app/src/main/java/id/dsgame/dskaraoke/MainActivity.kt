package id.dsgame.dskaraoke

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.text.Editable
import android.text.TextWatcher
import android.os.Handler
import android.os.Looper
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val bg = Color.rgb(12, 9, 20)
    private val purple = Color.rgb(168, 85, 247)
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private lateinit var searchBox: EditText
    private lateinit var results: LinearLayout
    private lateinit var player: WebView
    private lateinit var status: TextView
    private lateinit var suggestions: LinearLayout
    private lateinit var queueButton: Button
    private val suggestionHandler = Handler(Looper.getMainLooper())
    private var suggestionTask: Runnable? = null
    private var currentVideoId: String? = null
    private val queue = mutableListOf<Pair<String,String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        buildHome()
    }

    private fun label(text: String, size: Float, color: Int = Color.WHITE): TextView =
        TextView(this).apply { this.text=text; textSize=size; setTextColor(color); typeface=Typeface.DEFAULT_BOLD; setPadding(12,10,12,10) }

    private fun button(text: String, action: () -> Unit): Button =
        Button(this).apply {
            this.text=text
            isFocusable=true
            isFocusableInTouchMode=true
            setOnClickListener { action() }
            setTextColor(Color.WHITE)
            val states = arrayOf(
                intArrayOf(android.R.attr.state_focused),
                intArrayOf(android.R.attr.state_pressed),
                intArrayOf()
            )
            val colors = intArrayOf(Color.rgb(0,220,255), Color.rgb(126,34,206), purple)
            setBackgroundTintList(android.content.res.ColorStateList(states, colors))
            setOnFocusChangeListener { view, focused ->
                view.scaleX = if (focused) 1.045f else 1f
                view.scaleY = if (focused) 1.045f else 1f
                view.elevation = if (focused) 14f else 2f
                setTextColor(if (focused) Color.BLACK else Color.WHITE)
            }
        }

    private fun buildHome() {
        root = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(22,14,22,14) }
        val header = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ds_karaoke_icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo DS KARAOKE"
        }
        header.addView(logo, LinearLayout.LayoutParams(68, 68).apply { rightMargin = 12 })
        val brand = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER_VERTICAL }
        brand.addView(label("DS KARAOKE", 28f, purple))
        brand.addView(label("NYANYIKAN LAGU FAVORITMU", 11f, Color.LTGRAY))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(label("Karaoke YouTube • Android TV", 13f, Color.LTGRAY))
        root.addView(header)
        root.addView(label("Cari semua lagu karaoke", 19f))
        val searchRow = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        searchBox = EditText(this).apply {
            hint="Ketik judul lagu atau penyanyi"; setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            textSize=17f; setSingleLine(true); isFocusable=true; isFocusableInTouchMode=true
            setPadding(18,8,18,8)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(39,31,53)); cornerRadius=12f
                setStroke(2, Color.rgb(105,85,130))
            }
            setOnFocusChangeListener { view, focused ->
                (view.background as? android.graphics.drawable.GradientDrawable)?.setStroke(
                    if (focused) 4 else 2, if (focused) Color.rgb(0,220,255) else Color.rgb(105,85,130)
                )
                view.scaleX = if (focused) 1.015f else 1f
            }
        }
        searchRow.addView(searchBox, LinearLayout.LayoutParams(0,58,1f))
        searchRow.addView(button("CARI") { searchSongs() })
        root.addView(searchRow)
        suggestions = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(25,20,38)) }
        root.addView(suggestions)
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { scheduleSuggestions(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
        status = label("Ketik judul lagu atau nama penyanyi.", 13f, Color.LTGRAY)
        root.addView(status)
        val body = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        results = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        val leftScroll = ScrollView(this).apply { addView(results) }
        body.addView(leftScroll, LinearLayout.LayoutParams(0,-1,1.1f))
        player = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled=true; settings.domStorageEnabled=true; settings.mediaPlaybackRequiresUserGesture=false
            isFocusable=true; isFocusableInTouchMode=true
            webChromeClient=WebChromeClient()
            webViewClient=WebViewClient()
            setOnFocusChangeListener { view, focused ->
                view.elevation = if (focused) 12f else 0f
            }
        }
        body.addView(player, LinearLayout.LayoutParams(0,-1,1.4f))
        root.addView(body, LinearLayout.LayoutParams(-1,0,1f))
        val footer = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        footer.addView(button("JEDA / LANJUT") { player.evaluateJavascript("if(window.ytPlayer){if(window.ytPlayer.getPlayerState()===1){window.ytPlayer.pauseVideo()}else{window.ytPlayer.playVideo()}}", null) })
        footer.addView(button("ANTREAN (0)") { showQueue() }.also { queueButton = it })
        footer.addView(button("MIKROFON") { requestMic() })
        footer.addView(label("Skor otomatis akan ditambahkan setelah acuan nada lagu tersedia.", 11f, Color.LTGRAY))
        root.addView(footer)
        setContentView(root)
    }

    private fun scheduleSuggestions(raw: String) {
        suggestionTask?.let { suggestionHandler.removeCallbacks(it) }
        val query = raw.trim()
        if (query.length < 2) { suggestions.removeAllViews(); return }
        val task = Runnable {
            worker.execute {
                try {
                    val q = URLEncoder.encode(query, "UTF-8")
                    val url = URL("https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&q=$q")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout=8000; conn.readTimeout=8000
                    val data = conn.inputStream.bufferedReader().use { it.readText() }
                    val arr = org.json.JSONArray(data).getJSONArray(1)
                    val values = (0 until arr.length()).map { arr.getString(it) }.take(6)
                    runOnUiThread {
                        suggestions.removeAllViews()
                        values.forEach { value ->
                            suggestions.addView(button("⌕  $value") {
                                searchBox.setText(value); searchBox.setSelection(value.length); suggestions.removeAllViews(); searchSongs()
                            })
                        }
                    }
                } catch (_: Exception) { }
            }
        }
        suggestionTask = task
        suggestionHandler.postDelayed(task, 350)
    }

    private fun searchSongs() {
        val query = searchBox.text.toString().trim()
        if (query.isEmpty()) { status.text="Ketik judul lagu atau nama penyanyi."; return }
        if (BuildConfig.YOUTUBE_API_KEY.isBlank()) {
            results.removeAllViews()
            suggestions.removeAllViews()
            status.text="Pencarian YouTube dibuka di panel kanan. Gunakan tombol arah remote dan OK untuk memilih video."
            val q = URLEncoder.encode(query, "UTF-8")
            player.loadUrl("https://m.youtube.com/results?search_query=$q")
            player.requestFocus()
            return
        }
        status.text="Sedang mencari lagu…"
        worker.execute {
            try {
                val q=URLEncoder.encode("$query karaoke","UTF-8")
                val url=URL("https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=15&q=$q&key=${BuildConfig.YOUTUBE_API_KEY}")
                val conn=url.openConnection() as HttpURLConnection
                conn.connectTimeout=15000; conn.readTimeout=15000
                val data=conn.inputStream.bufferedReader().use { it.readText() }
                val items=JSONObject(data).getJSONArray("items")
                val found=mutableListOf<Triple<String,String,String>>()
                for(i in 0 until items.length()) {
                    val item=items.getJSONObject(i); val id=item.getJSONObject("id").getString("videoId")
                    val snippet=item.getJSONObject("snippet")
                    found.add(Triple(id,snippet.getString("title"),snippet.getString("channelTitle")))
                }
                runOnUiThread {
                    suggestions.removeAllViews(); results.removeAllViews(); status.text="Ditemukan ${found.size} video karaoke. Pilih lagu dengan tombol arah lalu OK."
                    found.forEach { (id,title,channel) ->
                        val row=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(4,4,4,8) }
                        row.addView(button("▶  $title  •  $channel") { playVideo(id); currentVideoId=id; if (queue.none { it.first==id }) queue.add(id to title); updateQueueButton(); status.text="Memutar: $title" })
                        row.addView(button("+ TAMBAH ANTREAN") { queue.add(id to title); updateQueueButton(); status.text="Ditambahkan ke antrean: ${queue.size} lagu." })
                        results.addView(row)
                    }
                }
            } catch(e: Exception) {
                runOnUiThread { status.text="Pencarian gagal. Periksa internet dan API key YouTube."; }
            }
        }
    }

    private fun playVideo(id: String) {
        val html="""<!doctype html><html><body style="margin:0;background:#000"><div id="player"></div><script src="https://www.youtube.com/iframe_api"></script><script>function onYouTubeIframeAPIReady(){window.ytPlayer=new YT.Player('player',{width:'100%',height:'100%',videoId:'$id',playerVars:{autoplay:1,controls:1,disablekb:0,playsinline:1,rel:0}});}</script></body></html>"""
        player.loadDataWithBaseURL("https://www.youtube-nocookie.com",html,"text/html","UTF-8",null)
        player.requestFocus()
    }

    private fun updateQueueButton() {
        if (::queueButton.isInitialized) queueButton.text = "ANTREAN (${queue.size})"
    }

    private fun showQueue() {
        if (queue.isEmpty()) {
            android.app.AlertDialog.Builder(this).setTitle("Antrean lagu").setMessage("Belum ada lagu dalam antrean.").setPositiveButton("TUTUP", null).show()
            return
        }
        val names = queue.mapIndexed { i, item -> "${i + 1}. ${item.second}" }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("Pilih lagu untuk diputar")
            .setItems(names) { _, index ->
                val selected = queue.removeAt(index)
                playVideo(selected.first)
                currentVideoId = selected.first
                updateQueueButton()
                status.text = "Memutar dari antrean: ${selected.second}"
            }
            .setNeutralButton("KOSONGKAN") { _, _ -> queue.clear(); updateQueueButton(); status.text = "Antrean dikosongkan." }
            .setNegativeButton("TUTUP", null)
            .show()
    }

    private fun requestMic() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) {
            status.text="Izin mikrofon aktif. Penilaian nada belum aktif sampai acuan nada lagu tersedia."
        } else requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),77)
    }

    override fun onDestroy() { super.onDestroy(); worker.shutdownNow(); player.destroy() }
}
