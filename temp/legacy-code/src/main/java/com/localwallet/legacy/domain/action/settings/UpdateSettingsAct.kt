package com.localwallet.legacy.domain.action.settings

import com.localwallet.data.db.dao.write.WriteSettingsDao
import com.localwallet.frp.action.FPAction
import com.localwallet.legacy.datamodel.Settings
import javax.inject.Inject

class UpdateSettingsAct @Inject constructor(
    private val writeSettingsDao: WriteSettingsDao
) : FPAction<Settings, Settings>() {
    override suspend fun Settings.compose(): suspend () -> Settings = suspend {
        writeSettingsDao.save(this.toEntity())
        this
    }
}
