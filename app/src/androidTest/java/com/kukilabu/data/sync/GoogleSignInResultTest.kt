package com.kukilabu.data.sync

import android.app.Activity
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import com.google.android.gms.common.internal.safeparcel.SafeParcelableSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What Google's sign-in screen hands back, read the way the app reads it
 * (D-188). Play services puts its status in the result under "status"
 * (play-services-auth 22.0.0, `getAuthorizationResultFromIntent`); a
 * package or signing key Google does not know comes back as
 * DEVELOPER_ERROR with RESULT_CANCELED, which once read as the reader
 * closing the screen and showed nothing.
 */
@RunWith(AndroidJUnit4::class)
class GoogleSignInResultTest {

    private val access = GoogleDriveAccess(ApplicationProvider.getApplicationContext())

    private fun result(status: Int): Intent =
        Intent().also { SafeParcelableSerializer.serializeToIntentExtra(Status(status), it, "status") }

    @Test
    fun aSigningKeyGoogleDoesNotKnowSaysSoEvenWhenTheScreenReturnsCancel() {
        assertThrows(SignInException.NotSetUp::class.java) {
            access.granted(Activity.RESULT_CANCELED, result(CommonStatusCodes.DEVELOPER_ERROR))
        }
    }

    @Test
    fun otherRefusalsKeepGooglesCode() {
        val e = assertThrows(SignInException.Failed::class.java) {
            access.granted(Activity.RESULT_CANCELED, result(CommonStatusCodes.INTERNAL_ERROR))
        }
        assertEquals(CommonStatusCodes.INTERNAL_ERROR, e.code)
        assertThrows(SignInException.Offline::class.java) {
            access.granted(Activity.RESULT_CANCELED, result(CommonStatusCodes.NETWORK_ERROR))
        }
    }

    @Test
    fun closingGooglesScreenIsStillACancel() {
        assertThrows(SignInException.Cancelled::class.java) { access.granted(Activity.RESULT_CANCELED, null) }
        assertThrows(SignInException.Cancelled::class.java) { access.granted(Activity.RESULT_CANCELED, Intent()) }
        assertThrows(SignInException.Cancelled::class.java) {
            access.granted(Activity.RESULT_CANCELED, result(CommonStatusCodes.CANCELED))
        }
    }
}
