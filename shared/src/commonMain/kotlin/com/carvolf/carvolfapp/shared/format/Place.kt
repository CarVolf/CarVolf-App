package com.carvolf.carvolfapp.shared.format

/** "Malviya Nagar, Jaipur": only the parts the garage filled in. */
fun placeLine(vararg parts: String): String = parts.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
