package fr.skyle.escapy.domain.usecase

import kotlin.random.Random

private const val ID_LENGTH = 20
private const val ID_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

/**
 * The id of something new the app sends (a mission, a hint, a scenario), chosen before the call: sent
 * again after a lost answer, the call creates nothing twice.
 */
internal fun newId(): String = (1..ID_LENGTH).map { ID_ALPHABET[Random.nextInt(ID_ALPHABET.length)] }.joinToString("")
