package cl.clientelitle.iptvplayerlite

import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var status: TextView
    private lateinit var urlInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16)
            setBackgroundColor(0xFF101116.toInt())
        }
        val heading = TextView(this).apply {
            text = "IPTV Player Lite · Prueba HLS"
            textSize = 20f
            setTextColor(0xFFFFFFFF.toInt())
        }
        urlInput = EditText(this).apply {
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFAAAAAA.toInt())
            hint = "https://servidor/playlist.m3u8"
            setSingleLine(true)
            setText(DEFAULT_STREAM)
        }
        val play = Button(this).apply {
            text = "Reproducir URL"
            setOnClickListener { playUrl(urlInput.text.toString().trim()) }
        }
        val stop = Button(this).apply {
            text = "Detener"
            setOnClickListener { player?.stop(); status.text = "Detenido" }
        }
        status = TextView(this).apply {
            text = "Introduce una URL HTTPS HLS autorizada."
            setTextColor(0xFFDDDDDD.toInt())
        }
        playerView = PlayerView(this).apply {
            useController = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        root.addView(heading)
        root.addView(urlInput)
        root.addView(play)
        root.addView(stop)
        root.addView(status)
        root.addView(playerView)
        setContentView(root)
    }

    private fun playUrl(raw: String) {
        val uri = runCatching { Uri.parse(raw) }.getOrNull()
        if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank() ||
            !uri.path.orEmpty().contains(".m3u8", ignoreCase = true)) {
            status.text = "URL no válida: utiliza una dirección HTTPS .m3u8."
            return
        }
        val exo = player ?: ExoPlayer.Builder(this).build().also { created ->
            player = created
            playerView.player = created
            created.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    status.text = when (playbackState) {
                        Player.STATE_BUFFERING -> "Cargando stream…"
                        Player.STATE_READY -> "Stream preparado."
                        Player.STATE_ENDED -> "Reproducción finalizada."
                        else -> status.text
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    status.text = "Error de reproducción: ${error.errorCodeName}"
                }
            })
        }
        status.text = "Conectando…"
        exo.setMediaItem(MediaItem.fromUri(uri))
        exo.prepare()
        exo.playWhenReady = true
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        private const val DEFAULT_STREAM = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    }
}
