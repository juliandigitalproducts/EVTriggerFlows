# Third-party notices

EV Trigger Flows ships the libraries below. Versions and licenses are taken from the release builds of the phone module (`app`) and the watch module (`wear`), including transitive dependencies. The phone shows the same data offline under Settings → About → Open source licenses (AboutLibraries). The watch shows the same list offline under About → Licenses.

Google Play services, including `com.google.android.gms:play-services-wearable`, is proprietary. It is not open source. It is covered by the Android Software Development Kit License and the Google Play services terms.

`teslamotors/vehicle-command` is not a Gradle dependency and is not bundled as a library. The BLE features follow that publicly documented protocol. It is Apache License 2.0, and that attribution also stays in [NOTICE](NOTICE): https://github.com/teslamotors/vehicle-command

Google Maps, Waze and the Tesla app are not bundled. Nothing from those apps is included in EV Trigger Flows. When you choose navigation or “open the Tesla app”, EV Trigger Flows only starts the already installed app with an Android intent.

All images and graphics — the logo, the launcher and start graphics, and the store graphics — are the author's own works.

| Component | Version | License | Link | Modules |
|---|---|---|---|---|
| Activity (`androidx.activity:activity`) | 1.13.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/activity#1.13.0 | phone, wear |
| Activity Compose (`androidx.activity:activity-compose`) | 1.13.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/activity#1.13.0 | phone, wear |
| Activity Kotlin Extensions (`androidx.activity:activity-ktx`) | 1.13.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/activity#1.13.0 | phone, wear |
| Annotation (`androidx.annotation:annotation`) | 1.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/annotation#1.10.0 | phone, wear |
| Experimental annotation (`androidx.annotation:annotation-experimental`) | 1.4.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/annotation#1.4.1 | phone, wear |
| Android AppCompat Library v7 (`androidx.appcompat:appcompat`) | phone 1.7.0; wear 1.1.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx | phone, wear |
| Android Resources Library (`androidx.appcompat:appcompat-resources`) | phone 1.7.0; wear 1.1.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx | phone, wear |
| Android Arch-Common (`androidx.arch.core:core-common`) | 2.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/arch-core#2.2.0 | phone, wear |
| Android Arch-Runtime (`androidx.arch.core:core-runtime`) | 2.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/arch-core#2.2.0 | phone, wear |
| Support Async Layout Inflater (`androidx.asynclayoutinflater:asynclayoutinflater`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| AndroidX Autofill (`androidx.autofill:autofill`) | 1.0.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx | phone, wear |
| Biometric (`androidx.biometric:biometric`) | 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/biometric#1.4.0 | phone |
| collections (`androidx.collection:collection`) | phone 1.6.0; wear 1.5.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/collection#1.6.0 | phone, wear |
| Collections Kotlin Extensions (`androidx.collection:collection-ktx`) | phone 1.6.0; wear 1.5.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/collection#1.6.0 | phone, wear |
| Compose Animation (`androidx.compose.animation:animation`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-animation#1.12.1 | phone, wear |
| Compose Animation Core (`androidx.compose.animation:animation-core`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-animation#1.12.1 | phone, wear |
| Compose Foundation (`androidx.compose.foundation:foundation`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-foundation#1.12.1 | phone, wear |
| Compose Layouts (`androidx.compose.foundation:foundation-layout`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-foundation#1.12.1 | phone, wear |
| Compose Material3 Components (`androidx.compose.material3:material3`) | 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-material3#1.4.0 | phone |
| Compose Material Icons Core (`androidx.compose.material:material-icons-core`) | 1.7.8 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-material#1.7.8 | phone, wear |
| Compose Material Icons Extended (`androidx.compose.material:material-icons-extended`) | 1.7.8 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-material#1.7.8 | phone, wear |
| Compose Material Ripple (`androidx.compose.material:material-ripple`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-material#1.12.1 | phone, wear |
| Compose Runtime (`androidx.compose.runtime:runtime`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.12.1 | phone, wear |
| Compose Runtime Annotation (`androidx.compose.runtime:runtime-annotation`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.12.1 | phone, wear |
| Compose Runtime Retain (`androidx.compose.runtime:runtime-retain`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.12.1 | phone, wear |
| Compose Saveable (`androidx.compose.runtime:runtime-saveable`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-runtime#1.12.1 | phone, wear |
| Compose UI (`androidx.compose.ui:ui`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui#1.12.1 | phone, wear |
| Compose Geometry (`androidx.compose.ui:ui-geometry`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui#1.12.1 | phone, wear |
| Compose Graphics (`androidx.compose.ui:ui-graphics`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui#1.12.1 | phone, wear |
| Compose UI Text (`androidx.compose.ui:ui-text`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui#1.12.1 | phone, wear |
| Compose UI Preview Tooling (`androidx.compose.ui:ui-tooling-preview`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui#1.12.1 | phone |
| Compose Unit (`androidx.compose.ui:ui-unit`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui#1.12.1 | phone, wear |
| Compose Util (`androidx.compose.ui:ui-util`) | 1.12.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui#1.12.1 | phone, wear |
| Jetpack Compose Libraries BOM (`androidx.compose:compose-bom`) | 2026.09.00 | Apache License 2.0 | https://developer.android.com/jetpack | phone, wear |
| AndroidX Futures (`androidx.concurrent:concurrent-futures`) | phone 1.1.0; wear 1.3.0 | Apache License 2.0 | https://developer.android.com/topic/libraries/architecture/index.html | phone, wear |
| AndroidX Futures Kotlin Extensions (`androidx.concurrent:concurrent-futures-ktx`) | phone 1.1.0; wear 1.3.0 | Apache License 2.0 | https://developer.android.com/topic/libraries/architecture/index.html | phone, wear |
| Support Coordinator Layout (`androidx.coordinatorlayout:coordinatorlayout`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Core (`androidx.core:core`) | 1.19.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/core#1.19.1 | phone, wear |
| Core Kotlin Extensions (`androidx.core:core-ktx`) | 1.19.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/core#1.19.1 | phone, wear |
| RemoteViews (`androidx.core:core-remoteviews`) | 1.1.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/core#1.1.0 | phone |
| SplashScreen (`androidx.core:core-splashscreen`) | 1.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/core#1.2.0 | phone |
| androidx.core:core-viewtree (`androidx.core:core-viewtree`) | 1.0.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/core#1.0.0 | phone, wear |
| Support Cursor Adapter (`androidx.cursoradapter:cursoradapter`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | phone, wear |
| Support Custom View (`androidx.customview:customview`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | phone, wear |
| androidx.customview:poolingcontainer (`androidx.customview:customview-poolingcontainer`) | 1.0.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/customview#1.0.0 | phone, wear |
| DataStore (`androidx.datastore:datastore`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0 | phone |
| DataStore Core (`androidx.datastore:datastore-core`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0 | phone |
| DataStore Core Okio (`androidx.datastore:datastore-core-okio`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0 | phone |
| Preferences DataStore (`androidx.datastore:datastore-preferences`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0 | phone |
| Preferences DataStore Core (`androidx.datastore:datastore-preferences-core`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0 | phone |
| Preferences External Protobuf (`androidx.datastore:datastore-preferences-external-protobuf`) | 1.3.0 | BSD 3-Clause "New" or "Revised" License | https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0 | phone |
| Preferences DataStore Proto (`androidx.datastore:datastore-preferences-proto`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0 | phone |
| Support Document File (`androidx.documentfile:documentfile`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Support Drawer Layout (`androidx.drawerlayout:drawerlayout`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | phone, wear |
| Emoji2 (`androidx.emoji2:emoji2`) | 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/emoji2#1.4.0 | phone, wear |
| Emoji2 Views Helper (`androidx.emoji2:emoji2-views-helper`) | 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/emoji2#1.4.0 | phone |
| fragment (`androidx.fragment:fragment`) | phone 1.9.1; wear 1.1.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/fragment#1.9.1 | phone, wear |
| Fragment Kotlin Extensions (`androidx.fragment:fragment-ktx`) | 1.9.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/fragment#1.9.1 | phone |
| Glance (`androidx.glance:glance`) | 1.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/glance#1.2.0 | phone |
| Glance For App Widgets (`androidx.glance:glance-appwidget`) | 1.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/glance#1.2.0 | phone |
| Glance AppWidget External Protobuf (`androidx.glance:glance-appwidget-external-protobuf`) | 1.2.0 | BSD 3-Clause "New" or "Revised" License | https://developer.android.com/jetpack/androidx/releases/glance#1.2.0 | phone |
| Glance AppWidget Protos (`androidx.glance:glance-appwidget-proto`) | 1.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/glance#1.2.0 | phone |
| Android Graphics Path (`androidx.graphics:graphics-path`) | 1.0.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/graphics#1.0.1 | phone, wear |
| Support Interpolators (`androidx.interpolator:interpolator`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | phone, wear |
| Support core UI (`androidx.legacy:legacy-support-core-ui`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Support core utils (`androidx.legacy:legacy-support-core-utils`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Lifecycle-Common (`androidx.lifecycle:lifecycle-common`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle-Common for Java 8 (`androidx.lifecycle:lifecycle-common-java8`) | 2.11.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone |
| Lifecycle LiveData (`androidx.lifecycle:lifecycle-livedata`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle LiveData Core (`androidx.lifecycle:lifecycle-livedata-core`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| LiveData Core Kotlin Extensions (`androidx.lifecycle:lifecycle-livedata-core-ktx`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle Process (`androidx.lifecycle:lifecycle-process`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle Runtime (`androidx.lifecycle:lifecycle-runtime`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle Runtime Compose (`androidx.lifecycle:lifecycle-runtime-compose`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle Kotlin Extensions (`androidx.lifecycle:lifecycle-runtime-ktx`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle Service (`androidx.lifecycle:lifecycle-service`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle ViewModel (`androidx.lifecycle:lifecycle-viewmodel`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle ViewModel Compose (`androidx.lifecycle:lifecycle-viewmodel-compose`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle ViewModel Kotlin Extensions (`androidx.lifecycle:lifecycle-viewmodel-ktx`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Lifecycle ViewModel with SavedState (`androidx.lifecycle:lifecycle-viewmodel-savedstate`) | phone 2.11.1; wear 2.10.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1 | phone, wear |
| Support loader (`androidx.loader:loader`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | phone, wear |
| Support Local Broadcast Manager (`androidx.localbroadcastmanager:localbroadcastmanager`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Navigation Common (`androidx.navigation:navigation-common`) | phone 2.10.2; wear 2.6.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/navigation#2.10.2 | phone, wear |
| Navigation Common Kotlin Extensions (`androidx.navigation:navigation-common-ktx`) | 2.6.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/navigation#2.6.0 | wear |
| Compose Navigation (`androidx.navigation:navigation-compose`) | phone 2.10.2; wear 2.6.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/navigation#2.10.2 | phone, wear |
| Navigation Runtime (`androidx.navigation:navigation-runtime`) | phone 2.10.2; wear 2.6.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/navigation#2.10.2 | phone, wear |
| Navigation Runtime Kotlin Extensions (`androidx.navigation:navigation-runtime-ktx`) | 2.6.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/navigation#2.6.0 | wear |
| Navigation Event (`androidx.navigationevent:navigationevent`) | phone 1.1.2; wear 1.0.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/navigationevent#1.1.2 | phone, wear |
| NavigationEvent Compose (`androidx.navigationevent:navigationevent-compose`) | phone 1.1.2; wear 1.0.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/navigationevent#1.1.2 | phone, wear |
| AndroidX Preference (`androidx.preference:preference`) | 1.1.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx | wear |
| Support Print (`androidx.print:print`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Profile Installer (`androidx.profileinstaller:profileinstaller`) | 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/profileinstaller#1.4.0 | phone, wear |
| Support RecyclerView v7 (`androidx.recyclerview:recyclerview`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Android Resource Inspection - Annotations (`androidx.resourceinspection:resourceinspection-annotation`) | 1.0.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/resourceinspection#1.0.1 | phone |
| Room-Common (`androidx.room:room-common`) | 2.7.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/room#2.7.0 | phone, wear |
| Room-Runtime (`androidx.room:room-runtime`) | 2.7.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/room#2.7.0 | phone, wear |
| Saved State (`androidx.savedstate:savedstate`) | phone 1.5.0; wear 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/savedstate#1.5.0 | phone, wear |
| Saved State Compose (`androidx.savedstate:savedstate-compose`) | phone 1.5.0; wear 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/savedstate#1.5.0 | phone, wear |
| SavedState Kotlin Extensions (`androidx.savedstate:savedstate-ktx`) | phone 1.5.0; wear 1.4.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/savedstate#1.5.0 | phone, wear |
| Support Sliding Pane Layout (`androidx.slidingpanelayout:slidingpanelayout`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| SQLite (`androidx.sqlite:sqlite`) | 2.5.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/sqlite#2.5.0 | phone, wear |
| SQLite Framework Integration (`androidx.sqlite:sqlite-framework`) | 2.5.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/sqlite#2.5.0 | phone, wear |
| Android App Startup Runtime (`androidx.startup:startup-runtime`) | 1.1.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/startup#1.1.1 | phone, wear |
| Support Custom View (`androidx.swiperefreshlayout:swiperefreshlayout`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | wear |
| Android Tracing (`androidx.tracing:tracing`) | phone 2.0.1; wear 1.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/tracing#2.0.1 | phone, wear |
| Android Tracing Runtime Kotlin Extensions (`androidx.tracing:tracing-ktx`) | phone 2.0.1; wear 1.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/tracing#2.0.1 | phone, wear |
| Support VectorDrawable (`androidx.vectordrawable:vectordrawable`) | 1.1.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx | phone, wear |
| Support AnimatedVectorDrawable (`androidx.vectordrawable:vectordrawable-animated`) | 1.1.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx | phone, wear |
| VersionedParcelable (`androidx.versionedparcelable:versionedparcelable`) | 1.1.1 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | phone, wear |
| Support View Pager (`androidx.viewpager:viewpager`) | 1.0.0 | Apache License 2.0 | http://developer.android.com/tools/extras/support-library.html | phone, wear |
| Android Wear Compose Foundation (`androidx.wear.compose:compose-foundation`) | 1.7.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-compose#1.7.2 | wear |
| Android Wear Compose Material (`androidx.wear.compose:compose-material`) | 1.7.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-compose#1.7.2 | wear |
| Android Wear Compose Material Core (`androidx.wear.compose:compose-material-core`) | 1.7.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-compose#1.7.2 | wear |
| Android Wear Compose Navigation (`androidx.wear.compose:compose-navigation`) | 1.7.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-compose#1.7.2 | wear |
| ProtoLayout (`androidx.wear.protolayout:protolayout`) | 1.4.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| ProtoLayout Expression (`androidx.wear.protolayout:protolayout-expression`) | 1.4.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| ProtoLayout Expression Pipeline (`androidx.wear.protolayout:protolayout-expression-pipeline`) | 1.4.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| androidx.wear.protolayout:protolayout-external-protobuf (`androidx.wear.protolayout:protolayout-external-protobuf`) | 1.4.2 | BSD 3-Clause "New" or "Revised" License | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| androidx.wear.protolayout:protolayout-material (`androidx.wear.protolayout:protolayout-material`) | 1.4.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| androidx.wear.protolayout:protolayout-material-core (`androidx.wear.protolayout:protolayout-material-core`) | 1.4.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| androidx.wear.protolayout:protolayout-material3 (`androidx.wear.protolayout:protolayout-material3`) | 1.4.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| Wear ProtoLayout Proto (`androidx.wear.protolayout:protolayout-proto`) | 1.4.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-protolayout#1.4.2 | wear |
| Android Wear Tiles (`androidx.wear.tiles:tiles`) | 1.6.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-tiles#1.6.2 | wear |
| Wear Tiles Proto (`androidx.wear.tiles:tiles-proto`) | 1.6.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-tiles#1.6.2 | wear |
| Android Wear Complications (`androidx.wear.watchface:watchface-complications`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-watchface#1.3.0 | wear |
| Android Wear Complications Data (`androidx.wear.watchface:watchface-complications-data`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-watchface#1.3.0 | wear |
| Android Wear Complications Data Source (`androidx.wear.watchface:watchface-complications-data-source`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-watchface#1.3.0 | wear |
| Android Wear Complications Data Source Ktx (`androidx.wear.watchface:watchface-complications-data-source-ktx`) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear-watchface#1.3.0 | wear |
| Android Wear Core (`androidx.wear:wear-core`) | 1.0.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear#1.0.0 | wear |
| Android Wear Remote Interactions (`androidx.wear:wear-remote-interactions`) | 1.2.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/wear#1.2.0 | wear |
| WindowManager (`androidx.window:window`) | 1.5.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/window#1.5.0 | phone, wear |
| WindowManager Core (`androidx.window:window-core`) | 1.5.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/window#1.5.0 | phone, wear |
| WorkManager Runtime (`androidx.work:work-runtime`) | 2.12.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/work#2.12.0 | phone, wear |
| WorkManager Kotlin Extensions (`androidx.work:work-runtime-ktx`) | 2.12.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/releases/work#2.12.0 | phone, wear |
| play-services-base (`com.google.android.gms:play-services-base`) | 18.5.0 | Proprietary (Android SDK / Google Play services terms) | https://developer.android.com/studio/terms.html | phone, wear |
| play-services-basement (`com.google.android.gms:play-services-basement`) | phone 18.9.0; wear 18.10.0 | Proprietary (Android SDK / Google Play services terms) | https://developer.android.com/studio/terms.html | phone, wear |
| play-services-tasks (`com.google.android.gms:play-services-tasks`) | 18.2.0 | Proprietary (Android SDK / Google Play services terms) | https://developer.android.com/studio/terms.html | phone, wear |
| Google Play services (Wearable) (`com.google.android.gms:play-services-wearable`) | 20.0.1 | Proprietary (Android SDK / Google Play services terms) | https://developers.google.com/android/guides/overview | phone, wear |
| Guava ListenableFuture only (`com.google.guava:listenablefuture`) | 1.0 | Apache License 2.0 | https://github.com/google/guava/listenablefuture | phone, wear |
| AboutLibraries Compose UI Library (`com.mikepenz:aboutlibraries-compose-core`) | 15.3.0 | Apache License 2.0 | https://github.com/mikepenz/AboutLibraries | phone |
| AboutLibraries Compose Material 3 Library (`com.mikepenz:aboutlibraries-compose-m3`) | 15.3.0 | Apache License 2.0 | https://github.com/mikepenz/AboutLibraries | phone |
| AboutLibraries Core Library (`com.mikepenz:aboutlibraries-core`) | 15.3.0 | Apache License 2.0 | https://github.com/mikepenz/AboutLibraries | phone, wear |
| okio (`com.squareup.okio:okio`) | 3.17.0 | Apache License 2.0 | https://github.com/square/okio/ | phone |
| Lifecycle-Common (`org.jetbrains.androidx.lifecycle:lifecycle-common`) | 2.9.6 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Lifecycle Runtime (`org.jetbrains.androidx.lifecycle:lifecycle-runtime`) | 2.9.6 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Lifecycle Runtime Compose (`org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose`) | 2.9.6 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Saved State (`org.jetbrains.androidx.savedstate:savedstate`) | 1.3.6 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Saved State Compose (`org.jetbrains.androidx.savedstate:savedstate-compose`) | 1.3.6 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Compose Animation (`org.jetbrains.compose.animation:animation`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Animation Core (`org.jetbrains.compose.animation:animation-core`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Annotation (`org.jetbrains.compose.annotation-internal:annotation`) | 1.9.1 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| collections (`org.jetbrains.compose.collection-internal:collection`) | 1.9.1 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Compose Foundation (`org.jetbrains.compose.foundation:foundation`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Layouts (`org.jetbrains.compose.foundation:foundation-layout`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Material3 Components (`org.jetbrains.compose.material3:material3`) | 1.9.0 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Compose Material Ripple (`org.jetbrains.compose.material:material-ripple`) | 1.9.1 | Apache License 2.0 | https://github.com/JetBrains/compose-jb | phone |
| Compose Runtime (`org.jetbrains.compose.runtime:runtime`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Saveable (`org.jetbrains.compose.runtime:runtime-saveable`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose UI (`org.jetbrains.compose.ui:ui`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose BackHandler (`org.jetbrains.compose.ui:ui-backhandler`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Geometry (`org.jetbrains.compose.ui:ui-geometry`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Graphics (`org.jetbrains.compose.ui:ui-graphics`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose UI Text (`org.jetbrains.compose.ui:ui-text`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose UI Preview Tooling (`org.jetbrains.compose.ui:ui-tooling-preview`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Unit (`org.jetbrains.compose.ui:ui-unit`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Compose Util (`org.jetbrains.compose.ui:ui-util`) | 1.12.1 | Apache License 2.0 | https://github.com/JetBrains/compose-multiplatform | phone |
| Kotlin Stdlib (`org.jetbrains.kotlin:kotlin-stdlib`) | 2.5.0 | Apache License 2.0 | https://kotlinlang.org/ | phone, wear |
| Kotlin Stdlib Common (`org.jetbrains.kotlin:kotlin-stdlib-common`) | 2.5.0 | Apache License 2.0 | https://kotlinlang.org/ | phone, wear |
| atomicfu (`org.jetbrains.kotlinx:atomicfu`) | 0.28.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.atomicfu | phone |
| kotlinx-coroutines-android (`org.jetbrains.kotlinx:kotlinx-coroutines-android`) | 1.11.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.coroutines | phone, wear |
| kotlinx-coroutines-bom (`org.jetbrains.kotlinx:kotlinx-coroutines-bom`) | 1.11.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.coroutines | phone, wear |
| kotlinx-coroutines-core (`org.jetbrains.kotlinx:kotlinx-coroutines-core`) | 1.11.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.coroutines | phone, wear |
| kotlinx-coroutines-play-services (`org.jetbrains.kotlinx:kotlinx-coroutines-play-services`) | 1.11.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.coroutines | wear |
| kotlinx-serialization-bom (`org.jetbrains.kotlinx:kotlinx-serialization-bom`) | 1.13.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.serialization | phone, wear |
| kotlinx-serialization-core (`org.jetbrains.kotlinx:kotlinx-serialization-core`) | 1.13.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.serialization | phone, wear |
| kotlinx-serialization-json (`org.jetbrains.kotlinx:kotlinx-serialization-json`) | 1.13.0 | Apache License 2.0 | https://github.com/Kotlin/kotlinx.serialization | phone, wear |
| JetBrains Java Annotations (`org.jetbrains:annotations`) | 23.0.0 | Apache License 2.0 | https://github.com/JetBrains/java-annotations | phone, wear |
| JSpecify annotations (`org.jspecify:jspecify`) | 1.0.0 | Apache License 2.0 | http://jspecify.org/ | phone, wear |

## Required notices

### Protocol Buffers (BSD 3-Clause)

The artifacts `androidx.datastore:datastore-preferences-external-protobuf`, `androidx.glance:glance-appwidget-external-protobuf` (phone) and `androidx.wear.protolayout:protolayout-external-protobuf` (watch) contain the Protocol Buffers Java lite runtime, repackaged by AndroidX. Its license:

```text
Copyright 2008 Google Inc.  All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are
met:

    * Redistributions of source code must retain the above copyright
notice, this list of conditions and the following disclaimer.
    * Redistributions in binary form must reproduce the above
copyright notice, this list of conditions and the following disclaimer
in the documentation and/or other materials provided with the
distribution.
    * Neither the name of the copyright holder nor the names of its
contributors may be used to endorse or promote products derived from
this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
"AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
(INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```

### kotlinx.coroutines (Apache License 2.0, NOTICE)

`androidx.concurrent:concurrent-futures-ktx` (watch, `META-INF/NOTICE.txt`) and the `org.jetbrains.kotlinx:kotlinx-coroutines-*` libraries carry this NOTICE (Apache License 2.0, section 4(d)):

```text

=========================================================================
==  NOTICE file corresponding to the section 4 d of                    ==
==  the Apache License, Version 2.0,                                   ==
==  in this case for the kotlinx.coroutines library.                   ==
=========================================================================

kotlinx.coroutines library.
Copyright 2016-2024 JetBrains s.r.o and contributors
```

Both texts are also shown in the app under the licenses of the libraries above.
