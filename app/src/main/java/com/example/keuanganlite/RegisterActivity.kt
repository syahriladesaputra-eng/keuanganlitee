package com.example.keuanganlite

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class RegisterActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirm: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvToLogin: TextView

    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirm = findViewById(R.id.etConfirm)
        btnRegister = findViewById(R.id.btnRegister)
        tvToLogin = findViewById(R.id.tvToLogin)

        btnRegister.setOnClickListener { register() }
        tvToLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun register() {
        val email = etEmail.text.toString().trim()
        val pass = etPassword.text.toString().trim()
        val conf = etConfirm.text.toString().trim()

        if (email.isEmpty()) { etEmail.error = "Email wajib diisi"; return }
        if (pass.length < 6) { etPassword.error = "Password minimal 6 karakter"; return }
        if (pass != conf) { etConfirm.error = "Konfirmasi password tidak sama"; return }

        auth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener {
                Toast.makeText(this, "Berhasil daftar! Silakan login.", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal daftar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
