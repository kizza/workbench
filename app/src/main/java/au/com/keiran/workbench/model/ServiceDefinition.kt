package au.com.keiran.workbench.model

import androidx.annotation.DrawableRes

data class ServiceDefinition(
    val section: String,
    val id: String,
    val name: String,
    val url: String,
    @DrawableRes val icon: Int,
    val color: Int?,
    val desktopUserAgent: Boolean,
)
