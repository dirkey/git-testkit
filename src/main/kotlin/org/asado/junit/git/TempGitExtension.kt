package org.asado.junit.git

import org.eclipse.jgit.api.Git
import org.junit.jupiter.api.extension.*
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively

@Target(AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@ExtendWith(TempGitExtension::class)
annotation class TempGit

class TempGitExtension : ParameterResolver, AfterEachCallback {
    private val injectedValue = ThreadLocal<Path>()

    override fun supportsParameter(
        parameterContext: ParameterContext,
        extensionContext: ExtensionContext
    ): Boolean =
        parameterContext.parameter.type == Git::class.java


    override fun resolveParameter(
        parameterContext: ParameterContext,
        extensionContext: ExtensionContext
    ): Any {
        val gitDir = createTempDirectory("gittest_")
        injectedValue.set(gitDir)
        return Git.init().setDirectory(gitDir.toFile()).call()
    }

    @OptIn(ExperimentalPathApi::class)
    override fun afterEach(context: ExtensionContext?) {
        injectedValue.get().deleteRecursively()
    }
}

