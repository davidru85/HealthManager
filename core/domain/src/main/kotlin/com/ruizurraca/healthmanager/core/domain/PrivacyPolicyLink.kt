package com.ruizurraca.healthmanager.core.domain

/**
 * The published privacy policy, as one value. Features depend on this port rather than on a literal,
 * so the URL exists once and the onboarding row and the Settings row cannot disagree.
 */
interface PrivacyPolicyLink {
    val url: String
}
