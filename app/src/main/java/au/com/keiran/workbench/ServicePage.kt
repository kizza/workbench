package au.com.keiran.workbench

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import au.com.keiran.workbench.web.ServiceSession

@Composable
internal fun ServicePage(
    session: ServiceSession,
    loadingColor: Color,
    drawerClosed: Boolean,
    openDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(session.canGoBack && drawerClosed) { session.webView.goBack() }
    Box(modifier.imePadding().fillMaxSize()) {
        AndroidView(factory = {
            (session.webView.parent as? ViewGroup)?.removeView(session.webView)
            session.webView
        }, modifier = Modifier.fillMaxSize())
        if (session.loading && session.error == null) {
            Box(
                Modifier.fillMaxSize().then(
                    if (session.hasLoaded) Modifier else Modifier.background(MaterialTheme.colorScheme.surface)
                ),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = loadingColor)
            }
        }
        if (session.error != null) {
            Column(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Couldn’t load ${session.service.name}", style = MaterialTheme.typography.titleMedium)
                Text(session.error.orEmpty(), color = Color.Gray)
                TextButton(onClick = session::reload) { Text("Retry") }
                TextButton(onClick = openDrawer) { Text("Services") }
            }
        }
    }
}
