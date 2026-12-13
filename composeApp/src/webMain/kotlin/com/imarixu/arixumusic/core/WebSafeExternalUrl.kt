package com.imarixu.arixumusic.core

/**
 * Abre una URL externa previamente validada en una pestaña nueva con `noopener,noreferrer`
 * para prevenir *reverse tabnabbing* en navegadores web.
 */
expect fun openSafeWebExternalUrl(url: String)
