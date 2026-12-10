package app.hikari.domain.release.interactor

import app.hikari.domain.release.model.Release
import app.hikari.domain.release.model.ReleaseVersion
import app.hikari.domain.release.service.ReleaseService
import dev.zacsweers.metro.Inject

@Inject
class GetApplicationRelease(
    private val service: ReleaseService,
) {
    suspend fun await(arguments: Arguments): Result {
        val release = service.latest(arguments) ?: return Result.NoNewUpdate

        // Check if latest version is different from current version
        val isNewVersion = isNewVersion(
            arguments.isNightly,
            arguments.commitCount,
            arguments.versionName,
            release.version,
        )
        return when {
            isNewVersion -> Result.NewUpdate(release)
            else -> Result.NoNewUpdate
        }
    }

    private fun isNewVersion(
        isNightly: Boolean,
        commitCount: Int,
        versionName: String,
        versionTag: String,
    ): Boolean {
        return if (isNightly) {
            // Nightly builds: based on preview releases
            // tagged as something like "r1234"
            val newVersion = versionTag.replace("[^\\d.]".toRegex(), "")
            (newVersion.toIntOrNull() ?: 0) > commitCount
        } else {
            val remote = ReleaseVersion.parse(versionTag) ?: return false
            val local = ReleaseVersion.parse(versionName) ?: return false
            remote > local
        }
    }

    data class Arguments(
        val isFoss: Boolean,
        val isNightly: Boolean,
        val commitCount: Int,
        val versionName: String,
        val repository: String,
        val forceCheck: Boolean = false,
    )

    sealed interface Result {
        data class NewUpdate(val release: Release) : Result
        data object NoNewUpdate : Result
        data object OsTooOld : Result
    }
}
