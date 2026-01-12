package com.example.keuanganlite

data class Transaction(
    var key: String = "",
    var title: String = "",
    var amount: Long = 0,
    var type: String = "",
    var date: String = ""
)
