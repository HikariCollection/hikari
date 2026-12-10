package app.hikari.domain.release.model

data class ReleaseVersion(
    val core: List<Int>,
    val prerelease: List<String> = emptyList(),
) : Comparable<ReleaseVersion> {

    override fun compareTo(other: ReleaseVersion): Int {
        val segmentCount = maxOf(core.size, other.core.size)
        for (index in 0 until segmentCount) {
            val left = core.getOrElse(index) { 0 }
            val right = other.core.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }

        if (prerelease.isEmpty() && other.prerelease.isEmpty()) return 0
        if (prerelease.isEmpty()) return 1
        if (other.prerelease.isEmpty()) return -1

        val preCount = maxOf(prerelease.size, other.prerelease.size)
        for (index in 0 until preCount) {
            val left = prerelease.getOrNull(index) ?: return -1
            val right = other.prerelease.getOrNull(index) ?: return 1
            if (left == right) continue

            val leftInt = left.toIntOrNull()
            val rightInt = right.toIntOrNull()
            return when {
                leftInt != null && rightInt != null -> leftInt.compareTo(rightInt)
                leftInt != null -> -1
                rightInt != null -> 1
                else -> left.compareTo(right)
            }
        }
        return 0
    }

    companion object {
        fun parse(raw: String): ReleaseVersion? {
            val normalized = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('+')
            if (normalized.isEmpty()) return null

            val dashIndex = normalized.indexOf('-')
            val corePart = if (dashIndex >= 0) normalized.substring(0, dashIndex) else normalized
            val prePart = if (dashIndex >= 0) normalized.substring(dashIndex + 1) else ""

            val core = corePart.split('.').mapNotNull { it.toIntOrNull() }
            if (core.isEmpty()) return null

            val prerelease = prePart
                .takeIf { it.isNotEmpty() }
                ?.split('.')
                ?.filter { it.isNotEmpty() }
                .orEmpty()

            return ReleaseVersion(core = core, prerelease = prerelease)
        }
    }
}
