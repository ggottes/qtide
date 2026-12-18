package com.qtide.app.ui.services

import android.app.Application
import com.qtide.app.ui.home.HomeViewModel

/** Services tab state: shares [HomeViewModel]'s combined state and the session health store. */
class ServicesViewModel(app: Application) : HomeViewModel(app)
