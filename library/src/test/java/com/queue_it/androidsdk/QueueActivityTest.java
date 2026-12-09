package com.queue_it.androidsdk;

import android.content.Intent;
import android.graphics.Color;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.ProgressBar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowWebView;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = QueueActivityTest.BackgroundTrackingShadowWebView.class)
public class QueueActivityTest {

    /**
     * The stock shadow reports a transparent background (0) whether or not one was set,
     * so record the call itself, and the background that was set when the first page loaded.
     */
    @Implements(WebView.class)
    public static class BackgroundTrackingShadowWebView extends ShadowWebView {
        private Integer backgroundColorSet;
        private Integer backgroundColorAtFirstLoad;
        private boolean loaded;

        @Implementation
        @Override
        protected void setBackgroundColor(int color) {
            super.setBackgroundColor(color);
            backgroundColorSet = color;
        }

        @Implementation
        @Override
        protected void loadUrl(String url) {
            if (!loaded) {
                loaded = true;
                backgroundColorAtFirstLoad = backgroundColorSet;
            }
            super.loadUrl(url);
        }
    }

    private static ActivityController<QueueActivity> launch(QueueItEngineOptions options) {
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), QueueActivity.class);
        intent.putExtra("queueUrl", "https://customer.queue-it.net/?c=customer&e=event");
        intent.putExtra("targetUrl", "https://example.com/");
        intent.putExtra("webViewUserAgent", "test-agent");
        intent.putExtra("userId", "user-id");
        if (options != null) {
            intent.putExtra("options", options);
        }
        return Robolectric.buildActivity(QueueActivity.class, intent).setup();
    }

    private static QueueItEngineOptions transparentOptions() {
        QueueItEngineOptions options = QueueItEngineOptions.getDefault();
        options.setWebViewTransparent(true);
        return options;
    }

    private static BackgroundTrackingShadowWebView webViewShadow(QueueActivity activity) {
        ViewGroup layout = activity.findViewById(R.id.relativeLayout);
        for (int i = 0; i < layout.getChildCount(); i++) {
            if (layout.getChildAt(i) instanceof WebView) {
                return Shadow.extract(layout.getChildAt(i));
            }
        }
        throw new AssertionError("No WebView in the waiting room layout");
    }

    private static int progressTrackColor(QueueActivity activity) {
        ProgressBar progressBar = activity.findViewById(R.id.progressBar);
        return progressBar.getProgressBackgroundTintList().getDefaultColor();
    }

    private static void assertTransparentBeforeFirstLoad(QueueActivity activity) {
        BackgroundTrackingShadowWebView webView = webViewShadow(activity);
        assertNotNull("WebView background was not set before the page loaded", webView.backgroundColorAtFirstLoad);
        assertEquals(Color.TRANSPARENT, (int) webView.backgroundColorAtFirstLoad);
        assertEquals(Color.TRANSPARENT, progressTrackColor(activity));
    }

    @Test
    public void givenBackButtonEnabled_WhenActivityIsRecreated_ThenBackButtonStaysEnabled() {
        QueueItEngineOptions options = new QueueItEngineOptions(false);
        ActivityController<QueueActivity> controller = launch(options);

        controller.recreate();
        QueueActivity activity = controller.get();
        activity.onBackPressed();

        assertTrue(activity.isFinishing());
    }

    @Test
    public void givenNoOptionsInIntent_ThenDefaultOptionsAreUsed() {
        QueueActivity activity = launch(null).get();
        activity.onBackPressed();

        // The default options disable the back button.
        assertFalse(activity.isFinishing());
    }

    @Test
    public void givenBackButtonDisabled_WhenActivityIsRecreated_ThenBackButtonStaysDisabled() {
        // Back is also disabled by default, so this passes even without the recreation fix: it only
        // pins the default. The regression test for the fix is the BackButtonEnabled test above.
        QueueItEngineOptions options = new QueueItEngineOptions(true);
        ActivityController<QueueActivity> controller = launch(options);

        controller.recreate();
        QueueActivity activity = controller.get();
        activity.onBackPressed();

        assertFalse(activity.isFinishing());
    }

    @Test
    public void givenWebViewTransparentOff_ThenWebViewBackgroundAndLoadingBarAreUnchanged() {
        QueueActivity activity = launch(QueueItEngineOptions.getDefault()).get();

        BackgroundTrackingShadowWebView webView = webViewShadow(activity);
        assertTrue(webView.loaded);
        assertNull(webView.backgroundColorSet);
        assertEquals(0xFFFFFFFF, progressTrackColor(activity));
    }

    @Test
    public void givenWebViewTransparentOn_ThenWebViewAndLoadingBarTrackAreTransparentBeforeThePageLoads() {
        QueueActivity activity = launch(transparentOptions()).get();

        assertTransparentBeforeFirstLoad(activity);
    }

    @Test
    public void givenWebViewTransparentOn_WhenActivityIsRecreated_ThenWebViewStaysTransparent() {
        ActivityController<QueueActivity> controller = launch(transparentOptions());

        controller.recreate();

        assertTransparentBeforeFirstLoad(controller.get());
    }

    @Test
    @Config(sdk = 19)
    public void givenWebViewTransparentOnBeforeAndroid5_ThenWebViewIsTransparentWithoutCrashing() {
        // Guards the API 21 check around setProgressBackgroundTintList: without it, launching
        // fails here with NoSuchMethodError.
        QueueActivity activity = launch(transparentOptions()).get();

        BackgroundTrackingShadowWebView webView = webViewShadow(activity);
        assertNotNull(webView.backgroundColorAtFirstLoad);
        assertEquals(Color.TRANSPARENT, (int) webView.backgroundColorAtFirstLoad);
    }
}
