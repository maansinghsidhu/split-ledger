package io.appfactory.splitledger.platform

import android.app.Activity

class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) = Unit
}
