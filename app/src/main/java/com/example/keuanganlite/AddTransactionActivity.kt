package com.example.keuanganlite

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddTransactionActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etAmount: EditText
    private lateinit var rgType: RadioGroup
    private lateinit var btnSave: Button

    private val auth by lazy { FirebaseAuth.getInstance() }

    private val rupiah: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply { maximumFractionDigits = 0 }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_transaction)

        NotificationUtils.createChannels(this)

        etTitle = findViewById(R.id.etTitle)
        etAmount = findViewById(R.id.etAmount)
        rgType = findViewById(R.id.rgType)
        btnSave = findViewById(R.id.btnSave)

        btnSave.setOnClickListener { save() }
    }

    private fun save() {
        val user = auth.currentUser ?: run {
            Toast.makeText(this, "Silakan login dulu.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val title = etTitle.text.toString().trim()
        val amountStr = etAmount.text.toString().trim()

        if (title.isEmpty()) { etTitle.error = "Judul wajib"; return }
        val amount = amountStr.toLongOrNull()
        if (amount == null || amount <= 0) { etAmount.error = "Jumlah harus > 0"; return }

        val type = when (rgType.checkedRadioButtonId) {
            R.id.rbMasuk -> "masuk"
            R.id.rbKeluar -> "keluar"
            else -> ""
        }
        if (type.isEmpty()) {
            Toast.makeText(this, "Pilih jenis transaksi.", Toast.LENGTH_SHORT).show()
            return
        }

        val date = SimpleDateFormat("dd MMM yyyy", Locale("in", "ID")).format(Date())
        val tx = Transaction(title = title, amount = amount, type = type, date = date)

        val ref = FirebaseDatabase.getInstance().reference
            .child("transactions")
            .child(user.uid)
            .push()

        ref.setValue(tx)
            .addOnSuccessListener {
                val sign = if (type == "masuk") "+" else "-"
                val notifTitle = if (type == "masuk") "Pemasukan ditambahkan" else "Pengeluaran ditambahkan"
                val notifMsg = "$title • $sign ${rupiah.format(amount)}"

                NotificationUtils.showTransactionNotification(this, notifTitle, notifMsg)

                Toast.makeText(this, "Transaksi tersimpan.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal simpan: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
