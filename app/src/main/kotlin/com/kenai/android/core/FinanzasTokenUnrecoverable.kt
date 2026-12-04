package com.kenai.android.core

/**
 * What [SealedTokenStore.open] raises when the stored bytes can NEVER be opened again (KN-37 advisory B): the ciphertext
 * failed its authentication tag, the blob is not what this app writes, or the key that made it is invalidated or absent.
 * It means «these bytes are worthless», so the store wipes them; every other failure is a Keystore that failed *this
 * time*, the store keeps the bytes and a later read recovers the token.
 *
 * It carries no message and no cause: nothing of the value, of the blob or of the key can travel in it, and it never
 * reaches a screen or a log (S1).
 */
class TokenUnrecoverableException : Exception()
