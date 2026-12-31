package com.hanhanawa.walnxdo.ui.screen.profile

import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.data.forum.PickedAttachment
import com.hanhanawa.walnxdo.ui.component.queryDisplayName
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.WearAvatar
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberSystemImagePicker
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.LocalProfileOverride

@Composable
internal fun EditProfileScreen(
    user: ForumUser,
    effectiveDisplayName: String,
    effectiveTitle: String,
    sourceBio: String,
    effectiveLocation: String,
    effectiveWebsite: String,
    avatarImageKey: String?,
    back: () -> Unit,
) {
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val links = LocalWebLinks.current
    var editDisplayName by rememberSaveable(user.username, effectiveDisplayName) { mutableStateOf(effectiveDisplayName) }
    var editBio by rememberSaveable(user.username, sourceBio) { mutableStateOf(sourceBio) }
    var editLocation by rememberSaveable(user.username, effectiveLocation) { mutableStateOf(effectiveLocation) }
    var editWebsite by rememberSaveable(user.username, effectiveWebsite) { mutableStateOf(effectiveWebsite) }
    var avatar by remember(user.username) { mutableStateOf<PickedAttachment?>(null) }
    var editAvatarImage by remember(user.username, avatarImageKey) { mutableStateOf(avatarImageKey.orEmpty()) }
    val pickAvatar = rememberSystemImagePicker { uri ->
        avatar = PickedAttachment(context, uri, queryDisplayName(context, uri, context.getString(R.string.profile_avatar)))
        editAvatarImage = uri.toString()
    }
    val saveProfile = {
        val changes = buildMap {
            if (editDisplayName != effectiveDisplayName) put("name", editDisplayName.trim())
            if (editBio != sourceBio) put("bio_raw", editBio.trim())
            if (editLocation != effectiveLocation) put("location", editLocation.trim())
            if (editWebsite != effectiveWebsite) put("website", editWebsite.trim())
        }
        writer.profile(changes, avatar) {
            LocalForumStore.profileOverrides[user.username] = LocalProfileOverride(
                displayName = editDisplayName.trim(),
                bio = editBio.trim(),
                title = effectiveTitle,
                location = editLocation.trim(),
                website = editWebsite.trim(),
            )
            if (avatar != null) LocalForumStore.profileAvatarImages[user.username] = editAvatarImage
            back()
        }
    }
    ScreenList(
        pageTitle = context.getString(R.string.profile_edit_title),
        onBack = back,
        onConfirm = saveProfile,
        confirmLabel = context.getString(R.string.composer_save),
    ) { spec ->
        item(key = "edit-profile-avatar") {
            SettingsJumpPageWidget(
                spec = spec,
                title = context.getString(R.string.profile_avatar),
                description = context.getString(
                    if (editAvatarImage.isBlank()) R.string.profile_avatar_initial else R.string.profile_avatar_custom,
                ),
                iconContent = {
                    WearAvatar(
                        name = effectiveDisplayName,
                        size = 36.dp,
                        description = context.getString(R.string.profile_avatar_preview),
                        paletteKey = user.username,
                        imageKey = editAvatarImage.takeIf { it.isNotBlank() },
                    )
                },
                onClick = pickAvatar,
            )
        }
        val emptyField = context.getString(R.string.profile_field_empty)
        val editProfileFields = listOf(
            "nickname" to context.getString(R.string.profile_field_nickname),
            "title" to context.getString(R.string.profile_field_title),
            "bio" to context.getString(R.string.profile_field_bio),
            "location" to context.getString(R.string.profile_field_location),
            "website" to context.getString(R.string.profile_field_website),
        )
        lazySegmentedColumn(editProfileFields, { it.second }) { (fieldKey, fieldLabel) ->
            when (fieldKey) {
                "nickname" -> SettingsTextFieldWidget(
                    spec = spec,
                    title = fieldLabel,
                    placeholder = emptyField,
                    value = editDisplayName,
                    onValueChange = { editDisplayName = it.take(24) },
                    icon = Icons.Rounded.Person,
                )
                "title" -> SettingsJumpPageWidget(
                    spec = spec,
                    title = fieldLabel,
                    description = effectiveTitle.ifBlank { context.getString(R.string.forum_open_site) },
                    icon = Icons.Rounded.Badge,
                    onClick = { links.openUri("https://linux.do/my/preferences/account") },
                )
                "bio" -> SettingsTextFieldWidget(
                    spec = spec,
                    title = fieldLabel,
                    placeholder = emptyField,
                    value = editBio,
                    onValueChange = { editBio = it.take(140) },
                    icon = Icons.Rounded.Info,
                    multiline = true,
                )
                "location" -> SettingsTextFieldWidget(
                    spec = spec,
                    title = fieldLabel,
                    placeholder = emptyField,
                    value = editLocation,
                    onValueChange = { editLocation = it.take(40) },
                    icon = Icons.Rounded.LocationOn,
                )
                else -> SettingsTextFieldWidget(
                    spec = spec,
                    title = fieldLabel,
                    placeholder = emptyField,
                    value = editWebsite,
                    onValueChange = { editWebsite = it.take(120) },
                    icon = Icons.Rounded.Link,
                )
            }
        }
    }
}
