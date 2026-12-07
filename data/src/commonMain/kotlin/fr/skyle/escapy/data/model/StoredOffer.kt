package fr.skyle.escapy.data.model

/** An offer of the premium, as the store sells it: its id in the offering, and its price, written by the store. */
data class StoredOffer(
    val id: String,
    val price: String,
)
