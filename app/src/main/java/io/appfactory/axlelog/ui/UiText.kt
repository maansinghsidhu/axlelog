package io.appfactory.axlelog.ui

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.axlelog.R

sealed interface UiText {
    data class Plain(val text: String) : UiText

    data class Res(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiText {
        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())
    }

    data class ErrorDetail(
        @StringRes val prefixRes: Int,
        val detail: String?,
        @StringRes val fallbackRes: Int = R.string.msg_err_unexpected,
    ) : UiText

    fun resolve(context: Context): String = when (this) {
        is Plain -> text
        is Res -> resolveRes(context, resId, args)
        is ErrorDetail -> {
            val prefix = context.getString(prefixRes)
            val suffix = detail?.takeIf { it.isNotBlank() } ?: context.getString(fallbackRes)
            "$prefix: $suffix"
        }
    }

    private fun resolveRes(context: Context, @StringRes resId: Int, rawArgs: List<Any>): String {
        val resolved = rawArgs.map { arg -> if (arg is UiText) arg.resolve(context) else arg }
        return when (resolved.size) {
            0 -> context.getString(resId)
            1 -> context.getString(resId, resolved[0])
            2 -> context.getString(resId, resolved[0], resolved[1])
            3 -> context.getString(resId, resolved[0], resolved[1], resolved[2])
            else -> error("Unsupported UiText arg count: ${resolved.size}")
        }
    }
}
