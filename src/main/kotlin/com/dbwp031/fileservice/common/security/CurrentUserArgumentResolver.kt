package com.dbwp031.fileservice.common.security

import com.dbwp031.fileservice.common.exception.BusinessException
import com.dbwp031.fileservice.common.exception.ErrorCode
import org.springframework.core.MethodParameter
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer

class CurrentUserArgumentResolver : HandlerMethodArgumentResolver {

    override fun supportsParameter(parameter: MethodParameter): Boolean =
        parameter.hasParameterAnnotation(CurrentUser::class.java) &&
            UserContext::class.java.isAssignableFrom(parameter.parameterType)

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?,
    ): Any? {
        val currentUser = parameter.getParameterAnnotation(CurrentUser::class.java)
        val userIdHeader = webRequest.getHeader(SecurityHeaderNames.USER_ID)?.takeIf(String::isNotBlank)

        if (userIdHeader == null) {
            if (currentUser?.required == false) {
                return null
            }
            throw BusinessException(ErrorCode.MISSING_USER_CONTEXT)
        }

        val userId = userIdHeader.toLongOrNull()
            ?: throw BusinessException(ErrorCode.INVALID_USER_CONTEXT, "X-User-Id must be a number")
        val roles = webRequest.getHeader(SecurityHeaderNames.USER_ROLES)
            ?.split(",")
            ?.map(String::trim)
            ?.filter(String::isNotBlank)
            ?: emptyList()

        return UserContext(
            userId = userId,
            roles = roles,
            requestId = webRequest.getHeader(SecurityHeaderNames.REQUEST_ID)?.takeIf(String::isNotBlank),
        )
    }
}
