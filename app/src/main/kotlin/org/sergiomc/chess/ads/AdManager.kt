package org.sergiomc.chess.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private const val REWARDED_AD_UNIT_ID = "ca-app-pub-9982275211165083/2988262629"
private const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

object AdManager {

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    fun initialize(context: Context) {
        val testDeviceIds = listOf("9572A624E4538C7758BC6FA6BC030F1A")
        val configuration = RequestConfiguration.Builder()
            .setTestDeviceIds(testDeviceIds)
            .build()
        MobileAds.setRequestConfiguration(configuration)
        
        MobileAds.initialize(context) {
            loadRewardedAd(context)
        }
    }

    fun loadRewardedAd(context: Context) {
        if (isLoading || rewardedAd != null) return
        isLoading = true
        val adRequest = AdRequest.Builder().build()
        // We avoid BuildConfig if not working correctly and use test ID for now
        val adUnitId = TEST_REWARDED_AD_UNIT_ID
        
        RewardedAd.load(
            context,
            adUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    isLoading = false
                }
            }
        )
    }

    /**
     * Muestra el anuncio recompensado.
     * - [onRewarded]: se llama cuando el usuario completa el anuncio.
     * - [onNotAvailable]: se llama si el anuncio aún no está cargado.
     */
    fun showRewardedAd(
        activity: Activity,
        onRewarded: () -> Unit,
        onNotAvailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            onNotAvailable()
            loadRewardedAd(activity)
            return
        }
        rewardedAd = null
        ad.show(activity) { _ ->
            onRewarded()
            loadRewardedAd(activity)
        }
    }

    fun isReady(): Boolean = rewardedAd != null
}

