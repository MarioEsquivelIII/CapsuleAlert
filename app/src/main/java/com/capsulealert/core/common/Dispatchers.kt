package com.capsulealert.core.common

import javax.inject.Qualifier

/** Qualifier so the IO dispatcher can be injected (and swapped in tests). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
