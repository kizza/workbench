package au.com.keiran.workbench.web

import android.content.Context
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import au.com.keiran.workbench.model.ServiceDefinition

class WebViewPool(private val context: Context) {
    private val sessions = mutableMapOf<String, ServiceSession>()

    fun session(service: ServiceDefinition): ServiceSession =
        sessions.getOrPut(service.id) { ServiceSession(context, service) }

    fun onPause() = sessions.values.forEach { it.webView.onPause() }
    fun onResume() = sessions.values.forEach { it.webView.onResume() }

    fun destroy() {
        sessions.values.forEach { session ->
            session.webView.stopLoading()
            (session.webView.parent as? ViewGroup)?.removeView(session.webView)
            session.webView.destroy()
        }
        sessions.clear()
    }
}

class ServiceSession(context: Context, val service: ServiceDefinition) {
    var loading by mutableStateOf(true)
        private set
    var hasLoaded by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var canGoBack by mutableStateOf(false)
        private set
    var currentUrl by mutableStateOf<String?>(null)
        private set

    val webView = ServiceWebView(
        context,
        service,
        onLoading = {
            loading = it
            if (!it) hasLoaded = true
        },
        onError = { error = it },
        onHistory = { canGoBack = it },
        onUrlChanged = { currentUrl = it },
    )

    fun reload() {
        error = null
        loading = true
        webView.reload()
    }
}
