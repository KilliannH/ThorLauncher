package com.killiann.thorlauncher

data class Rom(
    val title: String,
    val filePath: String,
    val consoleId: String,
    var coverImagePath: String? = null
)