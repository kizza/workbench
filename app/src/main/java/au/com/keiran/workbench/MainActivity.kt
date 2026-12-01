package au.com.keiran.workbench

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.palette.graphics.Palette
import au.com.keiran.workbench.config.ServiceCatalog
import au.com.keiran.workbench.model.ServiceDefinition
import au.com.keiran.workbench.web.ServiceSession
import au.com.keiran.workbench.web.WebViewPool
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val catalog = runCatching { ServiceCatalog.load(this) }
        setContent {
            MaterialTheme {
                catalog.fold(
                    onSuccess = { services ->
                        Workbench(services, this@MainActivity)
                    },
                    onFailure = { error ->
                        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                            Text("Unable to read services.xml", style = MaterialTheme.typography.headlineSmall)
                            Text(error.message ?: error.toString())
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Workbench(services: List<ServiceDefinition>, activity: ComponentActivity) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = services.firstOrNull { it.id == selectedId }
    val drawerState = rememberDrawerState(DrawerValue.Open) { target ->
        selectedId != null || target == DrawerValue.Open
    }
    SideEffect {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            .isAppearanceLightStatusBars = selected == null
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pool = remember(context) { WebViewPool(context) }
    DisposableEffect(pool, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> pool.onPause()
                Lifecycle.Event.ON_RESUME -> pool.onResume()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            pool.destroy()
        }
    }
    val headerColor = remember(selected?.icon) {
        val bitmap = selected?.let { BitmapFactory.decodeResource(context.resources, it.icon) }
        val swatch = bitmap?.let {
            Palette.from(it).generate().let { palette ->
                palette.darkVibrantSwatch ?: palette.vibrantSwatch ?: palette.darkMutedSwatch ?: palette.dominantSwatch
            }.also { _ -> it.recycle() }
        }
        Color(swatch?.rgb ?: selected?.color ?: android.graphics.Color.DKGRAY)
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selected != null && drawerState.isOpen,
        scrimColor = if (selected == null) Color.Transparent else DrawerDefaults.scrimColor,
        drawerContent = {
            ServiceDrawer(services, selectedId) { service ->
                selectedId = service.id
                scope.launch { drawerState.close() }
            }
        },
    ) {
        if (selected == null) {
            Box(Modifier.fillMaxSize().background(Color.White))
        } else {
            val session = remember(selected.id) { pool.session(selected) }
            Scaffold(topBar = {
                ServiceTopBar(selected, session, headerColor) {
                    scope.launch { drawerState.open() }
                }
            }) { padding ->
                key(selected.id) {
                    ServicePage(
                        session,
                        headerColor,
                        drawerState.isClosed,
                        { scope.launch { drawerState.open() } },
                        Modifier.padding(padding),
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceDrawer(
    services: List<ServiceDefinition>,
    selectedId: String?,
    onSelect: (ServiceDefinition) -> Unit,
) {
    ModalDrawerSheet {
        Text("Workbench", Modifier.padding(20.dp), style = MaterialTheme.typography.titleLarge)
        var lastSection: String? = null
        services.forEach { service ->
            if (service.section != lastSection) {
                Text(
                    service.section,
                    Modifier.padding(start = 28.dp, top = 16.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                lastSection = service.section
            }
            NavigationDrawerItem(
                label = { Text(service.name) },
                icon = { Image(painterResource(service.icon), contentDescription = null, modifier = Modifier.size(36.dp).clip(CircleShape)) },
                selected = service.id == selectedId,
                onClick = { onSelect(service) },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceTopBar(
    service: ServiceDefinition,
    session: ServiceSession,
    headerColor: Color,
    openDrawer: () -> Unit,
) {
    var refreshing by remember(service.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(service.icon), contentDescription = null, modifier = Modifier.size(32.dp).clip(CircleShape))
                Text(service.name, Modifier.padding(start = 12.dp))
            }
        },
        navigationIcon = {
            IconButton(onClick = openDrawer) {
                Icon(painterResource(R.drawable.ic_menu), contentDescription = "Open services")
            }
        },
        actions = {
            IconButton(onClick = {
                // Hand the current page to the default browser; before the first load
                // falls back to the service address. The only non-embedded HTTP(S)
                // handoff, and always user-triggered.
                val uri = Uri.parse(session.currentUrl ?: service.url)
                if (uri.scheme?.lowercase() == "http" || uri.scheme?.lowercase() == "https") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                }
            }) {
                Icon(painterResource(R.drawable.ic_open_external), contentDescription = "Open in browser")
            }
            IconButton(onClick = {
                refreshing = true
                session.reload()
                scope.launch {
                    delay(900)
                    refreshing = false
                }
            }, enabled = !refreshing) {
                if (refreshing) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(painterResource(R.drawable.ic_refresh), contentDescription = "Refresh page")
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = headerColor,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White,
        ),
    )
}
