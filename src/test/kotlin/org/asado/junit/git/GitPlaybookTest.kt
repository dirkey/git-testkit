package org.asado.junit.git

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.revwalk.RevWalk
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.File
import java.security.MessageDigest

class GitPlaybookTest {
    @Test
    fun createFile(@TempGit git: Git) {
        gitPlaybook(git) {
            val filename = "test.txt"
            assertFalse { File(git.repository.directory.parent, filename).exists() }
            createFile(filename)
            assertTrue { File(git.repository.directory.parent, filename).exists() }
        }
    }

    @Test
    fun changeFile(@TempGit git: Git) {
        gitPlaybook(git) {
            val filename = "test.txt"
            val file = File(git.repository.directory.parent, filename)
            createFile(filename)
            val beforeHash = sha256Of(file)
            changeFile(filename)
            assertNotEquals(beforeHash, sha256Of(file))
        }
    }

    @Test
    fun commit(@TempGit git: Git) {
        gitPlaybook(git) {
            assertTrue(git.status().call().isClean)
            val filename = "test.txt"
            assertFalse { File(git.repository.directory.parent, filename).exists() }
            createFile(filename)
            val file = File(git.repository.directory.parent, filename)
            assertFalse(git.status().call().isClean)
            assertTrue { file.exists() }
            commit("Initial Commit")
            assertTrue(git.status().call().isClean)
            assertTrue { file.exists() }
        }
    }

    @Test
    fun add(@TempGit git: Git) {
        gitPlaybook(git) {
            val filename = "test.txt"
            val file = File(git.repository.directory.parent, filename)

            // Initially, repo is clean and file does not exist
            assertTrue(git.status().call().isClean)
            assertFalse { file.exists() }

            // Create a new file -> becomes untracked
            createFile(filename)
            assertTrue { file.exists() }
            var status = git.status().call()
            assertFalse(status.isClean)
            assertTrue(status.untracked.contains(filename))

            // Stage the file
            add(filename)
            status = git.status().call()

            // After add: no longer untracked; it's in the index as added
            assertTrue(status.added.contains(filename))
            assertFalse(status.untracked.contains(filename))
            assertFalse(status.isClean) // still not clean until commit
        }
    }

    @Test
    fun branch(@TempGit git: Git) {
        gitPlaybook(git) {
            // Create an initial commit so the branch has a valid start point
            val filename = "test.txt"
            createFile(filename)
            commit("Initial commit")

            // Create a new branch and verify it exists
            val newBranch = "feature/test"
            branch(newBranch)
            val branches = git.branchList().call().map { it.name }
            assertTrue(branches.contains("refs/heads/$newBranch"))
        }
    }

    @Test
    fun testBranchWithRef(@TempGit git: Git) {
        gitPlaybook(git) {
            // Prepare two commits
            val filename = "ref_test.txt"
            createFile(filename)
            commit("c1")

            // Tag the first commit; keep the ref as start point
            val tagRef = tag("v1")

            // Advance HEAD with another commit so we have a different tip
            changeFile(filename)
            commit("c2")

            // Create a branch starting from the tag ref (first commit)
            val branchName = "branch-from-v1"
            branch(branchName, tagRef)

            // Verify the created branch points to the same commit as the tag
            val createdBranchRef = git.repository.findRef("refs/heads/$branchName")
            assertNotNull(createdBranchRef)
            assertEquals(tagRef.objectId, createdBranchRef.objectId)
        }
    }

    @Test
    fun checkout(@TempGit git: Git) {
        gitPlaybook(git) {
            // Prepare an initial commit so the branch can be checked out
            val filename = "checkout_test.txt"
            createFile(filename)
            commit("Initial commit for checkout")

            // Create a new branch and then checkout to it
            val newBranch = "feature/checkout"
            branch(newBranch)
            checkout(newBranch)

            // Verify HEAD now points to the new branch
            val currentRef = git.repository.fullBranch
            assertEquals("refs/heads/$newBranch", currentRef)
        }
    }

    @Test
    fun tag(@TempGit git: Git) {
        gitPlaybook(git) {
            // Need an initial commit to attach the tag to
            val filename = "tag_test.txt"
            createFile(filename)
            commit("commit for tag")

            val ref = tag("v1")
            assertNotNull(ref)
            assertEquals("refs/tags/v1", ref.name)

            val found = git.repository.findRef("refs/tags/v1")
            assertNotNull(found)
            assertEquals(ref.objectId, found.objectId)

            // Lightweight tag points directly to the commit object
            val loader = git.repository.open(ref.objectId)
            assertEquals(Constants.OBJ_COMMIT, loader.type)
        }
    }

    @Test
    fun tagAnnotated(@TempGit git: Git) {
        gitPlaybook(git) {
            val filename = "tag_annotated_test.txt"
            createFile(filename)
            commit("commit for annotated tag")

            val message = "My annotated tag message"
            val ref = tagAnnotated("v2", message)
            assertNotNull(ref)
            assertEquals("refs/tags/v2", ref.name)

            val found = git.repository.findRef("refs/tags/v2")
            assertNotNull(found)
            assertEquals(ref.objectId, found.objectId)

            // Annotated tag creates a tag object
            val loader = git.repository.open(ref.objectId)
            assertEquals(Constants.OBJ_TAG, loader.type)

            // Verify the tag message
            RevWalk(git.repository).use { walk ->
                val revTag = walk.parseTag(ref.objectId)
                assertEquals(message, revTag.fullMessage.trim())
            }
        }
    }

    fun sha256Of(file: File): String {
        val bytes = file.readBytes()
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}