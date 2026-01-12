package com.example.keuanganlite

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EditTransactionActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etAmount: EditText
    private lateinit var rgType: RadioGroup
    private lateinit var btnUpdate: Button
    private lateinit var btnDelete: Button

    private val auth by lazy { FirebaseAuth.getInstance() }

    private val rupiah: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply { maximumFractionDigits = 0 }
    }

    private var key: String = ""
    private var oldDate: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_transaction)

        NotificationUtils.createChannels(this)

        etTitle = findViewById(R.id.etTitle)
        etAmount = findViewById(R.id.etAmount)
        rgType = findViewById(R.id.rgType)
        btnUpdate = findViewById(R.id.btnUpdate)
        btnDelete = findViewById(R.id.btnDelete)

        key = intent.getStringExtra("key").orEmpty()
        val title = intent.getStringExtra("title").orEmpty()
        val amount = intent.getLongExtra("amount", 0L)
        val type = intent.getStringExtra("type").orEmpty()
        oldDate = intent.getStringExtra("date").orEmpty()

        etTitle.setText(title)
        etAmount.setText(amount.toString())
        when (type.trim().lowercase()) {
            "masuk" -> rgType.check(R.id.rbMasuk)
            "keluar" -> rgType.check(R.id.rbKeluar)
        }

        btnUpdate.setOnClickListener { updateTransaction() }
        btnDelete.setOnClickListener { confirmDelete() }
    }

    private fun updateTransaction() {
        val user = auth.currentUser ?: run {
            Toast.makeText(this, "Silakan login dulu.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (key.isEmpty()) {
            Toast.makeText(this, "Key transaksi kosong.", Toast.LENGTH_SHORT).show()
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

        val newDate = SimpleDateFormat("dd MMM yyyy", Locale("in", "ID")).format(Date())

        val updated = Transaction(
            key = key,
            title = title,
            amount = amount,
            type = type,
            date = newDate
        )

        FirebaseDatabase.getInstance().reference
            .child("transactions")
            .child(user.uid)
            .child(key)
            .setValue(updated)
            .addOnSuccessListener {
                val sign = if (type == "masuk") "+" else "-"
                NotificationUtils.showTransactionNotification(
                    this,
                    "Transaksi berhasil diupdate",
                    "$title • $sign ${rupiah.format(amount)}"
                )
                Toast.makeText(this, "Transaksi diupdate.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal update: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun confirmDelete() {
        val title = etTitle.text.toString().trim().ifEmpty { "transaksi ini" }
        AlertDialog.Builder(this)
            .setTitle("Hapus transaksi?")
            .setMessage("Yakin hapus $title?")
            .setPositiveButton("Hapus") { _, _ -> deleteTransaction() }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteTransaction() {
        val user = auth.currentUser ?: return
        if (key.isEmpty()) return

        val title = etTitle.text.toString().trim()
        val amount = etAmount.text.toString().trim().toLongOrNull() ?: 0L

        FirebaseDatabase.getInstance().reference
            .child("transactions")
            .child(user.uid)
            .child(key)
            .removeValue()
            .addOnSuccessListener {
                NotificationUtils.showTransactionNotification(
                    this,
                    "Transaksi dihapus",
                    "$title • ${rupiah.format(amount)}"
                )
                Toast.makeText(this, "Transaksi dihapus.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal hapus: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
