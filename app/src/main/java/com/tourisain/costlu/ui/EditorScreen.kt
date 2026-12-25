package com.tourisain.costlu.ui

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.tourisain.costlu.Haptics
import com.tourisain.costlu.data.Kind
import com.tourisain.costlu.data.Record
import com.tourisain.costlu.data.RecordStore
import java.util.Calendar
import java.util.UUID
import kotlin.concurrent.thread

class EditorScreen(
    context: Context,
    private val store: RecordStore,
    private val existing: Record?,
    private val onCancel: () -> Unit,
    private val onSave: (Record) -> Unit,
    private val onDelete: (Record) -> Unit,
) : FrameLayout(context) {
    val draftId: String = existing?.id ?: UUID.randomUUID().toString()

    private var kind: Kind = existing?.kind ?: Kind.CERTIFICATE
    private var category: String = existing?.category ?: kind.categories.first()
    private var date: Long = existing?.date ?: System.currentTimeMillis()
    private var expiry: Long? = existing?.expiry
    private var dirty = false

    private val titleInput: EditText = input(context, "例如：居民身份证", 22f)
    private val issuerInput: EditText = input(context, "签发机关 / 开具商家")
    private val numberInput: EditText = input(context, "证件号或收据编号")
    private val amountInput: EditText = input(context, "0.00").apply {
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    }
    private val notesInput: EditText = input(context, "任何值得留下的细节", multiline = true)

    private lateinit var kindControl: SegmentedControl
    private lateinit var categoryRow: LinearLayout
    private lateinit var dateValue: TextView
    private lateinit var expiryValue: TextView
    private lateinit var expiryBlock: View
    private lateinit var expenseBlock: View
    private lateinit var frontSlot: PhotoSlotViews
    private lateinit var backSlot: PhotoSlotViews
    private lateinit var clearExpiry: TextView
    private lateinit var titleError: TextView
    private lateinit var amountError: TextView

    init {
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val top = FrameLayout(context).apply {
            setPadding(context.dp(26f), context.dp(10f), context.dp(26f), context.dp(4f))
        }
        column.addView(top, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(64f)))
        val close = CircleButton(context, Glyph.CLOSE).apply {
            setOnAction(onCancel)
        }
        top.addView(
            close,
            FrameLayout.LayoutParams(context.dp(44f), context.dp(44f)).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            },
        )

        val scroll = ScrollView(context).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(26f), context.dp(22f), context.dp(26f), context.dp(34f))
        }
        scroll.addView(form, ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        column.addView(scroll, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        kindControl = SegmentedControl(context, listOf("证件", "收据"))
        kindControl.setSelected(if (kind == Kind.CERTIFICATE) 0 else 1)
        kindControl.setOnSelectedListener { index ->
            kind = if (index == 0) Kind.CERTIFICATE else Kind.RECEIPT
            if (category !in kind.categories) category = kind.categories.first()
            dirty = true
            renderCategories()
            applyKindVisibility()
        }
        form.addView(kindControl, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(46f)))

        form.addView(
            fieldLabel("名称").apply { setPadding(0, context.dp(28f), 0, 0) },
        )
        form.addView(titleInput, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        titleError = errorLabel()
        form.addView(titleError)
        form.addView(hairline(context))

        form.addView(
            fieldLabel("类别").apply { setPadding(0, context.dp(22f), 0, 0) },
        )
        val categoryScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
        }
        categoryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, context.dp(10f), 0, context.dp(2f))
        }
        categoryScroll.addView(categoryRow, ViewGroup.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        form.addView(categoryScroll, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        form.addView(fieldLabel("签发 / 开具").apply { setPadding(0, context.dp(22f), 0, 0) })
        form.addView(issuerInput, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        form.addView(hairline(context))

        form.addView(fieldLabel("编号").apply { setPadding(0, context.dp(22f), 0, 0) })
        form.addView(numberInput, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        form.addView(hairline(context))

        form.addView(fieldLabel("日期").apply { setPadding(0, context.dp(22f), 0, 0) })
        dateValue = valueView()
        dateValue.setOnClickListener {
            Haptics.tap(it)
            pickDate(date) { picked -> date = picked; dirty = true; refreshDates() }
        }
        form.addView(dateValue, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        expiryBlock = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        (expiryBlock as LinearLayout).addView(
            fieldLabel("有效期").apply { setPadding(0, context.dp(22f), 0, 0) },
        )
        val expiryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        expiryValue = valueView()
        expiryRow.addView(expiryValue, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        clearExpiry = textView(context, "清除", 11.5f, Ink.secondary, Type.plain()).apply {
            setPadding(context.dp(10f), context.dp(4f), 0, context.dp(4f))
            contentDescription = "清除有效期"
            isClickable = true
            setOnClickListener {
                expiry = null
                dirty = true
                refreshDates()
            }
        }
        expiryRow.addView(clearExpiry, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        (expiryBlock as LinearLayout).addView(expiryRow)
        expiryValue.setOnClickListener {
            Haptics.tap(it)
            pickDate(expiry ?: date) { picked -> expiry = picked; dirty = true; refreshDates() }
        }
        form.addView(expiryBlock, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        expenseBlock = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        (expenseBlock as LinearLayout).addView(
            fieldLabel("金额").apply { setPadding(0, context.dp(22f), 0, 0) },
        )
        val amountRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        amountRow.addView(
            textView(context, "¥", 17f, Ink.text, Type.body()).apply {
                setPadding(0, 0, context.dp(10f), 0)
            },
        )
        amountRow.addView(amountInput, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        (expenseBlock as LinearLayout).addView(amountRow)
        amountError = errorLabel()
        (expenseBlock as LinearLayout).addView(amountError)
        (expenseBlock as LinearLayout).addView(hairline(context))
        form.addView(expenseBlock, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        form.addView(fieldLabel("备注").apply { setPadding(0, context.dp(22f), 0, 0) })
        form.addView(notesInput, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        form.addView(hairline(context))

        form.addView(fieldLabel("影像").apply { setPadding(0, context.dp(22f), 0, 0) })
        frontSlot = buildPhotoSlot(form, side = 0, title = "正面", initial = existing?.photo, topPadding = 12f)
        backSlot = buildPhotoSlot(form, side = 1, title = "反面", initial = existing?.photoBack, topPadding = 20f)

        if (existing != null) {
            val delete = textView(context, "删除这条收藏", 12.5f, Ink.danger, Type.plain()).apply {
                gravity = Gravity.CENTER
                setPadding(0, context.dp(38f), 0, context.dp(18f))
                isClickable = true
                setOnClickListener {
                    Haptics.tap(it)
                    onDelete(existing)
                }
            }
            form.addView(delete, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }

        val bottom = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(26f), context.dp(10f), context.dp(26f), context.dp(16f))
        }
        column.addView(bottom, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        val save = PillButton(context, if (existing == null) "收 藏" else "保 存")
        save.setOnAction { commit() }
        bottom.addView(
            save,
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, context.dp(55f)),
        )

        fill(existing)
        applyKindVisibility()
        refreshDates()
        updateSlot(frontSlot, 0)
        updateSlot(backSlot, 1)
        attachDirtyWatchers()
    }

    fun hasUnsavedChanges(): Boolean = dirty

    /** Called by the activity after a gallery image has been copied in. */
    fun setPhoto(side: Int, name: String?) {
        val slot = slotFor(side)
        val previous = slot.name
        slot.name = name
        if (previous != null && previous != originalPhoto(side) && previous != name) {
            store.deletePhoto(previous)
        }
        dirty = true
        updateSlot(slot, side)
    }

    fun currentDraftId(): String = draftId

    fun currentPhotoNames(): List<String?> = listOf(frontSlot.name, backSlot.name)

    fun originalPhotoNames(): List<String?> = listOf(existing?.photo, existing?.photoBack)

    fun originalRecord(): Record? = existing

    private fun fill(record: Record?) {
        if (record == null) return
        titleInput.setText(record.title)
        titleInput.setSelection(titleInput.text?.length ?: 0)
        issuerInput.setText(record.issuer)
        numberInput.setText(record.number)
        amountInput.setText(record.amountCents?.let { java.math.BigDecimal(it).movePointLeft(2).toPlainString() } ?: "")
        notesInput.setText(record.notes)
        category = record.category
        date = record.date
        expiry = record.expiry
        frontSlot.name = record.photo
        backSlot.name = record.photoBack
        renderCategories()
    }

    private fun attachDirtyWatchers() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                dirty = true
                titleError.visibility = View.GONE
                amountError.visibility = View.GONE
            }
        }
        titleInput.addTextChangedListener(watcher)
        issuerInput.addTextChangedListener(watcher)
        numberInput.addTextChangedListener(watcher)
        amountInput.addTextChangedListener(watcher)
        notesInput.addTextChangedListener(watcher)
    }

    private fun applyKindVisibility() {
        expiryBlock.visibility = if (kind == Kind.CERTIFICATE) View.VISIBLE else View.GONE
        expenseBlock.visibility = if (kind == Kind.RECEIPT) View.VISIBLE else View.GONE
    }

    private fun renderCategories() {
        categoryRow.removeAllViews()
        kind.categories.forEach { item ->
            val selected = item == category
            val chip = textView(
                context,
                item,
                14f,
                if (selected) Ink.text else Ink.secondary,
                if (selected) Type.bodyStrong() else Type.body(),
            ).apply {
                setPadding(0, context.dp(3f), context.dp(22f), context.dp(6f))
                isClickable = true
                setOnClickListener {
                    Haptics.tap(this)
                    category = item
                    dirty = true
                    renderCategories()
                }
            }
            categoryRow.addView(chip, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }
    }

    private fun refreshDates() {
        dateValue.text = formatDate(date)
        dateValue.setTextColor(Ink.text)
        expiryValue.text = expiry?.let { formatDate(it) } ?: "长期"
        expiryValue.setTextColor(if (expiry != null) Ink.text else Ink.secondary)
        clearExpiry.visibility = if (expiry != null) View.VISIBLE else View.GONE
    }

    private fun pickDate(initial: Long, onPicked: (Long) -> Unit) {
        val calendar = Calendar.getInstance().apply { timeInMillis = initial }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                onPicked(picked)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    private fun pickPhoto(side: Int) {
        (context as? EditorHost)?.openPhotoPicker(draftId, side)
    }

    private fun slotFor(side: Int): PhotoSlotViews = if (side == 0) frontSlot else backSlot

    private fun originalPhoto(side: Int): String? =
        if (side == 0) existing?.photo else existing?.photoBack

    private fun removePhoto(side: Int) {
        val slot = slotFor(side)
        val old = slot.name ?: return
        if (old != originalPhoto(side)) store.deletePhoto(old)
        slot.name = null
        dirty = true
        updateSlot(slot, side)
    }

    private fun buildPhotoSlot(
        parent: LinearLayout,
        side: Int,
        title: String,
        initial: String?,
        topPadding: Float,
    ): PhotoSlotViews {
        val holder = PhotoSlotViews().apply { name = initial }
        val block = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(topPadding), 0, 0)
        }
        block.addView(labelView(context, title))

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, context.dp(10f), 0, 0)
        }
        holder.previewBox = FrameLayout(context)
        holder.preview = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = context.dp(9f).toFloat()
                setColor(Ink.paper)
            }
            contentDescription = "${title}影像预览"
        }
        holder.previewBox.addView(
            holder.preview,
            FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
        val previewSize = context.dp(84f)
        row.addView(
            holder.previewBox,
            LinearLayout.LayoutParams(previewSize, previewSize).apply { marginEnd = context.dp(16f) },
        )

        val actions = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        holder.button = PillButton(context, "添加$title", compact = true).apply {
            setOnAction { pickPhoto(side) }
        }
        actions.addView(
            holder.button,
            LinearLayout.LayoutParams(context.dp(124f), context.dp(40f)),
        )
        val hint = textView(
            context,
            "从相册导入，压缩后存于本机",
            9.5f,
            Ink.tertiary,
            Type.plain(),
        ).apply { setPadding(0, context.dp(8f), 0, 0) }
        actions.addView(hint)
        holder.remove = textView(context, "移除${title}影像", 10f, Ink.secondary, Type.plain()).apply {
            setPadding(0, context.dp(8f), 0, 0)
            contentDescription = "移除${title}影像"
            visibility = View.GONE
            isClickable = true
            setOnClickListener { removePhoto(side) }
        }
        actions.addView(holder.remove)
        row.addView(actions, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        block.addView(row, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        parent.addView(block, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        return holder
    }

    private fun updateSlot(slot: PhotoSlotViews, side: Int) {
        val name = slot.name
        val file = store.photoFile(name)
        val title = if (side == 0) "正面" else "反面"
        if (file == null) {
            slot.tag = null
            slot.preview.setImageDrawable(null)
            slot.previewBox.visibility = View.GONE
            slot.remove.visibility = View.GONE
            slot.button.setLabel("添加$title")
            return
        }
        slot.previewBox.visibility = View.VISIBLE
        slot.remove.visibility = View.VISIBLE
        slot.button.setLabel("更换$title")
        slot.tag = name
        val tag = name
        thread(name = "costlu-thumb") {
            val options = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            Handler(Looper.getMainLooper()).post {
                if (slot.tag == tag) {
                    slot.preview.setImageBitmap(bitmap)
                }
            }
        }
    }

    private fun commit() {
        val title = titleInput.text?.toString()?.trim().orEmpty()
        if (title.isEmpty()) {
            titleError.text = "请填写名称"
            titleError.visibility = View.VISIBLE
            titleInput.requestFocus()
            return
        }
        val amountRaw = amountInput.text?.toString().orEmpty().trim()
        val amount = parseMoneyToCents(amountRaw)
        if (kind == Kind.RECEIPT && amountRaw.isNotEmpty() && amount == null) {
            amountError.text = "金额格式不正确"
            amountError.visibility = View.VISIBLE
            return
        }

        val now = System.currentTimeMillis()
        val record = if (existing == null) {
            Record(
                id = draftId,
                kind = kind,
                category = category,
                title = title,
                issuer = issuerInput.text?.toString()?.trim().orEmpty(),
                number = numberInput.text?.toString()?.trim().orEmpty(),
                date = date,
                expiry = if (kind == Kind.CERTIFICATE) expiry else null,
                amountCents = if (kind == Kind.RECEIPT) amount else null,
                notes = notesInput.text?.toString()?.trim().orEmpty(),
                photo = frontSlot.name,
                createdAt = now,
                photoBack = backSlot.name,
                updatedAt = now,
            )
        } else {
            existing.copy(
                kind = kind,
                category = category,
                title = title,
                issuer = issuerInput.text?.toString()?.trim().orEmpty(),
                number = numberInput.text?.toString()?.trim().orEmpty(),
                date = date,
                expiry = if (kind == Kind.CERTIFICATE) expiry else null,
                amountCents = if (kind == Kind.RECEIPT) amount else null,
                notes = notesInput.text?.toString()?.trim().orEmpty(),
                photo = frontSlot.name,
                photoBack = backSlot.name,
                updatedAt = now,
            )
        }
        dirty = false
        onSave(record)
    }

    private fun fieldLabel(text: String): TextView =
        labelView(context, text).apply { setPadding(0, context.dp(18f), 0, 0) }

    private fun valueView(): TextView = textView(context, "选择日期", 17f, Ink.text, Type.body()).apply {
        setPadding(0, context.dp(12f), 0, context.dp(9f))
        isClickable = true
        isFocusable = true
    }

    private fun errorLabel(): TextView = textView(context, "", 10.5f, Ink.danger, Type.plain()).apply {
        visibility = View.GONE
        setPadding(0, context.dp(2f), 0, context.dp(4f))
    }

    interface EditorHost {
        fun openPhotoPicker(recordId: String, side: Int)
    }
}

private class PhotoSlotViews {
    lateinit var previewBox: FrameLayout
    lateinit var preview: ImageView
    lateinit var button: PillButton
    lateinit var remove: TextView
    var name: String? = null
    var tag: String? = null
}