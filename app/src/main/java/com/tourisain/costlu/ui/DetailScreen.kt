package com.tourisain.costlu.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.tourisain.costlu.data.Kind
import com.tourisain.costlu.data.Record
import com.tourisain.costlu.data.RecordStore
import kotlin.concurrent.thread

class DetailScreen(
    context: Context,
    private val store: RecordStore,
    private val onBack: () -> Unit,
    private val onEdit: (Record) -> Unit,
) : FrameLayout(context) {
    private val content = LinearLayout(context)
    private var record: Record? = null

    init {
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val top = FrameLayout(context).apply {
            setPadding(context.dp(26f), context.dp(10f), context.dp(26f), context.dp(4f))
        }
        column.addView(top, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(64f)))

        val back = CircleButton(context, Glyph.BACK).apply {
            setOnAction(onBack)
        }
        top.addView(
            back,
            FrameLayout.LayoutParams(context.dp(44f), context.dp(44f)).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            },
        )

        val edit = CircleButton(context, Glyph.EDIT).apply {
            setOnAction {
                record?.let(onEdit)
            }
        }
        top.addView(
            edit,
            FrameLayout.LayoutParams(context.dp(44f), context.dp(44f)).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            },
        )

        val scroll = ScrollView(context).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(context.dp(26f), context.dp(24f), context.dp(26f), context.dp(46f))
        scroll.addView(content, ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        column.addView(scroll, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun render(next: Record) {
        record = next
        content.removeAllViews()

        content.addView(labelView(context, "${next.kind.en}  ·  ${next.category}"))

        val title = textView(context, next.title.ifBlank { "未命名" }, 31f, Ink.text, Type.body()).apply {
            setPadding(0, context.dp(14f), 0, 0)
            setLineSpacing(context.dp(4f).toFloat(), 1f)
        }
        content.addView(title, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        if (next.kind == Kind.RECEIPT) {
            content.addView(
                labelView(context, "AMOUNT").apply {
                    setPadding(0, context.dp(30f), 0, 0)
                },
            )
            val amount = textView(
                context,
                formatMoney(next.amountCents).ifBlank { "—" },
                34f,
                Ink.text,
                Type.display(context),
            ).apply {
                setPadding(0, context.dp(6f), 0, 0)
                letterSpacing = -0.015f
            }
            content.addView(amount, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }

        content.addView(
            hairline(context, Ink.hairlineStrong),
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(0.8f)).apply {
                topMargin = context.dp(28f)
                bottomMargin = context.dp(22f)
            },
        )

        val details = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        content.addView(details, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        if (next.issuer.isNotBlank()) addMeta(details, "签发 / 开具", next.issuer)
        if (next.number.isNotBlank()) addMeta(details, "编号", next.number)
        addMeta(details, "日期", formatDate(next.date))
        if (next.kind == Kind.CERTIFICATE) {
            addMeta(details, "有效期", next.expiry?.let { formatDate(it) } ?: "长期")
        }
        val frontFile = store.photoFile(next.photo)
        val backFile = store.photoFile(next.photoBack)
        if (frontFile != null || backFile != null) {
            content.addView(
                labelView(context, "影像").apply {
                    setPadding(context.dp(4f), context.dp(30f), 0, 0)
                },
            )
            if (frontFile != null) addPhotoView("正面", frontFile.absolutePath, next.photo, 12f)
            if (backFile != null) addPhotoView("反面", backFile.absolutePath, next.photoBack, 20f)
        }

        if (next.notes.isNotBlank()) {
            content.addView(
                labelView(context, "备注").apply {
                    setPadding(0, context.dp(30f), 0, 0)
                },
            )
            val notes = textView(context, next.notes, 15f, Ink.text, Type.body()).apply {
                setPadding(0, context.dp(9f), 0, 0)
                setLineSpacing(context.dp(5f).toFloat(), 1f)
            }
            content.addView(notes, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }

        content.addView(
            textView(
                context,
                "更新于 ${formatDate(next.updatedAt)}",
                9.5f,
                Ink.tertiary,
                Type.plain(),
            ).apply {
                letterSpacing = 0.08f
                setPadding(0, context.dp(38f), 0, 0)
            },
        )
    }

    private fun addMeta(parent: LinearLayout, label: String, value: String, bottom: Boolean = true) {
        val block = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        block.addView(labelView(context, label))
        block.addView(
            textView(context, value, 16f, Ink.text, Type.body()).apply {
                setPadding(0, context.dp(8f), 0, 0)
            },
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT),
        )
        parent.addView(
            block,
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                if (bottom) bottomMargin = context.dp(22f)
            },
        )
    }

    private fun addPhotoView(title: String, path: String, tag: String?, topPadding: Float) {
        content.addView(
            labelView(context, title).apply {
                setPadding(0, context.dp(topPadding), 0, 0)
            },
        )
        val image = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setBackgroundColor(Ink.paper)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = context.dp(10f).toFloat()
                setColor(Ink.paper)
            }
            clipToOutline = true
            contentDescription = "${title}影像"
            this.tag = tag
        }
        content.addView(
            image,
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = context.dp(10f)
            },
        )
        loadPhoto(image, path, tag)
    }

    private fun loadPhoto(image: ImageView, path: String, tag: String?) {
        image.setImageDrawable(null)
        thread(name = "costlu-photo") {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
            val bitmap = BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                },
            )
            Handler(Looper.getMainLooper()).post {
                if (image.tag == tag) {
                    image.setImageBitmap(bitmap)
                }
            }
        }
    }
}