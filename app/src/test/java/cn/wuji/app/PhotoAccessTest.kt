package cn.wuji.app

import android.Manifest.permission.*
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoAccessTest {
    @Test fun requestsOnlyImagesAndNeverBundlesCamera() {
        for (api in 29..32) assertEquals(listOf(READ_EXTERNAL_STORAGE), photoPermissions(api))
        assertEquals(listOf(READ_MEDIA_IMAGES), photoPermissions(33))
        for (api in 34..37) assertEquals(
            listOf(READ_MEDIA_IMAGES, READ_MEDIA_VISUAL_USER_SELECTED), photoPermissions(api))
    }

    @Test fun partialAccessIsNotFullAndCanBeRevoked() {
        val grants = mutableSetOf(READ_MEDIA_VISUAL_USER_SELECTED)
        assertEquals(PhotoAccess.Selected, photoAccess(34, grants::contains))
        assertEquals(PhotoAccess.None, photoAccess(33, grants::contains))
        grants.add(READ_MEDIA_IMAGES)
        assertEquals(PhotoAccess.All, photoAccess(35, grants::contains))
        grants.clear()
        assertEquals(PhotoAccess.None, photoAccess(35, grants::contains))
    }

    @Test fun legacyPermissionDoesNotGrantModernAccess() {
        val grants = setOf(READ_EXTERNAL_STORAGE, CAMERA)
        assertEquals(PhotoAccess.All, photoAccess(32, grants::contains))
        assertEquals(PhotoAccess.None, photoAccess(33, grants::contains))
    }
}
