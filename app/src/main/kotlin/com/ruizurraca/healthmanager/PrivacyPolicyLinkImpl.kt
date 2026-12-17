package com.ruizurraca.healthmanager

import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink

/**
 * The single source of the policy URL (P9-05).
 *
 * It is published and reviewed at this exact address; the contact it names, `david@ruizurraca.com`,
 * is the one the policy states, not the security-report address in `SECURITY.md`. Both the
 * onboarding rationale and Settings open this value, so a link can never drift from the document.
 *
 * The literal is `https` on a non-placeholder host. `verifyProjectRules -Phm.release=true` refuses a
 * placeholder or a non-HTTPS value, so a temporary link cannot reach a release build.
 */
class PrivacyPolicyLinkImpl : PrivacyPolicyLink {
    override val url: String = "https://davidru85.github.io/privacy/healthmanager/"
}
