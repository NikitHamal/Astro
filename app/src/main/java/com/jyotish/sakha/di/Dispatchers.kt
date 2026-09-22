package com.jyotish.sakha.di

import javax.inject.Qualifier
import kotlin.annotation.AnnotationRetention.BINARY

@Qualifier
@Retention(BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(BINARY)
annotation class DefaultDispatcher
