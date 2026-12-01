package au.com.keiran.workbench.web

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import au.com.keiran.workbench.model.ServiceDefinition

/** Keeps web navigation, including sign-in redirects, inside the service's WebView. */
class ServiceWebView(
    context: Context,
    service: ServiceDefinition,
    private val onLoading: (Boolean) -> Unit,
    private val onError: (String?) -> Unit,
    private val onHistory: (Boolean) -> Unit,
    private val onUrlChanged: (String?) -> Unit,
) : WebView(context) {
    private var initialUrl: String? = service.url

    init {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        if (service.desktopUserAgent) {
            settings.userAgentString = settings.userAgentString.replace("; wv", "").replace("Mobile ", "")
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) return false
                val uri = request.url
                when (uri.scheme?.lowercase()) {
                    "https", "http" -> return false
                    "mailto", "tel" -> try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (_: ActivityNotFoundException) { /* No handler installed. */ }
                    // Never launch intent:, javascript:, file:, or unknown schemes.
                }
                return true
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                onError(null)
                onLoading(true)
                onHistory(view.canGoBack())
            }

            override fun onPageFinished(view: WebView, url: String) {
                repairZeroViewport()
                onLoading(false)
                onHistory(view.canGoBack())
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) {
                    onLoading(false)
                    onError(error.description.toString())
                }
            }

            // Fires on real navigations and on in-page history (pushState) navigations,
            // so the reported URL stays current for the open-in-browser action.
            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                onUrlChanged(url)
                onHistory(view.canGoBack())
            }

        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            initialUrl?.let { url ->
                initialUrl = null
                loadUrl(url)
            } ?: post { repairZeroViewport() }
        }
    }

    private fun repairZeroViewport() {
        evaluateJavascript(
            """(function() {
                if (!document.body || innerHeight <= 0) return;
                if (window.__workbenchViewportRepair) {
                    window.__workbenchViewportRepair();
                    return;
                }
                var probe = document.createElement('div');
                probe.style.cssText = 'position:absolute;visibility:hidden;height:100vh';
                document.body.appendChild(probe);
                var broken = probe.getBoundingClientRect().height === 0;
                probe.remove();
                if (!broken) return;
                // SilverBullet's expanded action menu uses max-height: calc(100vh - 24px).
                // A zero vh clips the menu even after the page root's height is repaired.
                var menuFallback = document.createElement('style');
                menuFallback.textContent = '#sb-top .sb-actions.hamburger.open:hover {' +
                    'max-height: calc(var(--workbench-viewport-height) - 24px) !important; }';
                document.head.appendChild(menuFallback);
                function fit() {
                    if (innerHeight <= 0) return;
                    var zoom = parseFloat(getComputedStyle(document.documentElement).zoom) || 1;
                    var height = (innerHeight / zoom) + 'px';
                    if (document.documentElement.style.getPropertyValue('--workbench-viewport-height') !== height) {
                        document.documentElement.style.setProperty('--workbench-viewport-height', height);
                    }
                    [document.documentElement, document.body, document.getElementById('root')]
                        .forEach(function(element) {
                            if (element && (element.style.getPropertyValue('height') !== height ||
                                    element.style.getPropertyPriority('height') !== 'important')) {
                                element.style.setProperty('height', height, 'important');
                            }
                        });
                }
                window.__workbenchViewportRepair = fit;
                new MutationObserver(fit).observe(document.documentElement,
                    { attributes: true, attributeFilter: ['style'] });
                window.addEventListener('resize', fit);
                fit();
            })();""".trimIndent(),
            null,
        )
    }
}
