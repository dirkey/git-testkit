package org.asado.junit.git

import org.eclipse.jgit.api.Git
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.platform.engine.discovery.DiscoverySelectors
import org.junit.platform.testkit.engine.EngineTestKit
import kotlin.io.path.exists

@ExtendWith(TempGitExtension::class)
class SampleWithTempGit {
    companion object {
        @JvmStatic var workTree: java.nio.file.Path? = null
    }

    @Test
    fun usesTempGit(@TempGit git: Git) {
        val path = git.repository.directory.parentFile.toPath()
        workTree = path
        assertTrue(path.exists())
    }
}

class TempGitExtensionTest {
    @Test
    fun tempDir_is_cleaned_after_test() {
        val result = EngineTestKit.engine("junit-jupiter")
            .selectors(DiscoverySelectors.selectClass(SampleWithTempGit::class.java))
            .execute()

        result.testEvents().assertStatistics { stats ->
            stats.started(1).succeeded(1)
        }

        val dir = SampleWithTempGit.workTree
        assertNotNull(dir)
        assertFalse(dir!!.exists())
    }
}