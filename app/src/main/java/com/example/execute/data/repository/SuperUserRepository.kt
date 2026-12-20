package com.example.execute.data.repository

import com.example.execute.data.model.AppInfo
import com.example.execute.data.model.AppList

interface SuperUserRepository {
    suspend fun getAppList(): Result<AppList>
    suspend fun refreshProfiles(currentApps: List<AppInfo>): Result<List<AppInfo>>
}
