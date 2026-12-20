package ru.tlearn.api.security

import org.springframework.security.core.context.SecurityContextHolder

object SecurityContextHelper {
    fun currentUserId(): Int {
        val authentication =
            checkNotNull(SecurityContextHolder.getContext().authentication) {
                "authentication must be set by filter"
            }

        return authentication.principal as? Int
            ?: error("authentication principal must be user id")
    }
}
