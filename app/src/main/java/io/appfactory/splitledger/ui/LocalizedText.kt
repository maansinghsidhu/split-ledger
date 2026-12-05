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
    vararg args: TextArg,
): LocalizedText = LocalizedText(resId = resId, args = args.toList())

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
        }.toTypedArray()
    return if (resolvedArgs.isEmpty()) getString(text.resId) else getString(text.resId, *resolvedArgs)
}

@StringRes
fun authProviderLabelRes(user: AuthUser): Int = when {
    user.providerKind == AuthProviderKind.FOSS_LOCAL -> R.string.auth_provider_foss
    !user.isPreviewMode && user.providerKind == AuthProviderKind.EMAIL -> R.string.auth_provider_email
    !user.isPreviewMode -> R.string.auth_provider_google
    user.providerKind == AuthProviderKind.EMAIL -> R.string.auth_provider_email_preview
    else -> R.string.auth_provider_local_preview
}
