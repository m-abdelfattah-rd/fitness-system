package com.mohammad.sport

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * جذر الريبو محكوم بقائمة واحدة (.github/repo-root-allowlist.txt) بيقراها كمان
 * ورك-فلو repo-hygiene. الغرض منع رجوع شوارد زي `tatus --short` أو `.tmp/` (#244).
 */
class RepoLayoutTest {

    @Test
    fun repoRootHoldsOnlyTheAllowedEntries() {
        val root = repoRoot()
        val allowlist = File(root, ".github/repo-root-allowlist.txt")
        assertTrue("ملف القائمة مش موجود: ${allowlist.path}", allowlist.isFile)

        val rules = allowlist.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        val exact = rules.filterNot { it.startsWith("re:") }.toSet()
        val patterns = rules.filter { it.startsWith("re:") }.map { Regex(it.removePrefix("re:")) }

        val unexpected = root.listFiles().orEmpty()
            .map { it.name }
            .filterNot { name -> name in exact || patterns.any { it.matches(name) } }
            .sorted()

        assertTrue(
            "مدخلات في جذر الريبو مش في .github/repo-root-allowlist.txt: $unexpected",
            unexpected.isEmpty()
        )
    }

    /** Gradle بيشغّل التست من مجلد الموديول (app/)، فبندوّر على جذر المشروع بدل مسار ثابت. */
    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile
        }
        return File(System.getProperty("user.dir")).absoluteFile.parentFile
    }
}
