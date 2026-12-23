package com.arova.simautoreply
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val switchEnabled = findViewById<Switch>(R.id.switchEnabled)
        val radioGroupSim = findViewById<RadioGroup>(R.id.radioGroupSim)
        val radioSim2 = findViewById<RadioButton>(R.id.radioSim2)
        val etKeyword = findViewById<EditText>(R.id.etKeyword)
        val etCooldown = findViewById<EditText>(R.id.etCooldown)
        val etReply = findViewById<EditText>(R.id.etReply)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnNotifAccess = findViewById<Button>(R.id.btnNotifAccess)

        switchEnabled.isChecked = ReplyEngine.isEnabled(this)
        radioSim2.isChecked = ReplyEngine.getSimSlot(this) == 1
        etKeyword.setText(ReplyEngine.getKeyword(this))
        etCooldown.setText(ReplyEngine.getCooldownMinutes(this).toString())
        etReply.setText(ReplyEngine.getReplyText(this))

        val needed = listOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE).filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isNotEmpty()) ActivityCompat.requestPermissions(this, needed.toTypedArray(), 101)

        btnNotifAccess.setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        btnSave.setOnClickListener {
            ReplyEngine.setEnabled(this, switchEnabled.isChecked)
            ReplyEngine.setSimSlot(this, if (radioGroupSim.checkedRadioButtonId == R.id.radioSim2) 1 else 0)
            ReplyEngine.setKeyword(this, etKeyword.text.toString())
            ReplyEngine.setCooldownMinutes(this, etCooldown.text.toString().toLongOrNull() ?: 60L)
            ReplyEngine.setReplyText(this, etReply.text.toString())
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        }
    }
}
