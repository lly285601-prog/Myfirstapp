package com.example.myfirstapp

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject

data class QrDesign(
    val name: String,
    val fgColor: String,
    val bgColor: String,
    val shape: String // "square", "circle", "rounded"
)

class MainActivity : AppCompatActivity() {

    private val prefsName = "qr_designs_prefs"
    private val designsKey = "saved_designs"

    private val designs = mutableListOf<QrDesign>()
    private lateinit var spinnerDesigns: Spinner
    private lateinit var spinnerAdapter: ArrayAdapter<String>
    private lateinit var editTextInput: EditText
    private lateinit var imageQr: ImageView
    private var currentBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadDesigns()

        val scrollView = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(40, 50, 40, 60)
            setBackgroundColor(Color.parseColor("#F5F7FA"))
        }
        scrollView.addView(root)

        val title = TextView(this).apply {
            text = "صانع رموز QR (بدون إنترنت)"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E293B"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 28)
        }
        root.addView(title)

        editTextInput = EditText(this).apply {
            hint = "اكتب النص أو الرابط هنا..."
            textSize = 16f
            setBackgroundColor(Color.WHITE)
            setPadding(30, 30, 30, 30)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 24) }
        }
        root.addView(editTextInput)

        val designLabel = TextView(this).apply {
            text = "اختر التصميم:"
            textSize = 15f
            setTextColor(Color.parseColor("#334155"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 8) }
        }
        root.addView(designLabel)

        spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            designs.map { it.name }.toMutableList()
        )
        spinnerDesigns = Spinner(this).apply {
            adapter = spinnerAdapter
            setBackgroundColor(Color.WHITE)
            setPadding(20, 20, 20, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 16) }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val text = editTextInput.text.toString().trim()
                    if (text.isNotEmpty()) generateAndShowQr(text)
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        root.addView(spinnerDesigns)

        // أزرار إضافة وحذف التصميم
        val manageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 20) }
        }

        val btnAddDesign = Button(this).apply {
            text = "+ إضافة تصميم"
            setBackgroundColor(Color.parseColor("#16A34A"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 8, 0)
            }
            setOnClickListener { showAddDesignDialog() }
        }

        val btnDeleteDesign = Button(this).apply {
            text = "حذف التصميم"
            setBackgroundColor(Color.parseColor("#DC2626"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(8, 0, 0, 0)
            }
            setOnClickListener { confirmDeleteDesign() }
        }
        manageRow.addView(btnAddDesign)
        manageRow.addView(btnDeleteDesign)
        root.addView(manageRow)

        val btnGenerate = Button(this).apply {
            text = "إنشاء رمز QR"
            textSize = 16f
            setBackgroundColor(Color.parseColor("#2563EB"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 24) }
            setOnClickListener {
                val content = editTextInput.text.toString().trim()
                if (content.isEmpty()) {
                    Toast.makeText(this@MainActivity, "الرجاء إدخال نص أو رابط أولاً", Toast.LENGTH_SHORT).show()
                } else {
                    generateAndShowQr(content)
                }
            }
        }
        root.addView(btnGenerate)

        imageQr = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(700, 700).apply {
                setMargins(0, 10, 0, 24)
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.WHITE)
        }
        root.addView(imageQr)

        val btnSave = Button(this).apply {
            text = "حفظ الصورة في المعرض"
            setBackgroundColor(Color.parseColor("#0F172A"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                val bmp = currentBitmap
                if (bmp == null) {
                    Toast.makeText(this@MainActivity, "أنشئ رمز QR أولاً", Toast.LENGTH_SHORT).show()
                } else {
                    saveBitmapToGallery(bmp)
                }
            }
        }
        root.addView(btnSave)

        setContentView(scrollView)
    }

    private fun generateAndShowQr(content: String) {
        if (designs.isEmpty()) return
        val index = spinnerDesigns.selectedItemPosition.coerceIn(0, designs.size - 1)
        val design = designs[index]

        val fg = parseSafeColor(design.fgColor, Color.BLACK)
        val bg = parseSafeColor(design.bgColor, Color.WHITE)

        try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 45, 45, hints)
            val size = 800
            val moduleSize = size.toFloat() / matrix.width.toFloat()

            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(bg)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg
                style = Paint.Style.FILL
            }

            for (x in 0 until matrix.width) {
                for (y in 0 until matrix.height) {
                    if (matrix.get(x, y)) {
                        val left = x * moduleSize
                        val top = y * moduleSize
                        val right = left + moduleSize
                        val bottom = top + moduleSize

                        when (design.shape) {
                            "circle" -> {
                                val cx = (left + right) / 2f
                                val cy = (top + bottom) / 2f
                                canvas.drawCircle(cx, cy, moduleSize * 0.44f, paint)
                            }
                            "rounded" -> {
                                val rect = RectF(left + 1f, top + 1f, right - 1f, bottom - 1f)
                                val r = moduleSize * 0.30f
                                canvas.drawRoundRect(rect, r, r, paint)
                            }
                            else -> {
                                canvas.drawRect(left, top, right + 0.5f, bottom + 0.5f, paint)
                            }
                        }
                    }
                }
            }

            currentBitmap = bitmap
            imageQr.setImageBitmap(bitmap)
        } catch (e: Exception) {
            Toast.makeText(this, "حدث خطأ أثناء إنشاء الرمز", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAddDesignDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val inputName = EditText(this).apply { hint = "اسم التصميم (مثال: بنفسجي أنيق)" }
        val inputFg = EditText(this).apply {
            hint = "لون الرمز (مثال: #6D28D9)"
            setText("#6D28D9")
        }
        val inputBg = EditText(this).apply {
            hint = "لون الخلفية (مثال: #F5F3FF)"
            setText("#FFFFFF")
        }
        val shapeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("مربع (square)", "دائري (circle)", "حواف ناعمة (rounded)")
            )
        }

        layout.addView(inputName)
        layout.addView(inputFg)
        layout.addView(inputBg)
        layout.addView(TextView(this).apply {
            text = "شكل النقاط:"
            setPadding(0, 16, 0, 4)
        })
        layout.addView(shapeSpinner)

        AlertDialog.Builder(this)
            .setTitle("إضافة تصميم جديد")
            .setView(layout)
            .setPositiveButton("حفظ") { _, _ ->
                val name = inputName.text.toString().trim().ifEmpty { "تصميم ${designs.size + 1}" }
                val fg = inputFg.text.toString().trim().ifEmpty { "#000000" }
                val bg = inputBg.text.toString().trim().ifEmpty { "#FFFFFF" }
                val shape = when (shapeSpinner.selectedItemPosition) {
                    1 -> "circle"
                    2 -> "rounded"
                    else -> "square"
                }

                designs.add(QrDesign(name, fg, bg, shape))
                saveDesigns()
                refreshSpinner(designs.size - 1)
                val text = editTextInput.text.toString().trim()
                if (text.isNotEmpty()) generateAndShowQr(text)
                Toast.makeText(this, "تمت إضافة التصميم", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun confirmDeleteDesign() {
        if (designs.size <= 1) {
            Toast.makeText(this, "يجب بقاء تصميم واحد على الأقل", Toast.LENGTH_SHORT).show()
            return
        }
        val index = spinnerDesigns.selectedItemPosition.coerceIn(0, designs.size - 1)
        val design = designs[index]

        AlertDialog.Builder(this)
            .setTitle("حذف التصميم")
            .setMessage("هل تريد حذف تصميم \"${design.name}\"؟")
            .setPositiveButton("حذف") { _, _ ->
                designs.removeAt(index)
                saveDesigns()
                refreshSpinner(0)
                val text = editTextInput.text.toString().trim()
                if (text.isNotEmpty()) generateAndShowQr(text)
                Toast.makeText(this, "تم حذف التصميم", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun refreshSpinner(selectIndex: Int) {
        spinnerAdapter.clear()
        spinnerAdapter.addAll(designs.map { it.name })
        spinnerAdapter.notifyDataSetChanged()
        spinnerDesigns.setSelection(selectIndex.coerceIn(0, designs.size - 1))
    }

    private fun loadDesigns() {
        designs.clear()
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val savedJson = prefs.getString(designsKey, null)

        if (savedJson != null) {
            try {
                val arr = JSONArray(savedJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    designs.add(
                        QrDesign(
                            obj.getString("name"),
                            obj.getString("fg"),
                            obj.getString("bg"),
                            obj.getString("shape")
                        )
                    )
                }
            } catch (_: Exception) {}
        }

        if (designs.isEmpty()) {
            designs.add(QrDesign("كلاسيكي أسود", "#000000", "#FFFFFF", "square"))
            designs.add(QrDesign("أزرق دائري", "#1D4ED8", "#EFF6FF", "circle"))
            designs.add(QrDesign("أخضر ناعم", "#047857", "#ECFDF5", "rounded"))
            designs.add(QrDesign("أحمر أنيق", "#B91C1C", "#FEF2F2", "rounded"))
            saveDesigns()
        }
    }

    private fun saveDesigns() {
        val arr = JSONArray()
        for (d in designs) {
            val obj = JSONObject().apply {
                put("name", d.name)
                put("fg", d.fgColor)
                put("bg", d.bgColor)
                put("shape", d.shape)
            }
            arr.put(obj)
        }
        getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .edit()
            .putString(designsKey, arr.toString())
            .apply()
    }

    private fun saveBitmapToGallery(bitmap: Bitmap) {
        try {
            val filename = "QR_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/QRMaker")
                }
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Toast.makeText(this, "تم حفظ الصورة في المعرض (Pictures/QRMaker)", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "تعذر حفظ الصورة", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "فشل الحفظ: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun parseSafeColor(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }
}
