package com.caydey.ffshare

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.DocumentsContract
import android.view.View
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import kotlin.concurrent.thread
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.caydey.ffshare.extensions.parcelable
import com.caydey.ffshare.extensions.parcelableArrayList
import com.caydey.ffshare.utils.MY_PERMISSIONS_REQUEST_READ_EXTERNAL_STORAGE
import com.caydey.ffshare.utils.MediaCompressor
import com.caydey.ffshare.utils.Utils
import timber.log.Timber


class HandleMediaActivity : AppCompatActivity() {
    // by lazy means load when variable is used, lazy-loading helps performance
    // also without it there is a null error for applicationContext
    private val mediaCompressor: MediaCompressor by lazy { MediaCompressor(applicationContext) }
    private val utils: Utils by lazy { Utils(applicationContext) }

    private var outputs = arrayListOf<Uri>()
    private var choosingFolder = false

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        choosingFolder = false
        if (folder == null) showActions() else saveFiles(folder)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putParcelableArrayList("outputs", outputs)
        outState.putBoolean("choosingFolder", choosingFolder)
        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_handle_media)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        @Suppress("DEPRECATION")
        outputs = savedInstanceState?.getParcelableArrayList<Uri>("outputs") ?: arrayListOf()
        choosingFolder = savedInstanceState?.getBoolean("choosingFolder") == true
        if (outputs.isNotEmpty()) {
            if (!choosingFolder) showActions()
        } else if (utils.isReadPermissionGranted) {
            onMediaReceive()
        } else {
            Timber.d("Requesting read permissions")
            utils.requestReadPermissions(this)
        }
    }

    override fun finish() {
        mediaCompressor.cancelAllOperations()
        scheduleCacheCleanup()
        super.finish()
    }

    override fun onStop() {
        mediaCompressor.cancelAllOperations()
        super.onStop()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // first time running app user is requested to allow app to read external storage,
        // after clicking "allow" the app will continue handling media it was shared
        if (requestCode == MY_PERMISSIONS_REQUEST_READ_EXTERNAL_STORAGE) {
            Timber.d("Read permissions granted, continuing...")
            onMediaReceive()
        }
    }

    private fun onMediaReceive() {
        // "intent" variable is the shared item
        val receivedMedia =
            when (intent.action) {
                Intent.ACTION_SEND -> arrayListOf(intent.parcelable(Intent.EXTRA_STREAM)!!)
                Intent.ACTION_SEND_MULTIPLE -> intent.parcelableArrayList(Intent.EXTRA_STREAM)!!
                else -> ArrayList<Uri>()
            }

        // unable to get file from intent
        if (receivedMedia.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_no_uri_intent), Toast.LENGTH_LONG).show()
            Timber.d("No files found in shared intent")
            finish()
        } else {
            // callback
            mediaCompressor.compressFiles(this, receivedMedia) { compressedMedia ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    outputs = compressedMedia
                    if (outputs.isEmpty()) finish() else showActions()
                }
            }
        }
    }

    private fun showActions() {
        findViewById<View>(R.id.btnCancel).visibility = View.GONE
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.files_ready, outputs.size))
            .setItems(arrayOf(getString(R.string.save_locally), getString(R.string.share_files))) { _, index ->
                if (index == 0) {
                    choosingFolder = true
                    folderPicker.launch(null)
                } else {
                    shareMedia(outputs)
                    finish()
                }
            }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun saveFiles(folder: Uri) {
        val progress = AlertDialog.Builder(this)
            .setMessage(R.string.saving_files)
            .setCancelable(false)
            .show()
        val files = outputs.toList()
        thread(name = "Save compressed files") {
            val failed = files.filterNot { source ->
                try {
                    saveFile(folder, source)
                    true
                } catch (error: Exception) {
                    Timber.e(error, "Unable to save compressed file")
                    false
                }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                progress.dismiss()
                if (failed.isEmpty()) {
                    Toast.makeText(this, R.string.files_saved, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    outputs = ArrayList(failed)
                    Toast.makeText(this, getString(R.string.save_failed, failed.size), Toast.LENGTH_LONG).show()
                    showActions()
                }
            }
        }
    }

    private fun saveFile(folder: Uri, source: Uri) {
        val parent = DocumentsContract.buildDocumentUriUsingTree(
            folder, DocumentsContract.getTreeDocumentId(folder)
        )
        val destination = checkNotNull(DocumentsContract.createDocument(
            contentResolver, parent, contentResolver.getType(source) ?: "application/octet-stream",
            utils.getFilenameFromUri(source) ?: "compressed"
        ))
        try {
            checkNotNull(contentResolver.openInputStream(source)).use { input ->
                checkNotNull(contentResolver.openOutputStream(destination)).use { output ->
                    input.copyTo(output)
                }
            }
        } catch (error: Exception) {
            runCatching { DocumentsContract.deleteDocument(contentResolver, destination) }
            throw error
        }
    }

    private fun shareMedia(mediaUris: ArrayList<Uri>) {
        val shareIntent = Intent()

        // temp permissions for other app to view file
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        // add compressed media files
        if (mediaUris.size == 1) {
            Timber.d("Creating share intent for single item")
            shareIntent.action = Intent.ACTION_SEND
            shareIntent.putExtra(Intent.EXTRA_STREAM, mediaUris[0])
        } else {
            Timber.d("Creating share intent for multiple items")
            shareIntent.action = Intent.ACTION_SEND_MULTIPLE
            shareIntent.putExtra(Intent.EXTRA_STREAM, mediaUris)
        }

        // set mime for each file
        mediaUris.forEach { mediaUri ->
            shareIntent.setDataAndType(mediaUri, contentResolver.getType(mediaUri))
        }

        val chooser = Intent.createChooser(shareIntent, "media")
        startActivity(chooser)
    }

    private fun scheduleCacheCleanup() {
        Timber.d("Scheduling cleanup alarm")
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(applicationContext, CacheCleanUpReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(applicationContext, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT)

        // every 12 hours clear cache
        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime(),
            AlarmManager.INTERVAL_HALF_DAY,
            pendingIntent
        )
    }
}
