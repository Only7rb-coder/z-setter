package com.maroroot.zsetter.update

object VersionComparator {
    fun isNewer(candidate: String, current: String): Boolean {
        val candidateParts = parse(candidate) ?: return false
        val currentParts = parse(current) ?: return false
        for (index in 0 until 3) {
            val difference = candidateParts[index].compareTo(currentParts[index])
            if (difference != 0) return difference > 0
        }
        return false
    }

    private fun parse(version: String): IntArray? {
        val core = version.trim().removePrefix("v").substringBefore('-').substringBefore('+')
        val parts = core.split('.')
        if (parts.size !in 2..3 || parts.any { part -> part.isEmpty() || part.any { !it.isDigit() } }) return null
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return IntArray(3) { index -> numbers.getOrElse(index) { 0 } }
    }
}
