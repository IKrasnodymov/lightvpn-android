package com.github.kr328.clash

/**
 * Apps that work badly or not at all through a foreign address: Russian banks, government services, marketplaces,
 * taxis, carriers. "Add Russian apps" in the app list puts the installed ones around the VPN. A name that is not
 * installed is skipped, so the list may be generous.
 */
object HomeApps {
    val RU = setOf(
        // Banks and payments
        "ru.sberbankmobile",
        "com.idamob.tinkoff.android",
        "ru.vtb24.mobilebanking.android",
        "ru.alfabank.mobile.android",
        "ru.gazprombank.android.mobilebank.app",
        "ru.raiffeisennews",
        "ru.rosbank.android",
        "ru.psbank.mobile",
        "ru.pochta.bank",
        "ru.sovcombank.halvacard",
        "ru.mts.money",
        "ru.nspk.mirpay",
        "ru.ftc.faktura.ozonbank",
        "ru.yoo.money",
        // Government
        "ru.rostel",
        "ru.fns.lkfl",
        "com.gnivts.selfemployment",
        "ru.mos.app",
        "ru.mos.polls",
        "ru.pfr.mobile",
        // Messengers and social networks
        "ru.oneme.app",
        "com.vkontakte.android",
        "ru.ok.android",
        "com.vk.vkvideo",
        "com.vk.im",
        "ru.mail.mailapp",
        "ru.mail.cloud",
        // Yandex
        "ru.yandex.searchplugin",
        "com.yandex.browser",
        "ru.yandex.yandexmaps",
        "ru.yandex.yandexnavi",
        "ru.yandex.taxi",
        "ru.yandex.music",
        "ru.yandex.mail",
        "ru.yandex.disk",
        "ru.yandex.weatherplugin",
        "ru.kinopoisk",
        "ru.beru.android",
        "ru.foodfox.client",
        "com.yandex.lavka",
        "ru.yandex.key",
        // Shopping and services
        "ru.ozon.app.android",
        "com.wildberries.ru",
        "com.avito.android",
        "ru.megamarket.marketplace",
        "ru.dublgis.dgismobile",
        "ru.hh.android",
        "ru.cian.main",
        "ru.vk.store",
        "ru.rzd.pass",
        "ru.aeroflot",
        "ru.tutu.tutu_emp",
        "ru.citymobil.passenger",
        "ru.samokat.app",
        "ru.vkusvill",
        "ru.perekrestok.app",
        "ru.magnit.express.android",
        "ru.lentaonline.app",
        "ru.sbermarket.android",
        "ru.dodopizza.app",
        // Video
        "ru.rutube.app",
        "ru.ivi.client",
        "ru.more.play",
        "ru.okko.tv",
        "ru.start.androidmobile",
        "ru.kion.mobile",
        // Carriers
        "ru.mts.mymts",
        "ru.megafon.mlk",
        "ru.beeline.services",
        "ru.tele2.mytele2",
        "ru.yota.android",
    )
}
