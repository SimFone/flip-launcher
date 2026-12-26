package com.flipos.launcher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneMenusTest {

    private fun pick(slots: List<PhoneMenus.Slot>, vararg apps: Pair<String, String>) =
        PhoneMenus.pick(slots, apps.toList(), { it.first }, { it.second })

    @Test
    fun followsMenuOrderAndSkipsWhatThePhoneLacks() {
        val found = pick(
            PhoneMenus.TOOLS,
            "jp.kyocera.memo" to ".MemoActivity",
            "com.example.other" to ".Main",
            "com.kyocera.alarm" to ".AlarmMainActivity",
            "com.kyocera.calculator2" to ".Calculator",
        )
        assertEquals(listOf("com.kyocera.calculator2", "com.kyocera.alarm", "jp.kyocera.memo"), found.map { it.first })
    }

    @Test
    fun oneEntryPerSlotPreferringTheFirstPackage() {
        val slots = listOf(PhoneMenus.Slot("first", "second"))
        assertEquals(listOf("first" to "a"), pick(slots, "second" to "x", "first" to "a", "first" to "b"))
        assertEquals(listOf("second" to "x"), pick(slots, "second" to "x"))
    }

    @Test
    fun sonimMediaCenterHasCameraRadioAndFiles() {
        val apps = arrayOf(
            "com.android.providers.downloads.ui" to ".DownloadList",
            "com.android.documentsui" to ".files.FilesActivity",
            "com.caf.fmradio" to ".FMRadio",
            "com.borqs.camera" to ".CameraActivity",
        )
        assertEquals(
            listOf("com.borqs.camera", "com.caf.fmradio", "com.android.documentsui", "com.android.providers.downloads.ui"),
            pick(PhoneMenus.MEDIA_CENTER + PhoneMenus.SONIM_MEDIA_EXTRAS, *apps).map { it.first },
        )
    }

    @Test
    fun galleryAndFileManagerShareAPackageOnTheE4610() {
        val gallery = "jp.kyocera.datafolder" to "jp.kyocera.gallery.GalleryActivity"
        val files = "jp.kyocera.datafolder" to "com.cyanogenmod.filemanager.activities.FileManagerTopActivity"
        assertEquals(listOf(gallery, files), pick(PhoneMenus.MEDIA_CENTER, files, gallery))
    }
}
