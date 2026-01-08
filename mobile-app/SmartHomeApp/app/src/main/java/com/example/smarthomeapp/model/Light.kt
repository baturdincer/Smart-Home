package com.example.smarthomeapp.model

data class Light(
    val id: String,
    val name: String,
    val type: String,
    val on: Boolean // Backend'deki "isOn" boolean alanı JSON'da "on" olarak gelebilir
)