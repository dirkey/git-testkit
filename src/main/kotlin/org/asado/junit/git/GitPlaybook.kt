package org.asado.junit.git

import com.github.javafaker.Faker
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.lib.Ref
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import java.io.File

class GitPlaybook(val git: Git) {
    private val workDirPath = git.repository.workTree.path

    fun createFile(name: String) {
        File(workDirPath, name).printWriter().use { out ->
            out.println(Faker.instance().lorem().words(5))
        }
    }

    fun changeFile(name: String) {
        File(workDirPath, name).printWriter().use { out ->
            out.println(Faker.instance().lorem().words(5))
        }
    }

    fun add(filepattern: String) {
        git.add().addFilepattern(filepattern).call()
    }

    fun commit(message: String, addFiles: Boolean = true) {
        if (addFiles) {
            add(".")
        }
        git.commit().setSign(false).setMessage(message).call()
    }

    fun branch(name: String) {
        git.branchCreate().setName(name).call()
    }

    fun branch(name: String, basedOn: Ref) {
        git.branchCreate().setName(name).setStartPoint(basedOn.name).call()
    }

    fun checkout(name: String) {
        git.checkout().setName(name).call()
    }

    fun tag(tagName: String): Ref =
        git.tag().setSigned(false).setName(tagName).setAnnotated(false).call()


    fun tagAnnotated(tagName: String, message: String = "Annotated Tag $tagName"): Ref =
        git.tag().setSigned(false).setName(tagName).setAnnotated(true).setMessage(message).call()

    fun status() : Status = git.status().call()

    fun assertClean() = assertTrue(status().isClean)

    fun assertChanged() = assertFalse(status().isClean)
}

fun gitPlaybook(git: Git, init: GitPlaybook.() -> Unit): GitPlaybook {
    return GitPlaybook(git).apply(init)
}