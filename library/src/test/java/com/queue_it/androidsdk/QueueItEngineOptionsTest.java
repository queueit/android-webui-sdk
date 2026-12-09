package com.queue_it.androidsdk;

import android.os.Parcel;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class QueueItEngineOptionsTest {

    private static QueueItEngineOptions roundTrip(QueueItEngineOptions options) {
        Parcel parcel = Parcel.obtain();
        try {
            options.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            return QueueItEngineOptions.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
    }

    @Test
    public void webViewTransparentIsOffByDefault() {
        assertFalse(QueueItEngineOptions.getDefault().isWebViewTransparent());
        assertFalse(new QueueItEngineOptions().isWebViewTransparent());
        assertFalse(new QueueItEngineOptions(false).isWebViewTransparent());
        assertFalse(new QueueItEngineOptions("agent").isWebViewTransparent());
        assertFalse(new QueueItEngineOptions(false, "agent").isWebViewTransparent());
    }

    @Test
    public void givenWebViewTransparentOn_WhenParcelled_ThenAllOptionsAreRestored() {
        QueueItEngineOptions options = new QueueItEngineOptions(false, "agent");
        options.setWebViewTransparent(true);

        QueueItEngineOptions restored = roundTrip(options);

        assertTrue(restored.isWebViewTransparent());
        assertFalse(restored.isBackButtonDisabledFromWR());
        assertEquals("agent", restored.getSdkUserAgent());
    }

    @Test
    public void givenWebViewTransparentOff_WhenParcelled_ThenAllOptionsAreRestored() {
        QueueItEngineOptions options = new QueueItEngineOptions(true, "agent");

        QueueItEngineOptions restored = roundTrip(options);

        assertFalse(restored.isWebViewTransparent());
        assertTrue(restored.isBackButtonDisabledFromWR());
        assertEquals("agent", restored.getSdkUserAgent());
    }
}
