package app.golos

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.*

class SetupActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 160, 48, 48)
        }
        fun button(title: String, action: () -> Unit) =
            box.addView(Button(this).apply { text = title; setOnClickListener { action() } })
        button("1. Разрешить микрофон") { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1) }
        button("2. Включить клавиатуру") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        button("3. Выбрать клавиатуру") { getSystemService(InputMethodManager::class.java).showInputMethodPicker() }
        box.addView(EditText(this).apply { hint = "Поле для проверки" })
        setContentView(box)
    }
}
