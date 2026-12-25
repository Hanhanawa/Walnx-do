package com.hanhanawa.walnxdo.ui.screen.about

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.ChipEmphasis
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.PackageIcon
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import com.hanhanawa.walnxdo.ui.component.appVersionLabel
import com.hanhanawa.walnxdo.ui.component.groupGap
import com.hanhanawa.walnxdo.ui.component.rememberCustomDialog

@Composable
fun AboutScreen(
    onOpenAppUpdate: () -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenLicenses: () -> Unit = {},
) {
    val context = LocalContext.current
    val openLink = LocalWebLinks.current::openUri
    val projectUrl = stringResource(R.string.about_project_url)
    val supportUrl = stringResource(R.string.about_support_url)
    val communityUrl = stringResource(R.string.about_community_url)
    val learnUrl = stringResource(R.string.about_learn_url)
    val appName = stringResource(R.string.app_name)
    val iconCopyrightTitle = stringResource(R.string.about_icon_copyright)
    val iconCopyrightText = stringResource(
        R.string.about_app_icon,
        stringResource(R.string.about_icon_author),
    )
    val licenseDetail = stringResource(
        R.string.about_license,
        stringResource(R.string.about_license_value),
    )

    val versionLabel = appVersionLabel()

    val copyright = rememberCustomDialog { dismiss ->
        NoticeDialog(
            visible = true,
            onDismissRequest = dismiss,
            icon = { DialogIcon(Icons.Rounded.Info) },
            title = { Text(iconCopyrightTitle) },
            text = { Text(iconCopyrightText) },
        )
    }
    ScreenList(pageTitle = stringResource(R.string.about), onBack = onBack) { spec ->
        item {
            ScaledItem(transformationSpec = spec, content = {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PackageIcon(context.packageName, null, Modifier.size(80.dp))
                }
            })
        }
        item {
            ScaledItem(transformationSpec = spec, content = {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.W700,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        versionLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        Build.MODEL,
                        modifier = Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            })
        }
        groupGap("identity-gap")
        item(key = "app-update") {
            Chip(
                spec,
                stringResource(R.string.settings_update),
                icon = Icons.Rounded.Update,
                onClick = onOpenAppUpdate,
            )
        }
        item {
            Chip(
                spec,
                stringResource(R.string.about_icon_copyright),
                icon = Icons.Rounded.Copyright,
                onClick = copyright::show,
            )
        }
        item {
            Chip(
                spec,
                stringResource(R.string.about_get_source_code),
                secondaryLabel = stringResource(R.string.about_get_source_code_detail),
                icon = Icons.Rounded.Code,
                onClick = { openLink(projectUrl) },
            )
        }
        item {
            Chip(
                spec,
                stringResource(R.string.about_join_community),
                secondaryLabel = stringResource(R.string.about_join_community_detail),
                icon = Icons.Rounded.Group,
                onClick = { openLink(communityUrl) },
            )
        }
        item {
            Chip(
                spec,
                stringResource(R.string.about_open_source_license),
                secondaryLabel = licenseDetail,
                icon = Icons.Rounded.Copyright,
                onClick = onOpenLicenses,
            )
        }
        groupGap("support-gap")
        item {
            Chip(
                spec,
                stringResource(R.string.about_support_title),
                icon = Icons.Rounded.VolunteerActivism,
                emphasis = ChipEmphasis.MEDIUM,
                onClick = { openLink(supportUrl) },
            )
        }
        item {
            Chip(
                spec,
                stringResource(R.string.about_learn_linuxdo),
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                emphasis = ChipEmphasis.MEDIUM,
                onClick = { openLink(learnUrl) },
            )
        }
    }
}