package com.khmerai.videoeditor

import android.app.Activity
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.*
import android.widget.Toast
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private val filePickerRequest = 4102
    private val activeVideoSaves = ConcurrentHashMap<String, Pair<Uri, OutputStream>>()

    inner class AndroidVideoSaver {
        @JavascriptInterface
        fun beginVideoSave(fileName: String, mimeType: String): String {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ""
            return try {
                val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    .ifBlank { "Khmer-Translated-Video.mp4" }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType.ifBlank { "video/mp4" })
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Khmer AI Video Editor")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return ""
                val stream = contentResolver.openOutputStream(uri, "w")
                if (stream == null) {
                    contentResolver.delete(uri, null, null)
                    return ""
                }
                val id = UUID.randomUUID().toString()
                activeVideoSaves[id] = Pair(uri, stream)
                id
            } catch (_: Exception) { "" }
        }

        @JavascriptInterface
        fun appendVideoSaveChunk(id: String, base64Chunk: String): Boolean {
            return try {
                val target = activeVideoSaves[id] ?: return false
                target.second.write(Base64.decode(base64Chunk, Base64.DEFAULT))
                true
            } catch (_: Exception) { false }
        }

        @JavascriptInterface
        fun finishVideoSave(id: String): String {
            val target = activeVideoSaves.remove(id) ?: return ""
            return try {
                target.second.flush()
                target.second.close()
                val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                contentResolver.update(target.first, values, null, null)
                target.first.toString()
            } catch (_: Exception) {
                try { target.second.close() } catch (_: Exception) {}
                contentResolver.delete(target.first, null, null)
                ""
            }
        }

        @JavascriptInterface
        fun cancelVideoSave(id: String) {
            val target = activeVideoSaves.remove(id) ?: return
            try { target.second.close() } catch (_: Exception) {}
            try { contentResolver.delete(target.first, null, null) } catch (_: Exception) {}
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(11, 17, 32)
        window.navigationBarColor = android.graphics.Color.rgb(11, 17, 32)

        webView = WebView(this)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
        }
        webView.addJavascriptInterface(AndroidVideoSaver(), "AndroidVideoSaver")
        webView.webViewClient = WebViewClient()
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            try {
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(mimeType ?: "video/mp4")
                    setTitle(fileName)
                    setDescription("កំពុងទាញយកវីដេអូដែលបានបកប្រែ")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(false)
                    addRequestHeader("User-Agent", userAgent ?: "")
                }
                val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
                manager.enqueue(request)
                Toast.makeText(this, "ចាប់ផ្តើមទាញយក។ សូមពិនិត្យថត Downloads។", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(this, "ទាញយកមិនបាន៖ " + (error.message ?: "Unknown error"), Toast.LENGTH_LONG).show()
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                fileChooserCallback?.onReceiveValue(null)
                fileChooserCallback = callback
                return try {
                    // Use Chromium's chooser intent so Android returns URI grants
                    // compatible with the WebView HTML file input (single and multiple).
                    val picker = params?.createIntent() ?: Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "video/*"
                    }
                    picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (params?.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                        picker.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                    startActivityForResult(picker, filePickerRequest)
                    true
                } catch (e: Exception) {
                    fileChooserCallback?.onReceiveValue(null)
                    fileChooserCallback = null
                    Toast.makeText(this@MainActivity, "មិនអាចបើក Gallery បានទេ", Toast.LENGTH_LONG).show()
                    true
                }
            }
        }
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    @Deprecated("Legacy file chooser callback for Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != filePickerRequest) return
        val selected = if (resultCode == RESULT_OK && data != null) {
            val result = ArrayList<Uri>()
            val clip = data.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) result.add(clip.getItemAt(i).uri)
            } else {
                data.data?.let { result.add(it) }
            }
            result.distinct().toTypedArray().takeIf { it.isNotEmpty() }
        } else null
        fileChooserCallback?.onReceiveValue(selected)
        fileChooserCallback = null
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        fileChooserCallback?.onReceiveValue(null)
        fileChooserCallback = null
        activeVideoSaves.keys.toList().forEach { AndroidVideoSaver().cancelVideoSave(it) }
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }
}
