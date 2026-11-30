package com.khmerai.videoeditor

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 14, 29)
    private val panel = Color.rgb(20, 28, 48)
    private val cyan = Color.rgb(32, 211, 220)
    private val white = Color.rgb(238, 244, 255)
    private val muted = Color.rgb(154, 169, 194)
    private val prefs by lazy { getSharedPreferences("editor_settings", MODE_PRIVATE) }
    private var selectedVideo: Uri? = null
    private val history = mutableListOf<String>()
    private lateinit var root: LinearLayout
    private lateinit var videoLabel: TextView
    private var videoPreview: VideoView? = null
    private var progressBar: ProgressBar? = null
    private var progressText: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        selectedVideo = prefs.getString("last_video_uri", null)?.let { Uri.parse(it) }
        history.addAll(prefs.getString("video_history", "")!!.split("\n").filter { it.isNotBlank() })
        showHome()
    }

    private fun rounded(fill: Int, stroke: Int = Color.TRANSPARENT, radius: Float = 22f): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radius * resources.displayMetrics.density
            if (stroke != Color.TRANSPARENT) setStroke((1.2f * resources.displayMetrics.density).toInt(), stroke)
        }
    }

    private fun base(title: String): LinearLayout {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val frame = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(bg)
        }
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setPadding(7, 14, 7, 12)
            background = rounded(Color.rgb(8, 29, 27), Color.rgb(69, 133, 124), 26f)
        }
        val railParams = LinearLayout.LayoutParams((72 * resources.displayMetrics.density).toInt(), -1)
        frame.addView(rail, railParams)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
        }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 18, 14, 26)
            setBackgroundColor(Color.rgb(5, 24, 23))
        }
        scroll.addView(root)
        frame.addView(scroll, LinearLayout.LayoutParams(0, -1, 1f))
        page.addView(frame, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)

        fun nav(label: String, caption: String, selected: Boolean = false, click: () -> Unit) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(3, 13, 3, 13)
                background = rounded(if (selected) Color.rgb(0, 137, 126) else Color.rgb(15, 43, 42), if (selected) cyan else Color.rgb(105, 153, 145), 20f)
                setOnClickListener { click() }
            }
            val name = TextView(this).apply {
                text = label
                textSize = 22f
                gravity = Gravity.CENTER
                setTextColor(if (selected) Color.WHITE else cyan)
            }
            val sub = TextView(this).apply {
                text = caption
                textSize = 10f
                gravity = Gravity.CENTER
                setTextColor(white)
            }
            item.addView(name)
            item.addView(sub)
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.setMargins(0, 4, 0, 7)
            rail.addView(item, lp)
        }
        nav("⚙", "01", title.contains("ការកំណត់") || title.contains("Backend")) { showSettings() }
        nav("🎬", "02", title.contains("កម្មវិធីកែ") || title.contains("វីដេអូ")) { showHome() }
        nav("✨", "03", title.contains("អក្សរ")) { showTextTools() }
        nav("📁", "04", title.contains("ចំណងជើង") || title.contains("Export")) { showTitleTools() }
        val spacer = View(this)
        rail.addView(spacer, LinearLayout.LayoutParams(1, 0, 1f))
        nav("⌂", "Home", false) { showHome() }

        text("🇰🇭  Khmer AI Translator Pro", 22, white, true)
        text("VIDEO  •  AI  •  KHMER DUBBING", 11, cyan, true)
        text(title, 19, cyan, true)
        return root
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            text = value; textSize = size.toFloat(); setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 7, 0, 7)
            root.addView(this)
        }
    }

    private fun card(title: String, subtitle: String? = null) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 15, 17, 15)
            background = rounded(Color.rgb(15, 34, 32), Color.rgb(67, 133, 123), 25f)
        }
        val heading = TextView(this).apply {
            text = title; textSize = 16f; setTextColor(white)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        box.addView(heading)
        if (subtitle != null) box.addView(TextView(this).apply {
            text = subtitle; textSize = 12f; setTextColor(muted); setPadding(0,5,0,0)
        })
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 10, 0, 3)
        root.addView(box, lp)
    }

    private fun action(label: String, onClick: () -> Unit) {
        val b = Button(this).apply {
            text = label; setTextColor(Color.rgb(4, 22, 32))
            background = rounded(Color.rgb(0, 171, 145), Color.rgb(67, 230, 205), 18f)
            isAllCaps = false; textSize = 14f
            setOnClickListener { onClick() }
        }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 7, 0, 4)
        root.addView(b, lp)
    }

    private fun showHome() {
        base("Khmer AI Translator Pro")
        text("បកប្រែ • ដាក់សំឡេងខ្មែរ • រក្សាទុក MP4", 14, muted)
        card("① ជ្រើសរើសវីដេអូ", "ជ្រើសរើស MP4 ឬវីដេអូពីក្នុងទូរសព្ទ")
        videoLabel = text(selectedVideo?.let { getVideoDisplayName(it) } ?: "មិនទាន់បានជ្រើសរើសវីដេអូ", 13, white)
        action("＋ ជ្រើសរើសវីដេអូ") { pickVideo() }

        // Video preview is placed immediately below the video picker.
        val previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 10, 10, 10)
            background = rounded(Color.rgb(8, 29, 27), Color.rgb(69, 133, 124), 18f)
        }
        val previewParams = LinearLayout.LayoutParams(-1, (220 * resources.displayMetrics.density).toInt())
        previewParams.setMargins(0, 8, 0, 12)
        root.addView(previewCard, previewParams)
        if (selectedVideo != null) {
            val player = VideoView(this)
            videoPreview = player
            previewCard.addView(player, LinearLayout.LayoutParams(-1, -1))
            player.setVideoURI(selectedVideo)
            player.setOnPreparedListener { mediaPlayer ->
                mediaPlayer.isLooping = false
                player.seekTo(1)
            }
            player.setOnErrorListener { _, _, _ ->
                Toast.makeText(this, "មិនអាចបង្ហាញវីដេអូនេះបានទេ សូមជ្រើសរើស MP4 ម្តងទៀត", Toast.LENGTH_LONG).show()
                true
            }
            val controls = MediaController(this)
            controls.setAnchorView(player)
            player.setMediaController(controls)
        } else {
            previewCard.addView(TextView(this).apply {
                text = "🎬\\nផ្ទាំងបង្ហាញវីដេអូ\\nសូមជ្រើសរើសវីដេអូ ដើម្បីមើលនៅទីនេះ"
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(muted)
            }, LinearLayout.LayoutParams(-1, -1))
        }
        // Separate result preview panel: the original video remains above.
        card("វីដេអូទី២៖ លទ្ធផលបកប្រែរួច", "ផ្ទាំងនេះសម្រាប់បង្ហាញ MP4 ដែល Backend បកប្រែរួច")
        val translatedPreviewCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 10, 10, 10)
            background = rounded(Color.rgb(8, 29, 27), Color.rgb(69, 133, 124), 18f)
        }
        val translatedPreviewParams = LinearLayout.LayoutParams(-1, (220 * resources.displayMetrics.density).toInt())
        translatedPreviewParams.setMargins(0, 8, 0, 12)
        root.addView(translatedPreviewCard, translatedPreviewParams)
        translatedPreviewCard.addView(TextView(this).apply {
            text = "🎞️\\nផ្ទាំងវីដេអូបកប្រែរួច\\nលទ្ធផលនឹងបង្ហាញនៅទីនេះ បន្ទាប់ពី Backend បញ្ចប់"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(muted)
        }, LinearLayout.LayoutParams(-1, -1))

        card("ភាគរយដំណើរការ", "តាមដានការផ្ញើ និងការបកប្រែវីដេអូ")
        progressText = text("0% — មិនទាន់ចាប់ផ្តើម", 14, cyan, true)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(cyan)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(panel)
        }
        root.addView(progressBar, LinearLayout.LayoutParams(-1, (12 * resources.displayMetrics.density).toInt()))

        card("② បកប្រែសំឡេង AI", "ស្គាល់ភាសាដើម → បកប្រែជាខ្មែរ → បង្កើតសំឡេងខ្មែរ")
        action("ចាប់ផ្តើមបកប្រែ និងដាក់សំឡេង") {
            startTranslationJob()
        }
        card("③ ប្រវត្តិវីដេអូ", "ប្រវត្តិជ្រើសរើសវីដេអូត្រូវបានរក្សាទុកក្នុងទូរសព្ទ")
        if (history.isEmpty()) {
            text("មិនទាន់មានប្រវត្តិវីដេអូទេ", 12, muted)
        } else {
            history.take(8).forEachIndexed { index, item -> text("${index + 1}. $item", 12, white) }
        }
        action("សម្អាតប្រវត្តិ") {
            history.clear()
            prefs.edit().putString("video_history", "").apply()
            showHome()
        }
        card("④ ទាញយក និងរក្សាទុក", "រក្សាទុកវីដេអូដែលបានបកប្រែជាទម្រង់ MP4 និង Subtitle SRT")
        action("ទាញយក MP4 ទៅក្នុងទូរសព្ទ") {
            downloadTranslatedMp4()
        }
        text("ចំណាំ៖ ការជ្រើសរើសវីដេអូ និងប្រវត្តិអាចប្រើបានក្នុងទូរសព្ទ។ ការបកប្រែសំឡេងស្វ័យប្រវត្តិ និងការបង្កើត MP4 ត្រូវការភ្ជាប់ Backend បន្ថែម។", 11, muted)
    }

    private fun startTranslationJob() {
        val video = selectedVideo
        if (video == null) {
            Toast.makeText(this, "សូមជ្រើសរើសវីដេអូជាមុន", Toast.LENGTH_LONG).show()
            return
        }
        val baseUrl = prefs.getString("backend_url", "")!!.trim().trimEnd('/')
        if (!baseUrl.startsWith("https://")) {
            Toast.makeText(this, "សូមបញ្ចូល Backend HTTPS URL ក្នុងការកំណត់ជាមុន", Toast.LENGTH_LONG).show()
            return
        }
        runOnUiThread { updateProgress(3, "កំពុងផ្ញើវីដេអូទៅ Backend...") }
        Toast.makeText(this, "កំពុងផ្ញើវីដេអូទៅ Backend...", Toast.LENGTH_LONG).show()
        Thread {
            try {
                val boundary = "----KhmerAI" + System.currentTimeMillis()
                val connection = (URL("$baseUrl/v1/jobs").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 30000
                    readTimeout = 6 * 60 * 60 * 1000
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                    setRequestProperty("Accept", "application/json")
                    setChunkedStreamingMode(1024 * 1024)
                }
                val output = connection.outputStream
                fun field(name: String, value: String) {
                    output.write("--$boundary\r\n".toByteArray())
                    output.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray())
                    output.write(value.toByteArray(Charsets.UTF_8))
                    output.write("\r\n".toByteArray())
                }
                val fileName = getVideoDisplayName(video).removePrefix("បានជ្រើសរើស៖ ")
                    .replace("\"", "").ifBlank { "video.mp4" }
                output.write("--$boundary\r\n".toByteArray())
                output.write("Content-Disposition: form-data; name=\"video\"; filename=\"$fileName\"\r\n".toByteArray())
                output.write("Content-Type: video/mp4\r\n\r\n".toByteArray())
                contentResolver.openInputStream(video)?.use { input ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                } ?: throw Exception("មិនអាចអានឯកសារវីដេអូបាន")
                output.write("\r\n".toByteArray())
                val options = org.json.JSONObject().apply {
                    put("target_language", prefs.getString("target_language", "Khmer"))
                    put("source_language", prefs.getString("source_language", "auto"))
                    put("female_voice", prefs.getString("female_voice", "km-KH-SreymomNeural"))
                    put("male_voice", prefs.getString("male_voice", "km-KH-PisethNeural"))
                    put("voice_speed", prefs.getString("voice_speed", "1.0"))
                    put("export_srt", prefs.getBoolean("export_srt", true))
                    put("replace_foreign_text", prefs.getBoolean("replace_text", true))
                    put("blur_original_text", prefs.getBoolean("blur_old", true))
                    put("manual_khmer_text", prefs.getString("manual_khmer_text", ""))
                }.toString()
                field("options", options)
                output.write("--$boundary--\r\n".toByteArray())
                output.flush()
                output.close()
                val code = connection.responseCode
                val responseText = (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                connection.disconnect()
                if (code !in 200..299) throw Exception("Backend HTTP $code: $responseText")
                val job = org.json.JSONObject(responseText)
                val jobId = job.optString("job_id", job.optString("id", ""))
                if (jobId.isBlank()) throw Exception("Backend មិនបានផ្ញើ job_id ត្រឡប់មកវិញ")
                addHistoryItem("ការងារ AI: $jobId")
                runOnUiThread { updateProgress(5, "បានផ្ញើវីដេអូរួច — កំពុងបកប្រែ..."); Toast.makeText(this, "បានផ្ញើវីដេអូរួច។ កំពុងដំណើរការ...", Toast.LENGTH_LONG).show() }
                pollTranslationJob(baseUrl, jobId)
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "បកប្រែមិនទាន់បាន៖ ${e.message ?: "Network error"}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun updateProgress(value: Int, message: String) {
        val safe = value.coerceIn(0, 100)
        progressBar?.progress = safe
        progressText?.text = "$safe% — $message"
    }

    private fun addHistoryItem(item: String) {
        history.remove(item)
        history.add(0, item)
        while (history.size > 20) history.removeAt(history.lastIndex)
        prefs.edit().putString("video_history", history.joinToString("\n")).apply()
    }

    private fun pollTranslationJob(baseUrl: String, jobId: String) {
        try {
            val safeId = java.net.URLEncoder.encode(jobId, "UTF-8")
            val deadline = System.currentTimeMillis() + 6L * 60L * 60L * 1000L
            while (System.currentTimeMillis() < deadline) {
                Thread.sleep(8000)
                val conn = (URL("$baseUrl/v1/jobs/$safeId").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 20000
                    readTimeout = 30000
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                conn.disconnect()
                if (code !in 200..299) throw Exception("ពិនិត្យការងារ HTTP $code: $body")
                val state = org.json.JSONObject(body)
                val status = state.optString("status", "processing").lowercase()
                val pct = state.optInt("progress_percent", state.optInt("progress", -1))
                if (pct >= 0) runOnUiThread { updateProgress(pct.coerceIn(0, 99), "កំពុងបកប្រែ...") }
                if (status in listOf("completed", "complete", "succeeded", "success", "done")) {
                    runOnUiThread {
                        updateProgress(100, "បកប្រែរួចរាល់ — អាចទាញយក MP4")
                        Toast.makeText(this, "ការបកប្រែរួចរាល់! អាចទាញយក MP4 បាន", Toast.LENGTH_LONG).show()
                    }
                    return
                }
                if (status in listOf("failed", "error", "cancelled")) {
                    throw Exception(state.optString("error", state.optString("message", "ការងារ AI បរាជ័យ")))
                }
            }
            throw Exception("ការងារនៅតែដំណើរការ។ សូមពិនិត្យប្រវត្តិម្ដងទៀតនៅពេលក្រោយ")
        } catch (e: Exception) {
            runOnUiThread {
                Toast.makeText(this, "ស្ថានភាពការងារ៖ ${e.message ?: "មិនស្គាល់"}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun downloadTranslatedMp4() {
        val jobId = history.firstOrNull { it.startsWith("ការងារ AI: ") }?.removePrefix("ការងារ AI: ")
        if (jobId.isNullOrBlank()) {
            Toast.makeText(this, "មិនទាន់មានការងារបកប្រែទេ", Toast.LENGTH_LONG).show()
            return
        }
        val baseUrl = prefs.getString("backend_url", "")!!.trim().trimEnd('/')
        if (!baseUrl.startsWith("https://")) {
            Toast.makeText(this, "សូមកំណត់ Backend HTTPS URL ជាមុន", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val safeId = java.net.URLEncoder.encode(jobId, "UTF-8")
            val request = android.app.DownloadManager.Request(Uri.parse("$baseUrl/v1/jobs/$safeId/download"))
                .setTitle("Khmer AI - វីដេអូ MP4")
                .setDescription("កំពុងទាញយកវីដេអូដែលបានបកប្រែ")
                .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, "KhmerAI-${System.currentTimeMillis()}.mp4")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
            val manager = getSystemService(DOWNLOAD_SERVICE) as android.app.DownloadManager
            manager.enqueue(request)
            Toast.makeText(this, "បានដាក់សំណើទាញយក។ សូមមើលក្នុង Downloads", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "ទាញយកមិនបាន៖ ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun pickVideo() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(i, 1001)
        } catch (e: Exception) {
            Toast.makeText(this, "មិនអាចបើកជ្រើសរើសវីដេអូបាន៖ " + (e.message ?: "Error"), Toast.LENGTH_LONG).show()
        }
    }

    private fun getVideoDisplayName(uri: Uri): String {
        var displayName = uri.lastPathSegment ?: "វីដេអូដែលបានជ្រើសរើស"
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) displayName = cursor.getString(nameIndex) ?: displayName
                }
            }
        } catch (_: Exception) { }
        return "បានជ្រើសរើស៖ " + displayName
    }

    @Deprecated("Legacy callback retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001) {
            if (resultCode == RESULT_OK && data?.data != null) {
                val uri = data.data!!
                selectedVideo = uri
                prefs.edit().putString("last_video_uri", uri.toString()).apply()
                val display = getVideoDisplayName(uri)
                history.remove(display)
                history.add(0, display)
                while (history.size > 20) history.removeAt(history.lastIndex)
                prefs.edit().putString("video_history", history.joinToString("\n")).apply()
                try {
                    val grantedFlags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    if ((data.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0) {
                        contentResolver.takePersistableUriPermission(uri, grantedFlags)
                    }
                } catch (_: SecurityException) {
                    // Some document providers grant temporary access only.
                } catch (_: Exception) { }
                showHome()
                Toast.makeText(this, "បានជ្រើសរើសវីដេអូរួចរាល់", Toast.LENGTH_SHORT).show()
            } else if (resultCode == RESULT_CANCELED) {
                Toast.makeText(this, "អ្នកបានបោះបង់ការជ្រើសរើសវីដេអូ", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun editField(label: String, key: String, hint: String = ""): EditText {
        text(label, 13, muted, true)
        return EditText(this).apply {
            setText(prefs.getString(key, "")); this.hint = hint
            setHintTextColor(muted); setTextColor(white); textSize = 15f
            setSingleLine(true); setPadding(12, 8, 12, 8)
            setBackgroundColor(panel)
            root.addView(this, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun saveField(key: String, field: EditText) { prefs.edit().putString(key, field.text.toString()).apply() }

    private fun showTitleTools() {
        base("ចំណងជើងរឿង")
        val title = editField("ឈ្មោះរឿង", "story_title", "ឧ. ស្នេហ៍ក្រោមមេឃបុរាណ")
        action("រក្សាទុកចំណងជើង") { saveField("story_title", title); Toast.makeText(this, "បានរក្សាទុក", Toast.LENGTH_SHORT).show() }
        action("ត្រឡប់ក្រោយ") { showHome() }
    }

    private fun showTextTools() {
        base("AI ជំនួសអក្សរបរទេស")
        val blur = Switch(this).apply { text = "បិទព្រិលលើអក្សរចាស់"; setTextColor(white); isChecked = prefs.getBoolean("blur_old", true) }
        root.addView(blur)
        val replace = Switch(this).apply { text = "ដាក់អក្សរខ្មែរជំនួស"; setTextColor(white); isChecked = prefs.getBoolean("replace_text", true) }
        root.addView(replace)
        val manual = editField("អត្ថបទខ្មែរ (បើចង់កែដោយដៃ)", "manual_khmer_text")
        action("រក្សាទុក") {
            prefs.edit().putBoolean("blur_old", blur.isChecked).putBoolean("replace_text", replace.isChecked).putString("manual_khmer_text", manual.text.toString()).apply()
            Toast.makeText(this, "បានរក្សាទុកការកំណត់", Toast.LENGTH_SHORT).show()
        }
        text("ចំណាំ៖ ការរកឃើញអក្សរគ្រប់ភាសា និងការលុបអក្សរតាមចលនា មិនទាន់ដំណើរការនៅក្នុង build ដំបូងនេះទេ។ ត្រូវបន្ថែម OCR និង video inpainting/tracking នៅជំហានបន្ទាប់។", 12, muted)
        action("ត្រឡប់ក្រោយ") { showHome() }
    }

    private fun showSettings() {
        base("ការកំណត់")
        card("AI ENGINES", "ជ្រើសរើសម៉ាស៊ីនបកប្រែ និងកំណត់ API Key នៅ Backend ដោយសុវត្ថិភាព")
        val engine = editField("Translation Engine", "engine", "Gemini / OpenAI")
        val lang = editField("ភាសាដើម", "source_language", "Detect automatically")
        val target = editField("បកប្រែទៅ", "target_language", "Khmer")
        val female = editField("សំឡេងស្រី", "female_voice", "km-KH-SreymomNeural")
        val male = editField("សំឡេងប្រុស", "male_voice", "km-KH-PisethNeural")
        val speed = editField("ល្បឿនសំឡេង (1.0 - 2.0)", "voice_speed", "1.0")
        val quality = editField("គុណភាព Export", "export_quality", "Source Quality")
        val backend = editField("Backend HTTPS URL", "backend_url", "https://your-new-backend.example.com")
        val connectionStatus = text("ស្ថានភាព Backend៖ មិនទាន់បានពិនិត្យ", 12, muted)
        action("ពិនិត្យការភ្ជាប់ Backend") {
            val raw = backend.text.toString().trim().trimEnd('/')
            if (!raw.startsWith("https://")) {
                connectionStatus.text = "សូមប្រើ URL ដែលចាប់ផ្តើមដោយ https://"
            } else {
                connectionStatus.text = "កំពុងពិនិត្យ..."
                Thread {
                    var message = "មិនអាចភ្ជាប់ Backend បានទេ"
                    try {
                        val conn = (URL("$raw/health").openConnection() as HttpURLConnection)
                        conn.requestMethod = "GET"
                        conn.connectTimeout = 10000
                        conn.readTimeout = 10000
                        val code = conn.responseCode
                        message = if (code in 200..299) "Backend ឆ្លើយតបបាន (HTTP $code)" else "Backend ឆ្លើយតប HTTP $code"
                        conn.disconnect()
                    } catch (e: Exception) {
                        message = "ភ្ជាប់មិនបាន៖ ${e.message ?: "Network error"}"
                    }
                    runOnUiThread { connectionStatus.text = "ស្ថានភាព Backend៖ $message" }
                }.start()
            }
        }
        val srt = Switch(this).apply { text = "នាំចេញ Subtitle SRT"; setTextColor(white); isChecked = prefs.getBoolean("export_srt", true) }
        root.addView(srt)
        action("រក្សាទុកការកំណត់") {
            saveField("engine", engine); saveField("source_language", lang); saveField("target_language", target)
            saveField("female_voice", female); saveField("male_voice", male); saveField("voice_speed", speed); saveField("export_quality", quality)
            saveField("backend_url", backend)
            prefs.edit().putBoolean("export_srt", srt.isChecked).apply()
            Toast.makeText(this, "បានរក្សាទុក", Toast.LENGTH_SHORT).show()
        }
        action("ត្រឡប់ក្រោយ") { showHome() }
    }
}
