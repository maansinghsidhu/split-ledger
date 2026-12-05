package io.appfactory.splitledger.ui

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.splitledger.R
import io.appfactory.splitledger.platform.AuthProviderKind
import io.appfactory.splitledger.platform.AuthUser

sealed interface TextArg {
    data class Raw(val value: Any) : TextArg

    data class Res(
        @StringRes val resId: Int,
    ) : TextArg
}

data class LocalizedText(
    @StringRes val resId: Int,
    val args: List<TextArg> = emptyList(),
)

fun localizedText(
    @StringRes resId: Int,
    arg1: TextArg? = null,
    arg2: TextArg? = null,
): LocalizedText = LocalizedText(resId = resId, args = listOfNotNull(arg1, arg2))

fun Context.resolveLocalizedText(
    text: LocalizedText?,
    fallback: String?,
): String? {
    if (text == null) return fallback
    val resolvedArgs =
        text.args.map { arg ->
            when (arg) {
                is TextArg.Raw -> arg.value
                is TextArg.Res -> getString(arg.resId)
            }
        }
    return when (resolvedArgs.size) {
        0 -> getString(text.resId)
        1 -> getString(text.resId, resolvedArgs[0])
        2 -> getString(text.resId, resolvedArgs[0], resolvedArgs[1])
        else -> getString(text.resId)
    }
}

@StringRes
fun authProviderLabelRes(user: AuthUser): Int = when {
    user.providerKind == AuthProviderKind.FOSS_LOCAL -> R.string.auth_provider_foss
    !user.isPreviewMode && user.providerKind == AuthProviderKind.EMAIL -> R.string.auth_provider_email
    !user.isPreviewMode -> R.string.auth_provider_google
    user.providerKind == AuthProviderKind.EMAIL -> R.string.auth_provider_email_preview
    else -> R.string.auth_provider_local_preview
}
