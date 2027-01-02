package cl.clientelitle.iptvplayerlite

import android.net.Uri
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.load

class MainActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var status: TextView
    private lateinit var searchInput: EditText
    private lateinit var channelList: LinearLayout
    private lateinit var categoryBar: LinearLayout
    private val officialChannels = listOf(
        TvChannel("TVN y señales TVN", "https://www.tvn.cl/en-vivo", "Señales oficiales"),
        TvChannel("NTV", "https://www.tvn.cl/senal-ntv", "Señales oficiales"),
        TvChannel("Mega", "https://www.mega.cl/senal-en-vivo/", "Señales oficiales"),
        TvChannel("Chilevisión", "https://www.chilevision.cl/senal-online", "Señales oficiales"),
        TvChannel("Canal 13 y T13", "https://www.13.cl/en-vivo", "Señales oficiales"),
        TvChannel("TV+", "https://tvmas.tv/page/en-vivo", "Señales oficiales")
    )
    private var channels: List<TvChannel> = officialChannels
    private var selectedCategory: String = ALL_CATEGORY

    private val openPlaylist = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importPlaylist(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12)
            setBackgroundColor(0xFF101116.toInt())
        }
        val heading = TextView(this).apply {
            text = "IPTV Player Lite"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
        }
        val import = Button(this).apply {
            text = "Importar lista M3U"
            setOnClickListener { openPlaylist.launch(arrayOf("text/*", "application/*")) }
        }
        status = TextView(this).apply {
            text = "Señales oficiales disponibles. Importa además tu lista M3U."
            textSize = 13f
            setTextColor(0xFFDDDDDD.toInt())
            setPadding(4)
        }
        categoryBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val categoryScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(categoryBar)
        }
        searchInput = EditText(this).apply {
            hint = "Buscar canal"
            setSingleLine(true)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFAAAAAA.toInt())
            addTextChangedListener(SimpleTextWatcher { renderChannels() })
        }
        channelList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2)
        }
        val listScroll = ScrollView(this).apply {
            addView(channelList)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        playerView = PlayerView(this).apply {
            useController = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(210)
            )
        }
        val stop = Button(this).apply {
            text = "Detener reproducción"
            setOnClickListener {
                player?.stop()
                status.text = "Reproducción detenida."
            }
        }
        root.addView(heading)
        root.addView(import)
        root.addView(status)
        root.addView(categoryScroll)
        root.addView(searchInput)
        root.addView(listScroll)
        root.addView(playerView)
        root.addView(stop)
        setContentView(root)
        renderCategories()
        renderChannels()
    }

    private fun importPlaylist(uri: Uri) {
        status.text = "Leyendo lista…"
        val content = runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (content.isNullOrBlank()) {
            status.text = "No se pudo leer el archivo seleccionado."
            return
        }
        val parsed = M3uParser.parse(content)
        if (parsed.isEmpty()) {
            status.text = "No se encontraron canales HTTPS válidos en la lista."
            return
        }
        channels = (officialChannels + parsed).distinctBy { it.url }
        selectedCategory = ALL_CATEGORY
        searchInput.setText("")
        renderCategories()
        renderChannels()
        status.text = "Catálogo disponible: ${channels.size} señales."
    }

    private fun renderCategories() {
        categoryBar.removeAllViews()
        val categories = listOf(ALL_CATEGORY) + channels.map { it.category }.distinct().sorted()
        categories.forEach { category ->
            val button = Button(this).apply {
                text = if (category == ALL_CATEGORY) "Todos" else category
                isAllCaps = false
                alpha = if (category == selectedCategory) 1f else 0.72f
                setOnClickListener {
                    selectedCategory = category
                    renderCategories()
                    renderChannels()
                }
            }
            categoryBar.addView(button)
        }
    }

    private fun renderChannels() {
        if (!::channelList.isInitialized) return
        channelList.removeAllViews()
        val query = searchInput.text?.toString()?.trim().orEmpty()
        val visible = channels.filter {
            (selectedCategory == ALL_CATEGORY || it.category == selectedCategory) &&
                (query.isBlank() || it.name.contains(query, ignoreCase = true))
        }
        if (visible.isEmpty()) {
            val empty = TextView(this).apply {
                text = if (channels.isEmpty()) "No hay canales disponibles."
                    else "No hay canales para este filtro."
                setTextColor(0xFFBBBBBB.toInt())
                setPadding(16)
            }
            channelList.addView(empty)
            return
        }
        visible.forEach { channel ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(8)
                setBackgroundColor(0xFF1B1D25.toInt())
            }
            val logo = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
                scaleType = ImageView.ScaleType.CENTER_CROP
                if (!channel.logo.isNullOrBlank() && channel.logo.startsWith("https://")) {
                    load(channel.logo)
                } else {
                    setImageResource(android.R.drawable.ic_media_play)
                }
            }
            val details = TextView(this).apply {
                text = "${channel.name}\n${channel.category}"
                textSize = 14f
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(12, 8, 8, 8)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val play = Button(this).apply {
                text = "Ver"
                setOnClickListener { playChannel(channel) }
            }
            row.addView(logo)
            row.addView(details)
            row.addView(play)
            row.setOnClickListener { playChannel(channel) }
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(5) }
            channelList.addView(row, params)
        }
    }

    private fun playChannel(channel: TvChannel) {
        if (channel.category == "Señales oficiales") {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(channel.url)))
            }.onFailure {
                status.text = "No se pudo abrir la señal oficial."
            }
            return
        }
        val uri = Uri.parse(channel.url)
        if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
            status.text = "Dirección no válida: solo se admiten streams HTTPS."
            return
        }
        val exo = player ?: ExoPlayer.Builder(this).build().also { created ->
            player = created
            playerView.player = created
            created.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    status.text = when (playbackState) {
                        Player.STATE_BUFFERING -> "Cargando: ${channel.name}…"
                        Player.STATE_READY -> "Reproduciendo: ${channel.name}"
                        Player.STATE_ENDED -> "Reproducción finalizada."
                        else -> status.text
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    status.text = "Error de reproducción: ${error.errorCodeName}"
                }
            })
        }
        status.text = "Conectando con ${channel.name}…"
        exo.setMediaItem(MediaItem.fromUri(uri))
        exo.prepare()
        exo.playWhenReady = true
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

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
        private const val ALL_CATEGORY = "Todos"
    }
}
