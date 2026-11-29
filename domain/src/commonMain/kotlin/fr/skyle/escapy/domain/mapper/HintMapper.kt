package fr.skyle.escapy.domain.mapper

import fr.skyle.escapy.data.model.StoredHint
import fr.skyle.escapy.domain.model.Hint

/** The hint as the players read it; null for a kind of hint this version does not know. */
internal fun StoredHint.toHint(): Hint? =
    when (type) {
        "TEXT" -> Hint(id = id, text = text, imagePath = null, sentAtMs = sentAtMs)
        "IMAGE" -> imagePath?.let { path -> Hint(id = id, text = text, imagePath = path, sentAtMs = sentAtMs) }
        else -> null
    }
