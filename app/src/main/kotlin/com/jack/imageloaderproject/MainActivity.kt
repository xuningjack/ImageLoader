package com.jack.imageloaderproject

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.jack.imageloader.imageLoader
import com.jack.imageloader.instance.CoilImageLoaderProvider
import com.jack.imageloader.instance.GlideImageLoaderProvider
import com.jack.imageloader.util.ImageLoaderUtils
import com.jack.imageloader.util.loadImage

class MainActivity : AppCompatActivity() {

    private val imageUrl =
        "https://ss0.bdstatic.com/5aV1bjqh_Q23odCf/static/superman/img/logo/bd_logo1_31bdc765.png"

    private val loaderConfig = imageLoader {
        placeHolder = R.mipmap.ic_launcher
        errorImg = R.mipmap.ic_launcher_round
        disableCache = true
    }

    private lateinit var engineStatusText: TextView
    private lateinit var imageView: ImageView
    private lateinit var roundImageView: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val rootContainer: View = findViewById(R.id.rootContainer)
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom,
            )
            insets
        }

        engineStatusText = findViewById(R.id.engineStatusText)
        imageView = findViewById(R.id.imageView)
        roundImageView = findViewById(R.id.roundImageView)

        findViewById<Button>(R.id.switchEngineButton).setOnClickListener {
            toggleEngineAndReload()
        }

        updateEngineLabel()
        renderDemoImages()
    }

    private fun toggleEngineAndReload() {
        val utils = ImageLoaderUtils.getInstance()
        val nextProvider = if (utils.getProvider() is CoilImageLoaderProvider) {
            GlideImageLoaderProvider()
        } else {
            CoilImageLoaderProvider()
        }
        utils.setProvider(nextProvider)
        updateEngineLabel()
        renderDemoImages()
    }

    private fun updateEngineLabel() {
        val isCoil = ImageLoaderUtils.getInstance().getProvider() is CoilImageLoaderProvider
        engineStatusText.setText(if (isCoil) R.string.engine_coil else R.string.engine_glide)
    }

    private fun renderDemoImages() {
        // 方式一：经典门面调用（直角图片展示）
        ImageLoaderUtils.getInstance().loadImage(
            context = this,
            imageLoader = loaderConfig,
            imageView = imageView,
            imgUrl = imageUrl,
            radius = 0,
        )

        // 方式二：Kotlin 扩展函数调用（圆角图片展示，圆角半径 200dp）
        roundImageView.loadImage(
            url = imageUrl,
            radiusDp = 200,
            config = loaderConfig,
        )
    }
}
