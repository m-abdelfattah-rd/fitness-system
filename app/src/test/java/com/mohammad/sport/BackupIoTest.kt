package com.mohammad.sport

import com.mohammad.sport.ui.BackupIo
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupIoTest {
    @Test
    fun nullOutputStreamShowsFailureAndNoSuccess() = runBlocking {
        val state = BackupIo.exportJson({ "{}" }) { null }
        assertTrue(state.isError)
        assertTrue(state.message.contains("فشل التصدير"))
        assertFalse(state.message.contains("اتعمل نسخة احتياطية"))
    }

    @Test
    fun blankJsonNeverOpensOutputStream() = runBlocking {
        val state = BackupIo.exportJson({ "  " }) { throw AssertionError("Opened with blank JSON") }
        assertTrue(state.isError)
    }

    @Test
    fun writeFailureIsNotSuccess() = runBlocking {
        val stream = object : ByteArrayOutputStream() {
            override fun write(b: ByteArray, off: Int, len: Int) { throw IOException("write failed") }
        }
        val state = BackupIo.exportJson({ "{}" }) { stream }
        assertTrue(state.isError)
        assertFalse(state.message.contains("اتعمل نسخة احتياطية"))
    }

    @Test
    fun closeFailureIsNotSuccess() = runBlocking {
        val stream = object : ByteArrayOutputStream() {
            override fun close() { throw IOException("close failed") }
        }
        val state = BackupIo.exportJson({ "{}" }) { stream }
        assertTrue(state.isError)
        assertFalse(state.message.contains("اتعمل نسخة احتياطية"))
    }

    @Test
    fun writableFileClosesBeforeSuccess() = runBlocking {
        var closed = false
        val stream = object : ByteArrayOutputStream() {
            override fun close() { closed = true; super.close() }
        }
        val state = BackupIo.exportJson({ "{}" }) { stream }
        assertTrue(closed)
        assertFalse(state.isError)
        assertEquals("{}", stream.toString("UTF-8"))
        assertEquals("اتعمل نسخة احتياطية (2 حرف).", state.message)
    }

    @Test
    fun nullAndBlankInputDoNotInvokeImport() = runBlocking {
        for (input in listOf(null, ByteArrayInputStream("  ".toByteArray()))) {
            val state = BackupIo.importJson({ input }) { throw AssertionError("Mutated data with blank input") }
            assertTrue(state.isError)
            assertEquals("فشل الاستيراد: الملف فاضي", state.message)
        }
    }
}
