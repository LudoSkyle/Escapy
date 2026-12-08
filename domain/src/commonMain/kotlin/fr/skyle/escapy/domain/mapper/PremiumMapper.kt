package fr.skyle.escapy.domain.mapper

import fr.skyle.escapy.data.model.StoredOffer
import fr.skyle.escapy.domain.model.PremiumOffer
import fr.skyle.escapy.domain.model.PremiumPlan

/** The offers of the store the app knows, in the order of their plans; an unknown offer is left out. */
internal fun List<StoredOffer>.toPremiumOffers(): List<PremiumOffer> =
    mapNotNull { storedOffer ->
        PremiumPlan.entries
            .firstOrNull { plan -> plan.offerId == storedOffer.id }
            ?.let { plan -> PremiumOffer(plan = plan, price = storedOffer.price) }
    }.sortedBy { offer -> offer.plan.ordinal }
