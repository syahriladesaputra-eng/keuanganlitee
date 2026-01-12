package com.example.keuanganlite

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.NumberFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var rvTransactions: RecyclerView
    private lateinit var tvSaldo: TextView
    private lateinit var btnLogout: Button
    private lateinit var fabAdd: FloatingActionButton

    // CHART
    private lateinit var barChart: BarChart

    private lateinit var adapter: TransactionAdapter

    private val auth by lazy { FirebaseAuth.getInstance() }
    private var ref: DatabaseReference? = null
    private var listener: ValueEventListener? = null

    private val rupiah: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply { maximumFractionDigits = 0 }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // INIT VIEW
        rvTransactions = findViewById(R.id.rvTransactions)
        tvSaldo = findViewById(R.id.tvSaldo)
        btnLogout = findViewById(R.id.btnLogout)
        fabAdd = findViewById(R.id.fabAdd)
        barChart = findViewById(R.id.barChart)
        NotificationUtils.createChannels(this)
        askNotificationPermissionIfNeeded()
        NotificationUtils.showDailyReminder(
            this,
            "Jangan lupa catat pemasukan/pengeluaran hari ini 😉"
        )

        // SETUP CHART
        setupChart()

        // Cek login
        val user = auth.currentUser
        if (user == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // Firebase ref
        ref = FirebaseDatabase.getInstance().reference
            .child("transactions")
            .child(user.uid)

        // Adapter callback
        adapter = TransactionAdapter(
            onEdit = { t ->
                val intent = Intent(this, EditTransactionActivity::class.java).apply {
                    putExtra("key", t.key)
                    putExtra("title", t.title)
                    putExtra("amount", t.amount)
                    putExtra("type", t.type)
                    putExtra("date", t.date)
                }
                startActivity(intent)
            },
            onDelete = { t -> showDeleteDialog(t) }
        )

        rvTransactions.layoutManager = LinearLayoutManager(this)
        rvTransactions.setHasFixedSize(true)
        rvTransactions.adapter = adapter

        fabAdd.setOnClickListener {
            startActivity(Intent(this, AddTransactionActivity::class.java))
        }

        btnLogout.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        attachTransactionsListener()
    }

    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }
    private fun setupChart() {
        barChart.description.isEnabled = false
        barChart.axisRight.isEnabled = false
        barChart.setDrawGridBackground(false)
        barChart.setFitBars(true)
        barChart.legend.isEnabled = false

        val xAxis = barChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.granularity = 1f
        xAxis.setDrawGridLines(false)

        barChart.axisLeft.axisMinimum = 0f
        barChart.axisLeft.granularity = 1f

        updateChart(0f, 0f)
    }

    private fun updateChart(totalMasuk: Float, totalKeluar: Float) {
        val entries = arrayListOf(
            BarEntry(0f, totalMasuk),
            BarEntry(1f, totalKeluar)
        )

        val dataSet = BarDataSet(entries, "Masuk vs Keluar").apply {
            colors = listOf(
                Color.parseColor("#16A34A"),
                Color.parseColor("#DC2626")
            )
            valueTextSize = 12f
        }

        val data = BarData(dataSet).apply {
            barWidth = 0.5f
        }

        barChart.data = data
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(listOf("Masuk", "Keluar"))
        barChart.xAxis.labelCount = 2
        barChart.invalidate()
    }
    private fun attachTransactionsListener() {
        val databaseRef = ref ?: return

        listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val newList = ArrayList<Transaction>()
                var saldo = 0L

                var totalMasuk = 0f
                var totalKeluar = 0f

                for (s in snapshot.children) {
                    val trx = s.getValue(Transaction::class.java) ?: continue
                    trx.key = s.key.orEmpty()

                    when (trx.type.trim().lowercase()) {
                        "masuk" -> {
                            saldo += trx.amount
                            totalMasuk += trx.amount.toFloat()
                        }
                        "keluar" -> {
                            saldo -= trx.amount
                            totalKeluar += trx.amount.toFloat()
                        }
                    }

                    newList.add(trx)
                }

                tvSaldo.text = "Saldo: ${rupiah.format(saldo)}"
                adapter.submitList(newList)

                updateChart(totalMasuk, totalKeluar)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Gagal memuat: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        }

        databaseRef.addValueEventListener(listener!!)
    }
    private fun showDeleteDialog(t: Transaction) {
        AlertDialog.Builder(this)
            .setTitle("Hapus transaksi?")
            .setMessage("Yakin hapus: ${t.title}?")
            .setPositiveButton("Hapus") { _, _ -> deleteTransaction(t) }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteTransaction(t: Transaction) {
        val user = auth.currentUser ?: return
        FirebaseDatabase.getInstance().reference
            .child("transactions")
            .child(user.uid)
            .child(t.key)
            .removeValue()
            .addOnSuccessListener {
                NotificationUtils.showTransactionNotification(
                    this,
                    "Transaksi dihapus",
                    "${t.title} • ${rupiah.format(t.amount)}"
                )
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal hapus: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        val databaseRef = ref
        val l = listener
        if (databaseRef != null && l != null) {
            databaseRef.removeEventListener(l)
        }
    }
}
