package com.hanhanawa.walnxdo.ui.screen.about

import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks

private data class OpenSourceLicense(
    val name: String,
    val url: String,
    @StringRes val contentRes: Int,
)

private data class OpenSourceLibrary(
    val name: String,
    val licenses: List<OpenSourceLicense>,
)

private const val APACHE_LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0.txt"

private fun apacheLibrary(name: String) = OpenSourceLibrary(
    name = name,
    licenses = listOf(OpenSourceLicense("Apache License 2.0", APACHE_LICENSE_URL, R.string.license_apache_desc)),
)

private val openSourceLibraries = listOf(
    apacheLibrary("AndroidX"),
    apacheLibrary("Jetpack Compose"),
    apacheLibrary("Wear Compose M3"),
    apacheLibrary("Navigation 3"),
    apacheLibrary("Wear Input"),
    apacheLibrary("Kotlin"),
    apacheLibrary("Kotlinx Serialization"),
    apacheLibrary("OkHttp"),
    apacheLibrary("Coil"),
    apacheLibrary("Accompanist Drawable Painter"),
    apacheLibrary("Google Noto Emoji"),
    OpenSourceLibrary(
        name = "CommonMark",
        licenses = listOf(
            OpenSourceLicense(
                name = "BSD 2-Clause License",
                url = "https://opensource.org/licenses/BSD-2-Clause",
                contentRes = R.string.license_commonmark_desc,
            ),
        ),
    ),
    OpenSourceLibrary(
        name = "jsoup",
        licenses = listOf(
            OpenSourceLicense(
                name = "MIT License",
                url = "https://jsoup.org/license",
                contentRes = R.string.license_jsoup_desc,
            ),
        ),
    ),
    OpenSourceLibrary(
        name = "AndroidSVG",
        licenses = listOf(
            OpenSourceLicense(
                name = "Apache License 2.0",
                url = "https://github.com/BigBadaboom/androidsvg",
                contentRes = R.string.license_androidsvg_desc,
            ),
        ),
    ),
    OpenSourceLibrary(
        name = "SyntaxMP Tokenizer",
        licenses = listOf(
            OpenSourceLicense(
                name = "Apache License 2.0",
                url = "https://demo.syntaxmp.com",
                contentRes = R.string.license_syntaxmp_desc,
            ),
        ),
    ),
    OpenSourceLibrary(
        name = "Material Color Utilities",
        licenses = listOf(
            OpenSourceLicense(
                name = "MIT License",
                url = "https://github.com/jordond/materialkolor/blob/master/LICENSE",
                contentRes = R.string.license_materialcolor_desc,
            ),
            OpenSourceLicense(
                name = "Apache License 2.0",
                url = "https://www.apache.org/licenses/LICENSE-2.0",
                contentRes = R.string.license_materialcolor_apache_desc,
            ),
        ),
    ),
    apacheLibrary("Retrofit"),
    OpenSourceLibrary(
        name = "CN Wear Overlay",
        licenses = listOf(
            OpenSourceLicense(
                name = "Apache License 2.0 with LLVM Exceptions",
                url = "https://github.com/Star-ZER0/cnwearoverlay/blob/HEAD/LICENSE",
                contentRes = R.string.license_cnwearoverlay_desc,
            ),
        ),
    ),
    OpenSourceLibrary(
        name = "Font Awesome Free",
        licenses = listOf(
            OpenSourceLicense(
                name = "CC BY 4.0",
                url = "https://creativecommons.org/licenses/by/4.0/",
                contentRes = R.string.license_font_awesome_icons_desc,
            ),
            OpenSourceLicense(
                name = "SIL Open Font License 1.1",
                url = "https://scripts.sil.org/OFL",
                contentRes = R.string.license_font_awesome_fonts_desc,
            ),
            OpenSourceLicense(
                name = "MIT License",
                url = "https://opensource.org/licenses/MIT",
                contentRes = R.string.license_font_awesome_code_desc,
            ),
        ),
    ),
)

@Composable
fun LicensePage(
    onBack: (() -> Unit)? = null,
    onOpenLibrary: (Int) -> Unit,
) {
    ScreenList(pageTitle = stringResource(R.string.about_open_source_license), onBack = onBack) { spec ->
        if (openSourceLibraries.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.Copyright, stringResource(R.string.about_licenses_empty)) }
        }
        openSourceLibraries.forEachIndexed { index, library ->
            item(key = "library-$index") {
                ActionButton(spec, Icons.Rounded.Copyright, library.name, { onOpenLibrary(index) })
            }
        }
    }
}

@Composable
fun LicenseDetailPage(
    index: Int,
    onBack: (() -> Unit)? = null,
) {
    val context = rememberAppContext()
    val uriHandler = LocalWebLinks.current
    val library = openSourceLibraries.getOrNull(index)
    ScreenList(pageTitle = library?.name ?: stringResource(R.string.about_open_source_license), onBack = onBack) { spec ->
        if (library == null || library.licenses.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.Copyright, stringResource(R.string.about_licenses_empty)) }
        }
        library?.licenses?.forEach { license ->
            val content = context.getString(license.contentRes)
            item {
                Card(
                    onClick = { uriHandler.openUri(license.url) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
                        .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text(license.name, style = MaterialTheme.typography.titleSmall)
                    if (content.isNotBlank()) {
                        Text(
                            content,
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (content.isBlank()) {
                item { EmptyState(spec, Icons.Rounded.Copyright, stringResource(R.string.about_no_license_text)) }
            }
        }
    }
}
